package com.tvip.proxy

import android.content.Context
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.Proxy
import com.github.kr328.clash.core.model.ProxySort
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.coroutines.coroutineContext

object ProxyManager {

    const val LOCAL_PORT = SystemProxy.PORT

    @Volatile
    private var httpStarted = false
    private val coreLock = Mutex()
    private var profileRevision = 0L
    @Volatile
    private var loadedRevision: Long? = null

    data class NodeCatalogue(val group: String, val nodes: List<Proxy>, val current: String?, val revision: Long)

    private fun configFile(context: Context): File =
        context.filesDir.resolve("profile.yaml")

    fun hasConfig(context: Context): Boolean = configFile(context).resolve("config.yaml").isFile

    /**
     * 拉取订阅并保存为配置
     */
    suspend fun importConfig(context: Context, subscriptionUrl: String, onStatus: (String) -> Unit) = coreLock.withLock {
        onStatus("正在拉取订阅...")
        withContext(NonCancellable) {
            Clash.fetchAndValid(configFile(context), subscriptionUrl, true) { status ->
                onStatus(when (status.action.toString()) {
                    "FetchConfiguration" -> "正在下载订阅配置"
                    "FetchProviders" -> "正在下载规则和节点资源"
                    "Verifying" -> "正在验证订阅配置"
                    "SubscriptionInfo" -> "正在读取订阅信息"
                    else -> "正在处理订阅资源"
                })
            }.await()
            profileRevision++
            SettingsStore.setSubscriptionUrl(context, subscriptionUrl)
        }
        onStatus(if (httpStarted) "订阅已保存，重新连接后使用新配置" else "订阅已保存，连接后使用新配置")
    }

    suspend fun start(context: Context, shouldConnect: () -> Boolean, onStatus: (String) -> Unit) = coreLock.withLock {
        if (httpStarted || !shouldConnect()) return@withLock
        try {
            val file = configFile(context)
            check(hasConfig(context)) { "未找到配置，请先导入节点信息" }

            onStatus("正在加载配置...")
            loadProfile(file, preview = false)
            coroutineContext.ensureActive()
            if (!shouldConnect()) {
                resetCore()
                return@withLock
            }

            onStatus("正在启动本地代理...")
            // JNI 返回监听地址，null 才表示失败。
            checkNotNull(Clash.startHttp("${SystemProxy.HOST}:$LOCAL_PORT")) {
                "内核无法监听本地端口 $LOCAL_PORT"
            }
            httpStarted = true
            SettingsStore.getSelectedNode(context)?.let { node ->
                listNodes()?.let { (group, nodes) ->
                    if (nodes.any { it.name == node }) selectNode(group, node)
                }
            }

            if (!shouldConnect()) {
                stopLocked(context)
                return@withLock
            }
            onStatus("正在写入系统代理设置...")
            SystemProxy.write(context, true)
            SystemProxy.awaitApplied(context, true)
            if (!shouldConnect()) stopLocked(context)
        } catch (e: Exception) {
            withContext(NonCancellable) {
                try {
                    val loadedWithoutListener = !httpStarted && loadedRevision != null
                    stopLocked(context)
                    if (loadedWithoutListener) resetCore()
                } catch (cleanup: Exception) {
                    if (e is CancellationException) throw e
                    throw IllegalStateException("${e.message}；恢复直连失败：${cleanup.message}", e)
                }
            }
            throw e
        }
    }

    suspend fun stop(context: Context) = coreLock.withLock { stopLocked(context) }

    private suspend fun stopLocked(context: Context) {
        if (SystemProxy.hasLocalSettings(context)) {
            SystemProxy.write(context, false)
            SystemProxy.awaitApplied(context, false)
        }
        if (httpStarted) {
            Clash.stopHttp()
            httpStarted = false
            // 只关闭监听不会断开已经建立的 CONNECT 隧道。
            resetCore()
        }
    }

    // 服务销毁回调不能挂起，先请求系统解除本应用代理，再释放监听。
    fun onServiceDestroyed(context: Context) {
        if (SystemProxy.hasLocalSettings(context)) SystemProxy.write(context, false)
        if (httpStarted) {
            Clash.stopHttp()
            httpStarted = false
            resetCore()
        }
    }

    private fun resetCore() {
        loadedRevision = null
        Clash.reset()
    }

    fun isRunning(): Boolean = httpStarted

    private suspend fun loadProfile(file: File, preview: Boolean) = withContext(NonCancellable) {
        loadedRevision = null
        Clash.load(file, preview).await()
        loadedRevision = profileRevision
    }

    suspend fun catalogue(context: Context): NodeCatalogue? = coreLock.withLock {
        if (!httpStarted && !hasConfig(context)) return@withLock null
        if (!httpStarted && loadedRevision != profileRevision) {
            loadProfile(configFile(context), preview = true)
        }
        val (group, nodes) = listNodes() ?: return@withLock null
        NodeCatalogue(group, nodes, Clash.queryGroup(group, ProxySort.Default).now, loadedRevision ?: profileRevision)
    }

    /**
     * 返回包含最多真实节点的代理组，以及该组下的所有真实节点。
     * 解决某些订阅里有“自动选择”、“手动切换”等多层嵌套，导致只显示出子组的问题。
     */
    private fun listNodes(): Pair<String, List<Proxy>>? =
        Clash.queryGroupNames(true).map { name ->
            name to Clash.queryGroup(name, ProxySort.Default).proxies.filter {
                !it.isGroup && it.type !in nonProxyTypes
            }
        }.maxByOrNull { (_, nodes) -> nodes.size }

    private val nonProxyTypes = setOf("Direct", "Reject", "RejectDrop", "Compatible", "Pass", "PassRule", "Rematch", "Dns")

    fun selectNode(groupName: String, nodeName: String): Boolean {
        val success = Clash.patchSelector(groupName, nodeName)
        if (success) {
            // 尝试向上级联切换：如果有一个父组（如"节点选择"）包含了当前组（如"手动切换"），
            // 则同时把父组也切换到当前组，确保流量路由正确。
            val allGroups = Clash.queryGroupNames(true)
            for (parentName in allGroups) {
                if (parentName == groupName) continue
                val parentGroup = Clash.queryGroup(parentName, ProxySort.Default)
                if (parentGroup.proxies.any { it.name == groupName }) {
                    Clash.patchSelector(parentName, groupName)
                }
            }
        }
        return success
    }

}

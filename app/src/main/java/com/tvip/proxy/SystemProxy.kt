package com.tvip.proxy

import android.content.Context
import android.net.ConnectivityManager
import android.net.ProxyInfo
import android.provider.Settings
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

/** Settings 的观察者负责让系统发出代理变更广播，应用不能自行发送受保护广播。 */
object SystemProxy {
    const val HOST = "127.0.0.1"
    const val PORT = 7890

    fun isLocal(proxy: ProxyInfo?): Boolean =
        proxy?.host == HOST && proxy.port == PORT

    fun hasLocalSettings(context: Context): Boolean {
        val resolver = context.contentResolver
        return Settings.Global.getString(resolver, Settings.Global.HTTP_PROXY) == "$HOST:$PORT" ||
            (Settings.Global.getString(resolver, "global_http_proxy_host") == HOST &&
                Settings.Global.getInt(resolver, "global_http_proxy_port", 0) == PORT) ||
            isLocal(context.getSystemService(ConnectivityManager::class.java).defaultProxy)
    }

    fun write(context: Context, enabled: Boolean) {
        val resolver = context.contentResolver
        val host = if (enabled) HOST else ""
        val port = if (enabled) PORT else 0
        val values = linkedMapOf(
            "global_http_proxy_host" to host,
            "global_http_proxy_port" to port.toString(),
            "global_http_proxy_exclusion_list" to "",
            "global_proxy_pac_url" to "",
            // 空值会被 Android 忽略；:0 才会触发 setGlobalProxy(empty) 和系统广播。
            Settings.Global.HTTP_PROXY to "$host:$port"
        )
        for ((key, value) in values) {
            check(Settings.Global.putString(resolver, key, value)) { "无法更新系统代理，请检查 ADB 授权" }
        }
    }

    suspend fun awaitApplied(context: Context, enabled: Boolean) {
        val manager = context.getSystemService(ConnectivityManager::class.java)
        check(withTimeoutOrNull(4000L) {
            while (isLocal(manager.defaultProxy) != enabled) delay(50L)
            true
        } == true) { "系统尚未应用代理变更，请重试${if (enabled) "连接" else "断开"}" }
    }
}

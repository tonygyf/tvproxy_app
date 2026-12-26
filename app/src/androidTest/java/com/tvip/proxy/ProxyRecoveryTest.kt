package com.tvip.proxy

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.github.kr328.clash.core.Clash
import com.github.kr328.clash.core.model.ProxySort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import kotlin.concurrent.thread

/** 在专用测试设备上运行；验证系统内存代理和 JNI，而非只读取 Settings 表。 */
@RunWith(AndroidJUnit4::class)
class ProxyRecoveryTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context = instrumentation.targetContext
    private val profile = context.filesDir.resolve("profile.yaml")
    private val keys = listOf("global_http_proxy_host", "global_http_proxy_port",
        "global_http_proxy_exclusion_list", "global_proxy_pac_url", Settings.Global.HTTP_PROXY)
    private lateinit var originalSettings: Map<String, String?>
    private var originalConfig: ByteArray? = null
    private var originalRequested = false

    private val config = """
        port: 7890
        mixed-port: 7891
        proxies:
          - name: test-node
            type: ss
            server: 127.0.0.1
            port: 1
            cipher: aes-128-gcm
            password: test-only
        proxy-groups:
          - name: test-select
            type: select
            proxies: [test-node, DIRECT]
        rules: ['MATCH,DIRECT']
    """.trimIndent()

    @Before
    fun prepare() = runBlocking {
        instrumentation.uiAutomation.executeShellCommand(
            "pm grant ${context.packageName} ${Manifest.permission.WRITE_SECURE_SETTINGS}"
        ).use { descriptor -> java.io.FileInputStream(descriptor.fileDescriptor).readBytes() }
        check(!ProxyManager.isRunning()) { "请在专用测试设备上先断开代理" }
        check(context.getSystemService(ConnectivityManager::class.java).defaultProxy == null) {
            "请使用没有其他系统代理的专用测试设备"
        }
        originalSettings = keys.associateWith { Settings.Global.getString(context.contentResolver, it) }
        originalRequested = SettingsStore.wasConnected(context)
        originalConfig = profile.resolve("config.yaml").takeIf { it.isFile }?.readBytes()
        profile.mkdirs()
        profile.resolve("config.yaml").writeText(config)
        SystemProxy.write(context, false)
        SystemProxy.awaitApplied(context, false)
    }

    @After
    fun restore() = runBlocking {
        if (!::originalSettings.isInitialized) return@runBlocking
        ProxyManager.stop(context)
        context.stopService(Intent(context, ProxyService::class.java))
        instrumentation.waitForIdleSync()
        originalConfig?.let { profile.resolve("config.yaml").writeBytes(it) }
            ?: profile.resolve("config.yaml").delete()
        SettingsStore.setConnectionRequested(context, originalRequested)
        SystemProxy.write(context, false)
        withTimeout(4000) {
            while (context.getSystemService(ConnectivityManager::class.java).defaultProxy != null) delay(50)
        }
        keys.forEach { Settings.Global.putString(context.contentResolver, it, originalSettings[it]) }
    }

    @Test
    fun disconnectUpdatesSystemProxyAndClosesListener() = runBlocking {
        repeat(3) {
            ProxyManager.start(context, shouldConnect = { true }, onStatus = {})
            assertTrue(ProxyManager.isRunning())
            assertTrue(SystemProxy.isLocal(context.getSystemService(ConnectivityManager::class.java).defaultProxy))
            Socket().use { it.connect(java.net.InetSocketAddress(SystemProxy.HOST, SystemProxy.PORT), 1000) }
            ProxyManager.stop(context)
            assertFalse(ProxyManager.isRunning())
            assertFalse(SystemProxy.isLocal(context.getSystemService(ConnectivityManager::class.java).defaultProxy))
            assertEquals(":0", Settings.Global.getString(context.contentResolver, Settings.Global.HTTP_PROXY))
        }
        ProxyManager.stop(context)
    }

    @Test
    fun cancelledStartupDoesNotInstallProxy() = runBlocking {
        ProxyManager.start(context, shouldConnect = { false }, onStatus = {})
        var checks = 0
        ProxyManager.start(context, shouldConnect = { ++checks == 1 }, onStatus = {})
        assertEquals(2, checks)
        assertFalse(ProxyManager.isRunning())
        assertFalse(SystemProxy.hasLocalSettings(context))
    }

    @Test
    fun abandonedLocalProxyIsRecoveredWithoutStartingCore() = runBlocking {
        SystemProxy.write(context, true)
        SystemProxy.awaitApplied(context, true)
        assertFalse(ProxyManager.isRunning())
        ProxyManager.stop(context)
        assertFalse(SystemProxy.hasLocalSettings(context))
    }

    @Test
    fun disconnectDoesNotEraseAnotherProxy() = runBlocking {
        Settings.Global.putString(context.contentResolver, Settings.Global.HTTP_PROXY, "192.0.2.1:8888")
        withTimeout(4000) {
            while (context.getSystemService(ConnectivityManager::class.java).defaultProxy?.host != "192.0.2.1") delay(50)
        }
        ProxyManager.stop(context)
        assertEquals("192.0.2.1", context.getSystemService(ConnectivityManager::class.java).defaultProxy?.host)
        assertEquals("192.0.2.1:8888", Settings.Global.getString(context.contentResolver, Settings.Global.HTTP_PROXY))
    }

    @Test
    fun disconnectClosesEstablishedConnectTunnel() = runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { target ->
            target.soTimeout = 3000
            ProxyManager.start(context, shouldConnect = { true }, onStatus = {})
            Socket(SystemProxy.HOST, SystemProxy.PORT).use { client ->
                client.soTimeout = 3000
                client.getOutputStream().apply {
                    write("CONNECT 127.0.0.1:${target.localPort} HTTP/1.1\r\nHost: 127.0.0.1:${target.localPort}\r\n\r\n".toByteArray())
                    flush()
                }
                val reader = client.getInputStream().bufferedReader()
                assertTrue(reader.readLine().contains("200"))
                while (!reader.readLine().isNullOrEmpty()) Unit
                target.accept().use {
                    ProxyManager.stop(context)
                    val closed = try { reader.read() == -1 } catch (_: java.net.SocketException) { true }
                    assertTrue("disconnect must close existing tunnels", closed)
                }
            }
        }
    }

    @Test
    fun rapidStartThenStopDoesNotReconnect() = runBlocking {
        repeat(3) {
            context.startForegroundService(Intent(context, ProxyService::class.java).setAction(ProxyService.ACTION_START))
            context.startForegroundService(Intent(context, ProxyService::class.java).setAction(ProxyService.ACTION_STOP))
            withTimeout(15000) {
                // 等待服务收到本轮命令，不能把上轮的“已关闭”当作本轮结果。
                instrumentation.waitForIdleSync()
                delay(300)
                while (ProxyService.isBusy || ProxyService.lastStatus != "已关闭") delay(50)
            }
            assertFalse(ProxyManager.isRunning())
            assertFalse(SystemProxy.hasLocalSettings(context))
            assertFalse(SettingsStore.wasConnected(context))
        }
    }

    @Test
    fun rejectedSubscriptionKeepsPreviousConfiguration() = runBlocking {
        val original = profile.resolve("config.yaml").readBytes()
        for ((code, body) in listOf(200 to "this is not a Clash profile", 503 to "unavailable")) {
            serveOnce(code, body) { url ->
                var rejected = false
                try {
                    Clash.fetchAndValid(profile, url, true) {}.await()
                } catch (_: com.github.kr328.clash.core.bridge.ClashException) {
                    rejected = true
                }
                assertTrue("invalid subscription must be rejected", rejected)
            }
            assertArrayEquals(original, profile.resolve("config.yaml").readBytes())
            assertFalse(profile.resolve("config.yaml.pending").exists())
        }
        serveOnce(200, config.replace("test-node", "updated-node")) { url ->
            Clash.fetchAndValid(profile, url, true) {}.await()
        }
        assertTrue(profile.resolve("config.yaml").readText().contains("updated-node"))
    }

    @Test
    fun nodeProbeUsesNamedOutboundWithoutInstallingSystemProxy() = runBlocking {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { proxy ->
            proxy.soTimeout = 7000
            profile.resolve("config.yaml").writeText(
                config.replace("proxy-groups:", """
                      - {name: probe-node, type: http, server: 127.0.0.1, port: ${proxy.localPort}}
                    proxy-groups:
                """.trimIndent()).replace("[test-node, DIRECT]", "[test-node, probe-node, DIRECT]")
            )
            Clash.load(profile, preview = true).await()
            val proxyRequest = async(Dispatchers.IO) {
                proxy.accept().use { client ->
                    client.soTimeout = 3000
                    val reader = client.getInputStream().bufferedReader()
                    assertEquals("CONNECT probe.invalid:80 HTTP/1.1", reader.readLine())
                    while (!reader.readLine().isNullOrEmpty()) Unit
                    val output = client.getOutputStream()
                    output.write("HTTP/1.1 200 Connection Established\r\n\r\n".toByteArray())
                    output.flush()
                    assertEquals("GET /latency HTTP/1.1", reader.readLine())
                    while (!reader.readLine().isNullOrEmpty()) Unit
                    output.write("HTTP/1.1 204 No Content\r\nConnection: close\r\n\r\n".toByteArray())
                    output.flush()
                }
            }

            val delay = Clash.probeNode("test-select", "probe-node", "http://probe.invalid/latency", false)
            assertTrue("the named node must return an actual response", delay >= 1.0)
            proxyRequest.await()
            assertFalse(SystemProxy.hasLocalSettings(context))
            assertEquals("test-node", Clash.queryGroup("test-select", ProxySort.Default).now)
        }
    }

    private suspend fun serveOnce(code: Int, body: String, action: suspend (String) -> Unit) {
        ServerSocket(0, 1, InetAddress.getByName("127.0.0.1")).use { server ->
            server.soTimeout = 10000
            val worker = thread {
                server.accept().use { client ->
                    val reader = client.getInputStream().bufferedReader()
                    while (!reader.readLine().isNullOrEmpty()) Unit
                    val bytes = body.toByteArray()
                    client.getOutputStream().apply {
                        write("HTTP/1.1 $code Test\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n".toByteArray())
                        write(bytes)
                        flush()
                    }
                }
            }
            try {
                action("http://127.0.0.1:${server.localPort}/subscription")
            } finally {
                server.close()
                worker.join(10000)
            }
        }
    }
}

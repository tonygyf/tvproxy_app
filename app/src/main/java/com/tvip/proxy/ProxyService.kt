package com.tvip.proxy

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext

class ProxyService : Service() {

    companion object {
        const val ACTION_START = "com.tvip.proxy.action.START"
        const val ACTION_STOP = "com.tvip.proxy.action.STOP"
        const val ACTION_RECOVER = "com.tvip.proxy.action.RECOVER"
        const val ACTION_IMPORT = "com.tvip.proxy.action.IMPORT"
        const val EXTRA_SUBSCRIPTION_URL = "subscription_url"
        const val CHANNEL_ID = "tvproxy_channel"
        const val NOTIFICATION_ID = 1

        @Volatile
        var lastStatus: String = "未启动"
            private set

        @Volatile
        var isBusy: Boolean = false
            private set

        var statusListener: ((String) -> Unit)? = null

        private fun updateStatus(text: String) {
            lastStatus = text
            statusListener?.invoke(text)
        }
    }

    private data class Command(val action: String, val startId: Int, val subscriptionUrl: String?)
    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private val commands = Channel<Command>(Channel.UNLIMITED)
    @Volatile private var latestConnectionId = 0
    @Volatile private var desiredConnected = false
    private var pendingCommands = 0
    private var latestStartId = 0

    override fun onCreate() {
        super.onCreate()
        createChannel()
        scope.launch {
            for (command in commands) {
                fun report(text: String) {
                    if (command.action == ACTION_STOP || latestConnectionId <= command.startId) {
                        updateStatus(text)
                        updateNotification(text)
                    }
                }
                try {
                    when (command.action) {
                        ACTION_START -> if (command.startId == latestConnectionId) {
                            if (!ProxyManager.isRunning()) ProxyManager.stop(applicationContext)
                            ProxyManager.start(applicationContext,
                                shouldConnect = { desiredConnected && command.startId == latestConnectionId },
                                onStatus = ::report)
                            if (desiredConnected && command.startId == latestConnectionId) report("已开启")
                        }
                        ACTION_STOP -> {
                            ProxyManager.stop(applicationContext)
                            report("已关闭")
                        }
                        ACTION_RECOVER -> if (!ProxyManager.isRunning()) {
                            ProxyManager.stop(applicationContext)
                            report("已关闭")
                        }
                        ACTION_IMPORT -> {
                            val url = command.subscriptionUrl ?: SettingsStore.getSubscriptionUrl(applicationContext)
                            require(!url.isNullOrBlank()) { "尚未设置订阅地址" }
                            ProxyManager.importConfig(applicationContext, url, ::report)
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (command.action == ACTION_START && command.startId == latestConnectionId) {
                        desiredConnected = false
                        SettingsStore.setConnectionRequested(applicationContext, false)
                    }
                    val message = if (command.action == ACTION_IMPORT) "订阅导入失败，请检查订阅地址、配置格式和网络"
                        else "操作失败：${e.message}"
                    report(message)
                } finally {
                    withContext(Dispatchers.Main) {
                        pendingCommands--
                        isBusy = pendingCommands > 0
                        updateStatus(lastStatus)
                        if (!isBusy && !ProxyManager.isRunning() && !SystemProxy.hasLocalSettings(applicationContext)) {
                            @Suppress("DEPRECATION")
                            stopForeground(true)
                            stopSelfResult(latestStartId)
                        }
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification(lastStatus))
        val action = intent?.action ?: if (SettingsStore.wasConnected(applicationContext)) ACTION_START else ACTION_RECOVER
        latestStartId = startId
        if (action == ACTION_START || action == ACTION_STOP) {
            latestConnectionId = startId
            desiredConnected = action == ACTION_START
            SettingsStore.setConnectionRequested(applicationContext, desiredConnected)
        }
        if (action == ACTION_STOP) {
            updateStatus("正在断开并恢复系统网络...")
            // 订阅下载可能耗时；立即通知系统解除代理，不等下载队列完成。
            try {
                if (SystemProxy.hasLocalSettings(applicationContext)) SystemProxy.write(applicationContext, false)
            } catch (e: Exception) {
                updateStatus("正在重试解除代理：${e.message}")
            }
        }
        pendingCommands++
        isBusy = true
        commands.trySend(Command(action, startId, intent?.getStringExtra(EXTRA_SUBSCRIPTION_URL)))
        updateStatus(lastStatus)
        // 正常断开会 stopSelf；系统回收进程后需重建服务，不能留下指向死端口的代理。
        return START_STICKY
    }

    override fun onDestroy() {
        desiredConnected = false
        commands.close()
        job.cancel()
        try {
            ProxyManager.onServiceDestroyed(applicationContext)
        } catch (e: Exception) {
            updateStatus("恢复系统网络失败：${e.message}")
        }
        isBusy = false
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID, "电视代理运行状态", NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(text: String) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("电视代理")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.sym_def_app_icon)
            .setOngoing(true)
            .build()

    private fun updateNotification(text: String) {
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification(text))
    }
}

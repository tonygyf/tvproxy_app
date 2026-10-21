package com.tvip.proxy

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.github.kr328.clash.common.compat.startForegroundServiceCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val serviceIntent = Intent(context, ProxyService::class.java).apply {
            action = if (SettingsStore.isAutoStartEnabled(context) && SettingsStore.wasConnected(context)) {
                ProxyService.ACTION_START
            } else {
                ProxyService.ACTION_RECOVER
            }
        }
        context.startForegroundServiceCompat(serviceIntent)
    }
}

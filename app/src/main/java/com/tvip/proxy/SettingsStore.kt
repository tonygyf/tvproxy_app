package com.tvip.proxy

import android.content.Context

object SettingsStore {
    private const val PREFS = "tvproxy_settings"
    private const val KEY_THEME = "tv_theme"
    private const val KEY_SUB_URL = "subscription_url"
    private const val KEY_NODE_NAME = "selected_node"
    private const val KEY_AUTO_START = "auto_start_enabled"
    private const val KEY_CONNECTION_REQUESTED = "connection_requested"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun getTheme(context: Context): Int =
        prefs(context).getInt(KEY_THEME, 0).coerceIn(0, 2)

    fun setTheme(context: Context, theme: Int) {
        prefs(context).edit().putInt(KEY_THEME, theme).apply()
    }

    fun getSubscriptionUrl(context: Context): String? =
        prefs(context).getString(KEY_SUB_URL, null)

    fun setSubscriptionUrl(context: Context, url: String) {
        prefs(context).edit().putString(KEY_SUB_URL, url).apply()
    }

    fun getSelectedNode(context: Context): String? =
        prefs(context).getString(KEY_NODE_NAME, null)

    fun setSelectedNode(context: Context, name: String) {
        prefs(context).edit().putString(KEY_NODE_NAME, name).apply()
    }

    // 开机是否自动重新连接上次的订阅+节点
    fun isAutoStartEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AUTO_START, true)

    fun setAutoStartEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_START, enabled).apply()
    }

    fun wasConnected(context: Context): Boolean =
        prefs(context).getBoolean(KEY_CONNECTION_REQUESTED, false)

    fun setConnectionRequested(context: Context, enabled: Boolean) {
        // 开关状态必须在系统杀掉进程前落盘，避免重启后又自动连接。
        prefs(context).edit().putBoolean(KEY_CONNECTION_REQUESTED, enabled).commit()
    }
}

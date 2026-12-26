package com.tvip.proxy

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.AdapterView
import android.widget.BaseAdapter
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.github.kr328.clash.common.compat.startForegroundServiceCompat
import com.github.kr328.clash.core.Clash
import com.tvip.proxy.databinding.ActivityMainBinding
import com.tvip.proxy.databinding.DialogSubscriptionBinding
import com.tvip.proxy.databinding.ItemNodeBinding
import com.tvip.proxy.databinding.ItemProbeBinding
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : AppCompatActivity() {

    class NodeResults : ViewModel() {
        var revision: Long? = null
        val delays = mutableMapOf<String, Double>()
        val speeds = mutableMapOf<String, Double>()
    }

    private enum class Probe { Latency, Download }

    private lateinit var binding: ActivityMainBinding
    private lateinit var results: NodeResults
    private val adapter = NodeAdapter()
    private val diagnosticRows = mutableListOf<ItemProbeBinding>()
    private var catalogue: ProxyManager.NodeCatalogue? = null
    private var cataloguePending = false
    private var probeJob: Job? = null
    private var networkJob: Job? = null
    private var probe: Probe? = null
    private var speedTarget: String? = null
    private var selectedNode: String? = null
    private var connected = false
    private var wasBusy = false
    private var sortByLatency = false
    private var loadFailed = false
    private var initialFocus = true
    private var restoreFocus = View.NO_ID
    private var restoreRow: String? = null
    private var restoreTop = 0
    private var homeFocus = View.NO_ID
    private var notice: String? = null
    private val successColor by lazy { color(R.attr.tvSuccess) }
    private val mutedColor by lazy { color(R.attr.tvMuted) }
    private val attentionColor by lazy { color(R.attr.tvAttention) }
    private val errorColor by lazy { color(R.attr.tvError) }
    private val delayColors by lazy { rowColors(successColor) }
    private val speedColors by lazy { getColorStateList(R.color.tv_row_text) }
    private val idleColors by lazy { getColorStateList(R.color.tv_row_detail_text) }
    private val timeoutColors by lazy { rowColors(attentionColor) }
    private val failureColors by lazy { rowColors(errorColor) }

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(themeStyles[SettingsStore.getTheme(this)])
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        WindowCompat.getInsetsController(window, binding.root).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
        // tvOS safe area: 80 horizontal and 60 vertical points on a 1920 × 1080 canvas.
        binding.root.addOnLayoutChangeListener { view, left, top, right, bottom, _, _, _, _ ->
            val horizontal = (right - left) / 24
            val vertical = (bottom - top) / 18
            view.setPadding(horizontal, vertical, horizontal, vertical)
        }
        results = ViewModelProvider(this)[NodeResults::class.java]
        sortByLatency = savedInstanceState?.getBoolean("sort") ?: false
        restoreFocus = savedInstanceState?.getInt("focus", View.NO_ID) ?: View.NO_ID
        restoreRow = savedInstanceState?.getString("row")
        restoreTop = savedInstanceState?.getInt("top") ?: 0
        binding.nodeList.isSaveEnabled = false
        binding.nodeList.adapter = adapter
        binding.nodeList.setOnItemClickListener { _, _, position, _ -> chooseNode(adapter.getItem(position)) }
        binding.nodeList.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>, row: View?, position: Int, id: Long) {
                val list = binding.nodeList
                if (row == null || !list.hasFocus() || (row.top >= 0 && row.bottom <= list.height)) return
                val top = row.top
                list.post {
                    if (list.hasFocus() && list.selectedItemPosition == position) positionFocusedRow(position, top)
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>) = Unit
        }
        binding.btnSubscription.setOnClickListener { showSubscriptionEditor() }
        binding.btnConnection.setOnClickListener { toggleConnection() }
        binding.btnDiagnostics.setOnClickListener { showNetworkDetails() }
        binding.btnTheme.setOnClickListener { showThemePicker() }
        binding.btnLatency.setOnClickListener {
            if (probe == Probe.Latency) cancelProbe(announce = true) else testLatency()
        }
        binding.btnSpeed.setOnClickListener {
            if (probe == Probe.Download) cancelProbe(announce = true) else testDownload()
        }
        binding.btnSort.setOnClickListener {
            if (probe == null) {
                sortByLatency = !sortByLatency
                updateRows()
                renderHome()
            }
        }
        binding.diagnostics.btnBack.setOnClickListener { closeNetworkDetails() }
        binding.diagnostics.btnTestNetwork.setOnClickListener { testNetwork() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    binding.diagnostics.root.isVisible -> closeNetworkDetails()
                    probe != null -> cancelProbe(announce = true)
                    else -> finish()
                }
            }
        })
        if (!ProxyManager.isRunning() && !ProxyService.isBusy && SystemProxy.hasLocalSettings(this) && hasPermission()) {
            sendCommand(ProxyService.ACTION_RECOVER)
        }
        renderHome()
    }

    override fun onResume() {
        super.onResume()
        ProxyService.statusListener = {
            runOnUiThread { if (!isFinishing) syncService() }
        }
        syncService(forceReload = true)
    }

    override fun onPause() {
        ProxyService.statusListener = null
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("sort", sortByLatency)
        outState.putInt("focus", currentFocus?.id ?: View.NO_ID)
        outState.putString("row", focusedNode())
        outState.putInt("top", rowTop())
        super.onSaveInstanceState(outState)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val list = binding.nodeList
            if (list.hasFocus()) {
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT) return proxyAction().requestFocus()
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP && list.selectedItemPosition == 0) {
                    return (firstNodeAction() ?: proxyAction()).requestFocus()
                }
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && list.isVisible &&
                (binding.btnConnection.hasFocus() || binding.btnSubscription.hasFocus())
            ) {
                // ListView otherwise jumps to the row nearest the side button.
                val index = list.selectedItemPosition
                val top = rowTop()
                if (list.requestFocus()) {
                    if (index >= 0) positionFocusedRow(index, top)
                    return true
                }
            }
            if (binding.diagnostics.root.isVisible && event.keyCode == KeyEvent.KEYCODE_DPAD_UP &&
                diagnosticRows.firstOrNull()?.root?.hasFocus() == true
            ) {
                binding.diagnostics.btnTestNetwork.requestFocus()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun syncService(forceReload: Boolean = false) {
        val busy = ProxyService.isBusy
        val previous = connected
        connected = ProxyManager.isRunning() && SystemProxy.isLocal(systemConnectivity().defaultProxy)
        if (busy && !wasBusy) {
            cancelProbe(announce = false)
            notice = null
        }
        if (connected != previous) {
            invalidateNetworkDetails()
        }
        if (!busy && (forceReload || wasBusy || connected != previous)) loadCatalogue()
        if (!busy && networkJob == null) testNetwork()
        wasBusy = busy
        renderHome()
    }

    private fun loadCatalogue() {
        if (cataloguePending) return
        cataloguePending = true
        lifecycleScope.launch {
            val next = try {
                ProxyManager.catalogue(this@MainActivity).also { loadFailed = false }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                loadFailed = true
                null
            }
            cataloguePending = false
            if (ProxyService.isBusy) return@launch
            val wasEmpty = adapter.count == 0
            if (next?.revision != results.revision) {
                results.delays.clear()
                results.speeds.clear()
                results.revision = next?.revision
            }
            catalogue = next
            val saved = SettingsStore.getSelectedNode(this@MainActivity)
            selectedNode = if (connected) next?.current?.takeIf { it.isNotBlank() } else
                next?.nodes?.firstOrNull { it.name == saved }?.name ?: next?.nodes?.firstOrNull()?.name
            val firstLoad = initialFocus
            initialFocus = false
            val bringIntoView = if (firstLoad || wasEmpty) restoreRow ?: selectedNode else null
            updateRows(bringIntoView, if (firstLoad) restoreTop else 0)
            renderHome()
            if (firstLoad) {
                val target = findViewById<View>(restoreFocus)?.takeIf { it.isVisible && it.isEnabled }
                val fallback = if (adapter.count > 0) binding.nodeList else binding.btnSubscription
                binding.root.post {
                    (target ?: fallback).requestFocusFromTouch()
                    if (binding.nodeList.hasFocus()) {
                        val position = adapter.names.indexOf(bringIntoView).coerceAtLeast(0)
                        positionFocusedRow(position, restoreTop)
                    }
                }
            } else if (wasEmpty && adapter.count > 0 && binding.btnSubscription.hasFocus()) {
                binding.nodeList.requestFocusFromTouch()
            }
        }
    }

    private fun systemConnectivity() = getSystemService(ConnectivityManager::class.java)

    private fun hasPermission() =
        checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED

    private fun sendCommand(action: String, url: String? = null) {
        startForegroundServiceCompat(Intent(this, ProxyService::class.java).setAction(action).apply {
            if (url != null) putExtra(ProxyService.EXTRA_SUBSCRIPTION_URL, url)
        })
    }

    private fun toggleConnection() {
        val hasLocal = SystemProxy.hasLocalSettings(this)
        when {
            ProxyService.isBusy && SettingsStore.wasConnected(this) -> sendCommand(ProxyService.ACTION_STOP)
            ProxyService.isBusy -> Unit
            !hasPermission() && (hasLocal || ProxyManager.hasConfig(this)) -> showGrantDialog()
            connected || (hasLocal && ProxyManager.isRunning()) -> sendCommand(ProxyService.ACTION_STOP)
            hasLocal -> sendCommand(ProxyService.ACTION_RECOVER)
            ProxyManager.hasConfig(this) -> {
                selectedNode?.let { SettingsStore.setSelectedNode(this, it) }
                sendCommand(ProxyService.ACTION_START)
            }
            else -> showSubscriptionEditor()
        }
    }

    private fun chooseNode(name: String) {
        if (ProxyService.isBusy || cataloguePending) return
        val group = catalogue?.group ?: return
        val switched = connected && name != selectedNode
        if (switched && !ProxyManager.selectNode(group, name)) {
            notice = getString(R.string.tv_node_failed)
        } else {
            if (switched) {
                invalidateNetworkDetails()
                testNetwork()
            }
            selectedNode = name
            SettingsStore.setSelectedNode(this, name)
            if (probe == null) notice = null
        }
        refreshVisibleRows()
        renderHome()
    }

    private fun renderHome() {
        val hasConfig = ProxyManager.hasConfig(this)
        val busy = ProxyService.isBusy
        val staleProxy = !connected && SystemProxy.hasLocalSettings(this)
        val requested = SettingsStore.wasConnected(this)
        val status = when {
            busy -> R.string.tv_proxy_working
            connected -> R.string.tv_proxy_on
            staleProxy -> R.string.tv_proxy_needs_recovery
            systemConnectivity().defaultProxy != null -> R.string.tv_proxy_other
            else -> R.string.tv_proxy_off
        }
        binding.textConnectionState.setText(status)
        val statusColor = when {
            busy || staleProxy -> attentionColor
            connected -> successColor
            else -> mutedColor
        }
        binding.connectionDot.backgroundTintList = ColorStateList.valueOf(statusColor)
        binding.textNodeRole.isVisible = selectedNode != null
        binding.textNodeRole.setText(if (connected) R.string.tv_node_active else R.string.tv_node_preselected)
        binding.textCurrentNode.text = selectedNode ?: getString(R.string.tv_node_none)

        binding.btnConnection.isVisible = hasConfig || staleProxy || connected
        val connectionEnabled = !busy || requested
        binding.btnConnection.isEnabled = connectionEnabled || binding.btnConnection.hasFocus()
        binding.btnConnection.isClickable = connectionEnabled
        binding.btnConnection.setText(when {
            busy && requested && !connected -> R.string.tv_cancel_connect
            connected -> R.string.tv_disconnect
            staleProxy -> R.string.tv_recover_proxy
            !hasConfig -> R.string.tv_import
            !hasPermission() -> R.string.tv_grant
            else -> R.string.tv_connect
        })
        binding.btnSubscription.setText(if (hasConfig) R.string.tv_import_again else R.string.tv_import)
        binding.btnSubscription.isEnabled = !busy || binding.btnSubscription.hasFocus()
        binding.btnSubscription.isClickable = !busy

        val hasNodes = adapter.count > 0
        val canTest = hasNodes && !busy && !cataloguePending
        binding.btnLatency.isEnabled = canTest && probe != Probe.Download
        binding.btnSpeed.isEnabled = canTest && probe != Probe.Latency && selectedNode in adapter.names
        binding.btnSort.isEnabled = hasNodes && !busy
        binding.btnSort.isClickable = probe == null && !busy
        listOf(binding.btnLatency, binding.btnSpeed, binding.btnSort).forEach {
            it.isFocusable = it.isEnabled
        }
        binding.btnSort.setText(if (sortByLatency) R.string.tv_sort_latency else R.string.tv_sort_subscription)
        binding.btnSort.contentDescription = getString(R.string.tv_sort_description, binding.btnSort.text)
        binding.btnLatency.setText(if (probe == Probe.Latency) R.string.tv_stop_probe else R.string.tv_test_latency)
        binding.btnSpeed.setText(if (probe == Probe.Download) R.string.tv_stop_probe else R.string.tv_test_download)
        binding.btnSpeed.contentDescription = if (probe == Probe.Download) null else selectedNode?.let {
            getString(R.string.tv_speed_description, it)
        }
        binding.textNodeCount.text = getString(R.string.tv_nodes_count, adapter.count)
        binding.nodeColumns.isVisible = hasNodes
        binding.nodeList.isVisible = hasNodes
        binding.textEmpty.isVisible = !hasNodes
        binding.textEmpty.setText(when {
            loadFailed -> R.string.tv_nodes_load_error
            !hasConfig -> R.string.tv_nodes_need_import
            initialFocus || busy || cataloguePending -> R.string.tv_nodes_loading
            else -> R.string.tv_nodes_empty_config
        })

        val serviceStatus = ProxyService.lastStatus.takeIf {
            busy || it.startsWith("操作失败") || it.startsWith("订阅导入失败") ||
                it.startsWith("恢复系统网络失败") || (connected && it.startsWith("订阅已保存"))
        }
        showNotice(notice ?: serviceStatus)
        val proxyAction = proxyAction().id
        val nodeAction = firstNodeAction()?.id ?: proxyAction
        binding.btnConnection.nextFocusRightId = if (hasNodes) binding.nodeList.id else binding.btnDiagnostics.id
        binding.btnConnection.nextFocusDownId = binding.btnSubscription.id
        binding.btnConnection.nextFocusUpId = binding.btnDiagnostics.id
        binding.btnSubscription.nextFocusUpId = if (binding.btnConnection.isVisible) binding.btnConnection.id else binding.btnDiagnostics.id
        binding.btnSubscription.nextFocusRightId = if (hasNodes) binding.nodeList.id else binding.btnDiagnostics.id
        binding.btnDiagnostics.nextFocusDownId = nodeAction
        binding.btnTheme.nextFocusDownId = if (binding.btnSort.isEnabled) binding.btnSort.id else nodeAction
        binding.btnLatency.nextFocusLeftId = proxyAction
        listOf(binding.btnLatency, binding.btnSpeed, binding.btnSort).forEach {
            it.nextFocusUpId = if (it === binding.btnSort) binding.btnTheme.id else binding.btnDiagnostics.id
            it.nextFocusDownId = if (hasNodes) binding.nodeList.id else View.NO_ID
        }
    }

    private fun proxyAction() =
        binding.btnConnection.takeIf { it.isVisible && it.isEnabled } ?: binding.btnSubscription

    private fun firstNodeAction() =
        listOf(binding.btnLatency, binding.btnSpeed, binding.btnSort).firstOrNull { it.isEnabled }

    private fun showNotice(text: String?) {
        binding.textNotice.text = text.orEmpty()
        binding.textNotice.isVisible = !text.isNullOrEmpty()
    }

    private fun showSubscriptionEditor() {
        if (ProxyService.isBusy) return
        val editor = DialogSubscriptionBinding.inflate(layoutInflater)
        val input = editor.editSubUrl
        input.setText(SettingsStore.getSubscriptionUrl(this).orEmpty())
        input.setSelection(input.length())
        val dialog = AlertDialog.Builder(this)
            .setTitle(binding.btnSubscription.text)
            .setView(editor.root)
            .setNegativeButton(R.string.tv_cancel, null)
            .setPositiveButton(binding.btnSubscription.text, null)
            .create()

        fun submit() {
            val url = input.text.toString().trim()
            val uri = Uri.parse(url)
            val error = when {
                url.isEmpty() -> R.string.tv_subscription_required
                uri.scheme !in listOf("https", "http") || uri.host.isNullOrBlank() -> R.string.tv_subscription_invalid
                else -> null
            }
            if (error != null) {
                input.error = getString(error)
                input.requestFocus()
            } else {
                dialog.dismiss()
                sendCommand(ProxyService.ACTION_IMPORT, url)
            }
        }

        dialog.setOnShowListener {
            val confirm = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            val cancel = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
            styleDialog(dialog)
            confirm.setOnClickListener { submit() }
            confirm.nextFocusUpId = input.id
            cancel.nextFocusUpId = input.id
            input.nextFocusDownId = confirm.id
            input.setOnEditorActionListener { _, actionId, _ ->
                if (actionId != EditorInfo.IME_ACTION_DONE) return@setOnEditorActionListener false
                submit()
                true
            }
            input.requestFocusFromTouch()
            dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        }
        dialog.show()
    }

    private fun showThemePicker() {
        val current = SettingsStore.getTheme(this)
        val items = arrayOf(R.string.tv_theme_warm, R.string.tv_theme_apple, R.string.tv_theme_material)
            .map { getString(it) }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle(R.string.tv_theme)
            .setSingleChoiceItems(items, current) { dialog, index ->
                dialog.dismiss()
                if (index != current) {
                    cancelProbe(announce = false)
                    SettingsStore.setTheme(this, index)
                    recreate()
                }
            }
            .setNegativeButton(R.string.tv_cancel, null)
            .create()
            .also { dialog ->
                dialog.setOnShowListener {
                    styleDialog(dialog)
                    dialog.listView.requestFocusFromTouch()
                    dialog.listView.setSelection(current)
                }
                dialog.show()
            }
    }

    private fun showGrantDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.tv_grant)
            .setMessage(getString(R.string.tv_grant_message, packageName))
            .setPositiveButton(android.R.string.ok, null)
            .create()
            .also { dialog ->
                dialog.setOnShowListener { styleDialog(dialog) }
                dialog.show()
            }
    }

    private fun styleDialog(dialog: AlertDialog) {
        dialog.window?.setBackgroundDrawableResource(R.drawable.tv_panel_bg)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE)?.apply {
            setBackgroundResource(R.drawable.tv_primary_button_bg)
            setTextColor(getColorStateList(R.color.tv_primary_button_text))
        }
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE)?.apply {
            setBackgroundResource(R.drawable.tv_button_bg)
            setTextColor(getColorStateList(R.color.tv_button_text))
        }
    }

    private fun color(attr: Int): Int {
        val attrs = obtainStyledAttributes(intArrayOf(attr))
        return attrs.getColor(0, 0).also { attrs.recycle() }
    }

    private fun focusedNode() = adapter.names.getOrNull(binding.nodeList.selectedItemPosition)

    private fun rowTop(): Int {
        val list = binding.nodeList
        return list.getChildAt(list.selectedItemPosition - list.firstVisiblePosition)?.top ?: 0
    }

    private fun updateRows(activate: String? = null, top: Int = rowTop()) {
        val list = binding.nodeList
        val previousFocus = focusedNode()
        val firstName = adapter.names.getOrNull(list.firstVisiblePosition)
        val firstTop = list.getChildAt(0)?.top ?: 0
        val names = catalogue?.nodes.orEmpty().map { it.name }
        val ordered = if (sortByLatency) names.sortedBy {
            results.delays[it]?.takeIf { value -> value >= 0 } ?: Double.POSITIVE_INFINITY
        } else names
        if (ordered == adapter.names && activate == null) {
            refreshVisibleRows()
            return
        }
        adapter.names = ordered
        adapter.notifyDataSetChanged()
        val retainFocus = previousFocus != null && !list.isInTouchMode
        val anchor = activate ?: if (retainFocus) previousFocus else firstName
        val index = ordered.indexOf(anchor)
        if (index < 0) return
        if (activate != null || retainFocus) {
            positionFocusedRow(index, top)
        } else {
            list.setSelectionFromTop(index, firstTop)
        }
    }

    private fun positionFocusedRow(index: Int, top: Int) {
        val list = binding.nodeList
        val rowHeight = resources.getDimensionPixelSize(R.dimen.tv_dashboard_row_height)
        list.setSelectionFromTop(index, top.coerceIn(0, (list.height - rowHeight).coerceAtLeast(0)))
    }

    private fun refreshVisibleRows() {
        val list = binding.nodeList
        for (offset in 0 until list.childCount) {
            val item = adapter.names.getOrNull(list.firstVisiblePosition + offset) ?: continue
            val row = list.getChildAt(offset).tag as ItemNodeBinding
            bindRow(row, item)
        }
    }

    private fun bindRow(row: ItemNodeBinding, name: String) {
        val selected = name == selectedNode
        row.root.isActivated = selected
        row.nodeCheck.visibility = if (selected) View.VISIBLE else View.INVISIBLE
        val latency = results.delays[name]
        val speed = results.speeds[name]
        val downloading = probe == Probe.Download && name == speedTarget
        row.nodeTitle.text = name
        row.nodeDelay.text = formatProbe(latency, speed = false, running = probe == Probe.Latency && latency == null)
        row.nodeDelay.setTextColor(probeColors(latency, delayColors))
        row.nodeSpeed.text = formatProbe(speed, speed = true, running = downloading)
        row.nodeSpeed.setTextColor(if (downloading) idleColors else probeColors(speed, speedColors))
        row.root.contentDescription = getString(R.string.tv_node_description, name, row.nodeDelay.text, row.nodeSpeed.text)
    }

    private fun rowColors(normal: Int): ColorStateList {
        val focused = color(R.attr.tvOnFocus)
        return ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_selected), intArrayOf(android.R.attr.state_pressed), intArrayOf()),
            intArrayOf(focused, focused, normal)
        )
    }

    private fun probeColors(value: Double?, success: ColorStateList): ColorStateList = when {
        value == null -> idleColors
        value == -2.0 -> timeoutColors
        value < 0 -> failureColors
        else -> success
    }

    private fun formatProbe(value: Double?, speed: Boolean, running: Boolean = false): String = when {
        running -> getString(R.string.tv_probe_running)
        value == null -> getString(R.string.tv_probe_idle)
        value == -2.0 -> getString(R.string.tv_probe_timeout)
        value < 0 -> getString(R.string.tv_probe_failed)
        speed -> getString(R.string.tv_speed_value, value)
        else -> getString(R.string.tv_delay_value, value.toLong())
    }

    private fun testLatency() {
        val group = catalogue?.group ?: return
        val names = adapter.names.toList()
        if (names.isEmpty() || ProxyService.isBusy || probe != null) return
        results.delays.clear()
        probe = Probe.Latency
        var done = 0
        notice = getString(R.string.tv_batch_progress, done, names.size)
        refreshVisibleRows()
        renderHome()
        probeJob = lifecycleScope.launch {
            names.chunked(4).forEach { batch ->
                batch.map { name ->
                    async {
                        results.delays[name] = measure(group, name, LATENCY_URL, false)
                        notice = getString(R.string.tv_batch_progress, ++done, names.size)
                        refreshVisibleRows()
                        showNotice(notice)
                    }
                }.awaitAll()
            }
            probe = null
            notice = getString(R.string.tv_batch_done, results.delays.values.count { it >= 0 }, names.size)
            updateRows()
            renderHome()
        }
    }

    private fun testDownload() {
        val group = catalogue?.group ?: return
        val name = selectedNode?.takeIf { it in adapter.names } ?: return
        if (ProxyService.isBusy || probe != null) return
        probe = Probe.Download
        speedTarget = name
        notice = getString(R.string.tv_download_progress, name)
        refreshVisibleRows()
        renderHome()
        probeJob = lifecycleScope.launch {
            val value = measure(group, name, DOWNLOAD_URL, true)
            results.speeds[name] = value
            probe = null
            speedTarget = null
            notice = getString(R.string.tv_download_done, name, formatProbe(value, speed = true))
            refreshVisibleRows()
            renderHome()
        }
    }

    private suspend fun measure(group: String, name: String, url: String, speed: Boolean): Double =
        try {
            Clash.probeNode(group, name, url, speed)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            -1.0
        }

    private fun cancelProbe(announce: Boolean) {
        if (probe == null) return
        probeJob?.cancel()
        probe = null
        speedTarget = null
        notice = if (announce) getString(R.string.tv_probe_cancelled) else null
        refreshVisibleRows()
        renderHome()
    }

    private fun showNetworkDetails() {
        homeFocus = currentFocus?.id ?: binding.btnDiagnostics.id
        binding.homePanel.isVisible = false
        binding.diagnostics.root.isVisible = true
        binding.diagnostics.btnBack.requestFocusFromTouch()
        if (networkJob == null) testNetwork()
    }

    private fun closeNetworkDetails() {
        binding.diagnostics.root.isVisible = false
        binding.homePanel.isVisible = true
        findViewById<View>(homeFocus)?.requestFocusFromTouch()
    }

    private fun invalidateNetworkDetails() {
        networkJob?.cancel()
        networkJob = null
    }

    private fun testNetwork() {
        if (networkJob?.isActive == true) return
        val page = binding.diagnostics
        page.btnTestNetwork.setText(R.string.tv_testing_network)
        val summaries = listOf(binding.homeSummary, page.summary)
        summaries.forEach { summary ->
            listOf(summary.domesticSummary, summary.exitSummary, summary.cloudflareSummary, summary.sitesSummary)
                .forEach { it.setText(R.string.tv_testing_network) }
            listOf(summary.domesticDetail, summary.exitDetail, summary.cloudflareDetail, summary.sitesDetail)
                .forEach { it.text = "" }
        }
        val domestic = NetworkDiagnostics.domesticEndpoints
        val foreign = NetworkDiagnostics.foreignEndpoints
        if (diagnosticRows.isEmpty()) {
            (domestic + foreign).forEach { endpoint ->
                val row = ItemProbeBinding.inflate(layoutInflater, page.probeRows, false)
                row.root.id = View.generateViewId()
                row.probeTitle.text = endpoint.name
                page.probeRows.addView(row.root)
                diagnosticRows += row
            }
            val firstRow = diagnosticRows.first().root.id
            page.btnBack.nextFocusDownId = firstRow
            page.btnTestNetwork.nextFocusDownId = firstRow
        }
        diagnosticRows.forEachIndexed { index, row ->
            row.probeDetail.setText(if (index < domestic.size) R.string.tv_route_direct else R.string.tv_route_exit)
            row.probeResult.setText(R.string.tv_probe_idle)
        }

        networkJob = lifecycleScope.launch {
            val trace = async(Dispatchers.IO) { NetworkDiagnostics.fetchCloudflareTrace(this@MainActivity) }
            val domesticGeo = async(Dispatchers.IO) { NetworkDiagnostics.fetchGeoInfo(this@MainActivity, direct = true) }
            val probes = (domestic + foreign).map { endpoint ->
                async(Dispatchers.IO) { NetworkDiagnostics.testEndpoint(this@MainActivity, endpoint) }
            }
            val cf = trace.await()
            val geo = domesticGeo.await()
            val exit = if (cf?.ip.isNullOrBlank()) withContext(Dispatchers.IO) {
                NetworkDiagnostics.fetchGeoInfo(this@MainActivity)
            } else null
            val sites = probes.awaitAll()

            val offline = systemConnectivity().activeNetwork == null
            val failed = getString(if (offline) R.string.tv_probe_idle else R.string.tv_probe_failed)
            val cfLocation = cf?.let { details(it.countryName.ifBlank { it.countryCode }, it.colo) }.orEmpty()
            val domesticOk = sites.take(domestic.size).count { it.status == NetworkDiagnostics.ProbeStatus.SUCCESS }
            val foreignOk = sites.drop(domestic.size).count { it.status == NetworkDiagnostics.ProbeStatus.SUCCESS }
            summaries.forEach { summary ->
                if (offline && geo == null) {
                    summary.domesticSummary.setText(R.string.tv_offline)
                    summary.domesticDetail.setText(R.string.tv_offline_hint)
                } else {
                    summary.domesticSummary.text = geo?.ip?.ifBlank { failed } ?: failed
                    summary.domesticDetail.text = geo?.let { details(it.countryName, it.region, it.city, it.isp, it.asn) }.orEmpty()
                }
                summary.exitSummary.text = cf?.ip?.takeIf { it.isNotBlank() } ?: exit?.ip?.ifBlank { failed } ?: failed
                summary.exitDetail.text = cfLocation.ifBlank { exit?.let { details(it.countryName, it.region, it.city) }.orEmpty() }
                if (summary === binding.homeSummary && cf != null && cf.colo.isNotBlank()) {
                    summary.cloudflareSummary.text = cf.colo
                    summary.cloudflareDetail.text = details(cf.httpProtocol, cf.tls).ifBlank { cfLocation }
                } else {
                    summary.cloudflareSummary.text = cf?.ip?.ifBlank { failed } ?: failed
                    summary.cloudflareDetail.text = cfLocation
                }
                summary.sitesSummary.text = getString(R.string.tv_probe_counts, domesticOk + foreignOk, sites.size)
                summary.sitesDetail.text = getString(R.string.tv_probe_routes, domesticOk, domestic.size, foreignOk, foreign.size)
            }
            diagnosticRows.zip(sites).forEachIndexed { index, (row, result) ->
                val route = getString(if (index < domestic.size) R.string.tv_route_direct else R.string.tv_route_exit)
                val detail = if (result.status == NetworkDiagnostics.ProbeStatus.DNS_FAILURE) {
                    Uri.parse(result.url).host.orEmpty()
                } else result.detail
                row.probeDetail.text = details(route, detail)
                row.probeResult.text = result.latencyMs?.takeIf {
                    result.status == NetworkDiagnostics.ProbeStatus.SUCCESS
                }?.let { getString(R.string.tv_delay_value, it) } ?: result.status.label
            }
            page.btnTestNetwork.setText(R.string.tv_test_network)
        }
    }

    private fun details(vararg values: String) = values.filter { it.isNotBlank() }.joinToString(" · ")

    private inner class NodeAdapter : BaseAdapter() {
        var names: List<String> = emptyList()
        override fun getCount() = names.size
        override fun getItem(position: Int) = names[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, recycled: View?, parent: ViewGroup): View {
            val row = recycled?.tag as? ItemNodeBinding ?: ItemNodeBinding.inflate(layoutInflater, parent, false).also {
                it.root.tag = it
            }
            bindRow(row, getItem(position))
            return row.root
        }
    }

    companion object {
        private const val LATENCY_URL = "https://www.gstatic.com/generate_204"
        private const val DOWNLOAD_URL = "https://speed.cloudflare.com/__down?bytes=8388608"
        private val themeStyles = intArrayOf(R.style.Theme_TvProxy, R.style.Theme_TvProxy_Apple, R.style.Theme_TvProxy_Material)
    }
}

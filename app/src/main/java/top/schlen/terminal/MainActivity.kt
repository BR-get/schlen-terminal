// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import android.os.Bundle
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import android.content.Intent
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.google.vtfx.compose.Terminal
import com.google.vtfx.compose.TerminalColors
import com.google.vtfx.compose.rememberTerminalState
import com.google.vtfx.compose.TerminalFont
import com.google.vtfx.compose.TerminalStyle
import com.google.vtfx.core.CursorShape
import top.schlen.terminal.ipc.RuntimeSnapshotMeta
import top.schlen.terminal.terminal.TerminalSessionHost
import top.schlen.terminal.shizuku.ShizukuBridge
import top.schlen.terminal.pluginhost.PluginRepository
import top.schlen.terminal.pluginhost.ProviderRegistryStore
import top.schlen.terminal.pluginhost.PluginRuntimePlanner
import top.schlen.terminal.pluginhost.PluginPermissionStore
import top.schlen.terminal.plugin.PluginCapability
import rikka.shizuku.Shizuku

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
class MainActivity : ComponentActivity() {
    private var leftSidebar by mutableStateOf(true)
    private var rightPanel by mutableStateOf(false)
    private var commandInput by mutableStateOf("")
    private var overviewText by mutableStateOf("{}")
    private var actionText by mutableStateOf("")
    private var pendingOperationId by mutableStateOf("")
    private var providerKeyInput by mutableStateOf("")
    private val shizukuPermissionListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        ShizukuUiState.onPermissionResult(applicationContext, requestCode, grantResult)
    }

    override fun onDestroy() {
        ShizukuBridge.removeRequestPermissionResultListener(shizukuPermissionListener)
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean = when (keyCode) {
        KeyEvent.KEYCODE_VOLUME_UP -> { leftSidebar = !leftSidebar; true }
        KeyEvent.KEYCODE_VOLUME_DOWN -> { rightPanel = !rightPanel; true }
        else -> super.onKeyDown(keyCode, event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ShizukuBridge.addRequestPermissionResultListener(shizukuPermissionListener)
        ShizukuUiState.restore(applicationContext)
        val runtime = RuntimeConnection.get(this)
        val terminalHost = TerminalSessionHost(this) { bytes -> runtime.sendPtyInput(bytes) }
        runtime.addOutputListener { batch -> terminalHost.feed(batch.bytes) }
        runtime.bind()
        terminalHost.resize(132, 40)
        runtime.resizePty(132, 40)
        setContent {
            SchlenTerminalTheme(darkTheme = true) {
                val sizeClass = calculateWindowSizeClass(activity = this@MainActivity)
                val connectionState by runtime.state.collectAsState()
                val snapshot by runtime.snapshot.collectAsState()
                val theme by androidx.compose.runtime.rememberUpdatedState(TerminalThemeStore.current)
                LaunchedEffect(Unit) {
                    while (true) {
                        overviewText = runtime.fetchOverview()
                        if (pendingOperationId.isNotBlank()) {
                            actionText = runtime.operationText(pendingOperationId)
                        }
                        delay(1200)
                    }
                }
                SchlenApp(
                    widthSizeClass = sizeClass.widthSizeClass,
                    connectionState = connectionState,
                    snapshot = snapshot,
                    terminalHost = terminalHost,
                    theme = theme,
                    leftSidebar = leftSidebar,
                    rightPanel = rightPanel,
                    commandInput = commandInput,
                    overviewText = overviewText,
                    actionText = actionText,
                    providerKeyInput = providerKeyInput,
                    onProviderKeyChange = { providerKeyInput = it },
                    onCommandInput = { commandInput = it },
                    onSendCommand = {
                        if (commandInput.isNotEmpty()) {
                            terminalHost.session.sendText(commandInput + "\n")
                            commandInput = ""
                        }
                    },
                    onToggleLeft = { leftSidebar = !leftSidebar },
                    onToggleRight = { rightPanel = !rightPanel },
                    onRefresh = { runtime.refresh(); overviewText = runtime.fetchOverview() },
                    onStartQemu = { runtime.startQemu() },
                    onStopSession = { runtime.closeSession(); runtime.refresh() },
                    onInstallPackage = { pkg ->
                        val handle = runtime.installAgentPackage(pkg, "", "PROOT")
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "安装 $pkg 已提交：${pendingOperationId}"
                    },
                    onApplyProjection = { agent ->
                        val activeId = runCatching {
                            JSONObject(overviewText).optString("activeInstanceId", "default")
                        }.getOrDefault("default")
                        val handle = runtime.applyConfigProjection(activeId, agent)
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "配置投影 $agent -> $activeId 已提交：${pendingOperationId}"
                    },
                    onProvisionSsh = { runtimeType ->
                        val instanceId = if (runtimeType == "QEMU_TCG") "qemu-default" else "default"
                        val handle = runtime.provisionSsh(instanceId, runtimeType)
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "SSH 路由 $instanceId 已提交：${pendingOperationId}"
                    },
                    onCreateInstance = {
                        val handle = runtime.createInstance("PRoot ${System.currentTimeMillis() % 10000}")
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "实例创建已提交：${pendingOperationId}"
                    },
                    onCreateSnapshot = {
                        val handle = runtime.createSnapshot("qemu-disk", "qemu-default", "mask")
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "快照创建已提交：${pendingOperationId}"
                    },
                    onRestoreLatestSnapshot = {
                        val snapshotId = runCatching {
                            val snapshots = JSONObject(overviewText).optJSONArray("snapshots")
                            if (snapshots != null && snapshots.length() > 0) {
                                snapshots.getJSONObject(snapshots.length() - 1).optString("id")
                            } else ""
                        }.getOrDefault("")
                        if (snapshotId.isBlank()) {
                            actionText = "没有可恢复的快照"
                        } else {
                            val handle = runtime.restoreSnapshot(snapshotId)
                            pendingOperationId = handle?.operationId ?: ""
                            actionText = "恢复快照 $snapshotId 已提交：${pendingOperationId}"
                        }
                    },
                    onMigrateSession = {
                        val targetId = runCatching {
                            val arr = JSONObject(overviewText).optJSONArray("instances")
                            var found = ""
                            if (arr != null) {
                                for (i in arr.length() - 1 downTo 0) {
                                    val id = arr.getJSONObject(i).optString("id")
                                    if (id != "default" && id != "qemu-default") { found = id; break }
                                }
                            }
                            found
                        }.getOrDefault("")
                        if (targetId.isBlank()) {
                            actionText = "请先在实例页新建一个 PRoot 实例"
                        } else {
                            val handle = runtime.migrateSession("opencode-session", targetId, "AUTO")
                            pendingOperationId = handle?.operationId ?: ""
                            actionText = "会话迁移到 $targetId 已提交：${pendingOperationId}"
                        }
                    },
                    onInstallPackageToQemu = { pkg ->
                        val handle = runtime.installAgentPackage(pkg, "", "QEMU_TCG")
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "QEMU 安装 $pkg 已提交：${pendingOperationId}"
                    },
                    onStartLatestInstance = {
                        val targetId = runCatching {
                            val arr = JSONObject(overviewText).optJSONArray("instances")
                            var found = ""
                            if (arr != null) {
                                for (i in arr.length() - 1 downTo 0) {
                                    val id = arr.getJSONObject(i).optString("id")
                                    if (id != "default" && id != "qemu-default") { found = id; break }
                                }
                            }
                            found
                        }.getOrDefault("")
                        if (targetId.isBlank()) {
                            actionText = "请先新建一个 PRoot 实例"
                        } else {
                            val handle = runtime.startInstance(targetId)
                            pendingOperationId = handle?.operationId ?: ""
                            actionText = "启动实例 $targetId 已提交：${pendingOperationId}"
                        }
                    },
                    onStartDefaultInstance = {
                        val handle = runtime.startInstance("default")
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "启动默认 PRoot 已提交：${pendingOperationId}"
                    },
                    onSaveCredential = { provider ->
                        if (providerKeyInput.isBlank()) {
                            actionText = "API Key 为空"
                        } else {
                            val handle = runtime.submitCredential(provider, "api_key", providerKeyInput)
                            providerKeyInput = ""
                            pendingOperationId = handle?.operationId ?: ""
                            actionText = "保存 $provider 凭据已提交：${pendingOperationId}"
                        }
                    },
                    onConfigureProvider = { engine, provider ->
                        val handle = runtime.configureProviderEnv("", engine, provider)
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "配置 $provider 环境已提交：${pendingOperationId}"
                    },
                    onLaunchEngine = { engine, provider ->
                        val handle = runtime.launchEngine("", engine, provider)
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "启动 $engine 已提交：${pendingOperationId}"
                    },
                    onCreateSession = {
                        val handle = runtime.createAgentSession("OpenCode ${System.currentTimeMillis() % 10000}", "opencode", "")
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "新建会话已提交：${pendingOperationId}"
                    },
                    onDeleteLatestSnapshot = {
                        val snapshotId = runCatching {
                            val snapshots = JSONObject(overviewText).optJSONArray("snapshots")
                            if (snapshots != null && snapshots.length() > 0) {
                                snapshots.getJSONObject(snapshots.length() - 1).optString("id")
                            } else ""
                        }.getOrDefault("")
                        if (snapshotId.isBlank()) {
                            actionText = "没有可删除的快照"
                        } else {
                            val handle = runtime.deleteSnapshot(snapshotId)
                            pendingOperationId = handle?.operationId ?: ""
                            actionText = "删除快照 $snapshotId 已提交：${pendingOperationId}"
                        }
                    },
                    onCreateQemuInstance = {
                        val handle = runtime.createInstance("QEMU ${System.currentTimeMillis() % 10000}", "Alpine", "qemu-tcg-alpine")
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "新建 QEMU 实例已提交：${pendingOperationId}"
                    },
                    onRequestStoragePermission = {
                        runCatching {
                            if (Environment.isExternalStorageManager()) {
                                actionText = "已拥有 /sdcard 访问权限"
                            } else {
                                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION)
                                    .setData(Uri.parse("package:$packageName"))
                                startActivity(intent)
                                actionText = "请在设置中允许所有文件访问权限"
                            }
                        }.onFailure { actionText = "无法打开权限设置：${it.message}" }
                    },
                    onEnsureAssetGroup = { group ->
                        val handle = runtime.ensureAssetGroup(group)
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "资产组 $group 下载已提交：$pendingOperationId"
                    },
                    onRefreshAssetManifest = {
                        val handle = runtime.refreshAssetManifest()
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "刷新资产清单已提交：$pendingOperationId"
                    },
                    onClearAssetCache = { group ->
                        val handle = runtime.clearAssetCache(group)
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "清理资产缓存 $group 已提交：$pendingOperationId"
                    },
                    onPrepareWindowsRuntime = {
                        val handle = runtime.prepareWindowsRuntime()
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "Windows Runtime 准备已提交：$pendingOperationId"
                    },
                    onOpenWindowsConsole = { command ->
                        runCatching {
                            startActivity(
                                Intent()
                                    .setComponent(android.content.ComponentName("com.winlator", "com.winlator.bridge.BridgeActivity"))
                                    .putExtra("command", command)
                                    .putExtra("port", 28765)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        val handle = runtime.openWindowsConsole(command)
                        pendingOperationId = handle?.operationId ?: ""
                        actionText = "Windows CMD Bridge 启动已提交：$pendingOperationId"
                    },
                )
            }
        }
    }
}

private data class PageDef(val title: String, val subtitle: String)

private val pages = listOf(
    PageDef("实例", "管理多个 Linux 实例与生命周期"),
    PageDef("终端", "连接真实 PTY 的终端视图"),
    PageDef("Agent 会话", "管理可迁移的 Agent 会话"),
    PageDef("引擎", "Grok Build、OpenCode 与自定义引擎"),
    PageDef("模型", "Provider、模型切换与 WorkBuddy 网关"),
    PageDef("插件", "能力授权、安装与启停"),
    PageDef("快照", "实例级与全局配置快照"),
    PageDef("Windows", "Winlator Console 运行时（Wine + Box64）"),
    PageDef("资产", "运行时资产与按需下载"),
    PageDef("权限", "文件、Shizuku 与特殊目录能力"),
    PageDef("设置", "本地自用与内测相关设置"),
)

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun SchlenApp(
    widthSizeClass: WindowWidthSizeClass,
    connectionState: RuntimeConnectionState,
    snapshot: RuntimeSnapshotMeta?,
    terminalHost: TerminalSessionHost,
    theme: TerminalThemeSettings,
    leftSidebar: Boolean,
    rightPanel: Boolean,
    commandInput: String,
    overviewText: String,
    actionText: String,
    providerKeyInput: String,
    onProviderKeyChange: (String) -> Unit,
    onCommandInput: (String) -> Unit,
    onSendCommand: () -> Unit,
    onToggleLeft: () -> Unit,
    onToggleRight: () -> Unit,
    onRefresh: () -> Unit,
    onStartQemu: () -> Unit,
    onStopSession: () -> Unit,
    onInstallPackage: (String) -> Unit,
    onApplyProjection: (String) -> Unit,
    onProvisionSsh: (String) -> Unit,
    onCreateInstance: () -> Unit,
    onCreateSnapshot: () -> Unit,
    onRestoreLatestSnapshot: () -> Unit,
    onMigrateSession: () -> Unit,
    onInstallPackageToQemu: (String) -> Unit,
    onStartLatestInstance: () -> Unit,
    onStartDefaultInstance: () -> Unit,
    onSaveCredential: (String) -> Unit,
    onConfigureProvider: (String, String) -> Unit,
    onLaunchEngine: (String, String) -> Unit,
    onCreateSession: () -> Unit,
    onDeleteLatestSnapshot: () -> Unit,
    onCreateQemuInstance: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onEnsureAssetGroup: (String) -> Unit,
    onRefreshAssetManifest: () -> Unit,
    onClearAssetCache: (String) -> Unit,
    onPrepareWindowsRuntime: () -> Unit,
    onOpenWindowsConsole: (String) -> Unit,
) {
    var selected by remember { mutableStateOf(pages[1]) }
    Box(Modifier.fillMaxSize().background(SchlenColors.Night)) {
        Row(Modifier.fillMaxSize()) {
            if (leftSidebar) {
                Sidebar(
                    selected.title,
                    { title -> selected = pages.first { it.title == title } },
                    widthSizeClass == WindowWidthSizeClass.Compact,
                )
            }
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(SchlenColors.Night)
                    .padding(start = 12.dp, end = 12.dp, top = 54.dp, bottom = 12.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painterResource(R.drawable.martian_mono_logo),
                        null,
                        Modifier.padding(end = 10.dp).width(24.dp),
                    )
                    Column(Modifier.weight(1f)) {
                        Text("Schlen 终端", style = MaterialTheme.typography.titleMedium, color = SchlenColors.Secondary, maxLines = 1)
                        Text("音量+ 左栏 · 音量- 右栏 · 命令高亮", style = MaterialTheme.typography.bodySmall, color = SchlenColors.TextMuted, maxLines = 1)
                    }
                    Text("◧", color = SchlenColors.Secondary, modifier = Modifier.selectable(true, role = Role.Button, onClick = onToggleLeft).padding(8.dp))
                    Text("◨", color = SchlenColors.Secondary, modifier = Modifier.selectable(true, role = Role.Button, onClick = onToggleRight).padding(8.dp))
                }
                RuntimeStatus(connectionState, snapshot, onRefresh)
                PageBody(
                    selected, connectionState, snapshot, terminalHost, theme,
                    overviewText, actionText, providerKeyInput, onProviderKeyChange,
                    onRefresh, onStartQemu, onStopSession,
                    onInstallPackage, onApplyProjection, onProvisionSsh,
                    onCreateInstance, onCreateSnapshot, onRestoreLatestSnapshot, onMigrateSession,
                    onInstallPackageToQemu, onStartLatestInstance, onStartDefaultInstance,
                    onSaveCredential, onConfigureProvider, onLaunchEngine, onCreateSession, onDeleteLatestSnapshot,
                    onCreateQemuInstance, onRequestStoragePermission,
                    onEnsureAssetGroup, onRefreshAssetManifest, onClearAssetCache,
                    onPrepareWindowsRuntime, onOpenWindowsConsole,
                )
                CommandBar(commandInput, onCommandInput, onSendCommand)
            }
        }
        if (rightPanel) {
            Box(Modifier.fillMaxSize().background(Color(0x33000000)), contentAlignment = Alignment.CenterEnd) {
                QuickPanel(theme, terminalHost, onStartQemu, onStopSession, onToggleRight)
            }
        }
    }
}

@Composable
private fun Sidebar(selected: String, onSelect: (String) -> Unit, compact: Boolean) {
    Column(
        Modifier.fillMaxHeight().width(if (compact) 76.dp else 150.dp).background(SchlenColors.Panel).border(1.dp, SchlenColors.Line).padding(top = 54.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        pages.forEach { page ->
            val active = page.title == selected
            Box(
                Modifier.fillMaxWidth().background(if (active) SchlenColors.PanelSoft else SchlenColors.Panel)
                    .selectable(active, role = Role.Tab, onClick = { onSelect(page.title) })
                    .padding(horizontal = if (compact) 6.dp else 12.dp, vertical = 10.dp),
            ) {
                Text(page.title, color = if (active) SchlenColors.Secondary else SchlenColors.Text, fontSize = if (compact) 11.sp else 14.sp)
            }
        }
    }
}

@Composable
private fun RuntimeStatus(state: RuntimeConnectionState, snapshot: RuntimeSnapshotMeta?, onRefresh: () -> Unit) {
    val label = when (state) {
        RuntimeConnectionState.Disconnected -> "Runtime：未连接"
        RuntimeConnectionState.Connecting -> "Runtime：连接中"
        RuntimeConnectionState.Connected -> "Runtime：已连接"
        is RuntimeConnectionState.Error -> "Runtime：错误 · ${state.message}"
    }
    val version = snapshot?.protocolVersion?.let { "${it.major}.${it.minor}.${it.patch}" } ?: "-"
    Box(
        Modifier.fillMaxWidth().padding(top = 10.dp).background(SchlenColors.Panel).border(1.dp, SchlenColors.Line)
            .selectable(true, role = Role.Button, onClick = onRefresh).padding(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = if (state is RuntimeConnectionState.Connected) SchlenColors.Secondary else SchlenColors.TextMuted)
            Text("IPC：$version · 实例 ${snapshot?.instanceCount ?: 0} · 会话 ${snapshot?.sessionCount ?: 0}", color = SchlenColors.TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
private fun PageBody(
    page: PageDef,
    connectionState: RuntimeConnectionState,
    snapshot: RuntimeSnapshotMeta?,
    terminalHost: TerminalSessionHost,
    theme: TerminalThemeSettings,
    overviewText: String,
    actionText: String,
    providerKeyInput: String,
    onProviderKeyChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onStartQemu: () -> Unit,
    onStopSession: () -> Unit,
    onInstallPackage: (String) -> Unit,
    onApplyProjection: (String) -> Unit,
    onProvisionSsh: (String) -> Unit,
    onCreateInstance: () -> Unit,
    onCreateSnapshot: () -> Unit,
    onRestoreLatestSnapshot: () -> Unit,
    onMigrateSession: () -> Unit,
    onInstallPackageToQemu: (String) -> Unit,
    onStartLatestInstance: () -> Unit,
    onStartDefaultInstance: () -> Unit,
    onSaveCredential: (String) -> Unit,
    onConfigureProvider: (String, String) -> Unit,
    onLaunchEngine: (String, String) -> Unit,
    onCreateSession: () -> Unit,
    onDeleteLatestSnapshot: () -> Unit,
    onCreateQemuInstance: () -> Unit,
    onRequestStoragePermission: () -> Unit,
    onEnsureAssetGroup: (String) -> Unit,
    onRefreshAssetManifest: () -> Unit,
    onClearAssetCache: (String) -> Unit,
    onPrepareWindowsRuntime: () -> Unit,
    onOpenWindowsConsole: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(top = 10.dp)) {
        Text(page.title, style = MaterialTheme.typography.headlineSmall, color = SchlenColors.Text)
        Text(page.subtitle, style = MaterialTheme.typography.bodyMedium, color = SchlenColors.TextMuted)
        if (page.title == "终端") {
            val terminalColors = TerminalColors(
                foreground = Color(theme.foreground),
                background = Color(theme.background),
                cursor = Color(theme.cursor),
                palette = theme.palette.map(::Color),
                selection = Color(0x664D90FE),
                searchMatch = Color(0x66FFD600),
                searchCurrentMatch = Color(0xAAFF8F00),
            )
            val fontRes = when (theme.fontFamily) {
                TerminalThemeSettings.FontChoice.REGULAR -> R.font.martian_mono_regular
                TerminalThemeSettings.FontChoice.CONDENSED -> R.font.martian_mono_condensed_regular
                TerminalThemeSettings.FontChoice.BOLD -> R.font.martian_mono_bold
            }
            val style = TerminalStyle(
                colors = terminalColors,
                font = TerminalFont.Resources(fontRes),
                fontSize = theme.fontSizeSp.sp,
                cursorShape = theme.cursorShape,
                cursorBlinking = theme.cursorBlinking,
                padding = androidx.compose.foundation.layout.PaddingValues(theme.paddingDp.dp),
            )
            val terminalState = rememberTerminalState()
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp)
                    .background(Color(theme.background))
                    .border(1.dp, SchlenColors.Line),
            ) {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    Terminal(
                        session = terminalHost.session,
                        modifier = Modifier.fillMaxSize(),
                        state = terminalState,
                        style = style,
                    )
                }
                if (!WindowInsets.isImeVisible) {
                    TerminalKeyboardBar(
                        terminalState = terminalState,
                        settings = theme,
                        onInput = { text -> terminalHost.session.sendText(text) },
                    )
                }
            }
            return
        }
        Box(Modifier.fillMaxSize().padding(top = 8.dp).background(SchlenColors.Panel).border(1.dp, SchlenColors.Line).padding(16.dp)) {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("状态：${connectionState.javaClass.simpleName}", color = SchlenColors.Secondary)
                if (snapshot != null) Text("协议 ${snapshot.protocolVersion.major}.${snapshot.protocolVersion.minor}.${snapshot.protocolVersion.patch} · 状态版本 ${snapshot.stateVersion}", color = SchlenColors.Text)
                if (actionText.isNotBlank()) Text("最近操作：$actionText", color = SchlenColors.Secondary)
                when (page.title) {
                    "实例" -> {
                        Text("实例管理与生命周期", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChip("刷新", onRefresh)
                            ActionChip("新建 PRoot 实例", onCreateInstance)
                            ActionChip("新建 QEMU 实例", onCreateQemuInstance)
                            ActionChip("启动最新实例", onStartLatestInstance)
                            ActionChip("启动默认 PRoot", onStartDefaultInstance)
                            ActionChip("启动 QEMU", onStartQemu)
                            ActionChip("停止当前会话", onStopSession)
                            ActionChip("配置 PRoot SSH 路由") { onProvisionSsh("PROOT") }
                            ActionChip("配置 QEMU SSH 路由") { onProvisionSsh("QEMU_TCG") }
                            ActionChip("授予 /sdcard 访问权限（QEMU 9p）", onRequestStoragePermission)
                        }
                        Text(summarizeOverview(overviewText), color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
                    }
                    "插件" -> {
                        val pluginContext = LocalContext.current
                        var pluginRefresh by remember { mutableStateOf(0) }
                        var permissionRefresh by remember { mutableStateOf(0) }
                        var pluginWebUrl by remember { mutableStateOf<String?>(null) }
                        val pluginRepo = remember { PluginRepository(pluginContext) }
                        val permissionStore = remember { PluginPermissionStore(pluginContext) }
                        val planner = remember { PluginRuntimePlanner(permissionStore) }
                        val providerStore = remember { ProviderRegistryStore(pluginContext) }
                        val runtimeConnection = remember { RuntimeConnection.get(pluginContext) }
                        var pluginAction by remember { mutableStateOf("") }
                        val plugins = remember(pluginRefresh) { pluginRepo.scan() }
                        val registeredProviders = remember(permissionRefresh, pluginRefresh) { providerStore.list() }
                        Text("插件由 schlen-plugin.json 描述，应用不内置插件逻辑", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChip("刷新插件目录") { pluginRefresh += 1; permissionRefresh += 1 }
                        }
                        if (plugins.isEmpty()) {
                            Text("未发现插件 manifest。把插件包放到应用私有 files/plugins/<id>/ 或 assets/plugins/<id>/ 后刷新。", color = SchlenColors.TextMuted)
                        }
                        plugins.forEach { plugin ->
                            androidx.compose.runtime.key(plugin.manifest.id) {
                                val manifest = plugin.manifest
                                val plan = remember(permissionRefresh, pluginRefresh, plugin.rootPath) { planner.plan(plugin) }
                                Text("${manifest.name} ${manifest.version} · ${manifest.id}", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                                Text("来源：${plugin.source} · 类型：${manifest.kind} · 许可：${manifest.license}", color = SchlenColors.TextMuted)
                                if (manifest.description.isNotBlank()) Text(manifest.description, color = SchlenColors.TextMuted)
                                manifest.runtime?.let { runtime ->
                                    Text("运行时：${runtime.type} · ${runtime.entry} · 端口 ${runtime.defaultPort ?: "?"}", color = SchlenColors.TextMuted)
                                }
                                manifest.capabilities.forEach { capability ->
                                    val granted = permissionStore.isGranted(manifest.id, capability)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("能力 ${capability.name}：${if (granted) "已授权" else "未授权"}", color = SchlenColors.Text, modifier = Modifier.weight(1f))
                                        Switch(checked = granted, onCheckedChange = { value ->
                                            permissionStore.setGranted(manifest.id, capability, value)
                                            if (!value) permissionStore.setEnabled(manifest.id, false)
                                            providerStore.registerFrom(plugin, permissionStore)
                                            permissionRefresh += 1
                                        })
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("启用插件：${if (permissionStore.isEnabled(manifest.id)) "已启用" else "未启用"}", color = SchlenColors.Text, modifier = Modifier.weight(1f))
                                    Switch(
                                        checked = permissionStore.isEnabled(manifest.id),
                                        enabled = plan.runnable,
                                        onCheckedChange = { value ->
                                            permissionStore.setEnabled(manifest.id, value)
                                            providerStore.registerFrom(plugin, permissionStore)
                                            permissionRefresh += 1
                                        },
                                    )
                                }
                                Text(
                                    if (plan.runnable) "生命周期：就绪${if (permissionStore.isEnabled(manifest.id)) " · 已启用" else ""}" else "生命周期：${plan.reason ?: "未就绪"}",
                                    color = SchlenColors.TextMuted,
                                )
                                plan.command?.let { Text("启动命令：$it", color = SchlenColors.TextMuted, style = MaterialTheme.typography.bodySmall) }
                                plan.healthUrl?.let { Text("健康检查：$it", color = SchlenColors.TextMuted) }
                                manifest.provider?.let { provider ->
                                    val registered = registeredProviders.firstOrNull { it.providerId == provider.id }
                                    val resolvedBase = provider.baseUrl.replace("\${PORT}", (plan.port ?: manifest.runtime?.defaultPort ?: 8788).toString())
                                    Text("Provider：${provider.displayName} · ${provider.id}", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                                    Text("baseUrl=$resolvedBase · env=${provider.envVar} · model=${provider.defaultModel}", color = SchlenColors.TextMuted)
                                    if (registered != null) {
                                        Text("Registry 已注册：${registered.baseUrl} · health=${registered.health}", color = SchlenColors.Text)
                                        ActionChip("配置 ${provider.displayName} 到当前实例") { onConfigureProvider("all", provider.id) }
                                        BasicTextField(
                                            value = providerKeyInput,
                                            onValueChange = onProviderKeyChange,
                                            singleLine = true,
                                            visualTransformation = PasswordVisualTransformation(),
                                            textStyle = TextStyle(color = SchlenColors.Text, fontSize = 14.sp),
                                            modifier = Modifier.fillMaxWidth().background(SchlenColors.PanelSoft).padding(10.dp),
                                        )
                                        ActionChip("保存 ${provider.displayName} Key") { onSaveCredential(provider.id) }
                                    } else if (manifest.capabilities.contains(PluginCapability.PROVIDER_REGISTRY)) {
                                        Text("授权 PROVIDER_REGISTRY 并启用插件后自动注册到 Provider Registry", color = SchlenColors.TextMuted)
                                    }
                                }
                                val runtimeState = pluginRuntimeState(overviewText, manifest.id)
                                val pluginRunning = runtimeState?.optBoolean("running") == true
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    ActionChip("启动插件") {
                                        val handle = runtimeConnection.startPlugin(manifest.id)
                                        pluginAction = "启动插件已提交：${handle?.operationId ?: "失败"}"
                                    }
                                    ActionChip("停止插件") {
                                        val handle = runtimeConnection.stopPlugin(manifest.id)
                                        pluginAction = "停止插件已提交：${handle?.operationId ?: "失败"}"
                                    }
                                }
                                val runtimePid = runtimeState?.optInt("pid", 0) ?: 0
                                Text(
                                    "插件运行：${runtimeState?.optString("state") ?: "stopped"}${if (runtimePid > 0) " · pid=$runtimePid" else ""}",
                                    color = if (pluginRunning) SchlenColors.Secondary else SchlenColors.TextMuted,
                                )
                                if (pluginAction.isNotBlank()) Text(pluginAction, color = SchlenColors.TextMuted)
                                val managementUrl = plan.managementUrl
                                if (managementUrl != null) {
                                    if (pluginRunning) {
                                        ActionChip("打开 WebView 管理") { pluginWebUrl = managementUrl }
                                    } else {
                                        Text("启动插件并通过 /health 后启用 WebView 管理", color = SchlenColors.TextMuted)
                                    }
                                }
                            }
                        }
                        if (registeredProviders.isNotEmpty()) {
                            Text("已注册 Provider：${registeredProviders.joinToString { "${it.providerId}@${it.baseUrl}" }}", color = SchlenColors.Secondary, style = MaterialTheme.typography.bodySmall)
                        }
                        pluginWebUrl?.let { url ->
                            androidx.compose.ui.window.Dialog(
                                onDismissRequest = { pluginWebUrl = null },
                                properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                            ) {
                                Column(
                                    Modifier.fillMaxSize().background(SchlenColors.Panel).padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(url, color = SchlenColors.Text, modifier = Modifier.weight(1f), maxLines = 1)
                                        Text(
                                            "关闭",
                                            color = SchlenColors.Secondary,
                                            modifier = Modifier
                                                .selectable(true, role = Role.Button) { pluginWebUrl = null }
                                                .background(SchlenColors.PanelSoft)
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                        )
                                    }
                                    androidx.compose.ui.viewinterop.AndroidView(
                                        factory = { ctx ->
                                            android.webkit.WebView(ctx).apply {
                                                setBackgroundColor(android.graphics.Color.rgb(18, 20, 28))
                                                settings.javaScriptEnabled = true
                                                settings.domStorageEnabled = true
                                                settings.useWideViewPort = true
                                                settings.loadWithOverviewMode = true
                                                webViewClient = object : android.webkit.WebViewClient() {
                                                    override fun onPageStarted(view: android.webkit.WebView?, pageUrl: String?, favicon: android.graphics.Bitmap?) {
                                                        android.util.Log.i("SchlenWebView", "start $pageUrl")
                                                    }
                                                    override fun onPageFinished(view: android.webkit.WebView?, pageUrl: String?) {
                                                        android.util.Log.i("SchlenWebView", "finish $pageUrl title=${view?.title}")
                                                    }
                                                    override fun onReceivedError(
                                                        view: android.webkit.WebView?,
                                                        request: android.webkit.WebResourceRequest?,
                                                        error: android.webkit.WebResourceError?,
                                                    ) {
                                                        android.util.Log.w("SchlenWebView", "error ${error?.errorCode} ${error?.description} ${request?.url}")
                                                    }

                                                    override fun shouldOverrideUrlLoading(
                                                        view: android.webkit.WebView?,
                                                        request: android.webkit.WebResourceRequest?,
                                                    ): Boolean {
                                                        val target = request?.url?.toString() ?: return false
                                                        if (target.startsWith("http://127.0.0.1:8788")) return false
                                                        runCatching {
                                                            view?.context?.startActivity(
                                                                Intent(Intent.ACTION_VIEW, Uri.parse(target))
                                                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                            )
                                                        }.onFailure {
                                                            android.util.Log.w("SchlenWebView", "external browser open failed: ${it.message}")
                                                        }
                                                        return true
                                                    }
                                                }
                                                loadUrl(url)
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth().weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    "引擎" -> {
                        Text("共享 Agent 包安装（PRoot /opt/schlen/packages）", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChip("安装 Freehand (PRoot)") { onInstallPackage("freehand") }
                            ActionChip("安装 OpenCode (PRoot)") { onInstallPackage("opencode") }
                            ActionChip("安装 GrokBuild (PRoot)") { onInstallPackage("grok-build") }
                            ActionChip("安装 OpenCode (QEMU)") { onInstallPackageToQemu("opencode") }
                            ActionChip("安装 GrokBuild (QEMU)") { onInstallPackageToQemu("grok-build") }
                            ActionChip("启动 Freehand (DeepSeek)") { onLaunchEngine("freehand", "deepseek") }
                            ActionChip("启动 OpenCode") { onLaunchEngine("opencode", "deepseek") }
                            ActionChip("启动 GrokBuild") { onLaunchEngine("grok-build", "deepseek") }
                        }
                        Text("QEMU 安装经 9p 控制通道执行；引擎启动发送到当前 PRoot 终端或 QEMU 串口自动登录 shell。", color = SchlenColors.TextMuted)
                        Text(summarizeOverview(overviewText), color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
                    }
                    "Agent 会话" -> {
                        Text("共享配置投影（PRoot default 实例，append-only 提示词层）", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChip("投影 Freehand") { onApplyProjection("freehand") }
                            ActionChip("投影 OpenCode") { onApplyProjection("opencode") }
                            ActionChip("投影 GrokBuild") { onApplyProjection("grok-build") }
                            ActionChip("新建 OpenCode 会话", onCreateSession)
                        }
                        ActionChip("迁移 OpenCode 会话到最新 PRoot 实例", onMigrateSession)
                        Text("PRoot↔PRoot 通过归档/备份/回滚执行；QEMU 侧通过 9p 控制通道传输。", color = SchlenColors.TextMuted)
                        Text(summarizeOverview(overviewText), color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
                    }
                    "快照" -> {
                        Text("关机态快照（QEMU 根盘需先停止当前会话）", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChip("停止当前会话", onStopSession)
                            ActionChip("创建 QEMU 根盘快照", onCreateSnapshot)
                            ActionChip("恢复最近快照", onRestoreLatestSnapshot)
                            ActionChip("删除最近快照", onDeleteLatestSnapshot)
                            ActionChip("刷新", onRefresh)
                        }
                        Text(summarizeOverview(overviewText), color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
                    }
                    "模型" -> {
                        Text("Provider 与 Keystore 凭据（密钥仅通过 Keystore 加密保存）", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                        BasicTextField(
                            value = providerKeyInput,
                            onValueChange = onProviderKeyChange,
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            textStyle = TextStyle(color = SchlenColors.Text, fontSize = 14.sp),
                            modifier = Modifier.fillMaxWidth().background(SchlenColors.PanelSoft).padding(10.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChip("保存 DeepSeek Key") { onSaveCredential("deepseek") }
                            ActionChip("保存 OpenAI Key") { onSaveCredential("openai") }
                            ActionChip("保存 Anthropic Key") { onSaveCredential("anthropic") }
                            ActionChip("配置 DeepSeek 到当前实例") { onConfigureProvider("all", "deepseek") }
                            ActionChip("配置 OpenAI 到当前实例") { onConfigureProvider("all", "openai") }
                            ActionChip("配置 Anthropic 到当前实例") { onConfigureProvider("all", "anthropic") }
                        }
                        Text("凭据经 Android Keystore AES-GCM 加密，环境文件只写入 rootfs /root/.schlen/provider.env（0600）。", color = SchlenColors.TextMuted)
                        Text(summarizeOverview(overviewText), color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
                    }
                    "Windows" -> {
                        Text("Windows Runtime（LGPL Winlator Console 模块，Wine 10.10 + Box64 + glibc RootFS）", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChip("下载 Winlator Runtime 资产（assets-v2）") { onEnsureAssetGroup("winlator-runtime") }
                            ActionChip("准备 Windows Runtime（同步共享资产并绑定 Runtime）", onPrepareWindowsRuntime)
                            ActionChip("启动交互式 CMD（PTY Bridge）") { onOpenWindowsConsole("wine cmd") }
                            ActionChip("启动 32-bit CMD（WoW64）") { onOpenWindowsConsole("wine C:\\windows\\syswow64\\cmd.exe") }
                            ActionChip("运行 wine --version") { onOpenWindowsConsole("wine --version") }
                            ActionChip("停止当前会话", onStopSession)
                            ActionChip("刷新状态", onRefresh)
                        }
                        Text("由 com.winlator Runtime APK 提供 ConsoleBridgeService；启动后切换到“终端”页即可交互输入 CMD 命令喵。", color = SchlenColors.TextMuted)
                        Text(summarizeWindows(overviewText), color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
                    }
                    "资产" -> {
                        Text("运行时资产（版本化 Manifest 按需下载，APK 仅保留 native 库）", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ActionChip("下载全部资产组", { onEnsureAssetGroup("all") })
                            ActionChip("下载 QEMU Guest（内核/initramfs/rootfs）") { onEnsureAssetGroup("qemu-guest") }
                            ActionChip("下载 QEMU Guest Extras") { onEnsureAssetGroup("qemu-guest-extras") }
                            ActionChip("下载 Agent 共享包") { onEnsureAssetGroup("agent-packages") }
                            ActionChip("下载 OpenSSH 离线包") { onEnsureAssetGroup("openssh-offline") }
                            ActionChip("下载 Windows Runtime 资产（Winlator RootFS/Box64）") { onEnsureAssetGroup("winlator-runtime") }
                            ActionChip("刷新远程 Manifest", onRefreshAssetManifest)
                            ActionChip("清理全部下载缓存") { onClearAssetCache("all") }
                            ActionChip("刷新状态", onRefresh)
                        }
                        Text("缓存位置：应用私有 files/asset-store；下载使用 .part 断点续传，校验 SHA256；失败时保留 .part 供重试。", color = SchlenColors.TextMuted)
                        Text(summarizeAssets(overviewText), color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
                    }
                    else -> {
                        Text("真实 PTY · NDK PRoot/QEMU · 共享包与配置基础模型已接入。", color = SchlenColors.Text)
                        Text(summarizeOverview(overviewText), color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun CommandBar(text: String, onTextChange: (String) -> Unit, onSend: () -> Unit) {
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxWidth().padding(top = 8.dp).background(SchlenColors.Panel).border(1.dp, SchlenColors.Line).padding(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("> ", color = SchlenColors.Secondary)
            androidx.compose.foundation.text.BasicTextField(
                value = text,
                onValueChange = onTextChange,
                modifier = Modifier.weight(1f).horizontalScroll(scroll),
                singleLine = true,
            ) { CommandOverlay(text, TerminalThemeStore.current) }
            Text("运行", color = SchlenColors.Secondary, modifier = Modifier.selectable(true, role = Role.Button, onClick = onSend).padding(8.dp))
        }
    }
}

@Composable
private fun ActionChip(label: String, onClick: () -> Unit) {
    Text(
        label,
        color = SchlenColors.Secondary,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(true, role = Role.Button, onClick = onClick)
            .background(SchlenColors.PanelSoft)
            .padding(horizontal = 10.dp, vertical = 7.dp),
    )
}

private fun summarizeOverview(json: String): String {
    if (json.isBlank()) return ""
    return runCatching {
        val root = JSONObject(json)
        val sb = StringBuilder()
        val instances = root.optJSONArray("instances") ?: JSONArray()
        sb.appendLine("实例（${instances.length()}）：")
        for (i in 0 until instances.length()) {
            val inst = instances.getJSONObject(i)
            sb.appendLine("- ${inst.optString("name")} [${inst.optString("runtimeType")}] ${inst.optString("status")}")
        }
        val packages = root.optJSONArray("packages") ?: JSONArray()
        sb.append("引擎包：")
        for (i in 0 until packages.length()) {
            val pkg = packages.getJSONObject(i)
            if (i > 0) sb.append(", ")
            sb.append(pkg.optString("id"))
            sb.append(if (pkg.optBoolean("installed")) " ✓" else " -")
        }
        sb.appendLine()
        val routes = root.optJSONArray("sshRoutes") ?: JSONArray()
        sb.appendLine("SSH 路由（${routes.length()}）：")
        for (i in 0 until routes.length()) {
            val r = routes.getJSONObject(i)
            sb.appendLine("- ${r.optString("instanceId")} ${r.optString("address")}:${r.optInt("port")} ${if (r.optBoolean("healthy")) "healthy" else "idle"} ${if (r.optBoolean("authorized")) "authorized" else "disabled"}")
        }
        root.optJSONObject("resources")?.let { res ->
            sb.appendLine(
                "资源：CPU ${"%.1f".format(res.optDouble("cpuPercent", 0.0))}% · 内存 ${res.optLong("memoryUsedMb")}/${res.optLong("memoryTotalMb")} MB · 磁盘 ${res.optLong("diskUsedMb")}/${res.optLong("diskTotalMb")} MB",
            )
        }
        val snapshots = root.optJSONArray("snapshots") ?: JSONArray()
        sb.append("快照：${snapshots.length()} 个")
        for (i in 0 until snapshots.length()) {
            val snap = snapshots.getJSONObject(i)
            sb.append(" [${snap.optString("id")}/${snap.optString("scope")}]")
        }
        val credentials = root.optJSONArray("credentials") ?: JSONArray()
        if (credentials.length() > 0) {
            sb.append("\n凭据：")
            for (i in 0 until credentials.length()) {
                val c = credentials.getJSONObject(i)
                if (i > 0) sb.append(", ")
                sb.append("${c.optString("label")}(${c.optString("maskedHint")})")
            }
        }
        val sessions = root.optJSONArray("sessions") ?: JSONArray()
        if (sessions.length() > 0) {
            sb.append("\n会话：")
            for (i in 0 until sessions.length()) {
                val s = sessions.getJSONObject(i)
                if (i > 0) sb.append(", ")
                sb.append("${s.optString("name")}@${s.optString("instanceId")}")
            }
        }
        sb.append(" · 操作：${root.optInt("operations")} 个")
        sb.toString()
    }.getOrDefault(json)
}


private fun pluginRuntimeState(json: String, pluginId: String): org.json.JSONObject? {
    if (json.isBlank()) return null
    return runCatching {
        val root = JSONObject(json)
        val plugins = root.optJSONObject("plugins")?.optJSONArray("plugins") ?: return@runCatching null
        for (i in 0 until plugins.length()) {
            val item = plugins.getJSONObject(i)
            if (item.optString("id") == pluginId) return@runCatching item
        }
        null
    }.getOrNull()
}

private fun summarizeWindows(json: String): String {
    if (json.isBlank()) return "Windows Runtime：暂无状态"
    return runCatching {
        val root = JSONObject(json)
        val sb = StringBuilder()
        val windows = root.optJSONObject("windowsRuntime")
        if (windows != null) {
            sb.appendLine("Winlator Runtime bridgeBound=${windows.optBoolean("companionBound")} · sharedAssetDir=${windows.optString("assetDir")}")
            val err = windows.optString("error")
            if (err.isNotBlank()) sb.appendLine("error: $err")
        }
        val groups = root.optJSONObject("assets")?.optJSONArray("groups") ?: JSONArray()
        for (i in 0 until groups.length()) {
            val g = groups.getJSONObject(i)
            if (g.optString("id") == "winlator-runtime") {
                sb.appendLine("asset group winlator-runtime: ${g.optString("state")} ${g.optInt("verifiedArtifacts")}/${g.optInt("totalArtifacts")} ${g.optLong("verifiedBytes")}/${g.optLong("totalBytes")} bytes")
            }
        }
        sb.toString()
    }.getOrDefault("Windows Runtime：状态解析失败")
}

private fun summarizeAssets(json: String): String {
    if (json.isBlank()) return "资产：暂无状态"
    return runCatching {
        val root = JSONObject(json)
        val assets = root.optJSONObject("assets") ?: return@runCatching "资产：暂无状态"
        val sb = StringBuilder()
        sb.appendLine(
            "Manifest ${assets.optString("assetSetVersion")} · release ${assets.optString("releaseTag")} · 来源 ${assets.optString("manifestOrigin")} · 通知 ${assets.optString("licenseNotice")}",
        )
        val groups = assets.optJSONArray("groups") ?: JSONArray()
        for (i in 0 until groups.length()) {
            val group = groups.getJSONObject(i)
            sb.appendLine(
                "[${group.optString("id")}] ${group.optString("version")} · ${group.optString("state")} · ${group.optInt("verifiedArtifacts")}/${group.optInt("totalArtifacts")} · ${group.optLong("verifiedBytes")}/${group.optLong("totalBytes")} bytes",
            )
            val artifacts = group.optJSONArray("artifacts") ?: JSONArray()
            for (j in 0 until artifacts.length()) {
                val artifact = artifacts.getJSONObject(j)
                sb.appendLine(
                    "  - ${artifact.optString("fileName")} · ${artifact.optString("state")} ${artifact.optInt("percent")}% (${artifact.optLong("downloadedBytes")}/${artifact.optLong("sizeBytes")}) · ${artifact.optString("license")} · ${artifact.optString("sourceUrl")}",
                )
                val error = artifact.optString("error")
                if (error.isNotBlank()) sb.appendLine("    错误：$error")
            }
        }
        sb.toString()
    }.getOrDefault("资产：状态解析失败")
}

@Composable
private fun QuickPanel(
    theme: TerminalThemeSettings,
    terminalHost: TerminalSessionHost,
    onStartQemu: () -> Unit,
    onStopSession: () -> Unit,
    onClose: () -> Unit,
) {
    Column(Modifier.fillMaxHeight().width(270.dp).background(SchlenColors.Panel).border(1.dp, SchlenColors.Line).padding(start = 12.dp, end = 12.dp, top = 48.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("快捷命令", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleMedium)
        Text("启动 QEMU Alpine", color = SchlenColors.Secondary, modifier = Modifier.selectable(true, role = Role.Button, onClick = onStartQemu).background(SchlenColors.PanelSoft).padding(10.dp).fillMaxWidth())
        Text("停止当前会话", color = SchlenColors.Secondary, modifier = Modifier.selectable(true, role = Role.Button, onClick = onStopSession).background(SchlenColors.PanelSoft).padding(10.dp).fillMaxWidth())
        val shizukuContext = LocalContext.current
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Shizuku 桥接：${if (ShizukuUiState.enabled) "开" else "关"}", color = SchlenColors.Text, modifier = Modifier.weight(1f))
            Switch(checked = ShizukuUiState.enabled, onCheckedChange = { ShizukuUiState.setBridgeEnabled(shizukuContext, it) })
        }
        Text(ShizukuUiState.statusText, color = SchlenColors.TextMuted)
        Text("刷新 Shizuku 状态", color = SchlenColors.Secondary, modifier = Modifier.selectable(true, role = Role.Button, onClick = { ShizukuUiState.refresh(shizukuContext) }).background(SchlenColors.PanelSoft).padding(8.dp).fillMaxWidth())
        Text("测试 Shizuku Shell（id）", color = SchlenColors.Secondary, modifier = Modifier.selectable(true, role = Role.Button, onClick = { ShizukuUiState.runShellTest(shizukuContext) }).background(SchlenColors.PanelSoft).padding(8.dp).fillMaxWidth())
        if (ShizukuUiState.testOutput.isNotBlank()) {
            Text(ShizukuUiState.testOutput, color = SchlenColors.Text, style = MaterialTheme.typography.bodySmall)
        }
        listOf("pwd\n", "ls -la\n", "uname -a\n", "clear\n", "exit\n").forEach { cmd ->
            Text(cmd.trim(), color = SchlenColors.Text, modifier = Modifier.selectable(true, role = Role.Button, onClick = { terminalHost.session.sendText(cmd) }).background(SchlenColors.PanelSoft).padding(8.dp).fillMaxWidth())
        }
        Text("主题编辑器", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleMedium)
        Text("字号 ${theme.fontSizeSp.toInt()}sp", color = SchlenColors.Text)
        Slider(value = theme.fontSizeSp, onValueChange = { v: Float -> TerminalThemeStore.update { it.copy(fontSizeSp = v) } }, valueRange = 10f..22f)
        Text("行距 ${theme.lineHeightSp.toInt()}sp", color = SchlenColors.Text)
        Slider(value = theme.lineHeightSp, onValueChange = { v: Float -> TerminalThemeStore.update { it.copy(lineHeightSp = v) } }, valueRange = 11f..26f)
        Text("边距 ${theme.paddingDp}dp", color = SchlenColors.Text)
        Slider(value = theme.paddingDp.toFloat(), onValueChange = { v: Float -> TerminalThemeStore.update { it.copy(paddingDp = v.toInt()) } }, valueRange = 0f..12f)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("闪烁光标", color = SchlenColors.Text, modifier = Modifier.weight(1f))
            Switch(theme.cursorBlinking, { v -> TerminalThemeStore.update { it.copy(cursorBlinking = v) } })
        }
        Text("字体：${theme.fontFamily.name}", color = SchlenColors.TextMuted)
        listOf(TerminalThemeSettings.FontChoice.REGULAR, TerminalThemeSettings.FontChoice.CONDENSED, TerminalThemeSettings.FontChoice.BOLD).forEach { choice ->
            Text(choice.name, color = if (theme.fontFamily == choice) SchlenColors.Secondary else SchlenColors.Text, modifier = Modifier.selectable(theme.fontFamily == choice, role = Role.RadioButton, onClick = { TerminalThemeStore.update { it.copy(fontFamily = choice) } }).padding(4.dp))
        }
        Text("光标：${theme.cursorShape.name}", color = SchlenColors.TextMuted)
        listOf(CursorShape.Block, CursorShape.Underline, CursorShape.Bar).forEach { shape ->
            Text(shape.name, color = if (theme.cursorShape == shape) SchlenColors.Secondary else SchlenColors.Text, modifier = Modifier.selectable(theme.cursorShape == shape, role = Role.RadioButton, onClick = { TerminalThemeStore.update { it.copy(cursorShape = shape) } }).padding(4.dp))
        }
        Text("ANSI 调色板", color = SchlenColors.Secondary, style = MaterialTheme.typography.titleSmall)
        androidx.compose.foundation.lazy.grid.LazyVerticalGrid(
            columns = androidx.compose.foundation.lazy.grid.GridCells.Fixed(8),
            modifier = Modifier.fillMaxWidth().height(80.dp),
        ) {
            items(theme.palette.size) { index ->
                Box(
                    Modifier
                        .padding(2.dp)
                        .background(Color(theme.palette[index]))
                        .border(1.dp, SchlenColors.Line)
                        .selectable(false, role = Role.Button, onClick = {
                            TerminalThemeStore.update { current ->
                                val next = TerminalThemeSettings.PALETTE_PRESETS[(index + 1) % TerminalThemeSettings.PALETTE_PRESETS.size]
                                current.copy(palette = current.palette.toMutableList().also { it[index] = next })
                            }
                        }),
                )
            }
        }
        Text("粘滞键", color = SchlenColors.Text)
        Switch(checked = theme.stickyModifiers, onCheckedChange = { v -> TerminalThemeStore.update { it.copy(stickyModifiers = v) } })
        Text("F 键显示 ${theme.visibleFunctionKeys}", color = SchlenColors.Text)
        Slider(
            value = theme.visibleFunctionKeys.toFloat(),
            onValueChange = { v -> TerminalThemeStore.update { it.copy(visibleFunctionKeys = v.toInt().coerceIn(0, 12)) } },
            valueRange = 0f..12f,
            steps = 11,
        )
        Text("关闭（音量-）", color = SchlenColors.Secondary, modifier = Modifier.selectable(true, role = Role.Button, onClick = onClose).padding(8.dp))
    }
}

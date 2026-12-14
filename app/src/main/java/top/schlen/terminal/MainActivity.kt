package top.schlen.terminal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.google.vtfx.compose.Terminal
import top.schlen.terminal.ipc.RuntimeSnapshotMeta
import top.schlen.terminal.terminal.TerminalSessionHost

@OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val runtime = RuntimeConnection.get(this)
        val terminalHost = TerminalSessionHost(this) { bytes -> runtime.sendPtyInput(bytes) }
        runtime.addOutputListener { batch -> terminalHost.feed(batch.bytes) }
        runtime.bind()
        terminalHost.resize(80, 24)
        runtime.resizePty(80, 24)
        setContent {
            SchlenTerminalTheme(darkTheme = true) {
                val sizeClass = calculateWindowSizeClass(activity = this@MainActivity)
                val connectionState by runtime.state.collectAsState()
                val snapshot by runtime.snapshot.collectAsState()
                SchlenApp(
                    widthSizeClass = sizeClass.widthSizeClass,
                    connectionState = connectionState,
                    snapshot = snapshot,
                    terminalHost = terminalHost,
                    onRefresh = { runtime.refresh() },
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
    PageDef("权限", "文件、Shizuku 与特殊目录能力"),
    PageDef("设置", "本地自用与内测相关设置"),
)

@Composable
private fun SchlenApp(
    widthSizeClass: WindowWidthSizeClass,
    connectionState: RuntimeConnectionState,
    snapshot: RuntimeSnapshotMeta?,
    terminalHost: TerminalSessionHost,
    onRefresh: () -> Unit,
) {
    var selected by remember { mutableStateOf(pages.first()) }
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        if (widthSizeClass == WindowWidthSizeClass.Compact) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(padding)
                    .padding(16.dp),
            ) {
                Text("Schlen 终端", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                Text("首个里程碑 · 界面骨架与数据模型", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                RuntimeStatus(connectionState, snapshot, onRefresh, compact = true)
                PageSelector(selected.title, onSelect = { title -> selected = pages.first { it.title == title } })
                PageBody(selected, connectionState, snapshot, terminalHost)
            }
        } else {
            Row(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(padding)) {
                NavigationRail(containerColor = SchlenColors.Panel, contentColor = SchlenColors.Text) {
                    pages.forEach { page ->
                        NavigationRailItem(
                            selected = selected.title == page.title,
                            onClick = { selected = page },
                            icon = { Text("•") },
                            label = { Text(page.title) },
                        )
                    }
                }
                PageBody(selected, connectionState, snapshot, terminalHost)
            }
        }
    }
}

@Composable
private fun RuntimeStatus(
    state: RuntimeConnectionState,
    snapshot: RuntimeSnapshotMeta?,
    onRefresh: () -> Unit,
    compact: Boolean,
) {
    val label = when (state) {
        RuntimeConnectionState.Disconnected -> "Runtime：未连接"
        RuntimeConnectionState.Connecting -> "Runtime：连接中"
        RuntimeConnectionState.Connected -> "Runtime：已连接"
        is RuntimeConnectionState.Error -> "Runtime：错误 · ${state.message}"
    }
    val version = snapshot?.protocolVersion?.let { "${it.major}.${it.minor}.${it.patch}" } ?: "-"
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (compact) 8.dp else 12.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SchlenColors.Panel)
            .border(1.dp, SchlenColors.Line, RoundedCornerShape(12.dp))
            .selectable(selected = true, role = Role.Button, onClick = onRefresh)
            .padding(12.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = if (state is RuntimeConnectionState.Connected) SchlenColors.Secondary else SchlenColors.TextMuted)
            Text("IPC 协议：$version    实例：${snapshot?.instanceCount ?: 0}    会话：${snapshot?.sessionCount ?: 0}", color = SchlenColors.TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PageSelector(selected: String, onSelect: (String) -> Unit) {
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 14.dp)
            .horizontalScroll(scrollState),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        pages.forEach { page ->
            val active = page.title == selected
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (active) SchlenColors.PanelSoft else SchlenColors.Panel)
                    .border(1.dp, if (active) SchlenColors.Primary else SchlenColors.Line, RoundedCornerShape(14.dp))
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(page.title) })
                    .padding(horizontal = 10.dp, vertical = 14.dp),
            ) {
                Text(
                    page.title,
                    color = if (active) SchlenColors.Secondary else SchlenColors.Text,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun PageBody(page: PageDef, connectionState: RuntimeConnectionState, snapshot: RuntimeSnapshotMeta?, terminalHost: TerminalSessionHost) {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 20.dp, vertical = 14.dp),
    ) {
        Text(page.title, style = MaterialTheme.typography.headlineSmall, color = SchlenColors.Text)
        Text(page.subtitle, style = MaterialTheme.typography.bodyMedium, color = SchlenColors.TextMuted)
        if (page.title == "终端") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SchlenColors.Panel)
                    .border(1.dp, SchlenColors.Line, RoundedCornerShape(16.dp)),
            ) {
                Terminal(session = terminalHost.session, modifier = Modifier.fillMaxSize())
            }
            return
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(SchlenColors.Panel)
                .border(1.dp, SchlenColors.Line, RoundedCornerShape(16.dp))
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("状态：${when (connectionState) { RuntimeConnectionState.Connected -> "Runtime 已联通"; RuntimeConnectionState.Connecting -> "Runtime 连接中"; RuntimeConnectionState.Disconnected -> "Runtime 未连接"; is RuntimeConnectionState.Error -> "Runtime 错误" }}", color = SchlenColors.Secondary)
                if (snapshot != null) {
                    Text("协议 ${snapshot.protocolVersion.major}.${snapshot.protocolVersion.minor}.${snapshot.protocolVersion.patch} · 状态版本 ${snapshot.stateVersion}", color = SchlenColors.Text)
                }
                Text("本里程碑提供界面骨架、数据模型、IPC 接口和 RuntimeService stub。", color = SchlenColors.Text)
                Text("PRoot、PTY、Shizuku、插件执行、快照和 WorkBuddy 网关尚未接入。", color = SchlenColors.TextMuted)
            }
        }
    }
}

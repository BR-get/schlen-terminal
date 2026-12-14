package top.schlen.terminal

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.WindowWidthSizeClass
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.vtfx.compose.Terminal
import com.google.vtfx.compose.TerminalFont
import com.google.vtfx.compose.TerminalStyle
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
        terminalHost.resize(132, 40)
        runtime.resizePty(132, 40)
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
    var selected by remember { mutableStateOf(pages[1]) }

    Row(Modifier.fillMaxSize().background(SchlenColors.Night)) {
        Sidebar(
            selected = selected.title,
            onSelect = { title -> selected = pages.first { it.title == title } },
            compact = widthSizeClass == WindowWidthSizeClass.Compact,
        )
        Column(
            Modifier
                .fillMaxSize()
                .background(SchlenColors.Night)
                .padding(start = 12.dp, end = 12.dp, top = 42.dp, bottom = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(R.drawable.martian_mono_logo),
                    contentDescription = null,
                    modifier = Modifier.padding(end = 10.dp).width(28.dp),
                )
                Column {
                    Text("Schlen 终端", style = MaterialTheme.typography.titleLarge, color = SchlenColors.Secondary)
                    Text("首个里程碑 · Runtime 联通与真实 PTY", style = MaterialTheme.typography.bodySmall, color = SchlenColors.TextMuted)
                }
            }
            RuntimeStatus(connectionState, snapshot, onRefresh)
            PageBody(selected, connectionState, snapshot, terminalHost)
        }
    }
}

@Composable
private fun Sidebar(selected: String, onSelect: (String) -> Unit, compact: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxHeight()
            .width(if (compact) 76.dp else 170.dp)
            .background(SchlenColors.Panel)
            .border(1.dp, SchlenColors.Line),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        pages.forEach { page ->
            val active = page.title == selected
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (active) SchlenColors.PanelSoft else SchlenColors.Panel)
                    .selectable(selected = active, role = Role.Tab, onClick = { onSelect(page.title) })
                    .padding(horizontal = if (compact) 6.dp else 14.dp, vertical = 12.dp),
            ) {
                Text(
                    page.title,
                    color = if (active) SchlenColors.Secondary else SchlenColors.Text,
                    fontSize = if (compact) 11.sp else 14.sp,
                )
            }
        }
    }
}

@Composable
private fun RuntimeStatus(
    state: RuntimeConnectionState,
    snapshot: RuntimeSnapshotMeta?,
    onRefresh: () -> Unit,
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
            .padding(top = 10.dp)
            .background(SchlenColors.Panel)
            .border(1.dp, SchlenColors.Line)
            .selectable(selected = true, role = Role.Button, onClick = onRefresh)
            .padding(10.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label, color = if (state is RuntimeConnectionState.Connected) SchlenColors.Secondary else SchlenColors.TextMuted)
            Text("IPC 协议：$version    实例：${snapshot?.instanceCount ?: 0}    会话：${snapshot?.sessionCount ?: 0}", color = SchlenColors.TextMuted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun PageBody(page: PageDef, connectionState: RuntimeConnectionState, snapshot: RuntimeSnapshotMeta?, terminalHost: TerminalSessionHost) {
    Column(Modifier.fillMaxSize().padding(top = 10.dp)) {
        Text(page.title, style = MaterialTheme.typography.headlineSmall, color = SchlenColors.Text)
        Text(page.subtitle, style = MaterialTheme.typography.bodyMedium, color = SchlenColors.TextMuted)
        if (page.title == "终端") {
            val style = TerminalStyle(
                colors = com.google.vtfx.compose.TerminalColors.Dark,
                font = TerminalFont.Resources(
                    regular = R.font.martian_mono_regular,
                    bold = R.font.martian_mono_bold,
                ),
                fontSize = 13.sp,
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 8.dp)
                    .background(SchlenColors.Night)
                    .border(1.dp, SchlenColors.Line),
            ) {
                Terminal(session = terminalHost.session, modifier = Modifier.fillMaxSize(), style = style)
            }
            return
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
                .background(SchlenColors.Panel)
                .border(1.dp, SchlenColors.Line)
                .padding(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("状态：${when (connectionState) { RuntimeConnectionState.Connected -> "Runtime 已联通"; RuntimeConnectionState.Connecting -> "Runtime 连接中"; RuntimeConnectionState.Disconnected -> "Runtime 未连接"; is RuntimeConnectionState.Error -> "Runtime 错误" }}", color = SchlenColors.Secondary)
                if (snapshot != null) Text("协议 ${snapshot.protocolVersion.major}.${snapshot.protocolVersion.minor}.${snapshot.protocolVersion.patch} · 状态版本 ${snapshot.stateVersion}", color = SchlenColors.Text)
                Text("本里程碑提供界面骨架、数据模型、IPC 接口、PTY shell 与容器准备。", color = SchlenColors.Text)
                Text("Shizuku、插件执行、快照和 WorkBuddy 网关尚未接入。", color = SchlenColors.TextMuted)
            }
        }
    }
}

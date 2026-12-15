// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding

import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class KeyDef(
    val label: String,
    val data: String = "",
    val weight: Float = 1f,
    val modifier: Boolean = false,
    val fnLabel: String? = null,
    val fnData: String? = null,
)

private val modifierLabels = setOf("Ctrl", "Alt", "Shift", "Caps", "Fn")

private fun fnKey(index: Int): String = when (index) {
    1 -> "\u001bOP"; 2 -> "\u001bOQ"; 3 -> "\u001bOR"; 4 -> "\u001bOS"
    5 -> "\u001b[15~"; 6 -> "\u001b[17~"; 7 -> "\u001b[18~"; 8 -> "\u001b[19~"
    9 -> "\u001b[20~"; 10 -> "\u001b[21~"; 11 -> "\u001b[23~"; 12 -> "\u001b[24~"
    else -> ""
}

private fun functionLabel(i: Int): String = when (i) {
    1 -> "F5"; 2 -> "F6"; 3 -> "F7"; 4 -> "F8"
    5 -> "F9"; 6 -> "F10"; 7 -> "F11"; 8 -> "F12"
    else -> "F${i + 4}"
}

@Composable
fun TerminalKeyboardBar(
    terminalState: com.google.vtfx.compose.TerminalState,
    settings: TerminalThemeSettings,
    onInput: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var held by remember { mutableStateOf(setOf<String>()) }
    val context = LocalContext.current

    val fCount = settings.visibleFunctionKeys.coerceIn(0, 12)
    val functionKeys = (1..fCount).map { i ->
        KeyDef("F$i", fnKey(i), fnLabel = functionLabel(i), fnData = fnKey(i + 4))
    }

    val rows = listOf(
        listOf(
            KeyDef("Esc", "\u001b"),
            KeyDef("粘滞", modifier = true, fnLabel = "关", fnData = ""),
        ) + functionKeys,
        listOf(
            KeyDef("`", "`", fnLabel = "~", fnData = "~"),
            KeyDef("1", "1", fnLabel = "F9", fnData = fnKey(9)),
            KeyDef("2", "2", fnLabel = "F10", fnData = fnKey(10)),
            KeyDef("3", "3", fnLabel = "F11", fnData = fnKey(11)),
            KeyDef("4", "4", fnLabel = "F12", fnData = fnKey(12)),
            KeyDef("5", "5"), KeyDef("6", "6"), KeyDef("7", "7"), KeyDef("8", "8"),
            KeyDef("9", "9"), KeyDef("0", "0"), KeyDef("-", "-"), KeyDef("=", "="),
            KeyDef("⌫", "\u007f", fnLabel = "Ins", fnData = "\u001b[2~"),
            KeyDef("Del", "\u001b[3~"),
        ),
        listOf(
            KeyDef("Tab", "\t", weight = 1.4f), KeyDef("Q", "q"), KeyDef("W", "w"), KeyDef("E", "e"),
            KeyDef("R", "r"), KeyDef("T", "t"), KeyDef("Y", "y"), KeyDef("U", "u"), KeyDef("I", "i"),
            KeyDef("O", "o"), KeyDef("P", "p"), KeyDef("[", "["), KeyDef("]", "]"), KeyDef("\\", "\\"),
        ),
        listOf(
            KeyDef("Caps", modifier = true, weight = 1.3f), KeyDef("A", "a"), KeyDef("S", "s"), KeyDef("D", "d"),
            KeyDef("F", "f"), KeyDef("G", "g"), KeyDef("H", "h"), KeyDef("J", "j"), KeyDef("K", "k"),
            KeyDef("L", "l"), KeyDef(";", ";"), KeyDef("'", "'"), KeyDef("Enter", "\n", weight = 1.7f),
        ),
        listOf(
            KeyDef("Shift", modifier = true, weight = 1.7f), KeyDef("Z", "z"), KeyDef("X", "x"), KeyDef("C", "c"),
            KeyDef("V", "v"), KeyDef("B", "b"), KeyDef("N", "n"), KeyDef("M", "m"), KeyDef(",", ","),
            KeyDef(".", "."), KeyDef("/", "/"), KeyDef("Shift", modifier = true, weight = 1.7f),
        ),
        listOf(
            KeyDef("C", modifier = true), KeyDef("A", modifier = true), KeyDef("S", modifier = true),
            KeyDef("Fn", modifier = true), KeyDef("Space", " ", weight = 3.2f),
            KeyDef("←", "\u001b[D", fnLabel = "Home", fnData = "\u001b[H"),
            KeyDef("↓", "\u001b[B", fnLabel = "PgDn", fnData = "\u001b[6~"),
            KeyDef("↑", "\u001b[A", fnLabel = "PgUp", fnData = "\u001b[5~"),
            KeyDef("→", "\u001b[C", fnLabel = "End", fnData = "\u001b[F"),
            KeyDef("IME", "", weight = 1f),
        ),
    )

    fun toggleHold(label: String) {
        held = if (label in held) held - label else held + label
    }

    fun ctrlByte(label: String): String? {
        if (label.length != 1) return null
        val c = label[0].uppercaseChar()
        if (c !in 'A'..'Z') return null
        return (c.code - 'A'.code + 1).toChar().toString()
    }

    fun press(key: KeyDef) {
        if (key.label == "IME") {
            terminalState.showKeyboard()
            val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
            imm?.toggleSoftInput(
                android.view.inputmethod.InputMethodManager.SHOW_FORCED,
                android.view.inputmethod.InputMethodManager.HIDE_IMPLICIT_ONLY,
            )
            return
        }
        if (key.modifier || key.label in modifierLabels) {
            toggleHold(key.label)
            return
        }
        val useFn = "Fn" in held
        val data = if (useFn && key.fnData != null) key.fnData else key.data
        val labelForCtrl = if (useFn && key.fnLabel != null) key.fnLabel else key.label
        val out = buildString {
            if ("Ctrl" in held) ctrlByte(labelForCtrl)?.let { append(it) }
            if ("Alt" in held) append("\u001b")
            if (!data.isNullOrEmpty()) append(data)
        }
        if (out.isNotEmpty()) onInput(out)
        if (!settings.stickyModifiers) held = emptySet()
    }

    Column(
        modifier
            .fillMaxWidth()
            .background(SchlenColors.Panel)
            .border(1.dp, SchlenColors.Line)
            .padding(horizontal = 3.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                row.forEach { key ->
                    val active = key.label in held
                    val stickyOn = key.label == "粘滞" && settings.stickyModifiers
                    val label = if (key.label == "粘滞") {
                        if (settings.stickyModifiers) "粘滞:开" else "粘滞:关"
                    } else if ("Fn" in held && key.fnLabel != null) {
                        key.fnLabel
                    } else {
                        key.label
                    }
                    KeyButton(label, active || stickyOn, key.weight, { press(key) })
                }
            }
        }
    }
}

@Composable
private fun RowScope.KeyButton(label: String, active: Boolean, weight: Float, onClick: () -> Unit) {
    Box(
        Modifier
            .weight(weight)
            .height(26.dp)
            .background(if (active) SchlenColors.Primary else SchlenColors.Night)
            .border(1.dp, if (active) SchlenColors.Secondary else SchlenColors.Line)
            .selectable(active, role = Role.Button, onClick = onClick)
            .padding(horizontal = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = Color.White, fontSize = 10.sp, fontFamily = FontFamily.Monospace, maxLines = 1)
    }
}

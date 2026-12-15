// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import android.graphics.Color
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.vtfx.core.CursorShape

data class TerminalThemeSettings(
    val fontSizeSp: Float = 13f,
    val lineHeightSp: Float = 15f,
    val fontFamily: FontChoice = FontChoice.REGULAR,
    val cursorShape: CursorShape = CursorShape.Block,
    val cursorBlinking: Boolean = true,
    val stickyModifiers: Boolean = false,
    val visibleFunctionKeys: Int = 4,
    val paddingDp: Int = 2,
    val foreground: Int = Color.parseColor("#E5E5E5"),
    val background: Int = Color.parseColor("#000000"),
    val cursor: Int = Color.parseColor("#38BDF8"),
    val palette: List<Int> = DEFAULT_PALETTE,
) {
    enum class FontChoice { REGULAR, CONDENSED, BOLD }

    companion object {
        val DEFAULT_PALETTE = listOf(
            "#000000", "#CD0000", "#00CD00", "#CDCD00",
            "#0000EE", "#CD00CD", "#00CDCD", "#E5E5E5",
            "#7F7F7F", "#FF0000", "#00FF00", "#FFFF00",
            "#5C5CFF", "#FF00FF", "#00FFFF", "#FFFFFF",
        ).map(Color::parseColor)

        val PALETTE_PRESETS = listOf(
            "#000000", "#7F7F7F", "#E5E5E5", "#FFFFFF",
            "#CD0000", "#FF0000", "#00CD00", "#00FF00",
            "#0000EE", "#5C5CFF", "#CD00CD", "#FF00FF",
            "#00CDCD", "#00FFFF", "#CDCD00", "#FFFF00",
            "#0B1220", "#121C2D", "#0088CC", "#38BDF8",
            "#C792EA", "#7FDBCA", "#F78C6C", "#FFCB6B",
        ).map(Color::parseColor)
    }
}

object TerminalThemeStore {
    var current by mutableStateOf(TerminalThemeSettings())
        private set

    fun update(transform: (TerminalThemeSettings) -> TerminalThemeSettings) {
        current = transform(current)
    }
}

object CommandHighlighter {
    data class Span(val start: Int, val end: Int, val color: Int)

    private val knownCommands = setOf(
        "ls", "cd", "pwd", "cat", "echo", "clear", "help", "exit", "apk", "adb",
        "git", "python", "python3", "sh", "bash", "vim", "nano", "grep", "find",
        "ps", "top", "kill", "mkdir", "rm", "cp", "mv", "curl", "wget",
    )
    private val commandColor = Color.parseColor("#38BDF8")
    private val flagColor = Color.parseColor("#C792EA")
    private val pathColor = Color.parseColor("#7FDBCA")

    fun highlight(text: String): List<Span> {
        val spans = mutableListOf<Span>()
        val tokenRegex = Regex("""("[^"]*"|'[^']*'|\S+)""")
        var first = true
        for (match in tokenRegex.findAll(text)) {
            val token = match.value
            val start = match.range.first
            val end = match.range.last + 1
            when {
                first && token in knownCommands -> spans += Span(start, end, commandColor)
                token.startsWith("-") -> spans += Span(start, end, flagColor)
                token.contains("/") || token.startsWith("~") -> spans += Span(start, end, pathColor)
            }
            if (token.isNotBlank()) first = false
        }
        return spans
    }
}

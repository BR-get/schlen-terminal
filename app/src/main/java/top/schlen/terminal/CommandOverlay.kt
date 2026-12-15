// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun CommandOverlay(text: String, settings: TerminalThemeSettings, modifier: Modifier = Modifier) {
    if (text.isEmpty()) return
    val annotated = buildAnnotatedString {
        var cursor = 0
        for (span in CommandHighlighter.highlight(text).sortedBy { it.start }) {
            if (span.start > cursor) append(text.substring(cursor, span.start))
            withStyle(SpanStyle(color = Color(span.color))) {
                append(text.substring(span.start, span.end))
            }
            cursor = span.end
        }
        if (cursor < text.length) append(text.substring(cursor))
    }
    Box(modifier.background(Color(0x99000000)).padding(horizontal = 4.dp, vertical = 2.dp)) {
        Text(
            annotated,
            color = Color(settings.foreground),
            fontFamily = FontFamily.Monospace,
            fontSize = settings.fontSizeSp.sp,
        )
    }
}

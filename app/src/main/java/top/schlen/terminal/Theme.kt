// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object SchlenColors {
    val Night = Color(0xFF0B1220)
    val Panel = Color(0xFF121C2D)
    val PanelSoft = Color(0xFF1B2940)
    val Primary = Color(0xFF0088CC)
    val Secondary = Color(0xFF38BDF8)
    val Text = Color(0xFFE6EDF3)
    val TextMuted = Color(0xFF9FB0C3)
    val Line = Color(0xFF26364D)
    val Paper = Color(0xFFF7F3EA)
    val Ink = Color(0xFF1F2937)
}

private val DarkColors = darkColorScheme(
    primary = SchlenColors.Primary,
    onPrimary = Color.White,
    secondary = SchlenColors.Secondary,
    onSecondary = SchlenColors.Night,
    background = SchlenColors.Night,
    onBackground = SchlenColors.Text,
    surface = SchlenColors.Panel,
    onSurface = SchlenColors.Text,
    surfaceVariant = SchlenColors.PanelSoft,
    onSurfaceVariant = SchlenColors.TextMuted,
    outline = SchlenColors.Line,
)

private val LightColors = lightColorScheme(
    primary = SchlenColors.Primary,
    onPrimary = Color.White,
    secondary = SchlenColors.Secondary,
    onSecondary = SchlenColors.Night,
    background = SchlenColors.Paper,
    onBackground = SchlenColors.Ink,
    surface = Color.White,
    onSurface = SchlenColors.Ink,
    surfaceVariant = SchlenColors.Paper,
    onSurfaceVariant = Color(0xFF5B6675),
    outline = SchlenColors.Line,
)

@Composable
fun SchlenTerminalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}

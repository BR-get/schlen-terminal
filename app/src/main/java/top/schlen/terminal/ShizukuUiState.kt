// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object ShizukuUiState {
    var enabled by mutableStateOf(false)
        private set

    fun setBridgeEnabled(value: Boolean) {
        enabled = value
    }
}

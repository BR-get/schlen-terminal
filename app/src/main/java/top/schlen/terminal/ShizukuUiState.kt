// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import top.schlen.terminal.shizuku.ShizukuAvailability
import top.schlen.terminal.shizuku.ShizukuBridge
import top.schlen.terminal.shizuku.ShizukuEnvironment

object ShizukuUiState {
    private const val PREFS = "schlen_shizuku"
    private const val KEY_ENABLED = "enabled"
    private val mainHandler = Handler(Looper.getMainLooper())

    var enabled by mutableStateOf(false)
        private set

    var environment by mutableStateOf(ShizukuEnvironment())
        private set

    var statusText by mutableStateOf("Shizuku 桥接已关闭")
        private set

    var testOutput by mutableStateOf("")
        private set

    fun restore(context: Context) {
        val appContext = context.applicationContext
        enabled = appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ENABLED, false)
        if (enabled) refresh(appContext) else statusText = "Shizuku 桥接已关闭"
    }

    fun setBridgeEnabled(context: Context, value: Boolean) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ENABLED, value).apply()
        enabled = value
        if (!value) {
            environment = ShizukuEnvironment()
            statusText = "Shizuku 桥接已关闭"
            testOutput = ""
            return
        }
        refresh(appContext)
        if (environment.availability == ShizukuAvailability.AWAITING_AUTHORIZATION) {
            val requested = ShizukuBridge.requestPermission()
            statusText = if (requested) "已请求 Shizuku 授权，请在弹窗中允许" else "请求 Shizuku 授权失败"
        } else if (environment.availability == ShizukuAvailability.AUTHORIZED) {
            statusText = describe(environment)
        }
    }

    fun refresh(context: Context) {
        val appContext = context.applicationContext
        if (!enabled) {
            environment = ShizukuEnvironment()
            statusText = "Shizuku 桥接已关闭"
            return
        }
        val next = ShizukuBridge.inspect(appContext)
        environment = next
        statusText = describe(next)
    }

    fun refreshIfEnabled(context: Context) {
        if (enabled) refresh(context)
    }

    fun onPermissionResult(context: Context, requestCode: Int, grantResult: Int) {
        if (requestCode != ShizukuBridge.REQUEST_CODE) return
        refresh(context.applicationContext)
        if (environment.availability != ShizukuAvailability.AUTHORIZED) {
            statusText = if (grantResult == 0) {
                "Shizuku 授权已允许，请刷新状态"
            } else {
                "Shizuku 授权被拒绝"
            }
        }
    }

    fun runShellTest(context: Context) {
        if (!enabled) {
            testOutput = "请先开启 Shizuku 桥接"
            return
        }
        if (environment.availability != ShizukuAvailability.AUTHORIZED) {
            testOutput = "Shizuku 尚未授权（${statusText}）"
            return
        }
        val appContext = context.applicationContext
        testOutput = "正在通过 Shizuku 执行：id; getprop ro.product.model"
        Thread({
            val result = ShizukuBridge.runShell("id; getprop ro.product.model; getprop ro.build.version.release")
            mainHandler.post {
                testOutput = buildString {
                    append("Shizuku shell exit=").append(result.exitCode)
                    if (result.output.isNotBlank()) append('\n').append(result.output)
                    if (!result.error.isNullOrBlank()) append("\nerr: ").append(result.error)
                }
                refresh(appContext)
            }
        }, "SchlenShizukuTest").start()
    }

    private fun describe(env: ShizukuEnvironment): String = when (env.availability) {
        ShizukuAvailability.AWAITING_INSTALL -> "未检测到 Shizuku App"
        ShizukuAvailability.UNAVAILABLE -> "Shizuku 服务未运行（请启动 Shizuku）"
        ShizukuAvailability.AWAITING_AUTHORIZATION -> "等待 Shizuku 授权"
        ShizukuAvailability.AUTHORIZED -> "已授权 · uid=${env.uid ?: "?"} · API ${env.apiVersion ?: "?"}"
        ShizukuAvailability.ERROR -> "Shizuku 状态异常"
        ShizukuAvailability.UNKNOWN -> "Shizuku 状态未知"
    }
}

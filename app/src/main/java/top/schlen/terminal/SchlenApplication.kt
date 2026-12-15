// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import android.app.Application
import android.os.Process

class SchlenApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val processName = getCurrentProcessName()
        if (processName?.endsWith(":runtime") == true) {
            RuntimeGraph.initRuntimeProcess(this)
        } else {
            RuntimeGraph.initMainProcess(this)
        }
    }

    private fun getCurrentProcessName(): String? {
        val pid = Process.myPid()
        val manager = getSystemService(ACTIVITY_SERVICE) as android.app.ActivityManager
        return manager.runningAppProcesses?.firstOrNull { it.pid == pid }?.processName
    }
}

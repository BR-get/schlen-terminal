// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal.runtime

import android.app.Service
import android.content.Intent
import android.os.IBinder

class RuntimeService : Service() {
    private lateinit var delegate: RuntimeServiceDelegate

    override fun onCreate() {
        super.onCreate()
        delegate = RuntimeServiceDelegate(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int =
        delegate.onStartCommand(intent, flags, startId)

    override fun onBind(intent: Intent?): IBinder = delegate.onBind(intent)

    override fun onDestroy() {
        delegate.onDestroy()
        super.onDestroy()
    }
}

package top.schlen.terminal.terminal

import android.content.Context
import com.google.vtfx.gate.HostConnection
import com.google.vtfx.gate.android.AndroidClipboard
import com.google.vtfx.gate.android.AndroidUrlOpener
import com.google.vtfx.session.TerminalSession

class TerminalSessionHost(context: Context, private val onRuntimeInput: ((ByteArray) -> Unit)? = null) {
    private val appContext = context.applicationContext

    val session: TerminalSession = TerminalSession(
        connection = HostConnection { bytes -> onRuntimeInput?.invoke(bytes) ?: onHostInput?.invoke(bytes) },
        columns = 132,
        rows = 40,
        clipboard = AndroidClipboard(appContext),
        urlOpener = AndroidUrlOpener(appContext),
    )

    var onHostInput: ((ByteArray) -> Unit)? = null

    fun feed(output: ByteArray) = session.feed(output)

    fun resize(columns: Int, rows: Int) = session.resize(columns, rows)
}

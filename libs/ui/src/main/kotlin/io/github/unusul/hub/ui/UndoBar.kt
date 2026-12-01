package io.github.unusul.hub.ui

import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Button
import android.widget.TextView

/**
 * «Eliminata · Annulla» bar: the action is committed after a few seconds unless the user taps
 * Annulla. A new message commits the pending one first; [commitNow] (e.g. in onPause) too.
 * [bar] contains a TextView [message] and a Button [undo].
 */
class UndoBar(private val bar: View, private val message: TextView, undo: Button) {

    private val handler = Handler(Looper.getMainLooper())
    private var pendingCommit: (() -> Unit)? = null
    private var pendingUndo: (() -> Unit)? = null
    private val timeout = Runnable { commitNow() }

    init {
        undo.setOnClickListener { undoNow() }
    }

    fun show(text: String, onUndo: () -> Unit, onCommit: () -> Unit) {
        commitNow()
        pendingUndo = onUndo
        pendingCommit = onCommit
        message.text = text
        bar.visibility = View.VISIBLE
        handler.postDelayed(timeout, TIMEOUT_MS)
    }

    fun commitNow() {
        val commit = pendingCommit
        clear()
        commit?.invoke()
    }

    private fun undoNow() {
        val undo = pendingUndo
        clear()
        undo?.invoke()
    }

    private fun clear() {
        handler.removeCallbacks(timeout)
        pendingCommit = null
        pendingUndo = null
        bar.visibility = View.GONE
    }

    private companion object {
        const val TIMEOUT_MS = 4_000L
    }
}

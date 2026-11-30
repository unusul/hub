package io.github.unusul.hub.ui

import android.view.View
import android.view.WindowInsets

/** Edge-to-edge helpers: since Android 15 apps draw under the status and navigation bars. */
object SystemBars {

    /** Keeps [root]'s own padding and adds the system bars (and display cutout) on every side. */
    fun padContent(root: View) {
        val base = intArrayOf(root.paddingLeft, root.paddingTop, root.paddingRight, root.paddingBottom)
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            view.setPadding(base[0] + bars.left, base[1] + bars.top, base[2] + bars.right, base[3] + bars.bottom)
            insets
        }
        root.requestApplyInsets()
    }
}

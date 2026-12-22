package io.github.twinportgames.sisyphus.core

import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsController

/**
 * Full screen with no status or navigation bar; a swipe from the edge shows them for a moment (user, 22 Dec: "make it
 * full screen so the navigation bar isn't at the bottom"). Used on the launcher screens, the game and the companion.
 */
object Immersive {
    fun apply(w: Window?) {
        val c = w?.insetsController ?: return
        c.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        c.hide(WindowInsets.Type.systemBars())
    }
}

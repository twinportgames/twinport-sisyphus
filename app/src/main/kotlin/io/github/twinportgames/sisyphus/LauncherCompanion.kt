package io.github.twinportgames.sisyphus

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.KeyEvent
import io.github.twinportgames.sisyphus.core.BoulderView
import io.github.twinportgames.sisyphus.core.CompanionPresentation
import io.github.twinportgames.sisyphus.core.PaperGrid
import io.github.twinportgames.sisyphus.core.Prefs

/**
 * Shows the boulder (ADR 0017) on the second display while a launcher screen is in front. The controller keeps driving
 * the launcher: keys that reach the companion window are handed back to [activity].
 */
class LauncherCompanion(private val activity: Activity) {
    private val dm by lazy { activity.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager } // not before onCreate
    private var shown: CompanionPresentation? = null

    private val listener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refresh()
        override fun onDisplayRemoved(displayId: Int) = refresh()
        override fun onDisplayChanged(displayId: Int) {}
    }

    fun onResume() { dm.registerDisplayListener(listener, null); refresh() }

    fun onPause() { dm.unregisterDisplayListener(listener); dismiss() }

    /** The same choice as the game's companion (PlayActivity): the first presentation display that is not the main one. */
    private fun target(): Display? = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
        .firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }

    private fun refresh() {
        val d = target()
        if (d == null) { dismiss(); return }
        if (shown?.display?.displayId == d.displayId) return
        dismiss()
        val p = CompanionPresentation(activity, d, onKey = { activity.dispatchKeyEvent(it) })
        val density = p.context.resources.displayMetrics.density
        val view = BoulderView(p.context, Prefs(activity)).apply {
            val pitch = Math.round(40 * density)
            background = PaperGrid(pitch, 0, 0, maxOf(1, Math.round(density / 2)))
        }
        p.setContentView(view)
        try { p.show(); shown = p; boulder = view } catch (_: Exception) { shown = null }
    }

    private fun dismiss() { boulder?.push(false); boulder = null; shown?.dismiss(); shown = null }

    private var boulder: BoulderView? = null

    /** R1 or R2 held pushes the boulder; true when [e] was one of them. */
    fun onPushKey(e: KeyEvent): Boolean {
        if (e.keyCode != KeyEvent.KEYCODE_BUTTON_R1 && e.keyCode != KeyEvent.KEYCODE_BUTTON_R2) return false
        if (e.repeatCount == 0) boulder?.push(e.action == KeyEvent.ACTION_DOWN)
        return true
    }
}

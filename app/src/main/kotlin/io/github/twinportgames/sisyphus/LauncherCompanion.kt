package io.github.twinportgames.sisyphus

import android.app.Activity
import android.view.KeyEvent
import io.github.twinportgames.companionfocus.CompanionHost as CoverHost
import io.github.twinportgames.sisyphus.core.BoulderView
import io.github.twinportgames.sisyphus.core.PaperGrid
import io.github.twinportgames.sisyphus.core.Prefs

/**
 * The launcher's companion screen (the boulder) on the start screen and the gallery. The window, its lifetime and the
 * controller's focus come from the shared twinport-companion-focus module (ADR 0015): it covers the second display while
 * the screen is in front, hands any pad key that lands there to the activity, and takes focus back if it strays.
 */
class LauncherCompanion(activity: Activity) {
    private var boulder: BoulderView? = null

    // Lazy: the host asks for system services, which an Activity has only from onCreate; first used in onStart.
    val cover by lazy { CoverHost(activity, content = { p ->
        val density = p.context.resources.displayMetrics.density
        boulder?.push(false)
        BoulderView(p.context, Prefs(activity)).apply {
            val pitch = Math.round(40 * density)
            background = PaperGrid(pitch, 0, 0, maxOf(1, Math.round(density / 2)))
        }.also { boulder = it }
    }, onChanged = { showing -> if (!showing) { boulder?.push(false); boulder = null } }) }

    /** R1 or R2 held pushes the boulder; true when [e] was one of them. */
    fun onPushKey(e: KeyEvent): Boolean {
        if (e.keyCode != KeyEvent.KEYCODE_BUTTON_R1 && e.keyCode != KeyEvent.KEYCODE_BUTTON_R2) return false
        if (e.repeatCount == 0) boulder?.push(e.action == KeyEvent.ACTION_DOWN)
        return true
    }
}

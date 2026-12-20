package io.github.twinportgames.sisyphus.core

import android.content.Context

/** App-wide settings. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("sisyphus", Context.MODE_PRIVATE)

    init { sp.edit().remove("layout").apply() } // the Xbox/Nintendo setting is gone (ADR 0011 amendment)

    var fpsCounter: Boolean
        get() = sp.getBoolean("fps", false)
        set(v) { sp.edit().putBoolean("fps", v).apply() }

    /** How many times the launcher's boulder reached the flag. Kept only here (ADR 0017). */
    var summits: Int
        get() = sp.getInt("summits", 0)
        set(v) { sp.edit().putInt("summits", v).apply() }

    var touchControls: TouchControlsMode
        get() = TouchControlsMode.parse(sp.getString("touch_controls", null))
        set(v) { sp.edit().putString("touch_controls", v.name).apply() }
}

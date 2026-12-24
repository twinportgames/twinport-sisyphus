package io.github.twinportgames.sisyphus.core

import android.content.Context

/** App-wide settings. */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("sisyphus", Context.MODE_PRIVATE)

    // Old layout settings are dropped: the 18 Dec "layout" key and the ADR 0022 "button_layout" setting (user, 24 Dec:
    // keys are read as the system sends them, A accepts and B backs out on every pad).
    init { sp.edit().remove("layout").remove("button_layout").apply() }

    var fpsCounter: Boolean
        get() = sp.getBoolean("fps", false)
        set(v) { sp.edit().putBoolean("fps", v).apply() }

    /** How many times the launcher's boulder reached the flag. Kept only here (ADR 0017). */
    var summits: Int
        get() = sp.getInt("summits", 0)
        set(v) { sp.edit().putInt("summits", v).apply() }

    /** The boulder's heavy landing, each part switched on its own (user, 22 Dec: "Build it", all on and subtle). */
    var boulderShake: Boolean
        get() = sp.getBoolean("boulder_shake", true)
        set(v) { sp.edit().putBoolean("boulder_shake", v).apply() }
    var boulderImpact: Boolean
        get() = sp.getBoolean("boulder_impact", true)
        set(v) { sp.edit().putBoolean("boulder_impact", v).apply() }
    var boulderSound: Boolean
        get() = sp.getBoolean("boulder_sound", true)
        set(v) { sp.edit().putBoolean("boulder_sound", v).apply() }
    var boulderRumble: Boolean
        get() = sp.getBoolean("boulder_rumble", true)
        set(v) { sp.edit().putBoolean("boulder_rumble", v).apply() }

    var touchControls: TouchControlsMode
        get() = TouchControlsMode.parse(sp.getString("touch_controls", null))
        set(v) { sp.edit().putString("touch_controls", v.name).apply() }
}

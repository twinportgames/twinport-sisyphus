package io.github.twinportgames.sisyphus.core

import android.content.Context

/** Launcher-wide settings (ADR 0011). */
class Prefs(context: Context) {
    private val sp = context.getSharedPreferences("sisyphus", Context.MODE_PRIVATE)

    var layout: FaceLayout
        get() = try { FaceLayout.valueOf(sp.getString("layout", null) ?: "XBOX") } catch (e: Exception) { FaceLayout.XBOX }
        set(v) { sp.edit().putString("layout", v.name).apply() }

    var fpsCounter: Boolean
        get() = sp.getBoolean("fps", false)
        set(v) { sp.edit().putBoolean("fps", v).apply() }
}

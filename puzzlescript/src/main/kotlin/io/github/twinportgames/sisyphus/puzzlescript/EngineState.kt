package io.github.twinportgames.sisyphus.puzzlescript

import io.github.twinportgames.sisyphus.core.CompanionState
import org.json.JSONObject

/** Parses what [PuzzleScriptView.POLL_JS] reads from the engine. Only what the game itself shows. */
object EngineState {
    /** Returns null before the engine is ready. */
    fun parse(json: String?): CompanionState? {
        if (json == null || json == "null") return null
        return try {
            val o = JSONObject(json)
            CompanionState(
                inLevel = o.optBoolean("inLevel"),
                levelNumber = o.optInt("level"),
                background = o.optString("bg", "#000000"),
                foreground = o.optString("fg", "#ffffff"),
                pixelScale = o.optInt("scale", 4).coerceIn(2, 12),
                fps = o.optInt("fps"),
            )
        } catch (e: Exception) {
            null
        }
    }
}

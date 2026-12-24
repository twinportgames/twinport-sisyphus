package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.graphics.Bitmap
import android.view.KeyEvent
import android.view.View
import java.io.File

/** The undo and restart touch buttons every companion screen offers. */
enum class GameAction { UNDO, RESTART }

/** Attribution shown on the companion screen. */
data class GameInfo(val id: String, val title: String, val author: String, val owner: String?, val sourceUrl: String)

/**
 * What the companion screen may know about the running game (ADR 0012). [levelNumber] counts only
 * levels the player has reached. There is deliberately no total, level list or level name.
 */
data class CompanionState(
    val inLevel: Boolean,
    val levelNumber: Int,
    val background: String,
    val foreground: String,
    val pixelScale: Int,
    val fps: Int,
) {
    companion object {
        val EMPTY = CompanionState(false, 0, "#000000", "#ffffff", 4, 0)
    }
}

/** What a companion screen panel can ask of the running game and the app. */
interface CompanionHost {
    val game: GameInfo
    /** True on the roomy companion screen, false in the narrow single-screen drawer. */
    val wide: Boolean
    /** Lines of the controls reference, as the game maps its controls. */
    val controlsReference: List<String>
    fun perform(action: GameAction)
    /** Only used by companions that show the optional FPS counter. */
    fun setFpsEnabled(enabled: Boolean) {}
    /** Directory for this game's notebook (JSON and PNG layers). */
    fun notesDir(): File
    /** Captures the top screen as the game shows it, for the notebook's Snap button. Null on failure. */
    fun captureTopScreen(onResult: (Bitmap?) -> Unit) { onResult(null) }
    /** A notebook text note is being typed in [editor]. The companion window may take focus only for that. */
    fun setTextEditing(active: Boolean, editor: android.view.View? = null) {}
    /** The notebook's text tool is ready (true) or put away (false), before any note is typed. */
    fun setTextToolArmed(armed: Boolean) {}
}

/**
 * Content for the companion screen (or the single-screen drawer) of one game. Named after the
 * companion screen in GLOSSARY.md, not the glossary's "Companion" app.
 */
interface GameCompanion {
    fun createView(context: Context, host: CompanionHost): View
    fun onState(state: CompanionState)
    /** Called when the view is going away; flush anything unsaved. */
    fun onDestroy() {}
    /** The FPS counter was switched during the game (pause menu). */
    fun setFpsEnabled(enabled: Boolean) {}
    /** Called when the game activity pauses. */
    fun onPause() {}
    /** Shows or hides the touch Undo and Restart buttons (the touch-controls setting). The notebook stays. */
    fun setTouchButtonsVisible(visible: Boolean) {}
    /**
     * The game is paused (the pause menu is open). The companion dims its game panel and shows PAUSED, values still readable,
     * and ignores touch there; its own tools (the notebook) keep working (user, 22 Dec: "pause rule is for everything").
     */
    fun setPaused(paused: Boolean) {}
    /** True while a text note is being typed, so keyboard keys must not reach the game. */
    val isTextEditing: Boolean get() = false
}

/** Per-game companions keyed by game ID. Hand-picked games register here; others get [default]. */
object CompanionRegistry {
    private val perGame = mutableMapOf<String, () -> GameCompanion>()

    /** The generic companion factory. */
    var default: (() -> GameCompanion)? = null

    fun register(gameId: String, factory: () -> GameCompanion) {
        perGame[gameId.lowercase()] = factory
    }

    fun forGame(gameId: String): GameCompanion =
        (perGame[gameId.lowercase()] ?: default ?: error("No default companion registered"))()
}

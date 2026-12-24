package io.github.twinportgames.sisyphus.core

/** Entries of the in-app pause menu, in display order. */
// TOUCH_CONTROLS and FPS_COUNTER are the settings that matter during a game (user, 24 Dec: settings reachable from the
// in-game Back menu); the rest only affect the start screen.
enum class PauseItem { RESUME, RESTART, TOUCH_CONTROLS, FPS_COUNTER, BACK_TO_SHELF }

/** Selection state of the pause menu: D-pad moves wrap around. */
class PauseMenuModel {
    val items = PauseItem.entries
    var selected = 0
        private set

    fun reset() { selected = 0 }
    fun move(delta: Int) { selected = ((selected + delta) % items.size + items.size) % items.size }
    fun select(index: Int) { selected = index.coerceIn(0, items.size - 1) }
    val current get() = items[selected]
}

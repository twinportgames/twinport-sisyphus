package io.github.twinportgames.sisyphus.core

/**
 * The game keys currently held down. Every key-down the game saw needs a key-up, so when the game
 * window loses focus or pauses, [releaseAll] returns the keys to send key-up for and forgets them.
 */
class HeldKeys {
    private val held = linkedSetOf<Int>()

    /** True if the game should get a key-down: a new press, or an auto-repeat when [repeatable]. */
    fun down(key: Int, repeat: Boolean, repeatable: Boolean): Boolean = held.add(key) || (repeat && repeatable)

    /** True if [key] was held, so the game should get its key-up. */
    fun up(key: Int): Boolean = held.remove(key)

    fun isHeld(key: Int) = key in held

    /** Keys that need a key-up now. Empties the set. */
    fun releaseAll(): List<Int> = held.toList().also { held.clear() }
}

package io.github.twinportgames.sisyphus.core

import android.view.KeyEvent

/**
 * Xbox or Nintendo face-button layout (ADR 0022). Gameplay binds by position and never changes: the button that sends
 * `KEYCODE_BUTTON_A` (south on the Duo) is always the action. Menus bind by the printed label: the button labelled A
 * accepts and the one labelled B backs out, so in the Nintendo layout east accepts and south backs. Prompts show the
 * printed labels.
 *
 * AUTO keeps the 18 Dec behaviour (ADR 0011 amendment): the device's own keycodes, read as an Xbox pad. Our remap once
 * fought the Retroid's system A/B toggle, so AUTO does not guess until the ADR 0022 Duo check shows how that toggle
 * reports; NINTENDO is the user's explicit choice for a pad labelled the Nintendo way.
 */
enum class ButtonLayout(val label: String) {
    AUTO("Auto"), XBOX("Xbox"), NINTENDO("Nintendo");

    /** The layout actually used. */
    val resolved: ButtonLayout get() = if (this == AUTO) XBOX else this

    /** True when [keyCode] accepts in menus: the button printed A. */
    fun isAccept(keyCode: Int) = keyCode == if (resolved == NINTENDO) KeyEvent.KEYCODE_BUTTON_B else KeyEvent.KEYCODE_BUTTON_A

    /** True when [keyCode] backs out of menus: the button printed B. */
    fun isBack(keyCode: Int) = keyCode == if (resolved == NINTENDO) KeyEvent.KEYCODE_BUTTON_A else KeyEvent.KEYCODE_BUTTON_B

    /** The label printed on the button that sends [keyCode], for prompts; null for other keys. */
    fun labelFor(keyCode: Int): String? {
        val nintendo = resolved == NINTENDO
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> if (nintendo) "B" else "A" // south
            KeyEvent.KEYCODE_BUTTON_B -> if (nintendo) "A" else "B" // east
            KeyEvent.KEYCODE_BUTTON_X -> if (nintendo) "Y" else "X" // west
            KeyEvent.KEYCODE_BUTTON_Y -> if (nintendo) "X" else "Y" // north
            else -> null
        }
    }

    companion object {
        fun parse(s: String?) = entries.firstOrNull { it.name == s } ?: AUTO

        /** The app-wide choice, set from [Prefs] by each screen on resume so views can read it without a context. */
        @Volatile var current: ButtonLayout = AUTO
    }
}

package io.github.twinportgames.sisyphus.core

import android.view.KeyEvent

/**
 * Xbox or Nintendo face-button layout (ADR 0022). Gameplay binds by position and never changes: the button that sends
 * `KEYCODE_BUTTON_A` (south on the Duo) is always the action. Menus bind by the printed label: the button labelled A
 * accepts and the one labelled B backs out, so in the Nintendo layout east accepts and south backs. Prompts show the
 * printed labels.
 *
 * AUTO goes by the connected pad ([detect]): the Retroid Pocket's built-in pad is printed the Nintendo way (user,
 * 22 Dec: "duo is nintendo style (x north, a east)"), as are Nintendo pads; anything else reads as Xbox. Keycodes are
 * used as the device reports them, with no remap of gameplay (the 18 Dec remap fought the Retroid's system toggle,
 * ADR 0011 amendment). How that toggle reports is still to be checked on the Duo (ADR 0022).
 */
enum class ButtonLayout(val label: String) {
    AUTO("Auto"), XBOX("Xbox"), NINTENDO("Nintendo");

    /** The layout actually used. */
    val resolved: ButtonLayout get() = if (this == AUTO) autoDetected else this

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

        /** What AUTO means right now, from [detect] over the connected pads; set by each screen on resume. */
        @Volatile var autoDetected: ButtonLayout = XBOX

        /** A connected gamepad: USB vendor and product id and its name. */
        data class Pad(val vendorId: Int, val productId: Int, val name: String)

        const val RETROID_VENDOR = 0x2022
        const val NINTENDO_VENDOR = 0x057E

        private fun isRetroid(p: Pad) = p.vendorId == RETROID_VENDOR || p.name.startsWith("Retroid", ignoreCase = true)

        /** The Nintendo- or Xbox-style reading of [pads]. An external pad wins over the handheld's own; unknown is Xbox. */
        fun detect(pads: List<Pad>): ButtonLayout {
            val external = pads.filterNot(::isRetroid)
            val pad = external.lastOrNull() ?: pads.lastOrNull() ?: return XBOX
            return if (isRetroid(pad) || pad.vendorId == NINTENDO_VENDOR) NINTENDO else XBOX
        }
    }
}

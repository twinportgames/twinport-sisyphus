package io.github.twinportgames.sisyphus.core

import android.view.KeyEvent

/** Where a face button sits on the pad. */
enum class Position { SOUTH, EAST, WEST, NORTH }

/**
 * Xbox or Nintendo face-button layout (ADR 0022). Gameplay binds by position: south is the action, east undo, north
 * restart, taken from the game's own controls read as an Xbox pad (user, 22 Dec: "take the original controls from the
 * game to be for xbox layout and adapt them to nintendo"). Menus bind by the printed label: the button printed A
 * accepts and the one printed B backs out. Prompts show the printed labels.
 *
 * Two things vary per pad, so both are worked out from the pad that sent each key ([Pad]):
 * - Which keycode each position sends. Most pads follow Android's positional convention (BUTTON_A is south). The
 *   Retroid Pocket's built-in pad sends the code of the printed label instead (BUTTON_A is the right button, printed
 *   A), checked on the Duo with getevent on 22 Dec; its Controller-style tile does not change the codes.
 * - Which label is printed at each position: [XBOX] (A south) or [NINTENDO] (A east). AUTO reads Retroid and Nintendo
 *   pads as Nintendo (user, 22 Dec: "duo is nintendo style (x north, a east)") and anything else as Xbox; the setting
 *   overrides that for every pad.
 */
enum class ButtonLayout(val label: String) {
    AUTO("Auto"), XBOX("Xbox"), NINTENDO("Nintendo");

    companion object {
        fun parse(s: String?) = entries.firstOrNull { it.name == s } ?: AUTO

        /** The app-wide setting, set from [Prefs] by each screen on resume so views can read it without a context. */
        @Volatile var current: ButtonLayout = AUTO

        /** The pad prompts describe and keys from no known pad are read as (see [primaryOf]); set by [Pads.refresh]. */
        @Volatile var primary: Pad? = null

        /** A connected gamepad: USB vendor and product id and its name. */
        data class Pad(val vendorId: Int, val productId: Int, val name: String) {
            val isRetroid get() = vendorId == RETROID_VENDOR || name.startsWith("Retroid", ignoreCase = true)

            /** True when the pad sends the keycode of the printed label rather than of the position. */
            val sendsLabelCodes get() = isRetroid
        }

        const val RETROID_VENDOR = 0x2022
        const val NINTENDO_VENDOR = 0x057E

        /** The pad that stands for all of [pads]: an external pad wins over the handheld's own; null when there is none. */
        fun primaryOf(pads: List<Pad>): Pad? = pads.lastOrNull { !it.isRetroid } ?: pads.lastOrNull()

        /** The printed layout of [pad] under [setting]: XBOX or NINTENDO, never AUTO. No pad reads as Xbox. */
        fun layoutFor(pad: Pad?, setting: ButtonLayout = current): ButtonLayout = when {
            setting != AUTO -> setting
            pad != null && (pad.isRetroid || pad.vendorId == NINTENDO_VENDOR) -> NINTENDO
            else -> XBOX
        }

        /** Where the face button that sent [keyCode] sits on [pad]; null for other keys. No pad means Android's convention. */
        fun positionOf(keyCode: Int, pad: Pad?): Position? = if (pad?.sendsLabelCodes == true) when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> Position.EAST
            KeyEvent.KEYCODE_BUTTON_B -> Position.SOUTH
            KeyEvent.KEYCODE_BUTTON_X -> Position.NORTH
            KeyEvent.KEYCODE_BUTTON_Y -> Position.WEST
            else -> null
        } else when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> Position.SOUTH
            KeyEvent.KEYCODE_BUTTON_B -> Position.EAST
            KeyEvent.KEYCODE_BUTTON_X -> Position.WEST
            KeyEvent.KEYCODE_BUTTON_Y -> Position.NORTH
            else -> null
        }

        /** The label printed at [position] in [layout] (XBOX or NINTENDO). */
        fun labelAt(position: Position, layout: ButtonLayout): String {
            val nintendo = layout == NINTENDO
            return when (position) {
                Position.SOUTH -> if (nintendo) "B" else "A"
                Position.EAST -> if (nintendo) "A" else "B"
                Position.WEST -> if (nintendo) "Y" else "X"
                Position.NORTH -> if (nintendo) "X" else "Y"
            }
        }

        /** The label printed at [position] on [pad], for prompts. */
        fun labelOn(position: Position, pad: Pad?, setting: ButtonLayout = current) = labelAt(position, layoutFor(pad, setting))

        /** The printed label of the button that sent [keyCode] on [pad]; null for other keys. */
        fun labelOf(keyCode: Int, pad: Pad?, setting: ButtonLayout = current): String? =
            positionOf(keyCode, pad)?.let { labelOn(it, pad, setting) }

        /** True when [keyCode] from [pad] accepts in menus: the button printed A. */
        fun isAccept(keyCode: Int, pad: Pad?, setting: ButtonLayout = current) = labelOf(keyCode, pad, setting) == "A"

        /** True when [keyCode] from [pad] backs out of menus: the button printed B. */
        fun isBack(keyCode: Int, pad: Pad?, setting: ButtonLayout = current) = labelOf(keyCode, pad, setting) == "B"
    }
}

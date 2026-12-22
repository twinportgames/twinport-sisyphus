package io.github.twinportgames.sisyphus.puzzlescript

import android.view.InputDevice
import android.view.KeyEvent
import io.github.twinportgames.sisyphus.core.ButtonLayout

/** JavaScript key codes PuzzleScript listens for. */
object PsKey {
    const val LEFT = 37
    const val UP = 38
    const val RIGHT = 39
    const val DOWN = 40
    const val ACTION = 88 // X
    const val UNDO = 90 // Z
    const val RESTART = 82 // R
    const val ESCAPE = 27

    fun isDirection(k: Int) = k in LEFT..DOWN
}

/**
 * Maps the keycodes a controller reports to PuzzleScript keys, directly and without any face-button
 * remap: gameplay binds by position and never changes with the layout setting (ADR 0022). BUTTON_A
 * (south) is action, BUTTON_B (east) is undo, BUTTON_Y (north) is restart, Start and Select open the menu.
 */
object InputMapper {
    fun map(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT -> PsKey.LEFT
        KeyEvent.KEYCODE_DPAD_UP -> PsKey.UP
        KeyEvent.KEYCODE_DPAD_RIGHT -> PsKey.RIGHT
        KeyEvent.KEYCODE_DPAD_DOWN -> PsKey.DOWN
        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_X -> PsKey.ACTION
        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_Z -> PsKey.UNDO
        KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_R -> PsKey.RESTART
        else -> null
    }

    fun isMenuKey(keyCode: Int) = keyCode == KeyEvent.KEYCODE_BUTTON_START || keyCode == KeyEvent.KEYCODE_BUTTON_SELECT

    /**
     * Controls reference lines, kept next to the mapping above so they cannot drift apart. The buttons never move
     * (ADR 0022); only the printed label shown for each one follows [layout].
     */
    fun controlsReference(layout: ButtonLayout) = listOf(
        "MOVE      D-PAD / STICK / ARROWS",
        "ACTION    ${layout.labelFor(KeyEvent.KEYCODE_BUTTON_A)}  /  X",
        "UNDO      ${layout.labelFor(KeyEvent.KEYCODE_BUTTON_B)}  /  Z",
        "RESTART   ${layout.labelFor(KeyEvent.KEYCODE_BUTTON_Y)}  /  R",
        "MENU      START / SELECT / BACK",
    )

    /**
     * True when an event came from a physical gamepad: a gamepad, joystick or D-pad source on a real
     * device. `adb shell input` events come from the virtual device (id -1) and do not count.
     */
    fun isPhysicalGamepad(source: Int, deviceId: Int): Boolean {
        // Source constants share class bits (keyboard and gamepad are both "button"), so match each in full.
        fun has(s: Int) = source and s == s
        return deviceId >= 0 && (has(InputDevice.SOURCE_GAMEPAD) || has(InputDevice.SOURCE_JOYSTICK) || has(InputDevice.SOURCE_DPAD))
    }
}

/** Turns hat and stick axes into one direction (a [PsKey] direction), the hat taking priority. */
object AxisDirection {
    const val DEADZONE = 0.5f

    fun resolve(hatX: Float, hatY: Float, stickX: Float, stickY: Float, deadzone: Float = DEADZONE): Int? =
        fromVector(hatX, hatY, 0.5f) ?: fromVector(stickX, stickY, deadzone)

    /** The dominant axis wins; anything inside the deadzone is no direction. */
    fun fromVector(x: Float, y: Float, deadzone: Float): Int? {
        val ax = Math.abs(x)
        val ay = Math.abs(y)
        if (maxOf(ax, ay) <= deadzone) return null
        return if (ax > ay) (if (x < 0) PsKey.LEFT else PsKey.RIGHT) else (if (y < 0) PsKey.UP else PsKey.DOWN)
    }
}

/**
 * Repeat timing for a held direction from hat or stick axes: fires at once, then after
 * [initialDelayMs], then every [repeatMs]. Time is passed in so it can be tested.
 */
class DirectionRepeater(private val initialDelayMs: Long = 300, private val repeatMs: Long = 140) {
    private var held: Int? = null
    private var nextAt = 0L

    /** Returns the direction to fire now, or null. Call on every axis event and on a timer tick. */
    fun update(direction: Int?, now: Long): Int? {
        if (direction != held) {
            held = direction
            nextAt = now + initialDelayMs
            return direction
        }
        if (direction != null && now >= nextAt) {
            nextAt = now + repeatMs
            return direction
        }
        return null
    }

    val isHeld get() = held != null
}

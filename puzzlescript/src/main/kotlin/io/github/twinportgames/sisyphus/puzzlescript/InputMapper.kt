package io.github.twinportgames.sisyphus.puzzlescript

import android.view.KeyEvent
import io.github.twinportgames.sisyphus.core.FaceLayout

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
}

/**
 * Maps Android key codes to PuzzleScript keys. Android reports BUTTON_A at the south position and
 * BUTTON_B at the east position (Xbox positions). Confirm is south for Xbox users and east for
 * Nintendo users, and cancel is the other one.
 */
object InputMapper {
    fun map(keyCode: Int, layout: FaceLayout): Int? = when (keyCode) {
        KeyEvent.KEYCODE_DPAD_LEFT -> PsKey.LEFT
        KeyEvent.KEYCODE_DPAD_UP -> PsKey.UP
        KeyEvent.KEYCODE_DPAD_RIGHT -> PsKey.RIGHT
        KeyEvent.KEYCODE_DPAD_DOWN -> PsKey.DOWN
        KeyEvent.KEYCODE_BUTTON_A -> if (layout == FaceLayout.XBOX) PsKey.ACTION else PsKey.UNDO
        KeyEvent.KEYCODE_BUTTON_B -> if (layout == FaceLayout.XBOX) PsKey.UNDO else PsKey.ACTION
        KeyEvent.KEYCODE_BUTTON_X -> PsKey.UNDO
        KeyEvent.KEYCODE_BUTTON_Y -> PsKey.RESTART
        KeyEvent.KEYCODE_BUTTON_L1 -> PsKey.UNDO
        KeyEvent.KEYCODE_BUTTON_R1 -> PsKey.RESTART
        KeyEvent.KEYCODE_BUTTON_START -> PsKey.ESCAPE
        KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_ENTER -> PsKey.ACTION
        KeyEvent.KEYCODE_Z, KeyEvent.KEYCODE_U -> PsKey.UNDO
        KeyEvent.KEYCODE_R -> PsKey.RESTART
        KeyEvent.KEYCODE_ESCAPE -> PsKey.ESCAPE
        KeyEvent.KEYCODE_W -> PsKey.UP
        KeyEvent.KEYCODE_A -> PsKey.LEFT
        KeyEvent.KEYCODE_S -> PsKey.DOWN
        KeyEvent.KEYCODE_D -> PsKey.RIGHT
        else -> null
    }

    /** Button names as printed on the controller, with their physical position. */
    fun actionLabel(layout: FaceLayout) = if (layout == FaceLayout.XBOX) "A (bottom)" else "A (right)"
    fun undoLabel(layout: FaceLayout) = if (layout == FaceLayout.XBOX) "B (right)" else "B (bottom)"
}

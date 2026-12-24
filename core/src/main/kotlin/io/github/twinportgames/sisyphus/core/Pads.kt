package io.github.twinportgames.sisyphus.core

import android.view.KeyEvent

/**
 * Menu keys, read as the system delivers them (user, 24 Dec: "just stick to what the system gives the game and not worry
 * about layout"; "i always want A to be select, regardless of controller"). No layout setting and no pad detection:
 * KEYCODE_BUTTON_A accepts and KEYCODE_BUTTON_B backs out, on every pad.
 */
object Pads {
    fun isAccept(keyCode: Int) = keyCode == KeyEvent.KEYCODE_BUTTON_A

    fun isBack(keyCode: Int) = keyCode == KeyEvent.KEYCODE_BUTTON_B

    fun isAccept(e: KeyEvent) = isAccept(e.keyCode)

    fun isBack(e: KeyEvent) = isBack(e.keyCode)
}

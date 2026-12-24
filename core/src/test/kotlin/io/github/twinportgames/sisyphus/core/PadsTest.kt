package io.github.twinportgames.sisyphus.core

import android.view.KeyEvent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PadsTest {
    @Test fun aAcceptsAndBBacksOutAsTheSystemSendsThem() {
        assertTrue(Pads.isAccept(KeyEvent.KEYCODE_BUTTON_A))
        assertFalse(Pads.isAccept(KeyEvent.KEYCODE_BUTTON_B))
        assertTrue(Pads.isBack(KeyEvent.KEYCODE_BUTTON_B))
        assertFalse(Pads.isBack(KeyEvent.KEYCODE_BUTTON_A))
        for (k in listOf(KeyEvent.KEYCODE_BUTTON_X, KeyEvent.KEYCODE_BUTTON_Y)) { assertFalse(Pads.isAccept(k)); assertFalse(Pads.isBack(k)) }
    }
}

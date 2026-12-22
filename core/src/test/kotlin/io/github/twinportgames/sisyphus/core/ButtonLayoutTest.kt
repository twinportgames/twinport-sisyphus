package io.github.twinportgames.sisyphus.core

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ButtonLayoutTest {
    @Test fun xboxAcceptsOnSouthAndBacksOnEast() {
        val l = ButtonLayout.XBOX
        assertTrue(l.isAccept(KeyEvent.KEYCODE_BUTTON_A)); assertFalse(l.isAccept(KeyEvent.KEYCODE_BUTTON_B))
        assertTrue(l.isBack(KeyEvent.KEYCODE_BUTTON_B)); assertFalse(l.isBack(KeyEvent.KEYCODE_BUTTON_A))
    }

    @Test fun nintendoAcceptsOnTheButtonPrintedA() {
        val l = ButtonLayout.NINTENDO
        assertTrue(l.isAccept(KeyEvent.KEYCODE_BUTTON_B)); assertFalse(l.isAccept(KeyEvent.KEYCODE_BUTTON_A))
        assertTrue(l.isBack(KeyEvent.KEYCODE_BUTTON_A)); assertFalse(l.isBack(KeyEvent.KEYCODE_BUTTON_B))
        assertEquals("A", l.labelFor(KeyEvent.KEYCODE_BUTTON_B))
        assertEquals("X", l.labelFor(KeyEvent.KEYCODE_BUTTON_Y))
    }

    @Test fun autoBehavesLikeXboxUntilDetectionIsVerified() {
        assertEquals(ButtonLayout.XBOX, ButtonLayout.AUTO.resolved)
        assertEquals(ButtonLayout.AUTO, ButtonLayout.parse(null))
        assertEquals(ButtonLayout.NINTENDO, ButtonLayout.parse("NINTENDO"))
    }
}

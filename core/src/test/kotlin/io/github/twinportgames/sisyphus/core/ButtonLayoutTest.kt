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

    @Test fun autoFollowsTheConnectedPad() {
        val duo = ButtonLayout.Companion.Pad(0x2022, 0x3001, "Retroid Pocket Controller")
        val xbox = ButtonLayout.Companion.Pad(0x045E, 0x0B12, "Xbox Wireless Controller")
        val pro = ButtonLayout.Companion.Pad(0x057E, 0x2009, "Pro Controller")
        assertEquals(ButtonLayout.NINTENDO, ButtonLayout.detect(listOf(duo)))
        assertEquals(ButtonLayout.XBOX, ButtonLayout.detect(listOf(duo, xbox)))
        assertEquals(ButtonLayout.NINTENDO, ButtonLayout.detect(listOf(pro)))
        assertEquals(ButtonLayout.XBOX, ButtonLayout.detect(emptyList()))
        ButtonLayout.autoDetected = ButtonLayout.NINTENDO
        assertEquals(ButtonLayout.NINTENDO, ButtonLayout.AUTO.resolved)
        ButtonLayout.autoDetected = ButtonLayout.XBOX
        assertEquals(ButtonLayout.XBOX, ButtonLayout.AUTO.resolved)
        assertEquals(ButtonLayout.AUTO, ButtonLayout.parse(null))
        assertEquals(ButtonLayout.NINTENDO, ButtonLayout.parse("NINTENDO"))
    }
}

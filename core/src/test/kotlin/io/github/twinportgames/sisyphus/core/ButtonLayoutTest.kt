package io.github.twinportgames.sisyphus.core

import android.view.KeyEvent
import io.github.twinportgames.sisyphus.core.ButtonLayout.Companion.Pad
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ButtonLayoutTest {
    private val duo = Pad(0x2022, 0x3001, "Retroid Pocket Controller")
    private val xbox = Pad(0x045E, 0x0B12, "Xbox Wireless Controller")
    private val pro = Pad(0x057E, 0x2009, "Pro Controller")
    private val a = KeyEvent.KEYCODE_BUTTON_A
    private val b = KeyEvent.KEYCODE_BUTTON_B

    @Test fun anXboxPadAcceptsOnSouth() {
        assertTrue(ButtonLayout.isAccept(a, xbox, ButtonLayout.AUTO)); assertTrue(ButtonLayout.isBack(b, xbox, ButtonLayout.AUTO))
        assertEquals(Position.SOUTH, ButtonLayout.positionOf(a, xbox))
    }

    @Test fun theDuoAcceptsOnItsPrintedA() {
        // Checked on the Duo, 22 Dec: right (printed A) sends BUTTON_A, bottom (printed B) BUTTON_B, top X, left Y.
        assertEquals(Position.EAST, ButtonLayout.positionOf(a, duo))
        assertEquals(Position.SOUTH, ButtonLayout.positionOf(b, duo))
        assertEquals(Position.NORTH, ButtonLayout.positionOf(KeyEvent.KEYCODE_BUTTON_X, duo))
        assertEquals(Position.WEST, ButtonLayout.positionOf(KeyEvent.KEYCODE_BUTTON_Y, duo))
        assertTrue(ButtonLayout.isAccept(a, duo, ButtonLayout.AUTO)); assertFalse(ButtonLayout.isAccept(b, duo, ButtonLayout.AUTO))
        assertTrue(ButtonLayout.isBack(b, duo, ButtonLayout.AUTO))
        assertEquals("X", ButtonLayout.labelOf(KeyEvent.KEYCODE_BUTTON_X, duo, ButtonLayout.AUTO))
        assertEquals(ButtonLayout.NINTENDO, ButtonLayout.layoutFor(duo, ButtonLayout.AUTO))
    }

    @Test fun aNintendoPadWithPositionalCodesAcceptsOnEast() {
        assertEquals(ButtonLayout.NINTENDO, ButtonLayout.layoutFor(pro, ButtonLayout.AUTO))
        assertTrue(ButtonLayout.isAccept(b, pro, ButtonLayout.AUTO)); assertTrue(ButtonLayout.isBack(a, pro, ButtonLayout.AUTO))
    }

    @Test fun theSettingRelabelsEveryPad() {
        assertTrue(ButtonLayout.isAccept(b, duo, ButtonLayout.XBOX)) // Xbox on the Duo: south accepts
        assertTrue(ButtonLayout.isAccept(b, xbox, ButtonLayout.NINTENDO))
        assertEquals("A", ButtonLayout.labelOn(Position.SOUTH, duo, ButtonLayout.XBOX))
    }

    @Test fun anExternalPadIsPrimary() {
        assertEquals(duo, ButtonLayout.primaryOf(listOf(duo)))
        assertEquals(xbox, ButtonLayout.primaryOf(listOf(duo, xbox)))
        assertEquals(xbox, ButtonLayout.primaryOf(listOf(xbox, duo)))
        assertNull(ButtonLayout.primaryOf(emptyList()))
        assertEquals(ButtonLayout.XBOX, ButtonLayout.layoutFor(null, ButtonLayout.AUTO))
        assertNull(ButtonLayout.positionOf(KeyEvent.KEYCODE_BUTTON_L1, duo))
        assertEquals(ButtonLayout.AUTO, ButtonLayout.parse(null))
        assertEquals(ButtonLayout.NINTENDO, ButtonLayout.parse("NINTENDO"))
    }
}

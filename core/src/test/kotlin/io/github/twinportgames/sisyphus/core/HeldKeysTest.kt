package io.github.twinportgames.sisyphus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeldKeysTest {
    @Test fun newPressSendsDownOnceAndUpOnce() {
        val h = HeldKeys()
        assertTrue(h.down(1, repeat = false, repeatable = false))
        assertFalse(h.down(1, repeat = true, repeatable = false))
        assertTrue(h.up(1))
        assertFalse(h.up(1))
    }

    @Test fun directionsRepeat() {
        val h = HeldKeys()
        h.down(2, false, true)
        assertTrue(h.down(2, repeat = true, repeatable = true))
    }

    @Test fun releaseAllReturnsEveryHeldKeyAndClears() {
        val h = HeldKeys()
        h.down(3, false, false); h.down(1, false, true); h.down(3, true, false)
        assertEquals(listOf(3, 1), h.releaseAll())
        assertFalse(h.isHeld(3)); assertFalse(h.isHeld(1))
        assertEquals(emptyList<Int>(), h.releaseAll())
    }

    @Test fun keyUpAfterReleaseAllSendsNothingExtra() {
        val h = HeldKeys()
        h.down(4, false, false)
        h.releaseAll()
        assertFalse(h.up(4)) // the late real key-up must not double-release
    }

    @Test fun pressAfterReleaseAllWorksAgain() {
        val h = HeldKeys()
        h.down(5, false, false); h.releaseAll()
        assertTrue(h.down(5, false, false))
    }
}

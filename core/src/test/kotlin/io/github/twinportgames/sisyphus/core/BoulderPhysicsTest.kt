package io.github.twinportgames.sisyphus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BoulderPhysicsTest {
    private fun BoulderPhysics.run(seconds: Float) { var t = 0f; while (t < seconds) { step(1 / 60f); t += 1 / 60f } }

    @Test fun summitCountsOnceAndAlwaysRollsBack() {
        var saved = -1
        val b = BoulderPhysics(4) { saved = it }
        assertTrue(b.grab(0.1f))
        b.drag(1f)
        b.run(10f)
        assertEquals(5, b.summits)
        assertEquals(5, saved)
        b.release()
        b.run(20f)
        assertEquals(BoulderPhysics.Phase.REST, b.phase)
        assertEquals(0f, b.s, 0.05f)
        assertEquals(5, b.summits)
    }

    @Test fun fallBlocksTouchUntilTheLineHasFaded() {
        val b = BoulderPhysics()
        b.grab(0.1f); b.drag(0.7f); b.run(3f)
        assertTrue(b.s > BoulderPhysics.FALL_FROM)
        b.release()
        assertEquals(BoulderPhysics.Phase.FALL, b.phase)
        assertFalse(b.grab(0.1f))
        b.run(0.3f)
        assertEquals(1f, b.overlay, 0.001f)
        b.run(20f)
        assertEquals(BoulderPhysics.Phase.REST, b.phase)
        assertEquals(0f, b.overlay, 0.001f)
        assertTrue(b.grab(0.1f))
    }

    @Test fun aSmallNudgeIsNotAFall() {
        val b = BoulderPhysics()
        b.grab(0.05f); b.drag(0.25f); b.run(2f)
        b.release()
        assertEquals(BoulderPhysics.Phase.ROLL, b.phase)
        b.run(20f)
        assertEquals(0f, b.overlay, 0.001f)
        assertEquals(BoulderPhysics.Phase.REST, b.phase)
    }

    @Test fun heavierHigherUp() {
        val low = BoulderPhysics(); low.grab(0f); low.drag(0.3f); low.step(1 / 60f)
        val high = BoulderPhysics(); high.grab(0f); high.drag(0.9f); high.run(4f)
        val before = high.s; high.drag(1f); high.step(1 / 60f)
        assertTrue("low step ${low.s} vs high step ${high.s - before}", low.s / 0.3f > (high.s - before) / (1f - before))
    }

    @Test fun aSummitTakesDeliberatePushing() {
        val b = BoulderPhysics()
        b.grab(0.05f); b.drag(1f)
        b.run(2.5f)
        assertEquals(0, b.summits)
        b.run(3f)
        assertEquals(1, b.summits)
    }

    @Test fun aFallLandsOnceAndASmallRollDoesNot() {
        val b = BoulderPhysics()
        var lands = 0; var summits = 0
        b.onLand = { lands++ }; b.onSummitReached = { summits++ }
        b.grab(0.1f); b.drag(0.3f); b.run(3f); b.release(); b.run(20f)
        assertEquals(0, lands) // a nudge is not a fall
        b.grab(0.1f); b.drag(1f); b.run(10f)
        assertEquals(1, summits)
        b.run(20f)
        assertEquals(1, lands)
    }
}

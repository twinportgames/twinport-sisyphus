package io.github.twinportgames.sisyphus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ADR 0023 amendment: companion layouts work on any second screen, not just the Duo's. */
class BoulderGeometryTest {
    private val sizes = mapOf(
        "Duo / Duo Lite 1280x960" to (1280 to 960),
        "AYN Thor lower 1240x1080" to (1240 to 1080),
        "Thor, as some list it, 1080x1240" to (1080 to 1240),
        "odd: wide strip 1920x480" to (1920 to 480),
        "odd: tall 720x1280" to (720 to 1280),
        "small: VGA 640x480" to (640 to 480),
    )

    /** As shipped in 0.2.0, except the summit, four art pixels in (1152 to 1120) so the drawn boulder never cuts the edge. */
    @Test fun `the Duo keeps the shipped layout`() {
        val g = BoulderGeometry.of(1280, 960)
        assertEquals(8, g.b)
        assertEquals(824f, g.groundY); assertEquals(272f, g.topY)
        assertEquals(1280 * 0.11f, g.restX); assertEquals(280f, g.slopeX); assertEquals(1120f, g.topX)
        assertEquals(88f, g.radius)
    }

    @Test fun `art pixel is at least 3 and the hill snaps to it`() = forEach { name, g ->
        assertTrue(name, g.b >= 3)
        for (v in listOf(g.groundY, g.topY, g.slopeX, g.topX)) assertEquals("$name $v", 0f, v % g.b)
    }

    @Test fun `the path runs left to right and uphill`() = forEach { name, g ->
        assertTrue(name, g.restX < g.slopeX && g.slopeX < g.topX)
        assertTrue(name, g.topY < g.groundY)
    }

    @Test fun `the boulder stays on screen from rest to summit`() = forEach { name, g ->
        for (i in 0..1000) {
            val s = i / 1000f
            val (l, t, r, bt) = g.drawnBox(s) // the cells drawn, halo included, not just the circle
            assertTrue("$name left at $s: $l", l >= 0f)
            assertTrue("$name right at $s: $r", r <= g.width)
            assertTrue("$name top at $s: $t", t >= 0f)
            assertTrue("$name bottom at $s: $bt", bt <= g.height)
        }
    }

    @Test fun `the raised flag fits`() = forEach { name, g ->
        assertTrue("$name right ${g.flagRight} > ${g.width}", g.flagRight <= g.width)
        assertTrue("$name top ${g.flagTop}", g.flagTop >= 0f)
    }

    @Test fun `the counter clears the resting boulder and the hill`() = forEach { name, g ->
        val boulderTop = g.centre(0f).second - g.radius
        assertTrue("$name counter ${g.counterBottom} vs boulder $boulderTop", g.counterBottom < boulderTop)
        // HOLD R1 TO PUSH: 15 characters, at most 8 label units each with tracking.
        val labelRight = BoulderGeometry.COUNTER_TOP * g.b + 15 * 8f * g.labelUnit
        assertTrue("$name counter vs hill", g.counterBottom < g.groundAt(labelRight))
    }

    @Test fun `screen x and path position round-trip`() = forEach { name, g ->
        for (i in 0..20) {
            val s = i / 20f
            assertEquals("$name at $s", s, g.sAt(g.xAt(s)), 1e-4f)
        }
    }

    private fun forEach(check: (String, BoulderGeometry) -> Unit) {
        for ((name, wh) in sizes) check(name, BoulderGeometry.of(wh.first, wh.second))
    }
}

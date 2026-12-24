package io.github.twinportgames.sisyphus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** ADR 0023 amendment: the notebook page letterboxes to 4:3 on any second screen. */
class PageGeometrySizesTest {
    private val sizes = listOf(1280 to 960, 1240 to 1080, 1080 to 1240, 1920 to 480, 720 to 1280, 640 to 480)

    @Test fun `the page is 4 by 3, centred and inside the screen`() {
        for ((w, h) in sizes) {
            val (l, t, pw, ph) = PageGeometry.fit(w.toFloat(), h.toFloat())
            val name = "${w}x$h"
            assertEquals(name, 4f / 3f, pw / ph, 1e-4f)
            assertTrue(name, l >= 0f && t >= 0f && l + pw <= w + 1e-3f && t + ph <= h + 1e-3f)
            assertEquals(name, l, w - (l + pw), 1e-3f)
            assertEquals(name, t, h - (t + ph), 1e-3f)
            assertTrue("$name fills one side", pw >= w - 1e-3f || ph >= h - 1e-3f)
        }
    }

    @Test fun `the Duo page fills the screen`() {
        val f = PageGeometry.fit(1280f, 960f)
        assertEquals(0f, f[0]); assertEquals(0f, f[1]); assertEquals(1280f, f[2]); assertEquals(960f, f[3])
    }
}

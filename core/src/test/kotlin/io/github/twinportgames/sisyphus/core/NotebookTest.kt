package io.github.twinportgames.sisyphus.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// The notebook model, its store and the delete rule are tested in the vendored twinport-notebook module.

class NotebookPaletteTest {
    @Test fun paletteStartsWithForegroundEndsWithBackgroundAndIsOpaque() {
        val p = NotebookPalette.derive(0x000000, 0xFFCC00)
        assertEquals(0xFFFFCC00.toInt(), p.first())
        assertEquals(0xFF000000.toInt(), p.last())
        assertEquals(4, p.size)
    }

    @Test fun duplicatesAreDropped() {
        assertEquals(1, NotebookPalette.derive(0x123456, 0x123456).size)
    }

    @Test fun mixBlendsLinearly() {
        assertEquals(0xFF7F7F7F.toInt(), NotebookPalette.mix(0x000000, 0xFFFFFF, 1, 2))
        assertEquals(0xFF000000.toInt(), NotebookPalette.mix(0x000000, 0xFFFFFF, 0, 2))
        assertEquals(0xFFFFFFFF.toInt(), NotebookPalette.mix(0x000000, 0xFFFFFF, 2, 2))
    }

    @Test fun pageGeometryFitsFourByThree() {
        val wide = PageGeometry.fit(1000f, 300f)
        assertEquals(400f, wide[2], 0.01f); assertEquals(300f, wide[3], 0.01f); assertEquals(300f, wide[0], 0.01f); assertEquals(0f, wide[1], 0.01f)
        val tall = PageGeometry.fit(400f, 1000f)
        assertEquals(400f, tall[2], 0.01f); assertEquals(300f, tall[3], 0.01f); assertEquals(350f, tall[1], 0.01f)
    }
}

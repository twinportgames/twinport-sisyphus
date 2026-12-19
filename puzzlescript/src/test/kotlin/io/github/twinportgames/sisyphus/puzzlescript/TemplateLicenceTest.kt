package io.github.twinportgames.sisyphus.puzzlescript

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** The vendored player carries our original WAV encoder instead of upstream's RIFFWAVE.js (GPLv2-only); keep that edit and the fallback entry point. */
class TemplateLicenceTest {
    private val template = File("src/main/assets/puzzlescript/player_template.html").readText()

    @Test fun noGplCode() {
        assertFalse(template.contains("RIFFWAVE"))
        assertFalse(template.contains("GNU General Public License"))
    }

    @Test fun soundFallbackEncoderIsPresent() {
        assertTrue(template.contains("function MakeRiff(sampleRate, bitsPerSample, data)"))
        assertTrue(template.contains("dataURI: 'data:audio/wav;base64,'"))
    }
}

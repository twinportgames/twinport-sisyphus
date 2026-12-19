package io.github.twinportgames.sisyphus.puzzlescript

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** The vendored player must stay free of GPL code (the app is MIT) and still offer the sound fallback entry point. */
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

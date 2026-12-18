package io.github.twinportgames.sisyphus.puzzlescript

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GistIdTest {
    @Test fun bareNumericAndHexIds() {
        assertEquals("6860122", GistId.parse("6860122"))
        assertEquals("219a7db6511dad557b84", GistId.parse("  219A7DB6511DAD557B84 "))
    }

    @Test fun playAndEditorUrls() {
        assertEquals("6860122", GistId.parse("https://www.puzzlescript.net/play.html?p=6860122"))
        assertEquals("6860122", GistId.parse("puzzlescript.net/play.html?p=6860122"))
        assertEquals("219a7db6511dad557b84", GistId.parse("http://www.puzzlescript.net/editor.html?hack=219a7db6511dad557b84"))
        assertEquals("6860122", GistId.parse("https://www.puzzlescript.net/play.html?foo=1&p=6860122#x"))
    }

    @Test fun gistUrls() {
        assertEquals("219a7db6511dad557b84", GistId.parse("https://gist.github.com/Draknek/219a7db6511dad557b84"))
        assertEquals("6860122", GistId.parse("https://gist.github.com/anonymous/6860122"))
        assertEquals("6860122", GistId.parse("gist.github.com/6860122"))
        assertEquals("6860122", GistId.parse("https://api.github.com/gists/6860122"))
        assertEquals("219a7db6511dad557b84", GistId.parse("https://gist.githubusercontent.com/Draknek/219a7db6511dad557b84/raw/script.txt"))
    }

    @Test fun rejectsGarbageAndTraversal() {
        assertNull(GistId.parse(""))
        assertNull(GistId.parse("hello world"))
        assertNull(GistId.parse("../../etc"))
        assertNull(GistId.parse("https://example.com/play.html?p=6860122"))
        assertNull(GistId.parse("https://www.puzzlescript.net/play.html"))
        assertNull(GistId.parse("https://www.puzzlescript.net/play.html?p=../x"))
        assertNull(GistId.parse("123"))
    }
}

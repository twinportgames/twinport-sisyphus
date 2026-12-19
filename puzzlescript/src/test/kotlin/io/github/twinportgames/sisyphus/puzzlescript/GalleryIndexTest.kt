package io.github.twinportgames.sisyphus.puzzlescript

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

// The sample index is invented for these tests.
private const val INDEX = """//header comment
let games_gallery = [
  { "url": "https://www.puzzlescript.net/play.html?p=abc123", "thumb": "a.gif", "title": "Box Garden", "author": "Ann Example", "homepage": "example.org" },
  { "url": "https://example.org/other-game", "title": "Elsewhere", "author": "Bo Example" },
  { "url": "https://www.puzzlescript.net/play.html?p=abc123", "title": "Duplicate", "author": "Ann Example" },
  { "url": "https://www.puzzlescript.net/play.html?p=def4567890", "title": "Ice Moves", "author": "Cy Sample" },
  { "url": "https://www.puzzlescript.net/play.html?p=ffffff", "title": "  ", "author": "Nobody" },
  { "url": "https://example.itch.io/page/", "source": "https://www.puzzlescript.net/editor.html?hack=0a1b2c3d4e5f", "title": "Hosted Elsewhere", "author": "Di Example" },
]

"""

class GalleryIndexTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun parsesOnlyPlayPageEntriesOnceEach() {
        val e = GalleryParser.parse(INDEX)
        assertEquals(listOf("abc123", "def4567890", "0a1b2c3d4e5f"), e.map { it.id })
        assertEquals("Box Garden", e[0].title)
        assertEquals("Cy Sample", e[1].author)
    }

    @Test fun garbageGivesEmptyList() {
        assertTrue(GalleryParser.parse("nothing here").isEmpty())
    }

    @Test fun filterMatchesTitleAndAuthorWords() {
        val e = GalleryParser.parse(INDEX)
        assertEquals(1, GalleryParser.filter(e, "ice cy").size)
        assertEquals(3, GalleryParser.filter(e, "").size)
        assertEquals(0, GalleryParser.filter(e, "zzz").size)
    }

    @Test fun refreshStoresAndCachedReadsBack() {
        val f = File(tmp.root, "gallery.json")
        val repo = GalleryRepo(f, { HttpResult(200, INDEX, emptyMap()) }, { 42L })
        assertNull(repo.cached())
        assertEquals(3, repo.refresh().size)
        assertEquals(listOf("abc123", "def4567890", "0a1b2c3d4e5f"), repo.cached()!!.map { it.id })
        assertEquals(42L, repo.fetchedAtMs())
    }

    @Test fun httpErrorIsReported() {
        val repo = GalleryRepo(File(tmp.root, "g.json"), { HttpResult(500, "", emptyMap()) })
        assertThrows(FetchException.Http::class.java) { repo.refresh() }
    }
}

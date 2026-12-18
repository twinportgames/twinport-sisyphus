package io.github.twinportgames.sisyphus.puzzlescript

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val SCRIPT = "title Test Game\nauthor Someone\nhomepage example.org\n\n========\nOBJECTS\n========\n"

class GameCacheTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun saveLoadListDelete() {
        val cache = GameCache(tmp.newFolder("ps"))
        assertTrue(cache.list().isEmpty())
        cache.save("abc123", SCRIPT, "owner1", "https://gist.github.com/owner1/abc123")
        val g = cache.load("abc123")!!
        assertEquals("Test Game", g.title)
        assertEquals("Someone", g.author)
        assertEquals("owner1", g.owner)
        assertEquals("https://gist.github.com/owner1/abc123", g.sourceUrl)
        assertEquals(SCRIPT, g.script)
        assertEquals(listOf("abc123"), cache.list().map { it.id })
        assertTrue(cache.delete("abc123"))
        assertNull(cache.load("abc123"))
    }

    @Test fun anonymousGistFallsBackToScriptAuthor() {
        val cache = GameCache(tmp.newFolder("ps"))
        cache.save("abc123", "title X\nauthor Y\n", null, "https://gist.github.com/anonymous/abc123")
        assertNull(cache.load("abc123")!!.owner)
        assertEquals("Y", cache.load("abc123")!!.author)
    }

    @Test fun rejectsBadIds() {
        val cache = GameCache(tmp.newFolder("ps"))
        assertNull(cache.load("../x"))
        assertFalse(cache.delete("../x"))
        assertThrows(IllegalArgumentException::class.java) { cache.save("../x", "s", null, "u") }
    }

    @Test fun headerStopsAtFirstSection() {
        assertNull(ScriptHeader.field("OBJECTS\ntitle late\n", "title"))
        assertEquals("a b", ScriptHeader.field("TITLE   a b \n", "title"))
    }

    @Test fun playerHtmlEscapesScriptAndKeepsDollars() {
        val html = PlayerHtml.build("<t>__GAMETITLE__</t><script>const s=\"__GAMEDAT__\";</script>", CachedGame("a1", "T<&>", "A", null, "https://x", "p", "cost \$1 </script>\n\"q\""))
        assertTrue(html.contains("T&lt;&amp;&gt;"))
        assertTrue(html.contains("cost \$1 \\u003c/script>\\n\\\"q\\\""))
        assertFalse(html.contains("</script>\n"))
    }
}

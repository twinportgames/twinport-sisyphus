package io.github.twinportgames.sisyphus.puzzlescript

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class GistFetcherTest {
    @get:Rule val tmp = TemporaryFolder()

    private fun gistJson(script: String, owner: String? = "o", truncated: Boolean = false) = JSONObject()
        .put("html_url", "https://gist.github.com/o/abc123")
        .put("owner", owner?.let { JSONObject().put("login", it) } ?: JSONObject.NULL)
        .put("files", JSONObject()
            .put("readme.txt", JSONObject().put("content", "not this one"))
            .put("script.txt", JSONObject().put("content", script).put("truncated", truncated).put("raw_url", "https://raw/x")))
        .toString()

    private fun fetcher(vararg responses: HttpResult, sleeps: MutableList<Long> = mutableListOf(), calls: MutableList<String> = mutableListOf(), now: Long = 1000): GistFetcher {
        val queue = ArrayDeque(responses.toList())
        return GistFetcher(GameCache(tmp.newFolder()), { url -> calls.add(url); queue.removeFirst() }, { sleeps.add(it) }, { now })
    }

    @Test fun picksScriptTxtAndRecordsOwner() {
        val calls = mutableListOf<String>()
        val g = fetcher(HttpResult(200, gistJson("title T\nauthor A\n"), emptyMap()), calls = calls).fetch("abc123")
        assertEquals("T", g.title)
        assertEquals("o", g.owner)
        assertEquals(listOf("https://api.github.com/gists/abc123"), calls)
    }

    @Test fun truncatedContentUsesRawUrl() {
        val calls = mutableListOf<String>()
        val g = fetcher(HttpResult(200, gistJson("short", truncated = true), emptyMap()), HttpResult(200, "title Full\n", emptyMap()), calls = calls).fetch("abc123")
        assertEquals("Full", g.title)
        assertEquals("https://raw/x", calls[1])
    }

    @Test fun retriesAfterRetryAfter429() {
        val sleeps = mutableListOf<Long>()
        fetcher(HttpResult(429, "", mapOf("retry-after" to "3")), HttpResult(200, gistJson("title T\n"), emptyMap()), sleeps = sleeps).fetch("abc123")
        assertEquals(listOf(3000L), sleeps)
    }

    @Test fun longRateLimitWaitSurfacesToUi() {
        val f = fetcher(HttpResult(403, "", mapOf("x-ratelimit-remaining" to "0", "x-ratelimit-reset" to "4600")), now = 1000)
        val e = assertThrows(FetchException.RateLimited::class.java) { f.fetch("abc123") }
        assertEquals(3600L, e.retryAfterSeconds)
    }

    @Test fun exponentialBackoffThenGivesUp() {
        val sleeps = mutableListOf<Long>()
        val f = fetcher(HttpResult(403, "", emptyMap()), HttpResult(403, "", emptyMap()), HttpResult(403, "", emptyMap()), sleeps = sleeps)
        assertThrows(FetchException.RateLimited::class.java) { f.fetch("abc123") }
        assertEquals(listOf(2000L, 4000L), sleeps)
    }

    @Test fun notFoundAndMissingScript() {
        assertThrows(FetchException.NotFound::class.java) { fetcher(HttpResult(404, "", emptyMap())).fetch("abc123") }
        val noScript = JSONObject().put("files", JSONObject().put("readme.txt", JSONObject().put("content", "x"))).toString()
        assertThrows(FetchException.NoScript::class.java) { fetcher(HttpResult(200, noScript, emptyMap())).fetch("abc123") }
    }
}

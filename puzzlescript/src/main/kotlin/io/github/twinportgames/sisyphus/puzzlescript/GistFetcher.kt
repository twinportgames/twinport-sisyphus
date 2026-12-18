package io.github.twinportgames.sisyphus.puzzlescript

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class HttpResult(val code: Int, val body: String, val headers: Map<String, String>)

/** Transport seam so tests need no network. Header names are lowercase. */
fun interface HttpTransport {
    fun get(url: String): HttpResult
}

class UrlConnectionTransport : HttpTransport {
    override fun get(url: String): HttpResult {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15000
        c.readTimeout = 20000
        c.setRequestProperty("User-Agent", "Sisyphus-PuzzleScript-Player")
        c.setRequestProperty("Accept", "application/vnd.github+json")
        try {
            val code = c.responseCode
            val stream = if (code in 200..299) c.inputStream else c.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val headers = c.headerFields.filterKeys { it != null }.mapKeys { it.key.lowercase() }.mapValues { it.value.firstOrNull().orEmpty() }
            return HttpResult(code, body, headers)
        } finally {
            c.disconnect()
        }
    }
}

sealed class FetchException(msg: String) : Exception(msg) {
    class NotFound(id: String) : FetchException("No gist $id")
    class NoScript(id: String) : FetchException("Gist $id has no script.txt")
    class RateLimited(val retryAfterSeconds: Long) : FetchException("GitHub rate limit hit; retry in ${retryAfterSeconds}s")
    class Http(code: Int) : FetchException("HTTP $code")
}

/**
 * Downloads `script.txt` of a gist through the unauthenticated GitHub API (60 requests/hour per IP).
 * On 403 or 429 it waits (Retry-After, or X-RateLimit-Reset) when the wait is short, otherwise
 * throws [FetchException.RateLimited] so the UI can say when to retry.
 */
class GistFetcher(
    private val cache: GameCache,
    private val http: HttpTransport = UrlConnectionTransport(),
    private val sleeper: (Long) -> Unit = { Thread.sleep(it) },
    private val nowSeconds: () -> Long = { System.currentTimeMillis() / 1000 },
    private val maxAttempts: Int = 3,
    private val maxWaitSeconds: Long = 20,
) {
    fun fetch(id: String): CachedGame {
        require(GistId.isValid(id)) { "bad gist id" }
        val apiUrl = "https://api.github.com/gists/$id"
        val r = getWithBackoff(apiUrl, id)
        val json = JSONObject(r.body)
        val files = json.optJSONObject("files") ?: throw FetchException.NoScript(id)
        val file = files.optJSONObject("script.txt") ?: throw FetchException.NoScript(id)
        var content = file.optString("content", "")
        if (file.optBoolean("truncated", false) && file.has("raw_url")) {
            content = getWithBackoff(file.getString("raw_url"), id).body
        }
        if (content.isBlank()) throw FetchException.NoScript(id)
        val owner = json.optJSONObject("owner")?.optString("login")?.ifEmpty { null }
        val source = json.optString("html_url").ifEmpty { "https://gist.github.com/$id" }
        return cache.save(id, content, owner, source)
    }

    private fun getWithBackoff(url: String, id: String): HttpResult {
        var backoff = 2L
        var attempt = 0
        while (true) {
            attempt++
            val r = http.get(url)
            when {
                r.code in 200..299 -> return r
                r.code == 404 -> throw FetchException.NotFound(id)
                r.code == 429 || (r.code == 403) -> {
                    val wait = waitSeconds(r, backoff)
                    if (attempt >= maxAttempts || wait > maxWaitSeconds) throw FetchException.RateLimited(wait)
                    sleeper(wait * 1000)
                    backoff *= 2
                }
                else -> throw FetchException.Http(r.code)
            }
        }
    }

    private fun waitSeconds(r: HttpResult, backoff: Long): Long {
        r.headers["retry-after"]?.toLongOrNull()?.let { return it }
        if (r.headers["x-ratelimit-remaining"] == "0") {
            r.headers["x-ratelimit-reset"]?.toLongOrNull()?.let { return maxOf(1, it - nowSeconds()) }
        }
        return backoff
    }
}

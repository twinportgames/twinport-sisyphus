package io.github.twinportgames.sisyphus.puzzlescript

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** One line of the PuzzleScript gallery: a pointer to a game, never its script. */
data class GalleryEntry(val id: String, val title: String, val author: String)

/**
 * The official gallery index (`games_dat.js` on puzzlescript.net) is fetched at runtime and only
 * titles, authors and gist IDs are kept. Entries that name no gist (neither `url` nor
 * `source` is a PuzzleScript link) are dropped.
 */
object GalleryParser {
    private val TRAILING_COMMA = Regex(",\\s*]\\s*$")

    /** [js] is `let games_gallery = [ {...}, ... ]`. */
    fun parse(js: String): List<GalleryEntry> {
        val start = js.indexOf('[')
        val end = js.lastIndexOf(']')
        if (start < 0 || end <= start) return emptyList()
        val arr = JSONArray(js.substring(start, end + 1).replace(TRAILING_COMMA, "]")) // the real file ends with a trailing comma
        val seen = HashSet<String>()
        val out = ArrayList<GalleryEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            // Most entries link to a play page; itch.io ones link to the author's page and name the gist in `source`.
            val id = GistId.parse(o.optString("url")) ?: GistId.parse(o.optString("source")) ?: continue
            val title = o.optString("title").trim()
            if (title.isEmpty() || !seen.add(id)) continue
            out.add(GalleryEntry(id, title, o.optString("author").trim().ifEmpty { "unknown author" }))
        }
        return out
    }

    /** Case-insensitive match of every word of [query] against title or author. */
    fun filter(entries: List<GalleryEntry>, query: String): List<GalleryEntry> {
        val words = query.lowercase().split(' ').filter { it.isNotEmpty() }
        if (words.isEmpty()) return entries
        return entries.filter { e ->
            val hay = (e.title + " " + e.author).lowercase()
            words.all { hay.contains(it) }
        }
    }
}

/** The gallery index kept on the device: one request when the user asks, cached afterwards. */
class GalleryRepo(
    private val file: File,
    private val http: HttpTransport = UrlConnectionTransport(),
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    fun cached(): List<GalleryEntry>? = try {
        val o = JSONObject(file.readText())
        val a = o.getJSONArray("entries")
        (0 until a.length()).map { a.getJSONObject(it).let { e -> GalleryEntry(e.getString("id"), e.getString("title"), e.getString("author")) } }
    } catch (e: Exception) { null }

    fun fetchedAtMs(): Long? = try { JSONObject(file.readText()).getLong("fetchedAt") } catch (e: Exception) { null }

    /** Downloads and stores the index. Throws [FetchException] or an IO error. */
    fun refresh(): List<GalleryEntry> {
        val r = http.get(URL)
        if (r.code !in 200..299) throw FetchException.Http(r.code)
        val entries = GalleryParser.parse(r.body)
        if (entries.isEmpty()) throw IllegalStateException("The gallery list was empty or in an unknown format")
        val arr = JSONArray()
        entries.forEach { arr.put(JSONObject().put("id", it.id).put("title", it.title).put("author", it.author)) }
        file.parentFile?.mkdirs()
        file.writeText(JSONObject().put("fetchedAt", nowMs()).put("entries", arr).toString())
        return entries
    }

    companion object {
        const val URL = "https://www.puzzlescript.net/games_dat.js"
    }
}

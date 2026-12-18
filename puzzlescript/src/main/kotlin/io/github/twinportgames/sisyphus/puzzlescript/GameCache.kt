package io.github.twinportgames.sisyphus.puzzlescript

import org.json.JSONObject
import java.io.File

/** A downloaded game. [title] and [author] come from the script header, [owner] from the gist. */
data class CachedGame(
    val id: String,
    val title: String,
    val author: String,
    val owner: String?,
    val sourceUrl: String,
    val playUrl: String,
    val script: String,
)

/** Header fields of a PuzzleScript source (`title`, `author`, `homepage` lines before the first section). */
object ScriptHeader {
    fun field(script: String, name: String): String? {
        for (line in script.lineSequence()) {
            val t = line.trim()
            if (t.startsWith("====") || t.equals("OBJECTS", ignoreCase = true)) break
            if (t.length > name.length && t.regionMatches(0, name, 0, name.length, ignoreCase = true) && t[name.length].isWhitespace()) {
                return t.substring(name.length).trim().ifEmpty { null }
            }
        }
        return null
    }
}

/** Stores games under `<root>/<id>/script.txt` plus `meta.json` with attribution. */
class GameCache(private val root: File) {
    fun dir(id: String): File {
        require(GistId.isValid(id)) { "bad gist id" }
        return File(root, id)
    }

    fun notesDir(id: String): File = File(dir(id), "notes")

    fun save(id: String, script: String, owner: String?, sourceUrl: String): CachedGame {
        val d = dir(id).also { it.mkdirs() }
        File(d, "script.txt").writeText(script)
        val meta = JSONObject()
            .put("id", id)
            .put("owner", owner ?: JSONObject.NULL)
            .put("sourceUrl", sourceUrl)
            .put("playUrl", playUrl(id))
            .put("fetchedAt", System.currentTimeMillis())
        File(d, "meta.json").writeText(meta.toString())
        return load(id)!!
    }

    fun load(id: String): CachedGame? {
        if (!GistId.isValid(id)) return null
        val d = File(root, id)
        val f = File(d, "script.txt")
        if (!f.isFile) return null
        val script = f.readText()
        val meta = try { JSONObject(File(d, "meta.json").readText()) } catch (e: Exception) { JSONObject() }
        val owner = if (meta.isNull("owner")) null else meta.optString("owner").ifEmpty { null }
        return CachedGame(
            id = id,
            title = ScriptHeader.field(script, "title") ?: "Untitled ($id)",
            author = ScriptHeader.field(script, "author") ?: owner ?: "unknown author",
            owner = owner,
            sourceUrl = meta.optString("sourceUrl", "https://gist.github.com/$id"),
            playUrl = meta.optString("playUrl", playUrl(id)),
            script = script,
        )
    }

    fun list(): List<CachedGame> =
        root.listFiles()?.mapNotNull { load(it.name) }?.sortedBy { it.title.lowercase() } ?: emptyList()

    fun delete(id: String): Boolean = GistId.isValid(id) && File(root, id).deleteRecursively()

    companion object {
        fun playUrl(id: String) = "https://www.puzzlescript.net/play.html?p=$id"
    }
}

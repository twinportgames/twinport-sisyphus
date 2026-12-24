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

    /**
     * Notebooks live outside the game folders, in `<root>/../notes/<id>`, so deleting a game never touches them (user,
     * 24 Dec). Until [migrateNotes] has moved a game's old `<root>/<id>/notes`, that old folder is still the one used.
     */
    private val notesRoot = File(root.absoluteFile.parentFile, "notes")
    private val notesBackup = File(root.absoluteFile.parentFile, "notes-backup")

    fun notesDir(id: String): File {
        val old = File(dir(id), "notes")
        val new = File(notesRoot, id)
        return if (old.isDirectory && !new.exists()) old else new
    }

    /** What [migrateNotes] did: games moved, games left in place because a copy did not verify. */
    data class NotesMigration(val moved: List<String>, val failed: List<String>)

    /**
     * Moves every game's notebook from `<root>/<id>/notes` to `notes/<id>`. Each one is copied to `notes/<id>.part`,
     * checked file by file (same names, same SHA-256), renamed into place, and only then is the old folder moved to
     * `notes-backup/<id>`. The backup is kept until the next start, when this deletes it first. A copy that does not
     * verify is removed and the old folder stays in use. Safe to run on every start.
     */
    fun migrateNotes(): NotesMigration {
        if (notesBackup.exists()) notesBackup.deleteRecursively() // made at an earlier start
        val moved = mutableListOf<String>(); val failed = mutableListOf<String>()
        for (game in root.listFiles().orEmpty().filter { it.isDirectory && GistId.isValid(it.name) }) {
            val old = File(game, "notes")
            if (!old.isDirectory) continue
            val id = game.name
            val target = File(notesRoot, id)
            try {
                if (!target.exists()) {
                    val part = File(notesRoot, "$id.part").also { it.deleteRecursively() }
                    old.copyRecursively(part, overwrite = true)
                    if (digests(part) != digests(old) || !part.renameTo(target)) { part.deleteRecursively(); failed += id; continue }
                } else if (digests(target) != digests(old)) { failed += id; continue } // never overwrite newer notes
                val backup = File(notesBackup, id).also { it.parentFile.mkdirs() }
                if (!old.renameTo(backup)) { old.copyRecursively(backup, overwrite = true); old.deleteRecursively() }
                moved += id
            } catch (e: Exception) { File(notesRoot, "$id.part").deleteRecursively(); failed += id }
        }
        return NotesMigration(moved, failed)
    }

    private fun digests(dir: File): Map<String, String> = dir.walkTopDown().filter { it.isFile }.associate { f ->
        f.relativeTo(dir).invariantSeparatorsPath to java.security.MessageDigest.getInstance("SHA-256").digest(f.readBytes()).joinToString("") { "%02x".format(it) }
    }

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

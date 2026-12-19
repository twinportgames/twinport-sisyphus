package io.github.twinportgames.sisyphus

import io.github.twinportgames.sisyphus.puzzlescript.GistId
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** A downloaded game in an export: a pointer only. The script itself is fetched again from its author's link. */
data class GameRef(val id: String, val title: String, val author: String)

/**
 * Save export and import (ADR 0006). One zip holds the notebooks (`notes/<gist id>/...`), the
 * PuzzleScript player's saved progress (`progress.json`, the localStorage entries) and the list
 * of downloaded games (`games.json`). No game script goes in it.
 */
object SaveArchive {
    const val MARKER = "twinport-sisyphus-saves-v1"
    private const val GAMES = "games.json"
    private const val PROGRESS = "progress.json"

    /** Writes the archive. [root] is the folder holding `<gist id>/notes/`. Returns the number of notebook files written. */
    fun export(root: File, games: List<GameRef>, progressJson: String, out: OutputStream): Int {
        var count = 0
        ZipOutputStream(out).use { zip ->
            fun text(name: String, body: String) { zip.putNextEntry(ZipEntry(name)); zip.write(body.toByteArray()); zip.closeEntry() }
            zip.putNextEntry(ZipEntry(MARKER)); zip.closeEntry()
            val arr = JSONArray()
            games.forEach { arr.put(JSONObject().put("id", it.id).put("title", it.title).put("author", it.author)) }
            text(GAMES, arr.toString())
            text(PROGRESS, progressJson)
            root.listFiles()?.filter { GistId.isValid(it.name) }?.sortedBy { it.name }?.forEach { game ->
                File(game, "notes").walkTopDown().filter { it.isFile }.forEach { f ->
                    zip.putNextEntry(ZipEntry("notes/${game.name}/" + f.relativeTo(File(game, "notes")).path.replace(File.separatorChar, '/')))
                    f.inputStream().use { it.copyTo(zip) }
                    zip.closeEntry()
                    count++
                }
            }
        }
        return count
    }

    class BadArchiveException(message: String) : Exception(message)

    class Imported(val notebookFiles: Int, val games: List<GameRef>, val progressJson: String)

    /**
     * Puts the archive's notebooks under [root] (each game's `notes/` folder is replaced) and returns the progress and
     * the game list for the caller to apply. Entries that would land outside the folder are rejected, and nothing is
     * touched unless the whole archive reads cleanly.
     */
    fun import(input: InputStream, root: File): Imported {
        val staging = File(root.parentFile, root.name + ".incoming")
        staging.deleteRecursively(); staging.mkdirs()
        try {
            var marker = false
            var games = emptyList<GameRef>()
            var progress = "{}"
            var count = 0
            ZipInputStream(input).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    if (e.isDirectory) continue
                    when {
                        e.name == MARKER -> marker = true
                        e.name == GAMES -> {
                            val a = JSONArray(String(zip.readBytes()))
                            games = (0 until a.length()).map { a.getJSONObject(it) }
                                .map { GameRef(it.getString("id"), it.optString("title"), it.optString("author")) }
                                .filter { GistId.isValid(it.id) }
                        }
                        e.name == PROGRESS -> progress = String(zip.readBytes())
                        e.name.startsWith("notes/") -> {
                            val target = File(staging, e.name.removePrefix("notes/")).canonicalFile
                            if (!target.path.startsWith(staging.canonicalPath + File.separator)) throw BadArchiveException("Unsafe path in archive: ${e.name}")
                            val id = target.relativeTo(staging.canonicalFile).path.substringBefore(File.separatorChar)
                            if (!GistId.isValid(id) || target.name == id) throw BadArchiveException("Unexpected entry in archive: ${e.name}")
                            target.parentFile?.mkdirs()
                            target.outputStream().use { zip.copyTo(it) }
                            count++
                        }
                    }
                }
            }
            if (!marker) throw BadArchiveException("This is not a Sisyphus save export.")
            JSONObject(progress) // must parse
            staging.listFiles()?.filter { it.isDirectory }?.forEach { g ->
                val notes = File(root, g.name + "/notes")
                notes.deleteRecursively()
                notes.parentFile?.mkdirs()
                if (!g.renameTo(notes)) throw BadArchiveException("Could not put the notebook of ${g.name} in place.")
            }
            return Imported(count, games, progress)
        } finally {
            staging.deleteRecursively()
        }
    }
}

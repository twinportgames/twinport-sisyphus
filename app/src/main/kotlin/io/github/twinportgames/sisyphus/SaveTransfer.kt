package io.github.twinportgames.sisyphus

import android.content.Context
import android.net.Uri
import io.github.twinportgames.sisyphus.puzzlescript.GameCache
import java.io.File

/** Save export and import through the system file picker (ADR 0006). */
object SaveTransfer {
    /** The copy of the state from just before the last import, in the app's private files. */
    const val PREVIOUS = "saves.previous.zip"

    class ImportResult(val notebookFiles: Int, val missing: List<GameRef>, val progressJson: String)

    private fun refs(cache: GameCache) = cache.list().map { GameRef(it.id, it.title, it.author) }
    // Notebooks live in files/notes/<gist id> since 0.2.1, outside the game folders (GameCache.migrateNotes).
    private fun root(context: Context) = File(context.filesDir, "notes")

    /** Returns a status message. */
    fun export(context: Context, cache: GameCache, uri: Uri, progressJson: String): String {
        val out = context.contentResolver.openOutputStream(uri, "wt") ?: error("Cannot write to the chosen file")
        val n = out.use { SaveArchive.export(root(context), refs(cache), progressJson, it) }
        return "EXPORTED $n NOTEBOOK FILES, THE PROGRESS AND THE GAME LIST."
    }

    /**
     * Keeps the current state as [PREVIOUS], then replaces the notebooks with the archive's. The caller applies the progress
     * and downloads the games that are listed but not on the device.
     */
    fun import(context: Context, cache: GameCache, uri: Uri, currentProgress: String): ImportResult {
        val input = context.contentResolver.openInputStream(uri) ?: error("Cannot read the chosen file")
        val prev = File(context.filesDir, PREVIOUS)
        val tmp = File(context.filesDir, "$PREVIOUS.tmp")
        tmp.outputStream().use { SaveArchive.export(root(context), refs(cache), currentProgress, it) }
        val r = try { input.use { SaveArchive.import(it, root(context)) } } catch (e: Exception) { tmp.delete(); throw e }
        prev.delete(); tmp.renameTo(prev)
        val have = cache.list().map { it.id }.toSet()
        return ImportResult(r.notebookFiles, r.games.filter { it.id !in have }, r.progressJson)
    }
}

package io.github.twinportgames.sisyphus

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.widget.EditText
import android.widget.TextView
import io.github.twinportgames.sisyphus.puzzlescript.*
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Sisyphus's own start screen (never an Android home screen): browse the gallery, download by gist ID or link,
 * the games on this device, the hand-picked shelf, and save export and import (ADR 0006).
 */
class MainActivity : Activity() {
    private lateinit var cache: GameCache
    private lateinit var fetcher: GistFetcher
    private lateinit var ui: LauncherUi
    private lateinit var status: TextView
    private lateinit var progress: ProgressStore
    private var pendingStatus: String? = null
    private val io = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cache = GameCache(File(filesDir, "puzzlescript"))
        fetcher = GistFetcher(cache)
        progress = ProgressStore(this)
        render()
    }

    override fun onResume() {
        super.onResume()
        // A game may have been downloaded in the browser meanwhile.
        if (::ui.isInitialized) { val keep = status.text; render(); status.text = keep }
    }

    override fun onDestroy() { progress.close(); super.onDestroy() }

    private fun render() {
        ui = LauncherUi(this)
        ui.title("SISYPHUS")
        ui.note("PUZZLESCRIPT GAMES. NONE ARE INCLUDED: EACH IS DOWNLOADED FROM ITS AUTHOR.")

        val browse = ui.button({ "BROWSE GALLERY" }) { startActivity(Intent(this, BrowseActivity::class.java)) }
        ui.add(browse, 14)
        lateinit var input: EditText
        input = ui.input("GIST ID OR LINK") { download(input.text.toString()) }
        ui.add(ui.button({ "DOWNLOAD" }) { download(input.text.toString()) })
        status = ui.status()
        pendingStatus?.let { status.text = it; pendingStatus = null }
        ui.add(ui.button({ "EXPORT SAVES" }) { exportSaves() })
        ui.add(ui.button({ "IMPORT SAVES" }) { pickSaveImport() })

        ui.section("ON THIS DEVICE")
        val downloaded = cache.list()
        if (downloaded.isEmpty()) ui.note("NOTHING DOWNLOADED YET.")
        for (g in downloaded) {
            ui.gameRow(
                ui.rowButton(g.title, "by ${g.author}", "PLAY") { play(g.id) },
                ui.smallButton("SRC") { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(g.sourceUrl))) },
                ui.smallButton("DEL") { cache.delete(g.id); render() },
            )
        }

        ui.section("SHELF")
        for (e in Shelf.load(this)) {
            val have = cache.load(e.id) != null
            ui.gameRow(ui.rowButton(e.title, "by ${e.author}", if (have) "PLAY" else "GET") { if (have) play(e.id) else download(e.id, thenPlay = false) })
        }
        ui.note("GAMES BELONG TO THEIR AUTHORS. ATTRIBUTION AND A LINK TO THE SOURCE ARE SHOWN IN EACH GAME.")
        setContentView(ui.scroll)
        browse.requestFocus()
    }


    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (keyCode == KeyEvent.KEYCODE_BUTTON_B) return true // nothing above the start screen
        return super.onKeyUp(keyCode, event)
    }

    private fun play(id: String) = startActivity(Intent(this, PlayActivity::class.java).putExtra(PlayActivity.EXTRA_ID, id))

    private fun download(raw: String, thenPlay: Boolean = false) {
        val id = GistId.parse(raw)
        if (id == null) { status.text = "NOT A GIST ID OR PUZZLESCRIPT/GIST LINK."; return }
        status.text = "DOWNLOADING $id ..."
        io.execute {
            val msg = try {
                val g = fetcher.fetch(id)
                "DOWNLOADED ${g.title} by ${g.author}."
            } catch (e: FetchException.RateLimited) {
                "GITHUB RATE LIMIT REACHED (60 REQUESTS/HOUR). TRY AGAIN IN ${e.retryAfterSeconds / 60 + 1} MIN."
            } catch (e: Exception) {
                "DOWNLOAD FAILED: ${e.message}"
            }
            handler.post { pendingStatus = msg; render() }
        }
    }

    // ---- Save export and import (ADR 0006) ----

    private fun exportSaves() {
        val name = "sisyphus-saves-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date()) + ".zip"
        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip")
            .putExtra(Intent.EXTRA_TITLE, name), REQ_OUT)
    }

    private fun pickSaveImport() =
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"), REQ_IN)

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data ?: return
        if (resultCode != RESULT_OK) return
        when (requestCode) {
            REQ_OUT -> { status.text = "EXPORTING SAVES ..."; progress.dump { json -> background { SaveTransfer.export(this, cache, uri, json) } } }
            REQ_IN -> { status.text = "IMPORTING SAVES ..."; progress.dump { json -> importSaves(uri, json) } }
        }
    }

    private fun background(work: () -> String) = io.execute {
        val msg = try { work() } catch (e: Exception) { "FAILED: ${e.message}" }
        handler.post { pendingStatus = msg; render() }
    }

    private fun importSaves(uri: Uri, currentProgress: String) = io.execute {
        try {
            val r = SaveTransfer.import(this, cache, uri, currentProgress)
            handler.post {
                progress.restore(r.progressJson) { _ ->
                    pendingStatus = "IMPORTED ${r.notebookFiles} NOTEBOOK FILES. ${r.missing.size} GAMES TO DOWNLOAD. THE OLD SAVES WERE KEPT AS ${SaveTransfer.PREVIOUS.uppercase()}."
                    render()
                    if (r.missing.isNotEmpty()) downloadMissing(r.missing)
                }
            }
        } catch (e: Exception) {
            handler.post { pendingStatus = "IMPORT FAILED: ${e.message}"; render() }
        }
    }

    private fun downloadMissing(games: List<GameRef>) = io.execute {
        var ok = 0
        var last = ""
        for (g in games) {
            try { fetcher.fetch(g.id); ok++ } catch (e: FetchException.RateLimited) { last = " RATE LIMITED, SO GET THE REST FROM THE SHELF OR GALLERY LATER."; break } catch (e: Exception) { last = " ${g.title}: ${e.message}" }
        }
        handler.post { pendingStatus = "DOWNLOADED $ok OF ${games.size} GAMES FROM THE SAVE.$last"; render() }
    }

    companion object {
        private const val REQ_OUT = 11
        private const val REQ_IN = 12
    }
}

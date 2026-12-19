package io.github.twinportgames.sisyphus

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.widget.EditText
import android.widget.TextView
import io.github.twinportgames.sisyphus.puzzlescript.*
import java.io.File
import java.util.concurrent.Executors

/**
 * The PuzzleScript gallery browser. The official gallery list (titles, authors, gist IDs) is fetched from puzzlescript.net
 * when the user asks and kept on the device. A game's script is downloaded only when the user picks it.
 */
class BrowseActivity : Activity() {
    private lateinit var cache: GameCache
    private lateinit var fetcher: GistFetcher
    private lateinit var repo: GalleryRepo
    private lateinit var ui: LauncherUi
    private lateinit var status: TextView
    private var entries: List<GalleryEntry> = emptyList()
    private var query = ""
    private var shown = PAGE
    private var message: String? = null
    private var busy = false
    private val io = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cache = GameCache(File(filesDir, "puzzlescript"))
        fetcher = GistFetcher(cache)
        repo = GalleryRepo(File(filesDir, "gallery.json"))
        entries = repo.cached() ?: emptyList()
        render()
        if (entries.isEmpty()) refresh()
    }

    private fun render() {
        ui = LauncherUi(this)
        ui.title("GALLERY")
        ui.note("THE PUZZLESCRIPT GALLERY LIST FROM PUZZLESCRIPT.NET. PICK A GAME TO DOWNLOAD IT FROM ITS AUTHOR AND PLAY.")
        lateinit var search: EditText
        search = ui.input("SEARCH TITLE OR AUTHOR") { query = search.text.toString(); shown = PAGE; render() }
        search.setText(query)
        val back = ui.button({ "BACK" }) { finish() }
        ui.add(ui.button({ "SEARCH" }) { query = search.text.toString(); shown = PAGE; render() })
        ui.add(ui.button({ "REFRESH LIST" }) { refresh() })
        ui.add(back)
        status = ui.status()
        status.text = message ?: when {
            busy -> "WORKING ..."
            entries.isEmpty() -> "NO LIST YET. TAP REFRESH LIST."
            else -> ""
        }

        val matches = GalleryParser.filter(entries, query)
        if (entries.isNotEmpty()) ui.section("${matches.size} GAMES" + if (query.isNotBlank()) " MATCH" else "")
        for (e in matches.take(shown)) {
            val have = cache.load(e.id) != null
            ui.gameRow(ui.rowButton(e.title, "by ${e.author}", if (have) "PLAY" else "GET") { pick(e, have) })
        }
        if (matches.size > shown) ui.add(ui.button({ "MORE (${matches.size - shown} LEFT)" }) { shown += PAGE; render() }, 12)
        ui.note("GAMES BELONG TO THEIR AUTHORS AND ARE NEVER BUNDLED WITH THIS APP.")
        setContentView(ui.scroll)
        back.requestFocus()
    }

    private fun refresh() {
        if (busy) return
        busy = true; message = "FETCHING THE GALLERY LIST ..."; if (::status.isInitialized) status.text = message
        io.execute {
            val msg = try {
                val list = repo.refresh()
                handler.post { entries = list }
                "${list.size} GAMES IN THE GALLERY."
            } catch (e: Exception) { "COULD NOT GET THE LIST: ${e.message}" }
            handler.post { busy = false; message = msg; render() }
        }
    }

    private fun pick(e: GalleryEntry, have: Boolean) {
        if (have) { play(e.id); return }
        if (busy) return
        busy = true; status.text = "DOWNLOADING ${e.title} ..."
        io.execute {
            val err = try { fetcher.fetch(e.id); null } catch (x: FetchException.RateLimited) {
                "GITHUB RATE LIMIT REACHED (60 REQUESTS/HOUR). TRY AGAIN IN ${x.retryAfterSeconds / 60 + 1} MIN."
            } catch (x: Exception) { "DOWNLOAD FAILED: ${x.message}" }
            handler.post {
                busy = false
                if (err == null) { message = "DOWNLOADED ${e.title}."; render(); play(e.id) } else { message = err; render() }
            }
        }
    }

    private fun play(id: String) = startActivity(Intent(this, PlayActivity::class.java).putExtra(PlayActivity.EXTRA_ID, id))

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (LauncherUi.isBack(keyCode)) { finish(); return true }
        return super.onKeyUp(keyCode, event)
    }

    companion object { private const val PAGE = 40 }
}

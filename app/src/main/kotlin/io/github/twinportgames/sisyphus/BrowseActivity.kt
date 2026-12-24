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
    private val boulder = LauncherCompanion(this)

    override fun onResume() { super.onResume(); boulder.cover.onResume() }

    override fun onPause() { boulder.cover.onPause(); super.onPause() }
    override fun onStart() { super.onStart(); boulder.cover.onStart() }
    override fun onStop() { boulder.cover.onStop(); super.onStop() }
    override fun onDestroy() { boulder.cover.onFinish(); super.onDestroy() }
    override fun onTopResumedActivityChanged(isTop: Boolean) { super.onTopResumedActivityChanged(isTop); boulder.cover.onTopResumedActivityChanged(isTop) }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); boulder.cover.onWindowFocusChanged(hasFocus) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cache = GameCache(File(filesDir, "puzzlescript"))
        fetcher = GistFetcher(cache)
        repo = GalleryRepo(File(filesDir, "gallery.json"))
        entries = repo.cached() ?: emptyList()
        render()
        if (entries.isEmpty()) refresh()
    }

    /** After MORE, focus goes to the first newly shown game rather than staying on the button. */
    private var focusNext: String? = null

    private fun render() {
        val keep = focusNext?.let { LauncherUi.Place(it, 0, -1) } ?: if (::ui.isInitialized) ui.snapshot() else null
        focusNext = null
        ui = LauncherUi(this)
        val back = ui.button({ "BACK" }) { finish() }
        ui.header("GALLERY", back)
        ui.note("The PuzzleScript gallery list from puzzlescript.net. Pick a game to download it from its author and play.")
        lateinit var search: EditText
        search = ui.input("Search title or author") { query = search.text.toString(); shown = PAGE; render() }
        search.setText(query)
        ui.inputRow(search, ui.button({ "SEARCH" }) { query = search.text.toString(); shown = PAGE; render() })
        status = ui.status()
        status.text = message ?: when {
            busy -> "WORKING ..."
            entries.isEmpty() -> "NO LIST YET. CHOOSE REFRESH LIST."
            else -> ""
        }

        val matches = GalleryParser.filter(entries, query)
        ui.section(if (entries.isEmpty()) "Games" else "${matches.size} games" + if (query.isNotBlank()) " match" else "")
        var first: GridButton? = null
        for (e in matches.take(shown)) {
            val have = cache.load(e.id) != null
            val row = ui.rowButton("g:${e.id}", e.title, "by ${e.author}", if (have) "PLAY" else "GET") { pick(e, have) }
            if (first == null) first = row
            ui.gameRow(row, ui.iconButton("gsrc:${e.id}", GridButton.Glyph.SOURCE, "Open the source of ${e.title}") {
                try { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://gist.github.com/${e.id}"))) } catch (_: Exception) {}
            })
        }
        if (matches.size > shown) ui.add(ui.button({ "MORE (${matches.size - shown} LEFT)" }) { focusNext = "g:${matches[shown].id}"; shown += PAGE; render() }.also { it.tag = "more" })
        val refreshButton = ui.button({ "REFRESH LIST" }) { refresh() }
        ui.add(refreshButton)
        ui.note("Games belong to their authors and are never bundled with this app.")
        ui.show(keep, first ?: refreshButton)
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

    // Swallow the back button's key-down too, so Android does not turn it into a fallback key (BACK, or DPAD_CENTER
    // when the Nintendo layout makes the south button back).
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (boulder.onPushKey(event)) return true
        if (LauncherUi.isBack(event)) { if (event.repeatCount == 0) backDown = true; return true }
        return super.onKeyDown(keyCode, event)
    }

    /** Set by a Back/B press that started on this screen: a key-up left over from the screen before must not close it. */
    private var backDown = false

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (boulder.onPushKey(event)) return true
        if (LauncherUi.isBack(event)) { if (backDown) { backDown = false; finish() }; return true }
        return super.onKeyUp(keyCode, event)
    }

    companion object { private const val PAGE = 40 }
}

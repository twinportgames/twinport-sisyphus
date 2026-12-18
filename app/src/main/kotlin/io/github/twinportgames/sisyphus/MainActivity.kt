package io.github.twinportgames.sisyphus

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.inputmethod.EditorInfo
import android.widget.*
import io.github.twinportgames.sisyphus.puzzlescript.*
import java.io.File
import java.util.concurrent.Executors

/** Sisyphus's own start screen: download by gist ID or URL, the shelf, and downloaded games. Functional only. */
class MainActivity : Activity() {
    private lateinit var cache: GameCache
    private lateinit var fetcher: GistFetcher
    private lateinit var list: LinearLayout
    private lateinit var status: TextView
    private val io = Executors.newSingleThreadExecutor()
    private val ui = Handler(Looper.getMainLooper())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cache = GameCache(File(filesDir, "puzzlescript"))
        fetcher = GistFetcher(cache)
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(32, 32, 32, 32) }
        scroll.addView(list)
        setContentView(scroll)
        render()
    }

    private fun render() {
        list.removeAllViews()
        list.addView(TextView(this).apply { text = "Sisyphus - PuzzleScript"; textSize = 24f })

        val input = EditText(this).apply {
            hint = "Gist ID or URL (puzzlescript.net/play.html?p=...)"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            imeOptions = EditorInfo.IME_ACTION_DONE
            setSingleLine()
        }
        val dl = Button(this).apply { text = "Download" }
        val go = { download(input.text.toString()) }
        dl.setOnClickListener { go() }
        input.setOnEditorActionListener { _, _, _ -> go(); true }
        list.addView(input)
        list.addView(dl)
        status = TextView(this)
        list.addView(status)

        val downloaded = cache.list()
        list.addView(TextView(this).apply { text = "Downloaded"; textSize = 18f; setPadding(0, 24, 0, 8) })
        if (downloaded.isEmpty()) list.addView(TextView(this).apply { text = "Nothing downloaded yet." })
        for (g in downloaded) list.addView(downloadedRow(g))

        list.addView(TextView(this).apply { text = "Shelf"; textSize = 18f; setPadding(0, 24, 0, 8) })
        for (e in Shelf.load(this)) {
            val have = cache.load(e.id) != null
            list.addView(row("${e.title}\nby ${e.author}  (gist ${e.id})\n${e.sourcePage.removePrefix("https://")}", if (have) "Play" else "Download") {
                if (have) play(e.id) else download(e.id)
            })
        }
        list.addView(TextView(this).apply {
            text = "Games are downloaded from their authors' public gists at your request and are never bundled with this app."
            textSize = 12f; setPadding(0, 32, 0, 0)
        })
    }

    private fun downloadedRow(g: CachedGame): LinearLayout {
        val r = row("${g.title}\nby ${g.author}" + (g.owner?.let { "  (gist by $it)" } ?: ""), "Play") { play(g.id) }
        r.addView(Button(this).apply { text = "Delete"; setOnClickListener { cache.delete(g.id); render() } })
        r.addView(TextView(this).apply {
            text = "source"; setPadding(16, 0, 0, 0)
            setOnClickListener { startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(g.sourceUrl))) }
        })
        return r
    }

    private fun row(label: String, action: String, onClick: () -> Unit) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = android.view.Gravity.CENTER_VERTICAL
        addView(TextView(context).apply { text = label }, LinearLayout.LayoutParams(0, -2, 1f))
        addView(Button(context).apply { text = action; setOnClickListener { onClick() } })
    }

    private fun play(id: String) = startActivity(Intent(this, PlayActivity::class.java).putExtra(PlayActivity.EXTRA_ID, id))

    private fun download(raw: String) {
        val id = GistId.parse(raw)
        if (id == null) { status.text = "Not a gist ID or PuzzleScript/gist URL."; return }
        status.text = "Downloading $id ..."
        io.execute {
            val msg = try {
                val g = fetcher.fetch(id)
                "Downloaded ${g.title} by ${g.author}."
            } catch (e: FetchException.RateLimited) {
                "GitHub rate limit reached (60 requests/hour without sign-in). Try again in ${e.retryAfterSeconds / 60 + 1} min."
            } catch (e: Exception) {
                "Download failed: ${e.message}"
            }
            ui.post { render(); status.text = msg }
        }
    }
}

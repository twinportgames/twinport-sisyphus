package io.github.twinportgames.sisyphus

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import android.widget.TextView
import io.github.twinportgames.sisyphus.core.Prefs
import io.github.twinportgames.sisyphus.core.TouchControlsMode
import io.github.twinportgames.sisyphus.puzzlescript.*
import io.github.twinportgames.updater.TwinportUpdater
import io.github.twinportgames.updater.R as UR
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
    private val confirm = LauncherConfirm(this)
    private lateinit var status: TextView
    /** The update check's latest line, repeated under CHECK FOR UPDATES NOW so the answer shows where the button was pressed. */
    private var updateLine: TextView? = null
    private var updateText = ""
    private lateinit var progress: ProgressStore
    private var pendingStatus: String? = null
    private val io = Executors.newSingleThreadExecutor()
    private val handler = Handler(Looper.getMainLooper())
    private val boulder = LauncherCompanion(this)
    private lateinit var updates: LauncherUpdates

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        cache = GameCache(File(filesDir, "puzzlescript"))
        // 0.2.1: notebooks move out of the game folders (verified copy; the old copy is kept as notes-backup until the next start).
        try { cache.migrateNotes().failed.forEach { android.util.Log.w("Sisyphus", "notebook of $it not moved; still read from the game folder") } }
        catch (e: Exception) { android.util.Log.w("Sisyphus", "notebook move skipped", e) }
        fetcher = GistFetcher(cache)
        progress = ProgressStore(this)
        updates = LauncherUpdates(
            TwinportUpdater.create(this, repo = "twinportgames/twinport-sisyphus", expectedCertSha256 = SERIES_CERT, apiBase = BuildConfig.UPDATE_API_BASE),
            say = { status.text = it; updateText = it; updateLine?.let { l -> l.text = it; l.visibility = View.VISIBLE } },
            redraw = { val keep = status.text; render(); status.text = keep },
        )
        render()
    }

    override fun onResume() {
        super.onResume()
        // A game may have been downloaded in the browser, or played, meanwhile.
        if (::ui.isInitialized) { val keep = status.text; render(); status.text = keep }
        refreshLevels()
        boulder.cover.onResume()
        updates.checkIfDue() // start screen only, at most once a day (ADR 0021)
    }

    override fun onPause() { confirm.close(); boulder.cover.onPause(); super.onPause() } // a paused launcher drops the question (DeleteConfirm.dismiss)
    override fun onStart() { super.onStart(); boulder.cover.onStart() }
    override fun onStop() { boulder.cover.onStop(); super.onStop() }
    override fun onTopResumedActivityChanged(isTop: Boolean) { super.onTopResumedActivityChanged(isTop); boulder.cover.onTopResumedActivityChanged(isTop) }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); boulder.cover.onWindowFocusChanged(hasFocus) }

    override fun onDestroy() { boulder.cover.onFinish(); progress.close(); super.onDestroy() }

    /** Which downloaded games have progress, read from the player's own saved state. */
    private var started: Set<String> = emptySet()

    private fun refreshLevels() = progress.dump { json ->
        val now = try {
            val o = org.json.JSONObject(json)
            o.keys().asSequence().filter { it.startsWith(PLAY_URL) && (o.optString(it).toIntOrNull() ?: 0) > 0 }
                .map { it.removePrefix(PLAY_URL) }.toSet()
        } catch (e: Exception) { emptySet() }
        if (now != started) { started = now; val keep = status.text; render(); status.text = keep }
    }

    private fun render() {
        confirm.close() // a re-render replaces the screen the box stood over; nothing is deleted
        val keep = if (::ui.isInitialized) ui.snapshot() else null
        ui = LauncherUi(this)
        val gallery = ui.primary({ "GALLERY" }) { startActivity(Intent(this, BrowseActivity::class.java)) }
        ui.header("SISYPHUS", gallery)
        ui.note("PuzzleScript games. None are included: each one is downloaded from its author.")
        status = ui.status()
        pendingStatus?.let { status.text = it; pendingStatus = null }
        updateSection()

        val downloaded = cache.list()
        ui.section("On this device")
        var first: GridButton? = null
        if (downloaded.isEmpty()) ui.note("Nothing downloaded yet. Pick a game from the shelf below, or open the gallery.")
        for (g in downloaded) {
            val row = ui.rowButton("dev:${g.id}", g.title, "by ${g.author}", if (g.id in started) "CONTINUE" else "PLAY") { play(g.id) }
            if (first == null) first = row
            ui.gameRow(
                row,
                ui.iconButton("dsrc:${g.id}", GridButton.Glyph.SOURCE, "Open the source of ${g.title}") { openSource(g.sourceUrl) },
                ui.iconButton("del:${g.id}", GridButton.Glyph.DELETE, "Delete ${g.title}") { askDelete(g.id, g.title) },
            )
        }

        ui.section("Shelf")
        for (e in Shelf.load(this)) {
            val have = cache.load(e.id) != null
            val row = ui.rowButton("shelf:${e.id}", e.title, "by ${e.author}", if (have) "PLAY" else "GET") { if (have) play(e.id) else download(e.id, thenPlay = false) }
            if (first == null) first = row
            ui.gameRow(row, ui.iconButton("ssrc:${e.id}", GridButton.Glyph.SOURCE, "Open the source of ${e.title}") { openSource(e.sourcePage) })
        }

        ui.section("Add a game")
        lateinit var input: EditText
        input = ui.input("Gist ID or PuzzleScript link") { download(input.text.toString()) }
        ui.inputRow(input, ui.button({ "DOWNLOAD" }) { download(input.text.toString()) })

        ui.section("Saves")
        ui.buttonPair(ui.button({ "EXPORT SAVES" }) { exportSaves() }, ui.button({ "IMPORT SAVES" }) { pickSaveImport() })

        val prefs = Prefs(this)
        ui.section("Settings")
        ui.settingRow("set:fps", "FPS counter", "Shows frames per second on the second screen.", listOf("OFF", "ON"),
            { if (prefs.fpsCounter) 1 else 0 }) { prefs.fpsCounter = it == 1 }
        val modes = TouchControlsMode.entries
        ui.settingRow("set:touch", "Touch controls", "Undo and Restart buttons. Auto hides them after gamepad use.",
            modes.map { it.label.uppercase() }, { prefs.touchControls.ordinal }) { prefs.touchControls = modes[it] }
        val onOff = listOf("OFF", "ON")
        ui.settingRow("set:bshake", "Boulder: shake", "The second screen shakes a little when the boulder lands.", onOff,
            { if (prefs.boulderShake) 1 else 0 }) { prefs.boulderShake = it == 1 }
        ui.settingRow("set:bimpact", "Boulder: impact frames", "Two quick flash frames when it lands.", onOff,
            { if (prefs.boulderImpact) 1 else 0 }) { prefs.boulderImpact = it == 1 }
        ui.settingRow("set:bsound", "Boulder: sound", "A thud when it lands and a chime at the flag.", onOff,
            { if (prefs.boulderSound) 1 else 0 }) { prefs.boulderSound = it == 1 }
        ui.settingRow("set:brumble", "Boulder: rumble", "A short vibration when it lands.", onOff,
            { if (prefs.boulderRumble) 1 else 0 }) { prefs.boulderRumble = it == 1 }
        ui.settingRow("set:upd", getString(UR.string.twinport_updater_auto_check), updates.autoCheckDetail, listOf("OFF", "ON"),
            { if (updates.autoCheck) 1 else 0 }) { updates.autoCheck = it == 1 }
        ui.settingRow("set:updtest", getString(UR.string.twinport_updater_include_test_builds), "Also offers pre-releases. Off is safest.",
            listOf("OFF", "ON"), { if (updates.includeTestBuilds) 1 else 0 }) { updates.includeTestBuilds = it == 1 }
        val manager = updates.manager
        if (manager != null) ui.note("UPDATES VIA ${manager.uppercase()}")
        else ui.add(ui.button({ getString(UR.string.twinport_updater_check_now).uppercase() }) { updates.checkNow() })
        updateLine = ui.note(updateText).also { it.visibility = if (updateText.isEmpty()) View.GONE else View.VISIBLE }
        ui.note("Games belong to their authors. Each game shows its author and a link to its source.")
        ui.show(keep, first ?: gallery)
    }

    /** An offered update, or Android's install permission still to grant, as a section at the top of the start screen. */
    private fun updateSection() {
        updates.offer?.let { (offer, _) ->
            ui.section("Update")
            ui.note("Sisyphus ${offer.release.tag} is out.\n" + LauncherUpdates.shortNotes(offer.notes))
            ui.buttonTriple(
                ui.primary({ "UPDATE" }) { updates.choose { it.update() } },
                ui.button({ "LATER" }) { updates.choose { it.later() } },
                ui.button({ "SKIP THIS VERSION" }) { updates.choose { it.skipThisVersion() } },
            )
        }
        if (updates.allowInstalls != null) {
            ui.section("Update")
            ui.note("To install the update, allow Sisyphus to install apps in Android's settings, then check again.")
            ui.add(ui.button({ "OPEN THE SETTING" }) { updates.openInstallSetting() })
        }
    }

    private fun openSource(url: String) = try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) {}


    // Swallow the back button's key-down too, so Android does not turn it into a fallback key (BACK, or DPAD_CENTER
    // when the Nintendo layout makes the south button back).
    // While the delete question is up it takes every key (ADR 0014); the rule is the shared DeleteConfirm.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean = if (confirm.isOpen) confirm.key(event) else super.dispatchKeyEvent(event)

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (boulder.onPushKey(event)) return true
        if (LauncherUi.isBack(event)) return true
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (boulder.onPushKey(event)) return true
        if (LauncherUi.isBack(event)) return true // nothing above the start screen
        return super.onKeyUp(keyCode, event)
    }

    /** The ✕ on a downloaded game: asks first (deletes need a confirm); its notebook and progress are kept (0.2.1). */
    private fun askDelete(id: String, title: String) {
        val from = currentFocus
        confirm.show("DELETE ${title.uppercase()}?",
            "Your notebook and progress are kept, and come back if you download the game again.",
            ui.scroll, from) { cache.delete(id); render() }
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
        /** SHA-256 of the Twinport series signing certificate; updates must be signed with it (ADR 0006, ADR 0021). */
        private const val SERIES_CERT = "5db2f222cf518aa5579b8147cd09a6ccd5e33a32fc92a696c6484e9375460e61"
        private const val PLAY_URL = "https://www.puzzlescript.net/play.html?p="
    }
}

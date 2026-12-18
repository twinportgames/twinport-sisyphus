package io.github.twinportgames.sisyphus

import android.app.Activity
import android.app.Presentation
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.drawerlayout.widget.DrawerLayout
import io.github.twinportgames.sisyphus.core.*
import io.github.twinportgames.sisyphus.puzzlescript.*
import java.io.File

/** Plays one cached game. Dual-screen when a presentation display exists, otherwise a drawer. */
class PlayActivity : Activity() {
    private lateinit var game: CachedGame
    private lateinit var cache: GameCache
    private lateinit var prefs: Prefs
    private lateinit var web: PuzzleScriptView
    private lateinit var dm: DisplayManager
    private var companion: GameCompanion? = null
    private var presentation: Presentation? = null
    private var drawer: DrawerLayout? = null
    private var drawerHost: FrameLayout? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastState = CompanionState.EMPTY
    private val heldKeys = mutableSetOf<Int>()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshCompanionTarget()
        override fun onDisplayRemoved(displayId: Int) = refreshCompanionTarget()
        override fun onDisplayChanged(displayId: Int) {}
    }

    private val poller = object : Runnable {
        override fun run() {
            web.pollState { st ->
                if (st != null) { lastState = st; companion?.onState(st) }
            }
            handler.postDelayed(this, 400)
        }
    }

    private fun host(wide: Boolean) = object : CompanionHost {
        override val game get() = this@PlayActivity.game.let { GameInfo(it.id, it.title, it.author, it.owner, it.sourceUrl) }
        override val layout get() = prefs.layout
        override val wide = wide
        override val controlsReference get() = listOf(
            "MOVE      D-PAD / ARROWS",
            "ACTION    ${InputMapper.actionLabel(prefs.layout)}  /  X",
            "UNDO      ${InputMapper.undoLabel(prefs.layout)}  /  Z",
            "RESTART   Y  /  R",
        )
        override fun perform(action: GameAction) = web.tapKey(if (action == GameAction.UNDO) PsKey.UNDO else PsKey.RESTART)
        override fun notesDir(): File = cache.notesDir(this@PlayActivity.game.id)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        cache = GameCache(File(filesDir, "puzzlescript"))
        val id = intent.getStringExtra(EXTRA_ID) ?: return finish()
        game = cache.load(id) ?: return finish()
        dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        CompanionRegistry.default = { GenericCompanion(showFps = false) } // no FPS counter in Sisyphus

        web = PuzzleScriptView(this)
        val frame = FrameLayout(this)
        frame.addView(web, FrameLayout.LayoutParams(-1, -1))
        val dl = DrawerLayout(this)
        dl.addView(frame, DrawerLayout.LayoutParams(-1, -1))
        val panel = FrameLayout(this)
        dl.addView(panel, DrawerLayout.LayoutParams((380 * resources.displayMetrics.density).toInt(), -1, Gravity.END))
        drawer = dl
        drawerHost = panel
        // A small tab to open the panels in single-screen mode.
        val tab = TextView(this).apply {
            text = "PANELS"; textSize = 12f; setTextColor(0xCCFFFFFF.toInt()); setBackgroundColor(0x66000000)
            setPadding(24, 8, 24, 8)
            setOnClickListener { dl.openDrawer(Gravity.END) }
            visibility = View.GONE
        }
        frame.addView(tab, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
        tab.tag = "tab"
        setContentView(dl)
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or View.SYSTEM_UI_FLAG_LAYOUT_STABLE

        web.loadGame(game)
        dm.registerDisplayListener(displayListener, handler)
        refreshCompanionTarget()
    }

    /** Picks the companion screen (Presentation) when a second display exists, else the drawer. */
    private fun refreshCompanionTarget() {
        val display: Display? = dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)
            .firstOrNull { it.displayId != Display.DEFAULT_DISPLAY }
        val current = presentation?.display
        if (display != null && current?.displayId == display.displayId) return
        companion?.onDestroy()
        presentation?.dismiss(); presentation = null
        drawerHost?.removeAllViews()
        val c = CompanionRegistry.forGame(game.id)
        companion = c
        if (display != null) {
            drawer?.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
            setTab(false)
            presentation = CompanionPresentation(this, display) { e -> dispatchKeyEvent(e) }.also {
                it.setContentView(c.createView(it.context, host(true)))
                it.show()
            }
        } else {
            drawer?.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            setTab(true)
            drawerHost?.addView(c.createView(this, host(false)), ViewGroup.LayoutParams(-1, -1))
        }
        c.onState(lastState)
    }

    private fun setTab(visible: Boolean) {
        ((drawer?.getChildAt(0) as? FrameLayout)?.findViewWithTag<View>("tab"))?.visibility = if (visible) View.VISIBLE else View.GONE
    }

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        if (e.keyCode == KeyEvent.KEYCODE_BUTTON_SELECT && e.action == KeyEvent.ACTION_DOWN && presentation == null) {
            drawer?.let { if (it.isDrawerOpen(Gravity.END)) it.closeDrawers() else it.openDrawer(Gravity.END) }
            return true
        }
        val ps = InputMapper.map(e.keyCode, prefs.layout) ?: return super.dispatchKeyEvent(e)
        when (e.action) {
            KeyEvent.ACTION_DOWN -> if (heldKeys.add(ps) || e.repeatCount > 0 && ps >= 37 && ps <= 40) web.key(ps, true)
            KeyEvent.ACTION_UP -> { heldKeys.remove(ps); web.key(ps, false) }
        }
        return true
    }

    override fun onPause() {
        super.onPause()
        companion?.onPause()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(poller)
        handler.post(poller)
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacks(poller)
    }

    override fun onDestroy() {
        if (::dm.isInitialized) dm.unregisterDisplayListener(displayListener)
        handler.removeCallbacks(poller)
        companion?.onDestroy()
        presentation?.dismiss()
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID = "gist_id"
    }
}

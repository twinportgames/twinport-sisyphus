package io.github.twinportgames.sisyphus

import android.app.Activity
import io.github.twinportgames.sisyphus.core.Pads
import io.github.twinportgames.companionfocus.CompanionHost as CoverHost
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.InputDevice
import android.view.MotionEvent
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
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
    /** The companion window on the second display, its lifetime and the controller's focus (twinport-companion-focus, ADR 0015). */
    private var cover: CoverHost? = null
    private var drawer: DrawerLayout? = null
    private var drawerHost: FrameLayout? = null
    private val handler = Handler(Looper.getMainLooper())
    private var lastState = CompanionState.EMPTY
    private val held = HeldKeys()
    private lateinit var policy: TouchControlsPolicy
    private val menuModel = PauseMenuModel()
    private lateinit var menu: PauseMenuView
    private var menuOpen = false
    private val repeater = DirectionRepeater()
    private var axisDir: Int? = null
    private var lastBackAt = 0L
    private val backCallback = OnBackInvokedCallback { handleBack() }

    private val axisTicker = object : Runnable {
        override fun run() {
            fireDirection(repeater.update(axisDir, SystemClock.uptimeMillis()))
            if (repeater.isHeld) handler.postDelayed(this, 30)
        }
    }


    private val poller = object : Runnable {
        override fun run() {
            web.pollState(prefs.fpsCounter) { st ->
                if (st != null) { lastState = st; companion?.onState(st) }
            }
            handler.postDelayed(this, 400)
        }
    }

    private fun host(wide: Boolean) = object : CompanionHost {
        override val game get() = this@PlayActivity.game.let { GameInfo(it.id, it.title, it.author, it.owner, it.sourceUrl) }
        override val wide = wide
        override val controlsReference get() = InputMapper.controlsReference()
        override fun perform(action: GameAction) = web.tapKey(if (action == GameAction.UNDO) PsKey.UNDO else PsKey.RESTART)
        override fun notesDir(): File = cache.notesDir(this@PlayActivity.game.id)
        override fun captureTopScreen(onResult: (android.graphics.Bitmap?) -> Unit) = web.captureCanvas(onResult)
        override fun setTextEditing(active: Boolean, editor: View?) {
            cover?.presentation?.setTextEntry(active, editor)
            if (active) releaseHeldKeys() // the companion window is about to take focus, so no key-up would arrive
        }
        // Armed, the companion window is focusable, so the first tap on the page brings the keyboard up (companion-focus 6f11f50).
        override fun setTextToolArmed(armed: Boolean) { cover?.presentation?.armTextEntry(armed) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        policy = TouchControlsPolicy(prefs.touchControls)
        cache = GameCache(File(filesDir, "puzzlescript"))
        val id = intent.getStringExtra(EXTRA_ID) ?: return finish()
        game = cache.load(id) ?: return finish()
        dm = getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        CompanionRegistry.default = { GenericCompanion(showFps = true) } // the counter itself is switched in the launcher settings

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
            text = "PANELS"; PixelFont.style(this, PixelFont.unit(context, 1.2f), 2)
            setTextColor(Paper.WHITE); setBackgroundColor(Paper.INK)
            setPadding(24, 12, 24, 12)
            setOnClickListener { dl.openDrawer(Gravity.END) }
            visibility = View.GONE
        }
        frame.addView(tab, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
        tab.tag = "tab"
        menu = PauseMenuView(this, menuModel, ::menuLabel, ::chooseMenuItem).also { it.visibility = View.GONE }
        frame.addView(menu, FrameLayout.LayoutParams(-1, -1))
        setContentView(dl)
        io.github.twinportgames.sisyphus.core.Immersive.apply(window)

        web.loadGame(game)
        cover = CoverHost(this, content = { p -> companionView(p.context, wide = true) },
            onChanged = { dual -> useDrawer(!dual) }, log = ::logInput,
            onCompanionTouch = { e -> if (e.actionMasked == MotionEvent.ACTION_DOWN) onTouched() })
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback)
    }

    /** A fresh companion and its view; the one before it, if any, is let go. */
    private fun companionView(context: Context, wide: Boolean): View {
        companion?.onDestroy()
        val c = CompanionRegistry.forGame(game.id)
        companion = c
        val v = c.createView(context, host(wide))
        c.onState(lastState)
        c.setTouchButtonsVisible(policy.buttonsVisible)
        c.setPaused(menuOpen)
        return v
    }

    /** Single screen: the companion goes in the drawer. With a second display the cover holds it and the drawer stays shut. */
    private fun useDrawer(on: Boolean) {
        drawerHost?.removeAllViews()
        if (on) {
            drawer?.setDrawerLockMode(DrawerLayout.LOCK_MODE_UNLOCKED)
            setTab(true)
            drawerHost?.addView(companionView(this, wide = false), ViewGroup.LayoutParams(-1, -1))
        } else {
            drawer?.setDrawerLockMode(DrawerLayout.LOCK_MODE_LOCKED_CLOSED)
            setTab(false)
        }
    }

    private fun setTab(visible: Boolean) {
        ((drawer?.getChildAt(0) as? FrameLayout)?.findViewWithTag<View>("tab"))?.visibility = if (visible) View.VISIBLE else View.GONE
    }

    // --- input ---

    private fun logInput(msg: String) {
        // Debug aid: adb shell setprop log.tag.SisyphusInput D. Error priority because this device drops lower ones.
        if (Log.isLoggable(INPUT_TAG, Log.DEBUG)) Log.e(INPUT_TAG, msg)
    }

    private fun noteGamepad() {
        policy.onGamepadInput()
        companion?.setTouchButtonsVisible(policy.buttonsVisible)
    }

    private fun onTouched() {
        policy.onTouch()
        companion?.setTouchButtonsVisible(policy.buttonsVisible)
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            logInput("TOUCH dev=${ev.deviceId} src=0x${Integer.toHexString(ev.source)} x=${ev.x} y=${ev.y}")
            onTouched()
        }
        return super.dispatchTouchEvent(ev)
    }

    /** A key from the keyboard (not the pad) while a notebook text note is being typed. */
    private fun typingNote(e: KeyEvent) = companion?.isTextEditing == true && !InputMapper.isPhysicalGamepad(e.source, e.deviceId)

    override fun dispatchKeyEvent(e: KeyEvent): Boolean {
        cover?.trackKey(e)
        logInput("KEY ${if (e.action == KeyEvent.ACTION_DOWN) "DOWN" else "UP"} ${KeyEvent.keyCodeToString(e.keyCode)} " +
            "dev=${e.deviceId} name=${e.device?.name} src=0x${Integer.toHexString(e.source)} rep=${e.repeatCount} menu=$menuOpen")
        if (InputMapper.isPhysicalGamepad(e.source, e.deviceId)) noteGamepad()
        if (e.keyCode == KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(e)
        if (typingNote(e)) return super.dispatchKeyEvent(e) // soft keyboard typing a notebook text note
        if (menuOpen) return menuKey(e)
        if (InputMapper.isMenuKey(e.keyCode)) {
            if (e.action == KeyEvent.ACTION_DOWN && e.repeatCount == 0) openMenu()
            return true
        }
        val ps = InputMapper.map(e.keyCode) ?: return super.dispatchKeyEvent(e)
        when (e.action) {
            KeyEvent.ACTION_DOWN -> if (held.down(ps, e.repeatCount > 0, PsKey.isDirection(ps))) web.key(ps, true)
            KeyEvent.ACTION_UP -> if (held.up(ps)) web.key(ps, false)
        }
        return true
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        cover?.trackMotion(ev)
        if (ev.source and InputDevice.SOURCE_JOYSTICK != 0 && ev.actionMasked == MotionEvent.ACTION_MOVE) {
            val hx = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
            val hy = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)
            val sx = ev.getAxisValue(MotionEvent.AXIS_X)
            val sy = ev.getAxisValue(MotionEvent.AXIS_Y)
            logInput("MOTION dev=${ev.deviceId} src=0x${Integer.toHexString(ev.source)} hat=($hx,$hy) stick=($sx,$sy)")
            val dir = AxisDirection.resolve(hx, hy, sx, sy)
            if (dir != null && InputMapper.isPhysicalGamepad(ev.source, ev.deviceId)) noteGamepad()
            axisDir = dir
            fireDirection(repeater.update(dir, SystemClock.uptimeMillis()))
            handler.removeCallbacks(axisTicker)
            if (repeater.isHeld) handler.postDelayed(axisTicker, 30)
            return true
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    /** A hat or stick direction fired: moves the menu selection, or the player. */
    private fun fireDirection(dir: Int?) {
        when {
            dir == null -> {}
            menuOpen -> when (dir) { PsKey.UP -> moveMenu(-1); PsKey.DOWN -> moveMenu(1) }
            else -> web.tapKey(dir)
        }
    }

    // --- pause menu ---

    private fun menuLabel(item: PauseItem) = when (item) {
        PauseItem.RESUME -> "RESUME"
        PauseItem.RESTART -> "RESTART LEVEL"
        PauseItem.TOUCH_CONTROLS -> "TOUCH CONTROLS: ${policy.mode.label.uppercase()}"
        PauseItem.FPS_COUNTER -> "FPS COUNTER: ${if (prefs.fpsCounter) "ON" else "OFF"}"
        PauseItem.BACK_TO_SHELF -> "BACK TO SHELF"
    }

    private fun openMenu() {
        if (menuOpen) return
        releaseHeldKeys()
        drawer?.closeDrawers()
        menuModel.reset()
        menu.applyStyle(PixelStyle.from(lastState, resources.displayMetrics.density))
        menu.refresh()
        menu.visibility = View.VISIBLE
        menuOpen = true
        companion?.setPaused(true)
    }

    private fun closeMenu() {
        menu.visibility = View.GONE
        menuOpen = false
        companion?.setPaused(false)
    }

    private fun moveMenu(delta: Int) { menuModel.move(delta); menu.refresh() }

    private fun chooseMenuItem(item: PauseItem) {
        when (item) {
            PauseItem.RESUME -> closeMenu()
            PauseItem.RESTART -> { closeMenu(); web.tapKey(PsKey.RESTART) }
            PauseItem.TOUCH_CONTROLS -> {
                policy.mode = policy.mode.next()
                prefs.touchControls = policy.mode
                companion?.setTouchButtonsVisible(policy.buttonsVisible)
                menu.refresh()
            }
            PauseItem.FPS_COUNTER -> {
                prefs.fpsCounter = !prefs.fpsCounter // the state poll reads it each time; the header follows now
                companion?.setFpsEnabled(prefs.fpsCounter)
                menu.refresh()
            }
            PauseItem.BACK_TO_SHELF -> finish()
        }
    }

    /** Menu navigation: D-pad up and down, the button printed A (or X, Enter) chooses, B (or Z), Start and Select close. */
    private fun menuKey(e: KeyEvent): Boolean {
        if (e.action != KeyEvent.ACTION_DOWN) return true
        when (e.keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> moveMenu(-1)
            KeyEvent.KEYCODE_DPAD_DOWN -> moveMenu(1)
            KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_DPAD_CENTER ->
                if (e.repeatCount == 0) chooseMenuItem(menuModel.current)
            KeyEvent.KEYCODE_Z, KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_SELECT ->
                if (e.repeatCount == 0) closeMenu()
            else -> when { // BUTTON_A accepts, BUTTON_B backs out, as the system sends them
                Pads.isAccept(e) -> if (e.repeatCount == 0) chooseMenuItem(menuModel.current)
                Pads.isBack(e) -> if (e.repeatCount == 0) closeMenu()
            }
        }
        return true
    }

    /** Back opens the menu, and closes it again. Only "Back to shelf" leaves the game. */
    private fun handleBack() {
        val now = SystemClock.uptimeMillis()
        if (now - lastBackAt < 250) return // one press can reach us through both back paths
        lastBackAt = now
        logInput("BACK menu=$menuOpen")
        if (menuOpen) closeMenu() else openMenu()
    }

    @Suppress("OVERRIDE_DEPRECATION", "DEPRECATION")
    override fun onBackPressed() = handleBack()

    /** Sends key-up for every game key still held, and stops the stick and D-pad repeat. */
    private fun releaseHeldKeys() {
        held.releaseAll().forEach { web.key(it, false) }
        axisDir = null
        repeater.update(null, SystemClock.uptimeMillis())
        handler.removeCallbacks(axisTicker)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) releaseHeldKeys() else io.github.twinportgames.sisyphus.core.Immersive.apply(window)
        cover?.onWindowFocusChanged(hasFocus)
    }

    override fun onTopResumedActivityChanged(isTop: Boolean) {
        super.onTopResumedActivityChanged(isTop)
        cover?.onTopResumedActivityChanged(isTop)
    }

    override fun onStart() {
        super.onStart()
        cover?.onStart()
    }

    override fun onPause() {
        super.onPause()
        releaseHeldKeys()
        companion?.onPause()
        cover?.onPause()
    }

    override fun onResume() {
        super.onResume()
        handler.removeCallbacks(poller)
        handler.post(poller)
        cover?.onResume()
    }

    override fun onStop() {
        cover?.onStop()
        super.onStop()
        handler.removeCallbacks(poller)
    }

    override fun onDestroy() {
        cover?.onFinish()
        handler.removeCallbacks(poller)
        handler.removeCallbacks(axisTicker)
        if (Build.VERSION.SDK_INT >= 33) onBackInvokedDispatcher.unregisterOnBackInvokedCallback(backCallback)
        companion?.onDestroy()
        if (::web.isInitialized) web.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_ID = "gist_id"
        const val INPUT_TAG = "SisyphusInput"
    }
}

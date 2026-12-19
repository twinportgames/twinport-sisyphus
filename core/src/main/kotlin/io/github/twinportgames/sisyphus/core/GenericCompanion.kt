package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * The generic companion screen: attribution, level number, undo/restart, controls reference, FPS
 * counter and paged notebook, drawn in the running game's own palette and pixel scale (ADR 0012). It shows
 * only what the game itself shows: no level list, names or totals.
 */
class GenericCompanion(private val showFps: Boolean = false) : GameCompanion {
    private var host: CompanionHost? = null
    private var notebook: NotebookView? = null
    private var lastState = CompanionState.EMPTY
    private val restyle = mutableListOf<(PixelStyle) -> Unit>()
    private var lastStyleKey = ""
    private var levelText: TextView? = null
    private var fpsText: TextView? = null
    private var fpsOn = false
    private var density = 1f
    private var root: View? = null
    private var overlayRoot: android.view.ViewGroup? = null
    private var controlsView: TextView? = null
    private var touchRow: View? = null
    private var touchVisible = true

    override fun createView(context: Context, host: CompanionHost): View {
        this.host = host
        density = context.resources.displayMetrics.density
        fpsOn = showFps && Prefs(context).fpsCounter
        val g = host.game
        val pad = (12 * density).toInt()

        fun text(size: Float, bold: Boolean = true, tint: ((PixelStyle) -> Int)? = null) = TextView(context).apply {
            typeface = Typeface.create(Typeface.MONOSPACE, if (bold) Typeface.BOLD else Typeface.NORMAL)
            textSize = size
            paint.isAntiAlias = false
            restyle += { s -> setTextColor(tint?.invoke(s) ?: s.fg) }
        }

        val title = text(26f).apply { this.text = g.title.uppercase() }
        val author = text(16f).apply { this.text = "BY ${g.author}".uppercase() }
        val credit = text(12f, bold = false).apply {
            val by = g.owner?.let { "gist by $it  |  " } ?: ""
            this.text = "$by${g.sourceUrl.removePrefix("https://")}"
            setOnClickListener { try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(g.sourceUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {} }
        }
        levelText = text(22f)
        val buttons = mutableListOf<PixelButton>()
        fun button(label: () -> String, size: Float = 28f, filled: Boolean = true, tap: () -> Unit) =
            PixelButton(context, label, tap).also { it.filled = filled; it.textSizePx = size * density; buttons += it; restyle += { s -> it.applyStyle(s) } }

        val undo = button({ "UNDO" }, 34f) { host.perform(GameAction.UNDO) }
        val restart = button({ "RESTART" }, 34f) { host.perform(GameAction.RESTART) }
        val controls = text(13f, bold = false).apply {
            controlsView = this
            this.text = host.controlsReference.joinToString("\n")
        }
        fpsText = text(14f)
        val fpsBtn = button({ if (fpsOn) "FPS: ON" else "FPS: OFF" }, 16f, filled = false) {
            fpsOn = !fpsOn
            Prefs(context).fpsCounter = fpsOn
            host.setFpsEnabled(fpsOn)
            if (!fpsOn) fpsText?.text = ""
        }
        val hooks = object : NotebookHooks {
            override val dir get() = host.notesDir()
            // ADR 0012: tag a page only with a level the game is showing right now.
            override fun pageTag() = lastState.takeIf { it.inLevel }?.let { "LEVEL ${it.levelNumber}" }
            override fun captureTopScreen(onResult: (android.graphics.Bitmap?) -> Unit) = host.captureTopScreen(onResult)
        }
        val book = NotebookView(context, hooks, if (host.wide) null else (330 * density).toInt(), { overlayRoot }).also { notebook = it }

        fun row(vararg v: View) = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            v.forEach { addView(it, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(pad / 3, pad / 3, pad / 3, pad / 3) }) }
        }

        val info = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(title); addView(author); addView(credit)
            addView(levelText, LinearLayout.LayoutParams(-2, -2).apply { topMargin = pad })
            addView(row(undo, restart).also { touchRow = it; it.visibility = if (touchVisible) View.VISIBLE else View.GONE }, LinearLayout.LayoutParams(-1, (84 * density).toInt()).apply { topMargin = pad })
            addView(controls, LinearLayout.LayoutParams(-2, -2).apply { topMargin = pad })
            if (showFps) {
                addView(row(fpsBtn), LinearLayout.LayoutParams(-1, (52 * density).toInt()))
                addView(fpsText)
            }
        }
        val notes = book
        val notesParams = if (host.wide) LinearLayout.LayoutParams(0, -1, 0.72f) else LinearLayout.LayoutParams(-1, -2).apply { topMargin = pad }

        val content = LinearLayout(context).apply {
            setPadding(pad, pad, pad, pad)
            if (host.wide) {
                orientation = LinearLayout.HORIZONTAL
                addView(info, LinearLayout.LayoutParams(0, -1, 0.28f))
                addView(notes, notesParams)
            } else {
                orientation = LinearLayout.VERTICAL
                addView(info, LinearLayout.LayoutParams(-1, -2))
                addView(notes, notesParams)
            }
        }
        restyle += { s -> content.setBackgroundColor(s.bg); book.applyStyle(s) }
        val v = if (host.wide) content else ScrollView(context).apply { addView(content); restyle += { s -> setBackgroundColor(s.bg) } }
        val overlay = android.widget.FrameLayout(context).apply { addView(v, android.widget.FrameLayout.LayoutParams(-1, -1)) }
        overlayRoot = overlay
        restyle += { s -> overlay.setBackgroundColor(s.bg) }
        root = overlay
        applyStyle(PixelStyle.from(CompanionState.EMPTY, density))
        return overlay
    }

    override fun setTouchButtonsVisible(visible: Boolean) {
        touchVisible = visible
        touchRow?.visibility = if (visible) View.VISIBLE else View.GONE
        controlsView?.visibility = if (visible) View.VISIBLE else View.GONE // the controls reference rides on the touch-controls setting
    }

    private fun applyStyle(s: PixelStyle) { restyle.forEach { it(s) } }

    override fun onState(state: CompanionState) {
        lastState = state
        val key = "${state.background}|${state.foreground}|${state.pixelScale}"
        if (key != lastStyleKey) { lastStyleKey = key; applyStyle(PixelStyle.from(state, density)) }
        levelText?.text = if (state.inLevel) "LEVEL ${state.levelNumber}" else ""
        fpsText?.text = if (fpsOn) "${state.fps} FPS" else ""
    }

    override fun onKey(event: KeyEvent) = notebook?.onKey(event) ?: false

    override fun onGameInput() { notebook?.onGameInput() }

    override fun onDrawerChanged(open: Boolean) { notebook?.setDrawerOpen(open) }

    override val isTextEditing get() = notebook?.isTextEditing ?: false

    override fun onDestroy() { notebook?.close() }

    override fun onPause() { notebook?.save() }
}

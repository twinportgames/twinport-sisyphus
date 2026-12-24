package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * The companion screen in Sisyphus's paper style (DESIGN.md): the game's title plate in its own two colours, the source,
 * the level number, Undo and Restart, the controls, and the paged notebook with an optional FPS cell in its header.
 * It shows only what the game itself shows: no level list, names or totals (ADR 0012). There is no pause button; the
 * FPS counter is switched in the launcher's settings.
 */
class GenericCompanion(private val showFps: Boolean = false) : GameCompanion {
    private var host: CompanionHost? = null
    private var notebook: NotebookView? = null
    private var lastState = CompanionState.EMPTY
    private var plate: TitlePlate? = null
    private var levelText: TextView? = null
    private var header: NotebookHeader? = null
    private var fpsOn = false

    override fun setFpsEnabled(enabled: Boolean) {
        fpsOn = showFps && enabled
        header?.fps = if (fpsOn) 0 else null
    }
    private var overlayRoot: android.view.ViewGroup? = null
    private var touchRow: View? = null
    private var touchVisible = true
    private var pauseShade: PauseShade? = null
    private var paused = false

    override fun createView(context: Context, host: CompanionHost): View {
        this.host = host
        val density = context.resources.displayMetrics.density
        fpsOn = showFps && Prefs(context).fpsCounter
        val g = host.game
        val cell = Math.round(20 * density)
        val gap = cell / 2

        fun text(unit: Int, color: Int, track: Int = 0) = TextView(context).apply {
            PixelFont.style(this, unit, track); setTextColor(color); setLineSpacing(0f, 1.3f)
        }

        val plateView = TitlePlate(context, g.title, "by ${g.author}").also { plate = it }
        val credit = text(PixelFont.unit(context, 1.1f), Paper.INK_SOFT).apply {
            val by = g.owner?.let { "gist by $it\n" } ?: ""
            this.text = "$by${g.sourceUrl.removePrefix("https://")}"
            setOnClickListener { try { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(g.sourceUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {} }
        }
        levelText = text(PixelFont.unit(context, 3.2f), Paper.INK).apply { this.text = " " }

        val undo = PixelButton(context, { "UNDO" }) { host.perform(GameAction.UNDO) }.also { it.filled = true; it.textSizePx = 26f * density }
        val restart = PixelButton(context, { "RESTART" }) { host.perform(GameAction.RESTART) }.also { it.textSizePx = 26f * density }
        val buttons = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(undo, LinearLayout.LayoutParams(0, -1, 1f).apply { rightMargin = gap / 2 })
            addView(restart, LinearLayout.LayoutParams(0, -1, 1f).apply { leftMargin = gap / 2 })
        }

        // The controls as a two-column table: the action, then its buttons.
        val controls = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val cu = PixelFont.unit(context, 1.2f)
        for (line in host.controlsReference) {
            val parts = line.trim().split(Regex("\\s{2,}"), limit = 2)
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            row.addView(text(cu, Paper.INK).apply { this.text = parts[0] }, LinearLayout.LayoutParams(0, -2, 0.42f))
            row.addView(text(cu, Paper.INK_SOFT).apply { this.text = parts.getOrElse(1) { "" } }, LinearLayout.LayoutParams(0, -2, 0.58f))
            controls.addView(row, LinearLayout.LayoutParams(-1, -2).apply { topMargin = cu * 3 })
        }

        val hooks = object : NotebookHooks {
            override val dir get() = host.notesDir()
            // ADR 0012: tag a page only with a level the game is showing right now.
            override fun pageTag() = lastState.takeIf { it.inLevel }?.let { "LEVEL ${it.levelNumber}" }
            override fun captureTopScreen(onResult: (android.graphics.Bitmap?) -> Unit) = host.captureTopScreen(onResult)
            override fun onTextEditing(active: Boolean, editor: android.view.View?) = host.setTextEditing(active, editor)
            override fun onTextTool(armed: Boolean) = host.setTextToolArmed(armed)
        }
        val book = NotebookView(context, hooks, if (host.wide) null else (330 * density).toInt(), { overlayRoot }).also { notebook = it }
        book.applyStyle(PixelStyle.paper(density), NotebookPalette.derive(Paper.WHITE, Paper.INK, listOf(Paper.BLUE)))
        val bookHeader = NotebookHeader(context).also { header = it; it.fps = if (fpsOn) 0 else null }

        val info = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(plateView, LinearLayout.LayoutParams(-1, -2))
            addView(credit, LinearLayout.LayoutParams(-1, -2).apply { topMargin = gap })
            addView(SectionHeader(context, "LEVEL"), LinearLayout.LayoutParams(-1, -2).apply { topMargin = cell })
            addView(levelText, LinearLayout.LayoutParams(-2, -2).apply { topMargin = gap / 2 })
            addView(buttons.also { touchRow = it; it.visibility = if (touchVisible) View.VISIBLE else View.GONE },
                LinearLayout.LayoutParams(-1, (84 * density).toInt()).apply { topMargin = cell })
            addView(SectionHeader(context, "CONTROLS"), LinearLayout.LayoutParams(-1, -2).apply { topMargin = cell })
            addView(controls, LinearLayout.LayoutParams(-1, -2))
        }
        val notes = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(bookHeader, LinearLayout.LayoutParams(-1, -2))
            addView(book, if (host.wide) LinearLayout.LayoutParams(-1, 0, 1f) else LinearLayout.LayoutParams(-1, -2))
        }

        // The pause shade covers only the game panel: the notebook is the companion's own tool and stays usable.
        val shade = PauseShade(context).also { pauseShade = it; it.visibility = if (paused) View.VISIBLE else View.GONE }
        val infoFrame = FrameLayout(context).apply {
            addView(info, FrameLayout.LayoutParams(-1, -1))
            addView(shade, FrameLayout.LayoutParams(-1, -1))
        }
        val content = LinearLayout(context).apply {
            setPadding(gap * 2, gap * 2, gap * 2, gap * 2)
            if (host.wide) {
                orientation = LinearLayout.HORIZONTAL
                addView(infoFrame, LinearLayout.LayoutParams(0, -1, 0.30f).apply { rightMargin = gap * 2 })
                addView(notes, LinearLayout.LayoutParams(0, -1, 0.70f))
            } else {
                orientation = LinearLayout.VERTICAL
                addView(infoFrame, LinearLayout.LayoutParams(-1, -2))
                addView(notes, LinearLayout.LayoutParams(-1, -2).apply { topMargin = cell })
            }
        }
        val v = if (host.wide) content else ScrollView(context).apply { addView(content) }
        val overlay = FrameLayout(context).apply {
            background = PaperGrid(cell * 2, gap * 2, gap * 2, maxOf(1, Math.round(density / 2)))
            addView(v, FrameLayout.LayoutParams(-1, -1))
        }
        overlayRoot = overlay
        applyGame(CompanionState.EMPTY)
        return overlay
    }

    override fun setPaused(paused: Boolean) {
        this.paused = paused
        pauseShade?.visibility = if (paused) View.VISIBLE else View.GONE
    }

    override fun setTouchButtonsVisible(visible: Boolean) {
        touchVisible = visible
        touchRow?.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun applyGame(state: CompanionState) {
        fun parse(s: String, fallback: Int) = try { Color.parseColor(s) } catch (_: Exception) { fallback }
        plate?.setColors(parse(state.background, Color.BLACK), parse(state.foreground, Color.WHITE))
    }

    override fun onState(state: CompanionState) {
        lastState = state
        applyGame(state)
        levelText?.text = if (state.inLevel) "${state.levelNumber}" else " "
        if (fpsOn) header?.fps = state.fps
    }

    override val isTextEditing get() = notebook?.isTextEditing ?: false

    override fun onDestroy() { notebook?.close() }

    override fun onPause() { notebook?.save() }
}

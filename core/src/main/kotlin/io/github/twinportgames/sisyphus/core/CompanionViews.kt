package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The game's title and author on a plate in the running game's own two colours (its background and text colour, a pair
 * its author chose to be legible). The one per-game element of Sisyphus's companion (DESIGN.md).
 */
class TitlePlate(context: Context, private val title: String, private val author: String) : View(context) {
    private val d = resources.displayMetrics.density
    private val fill = Paint(0)
    private val text = Paint().also { PixelFont.style(it, context, 3) }
    private val uTitle = PixelFont.unit(context, 2.6f)
    private val uBody = PixelFont.unit(context, 1.4f)
    private val frame = max(2, (2 * d).roundToInt())
    private val pad = PixelFont.unit(context, 8f)
    private var bg = Color.BLACK
    private var fg = Color.WHITE

    fun setColors(background: Int, foreground: Int) {
        if (background == bg && foreground == fg) return
        bg = background; fg = foreground; invalidate()
    }

    override fun onMeasure(w: Int, h: Int) {
        val height = pad + 7 * uTitle + pad + 7 * uBody + pad + 2 * frame
        setMeasuredDimension(getDefaultSize(suggestedMinimumWidth, w), height)
    }

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        fill.color = bg; c.drawRect(0f, 0f, w, h, fill)
        fill.color = Paper.INK; val f = frame.toFloat()
        c.drawRect(0f, 0f, w, f, fill); c.drawRect(0f, h - f, w, h, fill); c.drawRect(0f, 0f, f, h, fill); c.drawRect(w - f, 0f, w, h, fill)
        text.color = fg
        val room = w - 2 * pad - 2 * f
        val ut = PixelFont.fit(text, title, room, uTitle)
        PixelFont.draw(c, title, f + pad, f + pad + 7f * ut, text)
        val ub = PixelFont.fit(text, author, room, uBody)
        PixelFont.draw(c, author, f + pad, f + pad + 7f * uTitle + pad + 7f * ub, text)
    }
}

/** A list heading as on the launcher: small tracked blue capitals with a rule running to the right edge. */
class SectionHeader(context: Context, private val label: String) : View(context) {
    private val text = Paint().also { PixelFont.style(it, context, PixelFont.unit(context, 1.5f), 2); it.color = Paper.BLUE }
    private val unit = PixelFont.unit(context, 1.5f)
    private val rule = max(1, (resources.displayMetrics.density).roundToInt())

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(getDefaultSize(suggestedMinimumWidth, w), 10 * unit)

    override fun onDraw(c: Canvas) {
        val base = PixelFont.capBaseline(height / 2f, unit)
        PixelFont.draw(c, label, 0f, base, text)
        val x = text.measureText(label) + 4 * unit
        val y = (height / 2f).roundToInt().toFloat()
        c.drawRect(x, y, width.toFloat(), y + rule, text)
    }
}

/** The band across the top of the notebook: "NOTEBOOK" on the left and, when the FPS counter is on, an ink cell with the rate. */
class NotebookHeader(context: Context) : View(context) {
    private val d = resources.displayMetrics.density
    private val fill = Paint(0)
    private val unit = PixelFont.unit(context, 1.5f)
    private val text = Paint().also { PixelFont.style(it, context, unit, 2) }
    private val frame = max(2, (2 * d).roundToInt())
    var fps: Int? = null
        set(v) { if (field != v) { field = v; invalidate() } }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(getDefaultSize(suggestedMinimumWidth, w), 12 * unit + frame)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat(); val f = frame.toFloat()
        fill.color = Paper.GROUND; c.drawRect(0f, 0f, w, h, fill)
        fill.color = Paper.INK
        c.drawRect(0f, 0f, w, f, fill); c.drawRect(0f, 0f, f, h, fill); c.drawRect(w - f, 0f, w, h, fill); c.drawRect(0f, h - f, w, h, fill)
        val base = PixelFont.capBaseline(h / 2f, unit)
        text.color = Paper.INK
        PixelFont.draw(c, "NOTEBOOK", f + 4 * unit, base, text)
        val rate = fps?.takeIf { it > 0 } ?: return
        val s = "$rate FPS"
        val tw = text.measureText(s)
        val cell = tw + 8 * unit
        c.drawRect(w - f - cell, f, w - f, h - f, fill)
        text.color = Paper.WHITE
        PixelFont.draw(c, s, w - f - cell + 4 * unit, base, text)
    }
}

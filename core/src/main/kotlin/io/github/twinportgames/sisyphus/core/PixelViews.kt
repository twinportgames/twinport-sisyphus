package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The running game's palette and sprite scale. Sisyphus draws its own screens in one paper style ([Paper]); the game's
 * colours appear only on the companion's title plate (DESIGN.md).
 */
class PixelStyle(val bg: Int, val fg: Int, val unit: Int) {
    companion object {
        fun from(state: CompanionState, density: Float): PixelStyle {
            val u = (state.pixelScale * density).toInt().coerceIn((2 * density).toInt(), (6 * density).toInt())
            return PixelStyle(parse(state.background, Color.BLACK), parse(state.foreground, Color.WHITE), u.coerceAtLeast(2))
        }

        /** The paper style itself: a white sheet with ink. */
        fun paper(density: Float) = PixelStyle(Paper.WHITE, Paper.INK, max(2, (2 * density).roundToInt()))

        private fun parse(s: String, fallback: Int) = try { Color.parseColor(s) } catch (e: Exception) { fallback }
    }
}

/** Ground plus hairline construction grid, the background of every Sisyphus screen. */
class PaperGrid(private val pitch: Int, private val offX: Int = 0, private val offY: Int = 0, private val lineW: Int = 1) : Drawable() {
    private val line = Paint().apply { color = Paper.RULE }
    override fun draw(c: Canvas) {
        val b = bounds
        c.drawColor(Paper.GROUND)
        var x = b.left + Math.floorMod(offX, pitch)
        while (x <= b.right) { c.drawRect(x.toFloat(), b.top.toFloat(), (x + lineW).toFloat(), b.bottom.toFloat(), line); x += pitch }
        var y = b.top + Math.floorMod(offY, pitch)
        while (y <= b.bottom) { c.drawRect(b.left.toFloat(), y.toFloat(), b.right.toFloat(), (y + lineW).toFloat(), line); y += pitch }
    }
    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(cf: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE
}

/**
 * A square-framed button in the paper style, with pixel-font text. [filled] marks the accent (blue) action;
 * [highlighted] draws it solid blue, like a focused launcher button. Pressing draws it solid ink.
 * The labels "◀" and "▶" are drawn as pixel triangles (the font has no arrows).
 */
class PixelButton(context: Context, private val label: () -> String, private val onTap: () -> Unit) : View(context) {
    private val d = resources.displayMetrics.density
    private val fill = Paint(0)
    private val text = Paint().also { PixelFont.style(it, context, 3) }
    private var frame = max(2, (2 * d).roundToInt())
    var filled = false
    var highlighted = false
    var textSizePx = 28f * d
    private var pressed_ = false

    /** Optional second line (smaller) and a right-aligned tag, for list rows. */
    var detail: (() -> String)? = null
    var tag: (() -> String)? = null
    var leftAligned = false

    // Companion and pause-menu buttons are touch-only (ADR 0015): a clickable view is focusable by default on
    // Android 8+, and a focused button draws solid blue, so focus stays off unless enableKeyFocus() asks for it.
    init { isClickable = true; isFocusable = false; isFocusableInTouchMode = false; minimumHeight = (56 * d).toInt() }

    /** Only the frame weight follows the style; colours are always paper. */
    fun applyStyle(s: PixelStyle) { frame = max(2, (s.unit / 2f).roundToInt().coerceAtMost((3 * d).roundToInt())); invalidate() }

    /** Lets a D-pad or stick reach this button; the focused button is drawn solid blue. A, Enter and D-pad centre tap it. */
    fun enableKeyFocus() { isFocusable = true; isFocusableInTouchMode = false }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        invalidate()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (isConfirm(event)) { if (event.repeatCount == 0) { pressed_ = true; invalidate() }; return true }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        // Act only on a press this button saw start: the key-up of a press that opened this screen (or went to another
        // view) must not fire it. Same root cause as Ay Caramba's PixelButton fix, 24 Dec.
        if (isConfirm(event)) { val mine = pressed_; pressed_ = false; invalidate(); if (mine) onTap(); return true }
        return super.onKeyUp(keyCode, event)
    }

    private fun isConfirm(e: KeyEvent) = Pads.isAccept(e) || e.keyCode == KeyEvent.KEYCODE_ENTER || e.keyCode == KeyEvent.KEYCODE_DPAD_CENTER

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(getDefaultSize(suggestedMinimumWidth, w), getDefaultSize(suggestedMinimumHeight, h))
    }

    /** Font unit for a nominal text size: about 7% of it, so 28 dp labels get 4 to 5 px font pixels on the Duo. */
    private fun unitFor(px: Float) = max(1, (px * 0.07f).roundToInt())

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val accent = if (filled) Paper.BLUE else Paper.INK
        val solid = pressed_ || isFocused || highlighted
        fill.color = when { pressed_ -> Paper.INK; isFocused || highlighted -> Paper.BLUE; else -> Paper.GROUND }
        c.drawRect(0f, 0f, w, h, fill)
        fill.color = when { pressed_ -> Paper.INK; isFocused || highlighted -> Paper.BLUE; else -> accent }
        val f = frame.toFloat()
        c.drawRect(0f, 0f, w, f, fill); c.drawRect(0f, h - f, w, h, fill)
        c.drawRect(0f, 0f, f, h, fill); c.drawRect(w - f, 0f, w, h, fill)
        val fg = if (solid) Paper.WHITE else accent
        text.color = fg

        val s = label()
        if (s == "\u25C0" || s == "\u25B6") { triangle(c, w, h, s == "\u25B6", fg); return }
        val det = detail?.invoke()
        val tg = tag?.invoke()
        val pad = 3f * frame
        val room = w - 2 * pad
        var right = w - pad
        if (tg != null) {
            val ut = PixelFont.fit(text, tg, room / 2, unitFor(textSizePx * 0.8f))
            val tw = text.measureText(tg)
            PixelFont.draw(c, tg, right - tw, PixelFont.capBaseline(h / 2, ut), text)
            right -= tw + 2 * pad
        }
        val avail = right - pad
        val u = PixelFont.fit(text, s, avail, unitFor(if (det != null) textSizePx * 0.85f else textSizePx))
        val x = if (leftAligned || det != null) pad else (w - text.measureText(s)) / 2
        val y = if (det != null) h * 0.38f else h / 2
        PixelFont.draw(c, s, x, PixelFont.capBaseline(y, u), text)
        if (det != null) {
            if (!solid) text.color = Paper.INK_SOFT
            val ud = PixelFont.fit(text, det, room, unitFor(textSizePx * 0.6f))
            PixelFont.draw(c, det, pad, PixelFont.capBaseline(h * 0.72f, ud), text)
        }
    }

    /** A stair-stepped triangle pointing left or right. */
    private fun triangle(c: Canvas, w: Float, h: Float, right: Boolean, color: Int) {
        fill.color = color
        val b = max(2, (minOf(w, h) / 20f).roundToInt())
        val rows = 6
        val cx = (w / 2).roundToInt(); val cy = (h / 2).roundToInt()
        for (i in 0 until rows) {
            val col = if (right) cx - rows * b / 2 + i * b else cx + rows * b / 2 - (i + 1) * b
            val half = (rows - i) * b
            c.drawRect(col.toFloat(), (cy - half).toFloat(), (col + b).toFloat(), (cy + half).toFloat(), fill)
        }
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { pressed_ = true; invalidate(); return true }
            MotionEvent.ACTION_UP -> { pressed_ = false; invalidate(); if (e.x in 0f..width.toFloat() && e.y in 0f..height.toFloat()) onTap(); return true }
            MotionEvent.ACTION_CANCEL -> { pressed_ = false; invalidate(); return true }
        }
        return super.onTouchEvent(e)
    }

    override fun performClick(): Boolean = super.performClick()
}

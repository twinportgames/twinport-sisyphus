package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View

/** Colours and pixel unit taken from the running game's own palette and sprite scale (ADR 0012). */
class PixelStyle(val bg: Int, val fg: Int, val unit: Int) {
    companion object {
        fun from(state: CompanionState, density: Float): PixelStyle {
            val u = (state.pixelScale * density).toInt().coerceIn((2 * density).toInt(), (6 * density).toInt())
            return PixelStyle(parse(state.background, Color.BLACK), parse(state.foreground, Color.WHITE), u.coerceAtLeast(2))
        }

        private fun parse(s: String, fallback: Int) = try { Color.parseColor(s) } catch (e: Exception) { fallback }
    }
}

/** A flat, hard-edged button with notched corners, drawn without anti-aliasing. */
class PixelButton(context: Context, private val label: () -> String, private val onTap: () -> Unit) : View(context) {
    private val rect = Paint(0)
    private val text = Paint(Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD); isAntiAlias = false }
    private var style = PixelStyle(Color.BLACK, Color.WHITE, 4)
    var filled = true
    var textSizePx = 28f * resources.displayMetrics.density
    private var pressed_ = false

    /** Optional second line (smaller) and a right-aligned tag, for list rows. */
    var detail: (() -> String)? = null
    var tag: (() -> String)? = null
    var leftAligned = false

    init { isClickable = true; minimumHeight = (56 * resources.displayMetrics.density).toInt() }

    fun applyStyle(s: PixelStyle) { style = s; invalidate() }

    /** Lets a D-pad or stick reach this button; the focused button is drawn inverted. A, Enter and D-pad centre tap it. */
    fun enableKeyFocus() { isFocusable = true; isFocusableInTouchMode = false }

    override fun onFocusChanged(gainFocus: Boolean, direction: Int, previouslyFocusedRect: android.graphics.Rect?) {
        super.onFocusChanged(gainFocus, direction, previouslyFocusedRect)
        invalidate()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        if (isConfirm(keyCode)) { if (event.repeatCount == 0) { pressed_ = true; invalidate() }; return true }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent): Boolean {
        if (isConfirm(keyCode)) { pressed_ = false; invalidate(); onTap(); return true }
        return super.onKeyUp(keyCode, event)
    }

    private fun isConfirm(k: Int) = k == KeyEvent.KEYCODE_BUTTON_A || k == KeyEvent.KEYCODE_ENTER || k == KeyEvent.KEYCODE_DPAD_CENTER

    override fun onMeasure(w: Int, h: Int) {
        setMeasuredDimension(getDefaultSize(suggestedMinimumWidth, w), getDefaultSize(suggestedMinimumHeight, h))
    }

    /** A rectangle with its four corner pixels cut out. */
    private fun box(c: Canvas, l: Int, t: Int, r: Int, b: Int, u: Int, color: Int) {
        rect.color = color
        c.drawRect((l + u).toFloat(), t.toFloat(), (r - u).toFloat(), b.toFloat(), rect)
        c.drawRect(l.toFloat(), (t + u).toFloat(), r.toFloat(), (b - u).toFloat(), rect)
    }

    override fun onDraw(c: Canvas) {
        val u = style.unit
        val solid = (filled != pressed_) != isFocused // pressing or focusing flips filled and outlined
        box(c, 0, 0, width, height, u, style.fg)
        if (!solid) box(c, u, u, width - u, height - u, u, style.bg)
        text.color = if (solid) style.bg else style.fg
        val s = label()
        val d = detail?.invoke()
        val t = tag?.invoke()
        val room = width - 4f * u
        val tagW = if (t != null) { text.textSize = textSizePx * 0.8f; text.measureText(t) + 2f * u } else 0f
        text.textSize = if (d != null) textSizePx * 0.85f else textSizePx
        val avail = room - tagW
        if (text.measureText(s) > avail) text.textSize = text.textSize * avail / text.measureText(s)
        val x = if (leftAligned) 2f * u else (width - text.measureText(s)) / 2
        val y = if (d != null) height * 0.38f - (text.ascent() + text.descent()) / 2 else height / 2f - (text.ascent() + text.descent()) / 2
        c.drawText(s, x, y, text)
        if (d != null) {
            text.textSize = textSizePx * 0.6f
            if (text.measureText(d) > room) text.textSize = text.textSize * room / text.measureText(d)
            c.drawText(d, 2f * u, height * 0.74f - (text.ascent() + text.descent()) / 2, text)
        }
        if (t != null) {
            text.textSize = textSizePx * 0.8f
            c.drawText(t, width - 2f * u - text.measureText(t), height / 2f - (text.ascent() + text.descent()) / 2, text)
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

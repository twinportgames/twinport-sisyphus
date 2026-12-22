package io.github.twinportgames.sisyphus.core

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.MotionEvent
import android.view.View

/**
 * Laid over the companion's game panel while the game is paused: the paper dims, so the values under it stay readable,
 * PAUSED stands in the PuzzleScript font on an ink band, and touch on the panel does nothing (user, 22 Dec: "pause rule
 * is for everything").
 */
class PauseShade(context: Context) : View(context) {
    private val dim = Paint().apply { color = Color.argb(110, Color.red(Paper.GROUND), Color.green(Paper.GROUND), Color.blue(Paper.GROUND)) }
    private val band = Paint().apply { color = Paper.INK }
    private val text = Paint().also { PixelFont.style(it, context, 4, 2); it.color = Paper.WHITE }

    init { contentDescription = "Paused" }

    override fun onDraw(c: Canvas) {
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), dim)
        val label = "PAUSED"
        val tw = text.measureText(label)
        val pad = text.textSize * 0.6f
        val cy = height * 0.42f
        c.drawRect((width - tw) / 2 - pad, cy - text.textSize - pad / 2, (width + tw) / 2 + pad, cy + pad, band)
        PixelFont.draw(c, label, (width - tw) / 2, cy, text)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent) = true // the paused game takes no touch from here
}

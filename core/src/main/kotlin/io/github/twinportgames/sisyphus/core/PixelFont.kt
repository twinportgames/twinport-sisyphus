package io.github.twinportgames.sisyphus.core

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.util.TypedValue
import android.widget.TextView
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The one UI font: the PuzzleScript engine's own 5x12 bitmap glyphs (MIT, increpare), built into a TTF by
 * `scripts/make-pixel-font.py`. One font pixel is 1/12 of the em, so text stays crisp when its size is a whole number
 * of screen pixels per font pixel ("unit"), anti-aliasing is off and any tracking is whole font pixels.
 */
object PixelFont {
    private const val ASSET = "fonts/puzzlescript-pixel.ttf"
    @Volatile private var cached: Typeface? = null

    fun face(context: Context): Typeface =
        cached ?: synchronized(this) { cached ?: Typeface.createFromAsset(context.applicationContext.assets, ASSET).also { cached = it } }

    /** Screen pixels per font pixel for roughly [dp] density-independent pixels, never below 1. */
    fun unit(context: Context, dp: Float): Int = max(1, (dp * context.resources.displayMetrics.density).roundToInt())

    /** Text size in px for [unit] screen pixels per font pixel. */
    fun size(unit: Int) = 12f * unit

    /** Letter spacing (in ems) that adds [pixels] font pixels between letters. */
    fun tracking(pixels: Int) = pixels / 12f

    fun style(t: TextView, unit: Int, trackPixels: Int = 0) {
        t.typeface = face(t.context)
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, size(unit))
        t.letterSpacing = tracking(trackPixels)
        t.paint.isAntiAlias = false
        t.includeFontPadding = false
    }

    fun style(p: Paint, context: Context, unit: Int, trackPixels: Int = 0) {
        p.typeface = face(context)
        p.textSize = size(unit)
        p.letterSpacing = tracking(trackPixels)
        p.isAntiAlias = false
        p.flags = p.flags and Paint.SUBPIXEL_TEXT_FLAG.inv()
    }

    /** The largest unit from [unit] down to 1 at which [s] fits in [room] px, applied to [p]. */
    fun fit(p: Paint, s: String, room: Float, unit: Int): Int {
        var u = unit
        p.textSize = size(u)
        while (u > 1 && p.measureText(s) > room) { u--; p.textSize = size(u) }
        return u
    }

    /** Baseline that centres capitals on [cy], on a whole pixel. Capitals are 7 font pixels tall above the baseline. */
    fun capBaseline(cy: Float, unit: Int) = (cy + 3.5f * unit).roundToInt().toFloat()

    fun draw(c: Canvas, s: String, x: Float, baseline: Float, p: Paint) = c.drawText(s, x.roundToInt().toFloat(), baseline.roundToInt().toFloat(), p)
}

/** Sisyphus's one palette (launcher, gallery, companion, pause menu): construction-grid paper, ink and one blue. */
object Paper {
    const val GROUND = 0xFFF7F7F4.toInt()
    const val RULE = 0xFFD3DBFB.toInt()
    const val INK = 0xFF16181D.toInt()
    const val INK_SOFT = 0xFF4A4E5A.toInt()
    const val BLUE = 0xFF2F5BFF.toInt()
    const val BLUE_TINT = 0xFFE6ECFF.toInt()
    const val WHITE = 0xFFFFFFFF.toInt()
}

/**
 * A line drawn as a stair of square [block]-pixel cells on the block grid (Bresenham), so diagonals match the font.
 */
fun Canvas.pixelLine(x0: Float, y0: Float, x1: Float, y1: Float, block: Int, paint: Paint) {
    var gx = (x0 / block).roundToInt(); var gy = (y0 / block).roundToInt()
    val ex = (x1 / block).roundToInt(); val ey = (y1 / block).roundToInt()
    val dx = kotlin.math.abs(ex - gx); val dy = -kotlin.math.abs(ey - gy)
    val sx = if (gx < ex) 1 else -1; val sy = if (gy < ey) 1 else -1
    var err = dx + dy
    while (true) {
        drawRect((gx * block).toFloat(), (gy * block).toFloat(), ((gx + 1) * block).toFloat(), ((gy + 1) * block).toFloat(), paint)
        if (gx == ex && gy == ey) break
        val e2 = 2 * err
        if (e2 >= dy) { err += dy; gx += sx }
        if (e2 <= dx) { err += dx; gy += sy }
    }
}

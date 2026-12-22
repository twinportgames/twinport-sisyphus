package io.github.twinportgames.sisyphus.core

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The launcher's companion screen: a boulder at the foot of a stepped hill on grid paper, our own pixel art (ADR 0017).
 * Drag it up and it follows, heavily; reach the flag and SUMMITS ticks; it always rolls back down. Every fall shows
 * "ONE MUST IMAGINE SISYPHUS HAPPY" (Albert Camus, The Myth of Sisyphus) across the screen while touch is ignored.
 * Holding R1 (or R2) on a gamepad pushes it too ([push]), so the toy works without touch (user, 22 Dec: "allow dpad
 * control of ufo 50 launcher screen, and for other projects too"); the launcher passes the key in from the main screen.
 */
@SuppressLint("ViewConstructor")
class BoulderView(context: Context, private val prefs: Prefs) : View(context) {
    private val physics = BoulderPhysics(prefs.summits) { prefs.summits = it }
    private val fill = Paint(0)
    private val text = Paint().also { PixelFont.style(it, context, 4, 2) }
    private var last = 0L

    // Geometry, set in onSizeChanged. b is the art pixel.
    private var b = 8
    private var groundY = 0f; private var topY = 0f
    private var restX = 0f; private var slopeX = 0f; private var topX = 0f
    private var radius = 0f
    private var lines: List<Pair<Bitmap, Int>> = emptyList()
    private var lineUnit = 1
    private var pushing = false

    // The heavy landing (user, 22 Dec): two impact frames, a short shake, a puff of dust, a thud and a rumble.
    private val fx = BoulderFx(context)
    private var landedAt = 0L
    private var dust: List<FloatArray> = emptyList() // x, y, vx, vy in art pixels at landing

    init {
        contentDescription = "A boulder at the foot of a hill. Drag it up, or hold R1."
        physics.onLand = ::landed
        physics.onSummitReached = { fx.summit(prefs.boulderSound) }
    }

    private fun landed() {
        landedAt = SystemClock.uptimeMillis()
        val rnd = java.util.Random(landedAt)
        val (cx, _) = centre(BoulderPhysics.SLOPE_START)
        dust = List(16) {
            val side = if (rnd.nextBoolean()) 1f else -1f
            floatArrayOf((cx + side * radius * (0.9f + 0.5f * rnd.nextFloat())) / b, groundY / b - 1f,
                side * (0.3f + rnd.nextFloat()), -(0.5f + rnd.nextFloat()))
        }
        fx.land(prefs.boulderSound, prefs.boulderRumble)
    }

    override fun onDetachedFromWindow() { fx.release(); super.onDetachedFromWindow() }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        b = max(3, h / 120)
        groundY = snap(h * 0.86f); topY = snap(h * 0.28f)
        restX = w * 0.11f; slopeX = snap(w * 0.22f); topX = snap(w * 0.90f)
        radius = 11f * b
        // The Camus line: each glyph pixel becomes a block, sized so the widest word fills about 92% of the width.
        val words = listOf("ONE MUST", "IMAGINE", "SISYPHUS", "HAPPY")
        val cols = words.maxOf { it.length } * 6 - 1
        lineUnit = max(2, min((w * 0.92f / cols).toInt(), (h * 0.92f / (words.size * 9)).toInt()))
        lines = words.map { glyphMask(it) to it.length * 6 - 1 }
    }

    private fun snap(v: Float) = ((v / b).roundToInt() * b).toFloat()

    /** The text drawn once at one screen pixel per font pixel, to read back as a mask. */
    private fun glyphMask(s: String): Bitmap {
        val p = Paint().also { PixelFont.style(it, context, 1); it.color = Color.BLACK }
        val bmp = Bitmap.createBitmap(s.length * 6, 12, Bitmap.Config.ARGB_8888)
        Canvas(bmp).drawText(s, 0f, 10f, p)
        return bmp
    }

    // --- path ---

    private fun groundAt(x: Float): Float = when {
        x <= slopeX -> groundY
        x >= topX -> topY
        else -> groundY - (x - slopeX) / (topX - slopeX) * (groundY - topY)
    }

    private fun xAt(s: Float): Float = if (s <= BoulderPhysics.SLOPE_START) restX + (slopeX - restX) * s / BoulderPhysics.SLOPE_START
        else slopeX + (topX - slopeX) * (s - BoulderPhysics.SLOPE_START) / (1f - BoulderPhysics.SLOPE_START)

    private fun sAt(x: Float): Float = if (x <= slopeX) ((x - restX) / (slopeX - restX) * BoulderPhysics.SLOPE_START).coerceAtLeast(0f)
        else (BoulderPhysics.SLOPE_START + (x - slopeX) / (topX - slopeX) * (1f - BoulderPhysics.SLOPE_START)).coerceAtMost(1f)

    /** Boulder centre for path position [s]: resting on the ground, pushed out along the slope's normal. */
    private fun centre(s: Float): Pair<Float, Float> {
        val x = xAt(s)
        val ang = if (x > slopeX && x < topX) atan((groundY - topY) / (topX - slopeX)) else 0f
        return (x + sin(ang) * radius) to (groundAt(x) - cos(ang) * radius)
    }

    // --- input ---

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val (cx, cy) = centre(physics.s)
                if (hypot(e.x - cx, e.y - cy) > radius * 1.8f) return false
                if (!physics.grab(sAt(e.x))) return true
                parent?.requestDisallowInterceptTouchEvent(true)
                kick()
            }
            MotionEvent.ACTION_MOVE -> physics.drag(sAt(e.x))
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> physics.release()
        }
        return true
    }

    /** Starts or stops a gamepad push: a hand held just ahead of the boulder, so it climbs as heavily as by touch. */
    fun push(held: Boolean) {
        if (held == pushing) return
        pushing = held
        if (held) { if (physics.grab(physics.s + PUSH_LEAD)) kick() } else physics.release()
    }

    private fun kick() { last = SystemClock.uptimeMillis(); postInvalidateOnAnimation() }

    // --- drawing ---

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        if (pushing) physics.drag(physics.s + PUSH_LEAD)
        val moving = physics.step(if (last == 0L) 0f else (now - last) / 1000f)
        last = now
        val since = if (landedAt == 0L) Long.MAX_VALUE else now - landedAt
        val impact = if (!prefs.boulderImpact) 0 else when { since < 50 -> 1; since < 100 -> 2; else -> 0 }
        val shaking = prefs.boulderShake && since < SHAKE_MS
        val save = c.save()
        if (shaking) {
            val k = since / 33f
            val amp = 1.5f * b * Math.pow(0.72, k.toDouble()).toFloat()
            c.translate(snap(amp * sin(k * 2.1f)), snap(amp * cos(k * 1.7f)))
        }

        drawHill(c, inverted = impact == 1)
        drawFlag(c)
        if (since < DUST_MS) drawDust(c, since / 33f)
        // The count steps aside while the line fills the screen, and comes back as it fades.
        if (physics.overlay < 1f) drawCounter(c, 1f - physics.overlay)
        if (physics.overlay > 0f) drawLine(c, physics.overlay)
        drawBoulder(c, halo = physics.overlay > 0f, silhouette = impact == 2)
        c.restoreToCount(save)
        if (moving || since < SHAKE_MS) postInvalidateOnAnimation() else last = 0L
    }

    private fun cell(c: Canvas, x: Float, y: Float, color: Int) { fill.color = color; c.drawRect(x, y, x + b, y + b, fill) }

    private fun drawDust(c: Canvas, k: Float) {
        for (d in dust) {
            val x = (d[0] + d[2] * k).roundToInt() * b.toFloat()
            val y = min(d[1] + d[3] * k + 0.3f * k * k, groundY / b - 1f).roundToInt() * b.toFloat()
            cell(c, x, y, Paper.INK_SOFT)
        }
    }

    private fun drawHill(c: Canvas, inverted: Boolean = false) {
        val w = width; val h = height
        var x = 0f
        while (x < w) {
            val top = snap(groundAt(x + b / 2f))
            fill.color = if (inverted) Paper.INK else Paper.GROUND; c.drawRect(x, top, x + b, h.toFloat(), fill)
            cell(c, x, top, if (inverted) Paper.GROUND else Paper.INK)
            var y = top + 3 * b
            while (y < h) {
                if (((x / b).toInt() + (y / b).toInt()) % 4 == 0) cell(c, x, y, Paper.INK_SOFT)
                y += 4 * b
            }
            x += b
        }
    }

    private fun drawFlag(c: Canvas) {
        val fx = topX + 4 * b
        val lift = if (physics.flagUp) 6 * b else 0
        fill.color = Paper.INK
        c.drawRect(fx, topY - (15 * b + lift), fx + b, topY, fill)
        for (i in 0 until 5) {
            val y = topY - 15 * b - lift + i * b
            fill.color = Paper.BLUE; c.drawRect(fx + b, y, fx + b + (6 - i) * b, y + b, fill)
        }
    }

    private fun drawCounter(c: Canvas, alpha: Float) {
        val lu = max(2, b / 2); val nu = max(3, b)
        val x = 5f * b; val y0 = 5f * b
        text.textSize = PixelFont.size(lu); text.letterSpacing = PixelFont.tracking(2); text.color = Paper.INK_SOFT
        text.alpha = (255 * alpha).toInt()
        PixelFont.draw(c, "SUMMITS", x, y0 + 7 * lu, text)
        text.textSize = PixelFont.size(nu); text.letterSpacing = 0f
        text.color = if (physics.flagUp) Paper.BLUE else Paper.INK
        text.alpha = (255 * alpha).toInt()
        val n = physics.summits.toString()
        val base = y0 + 7 * lu + 4 * lu + 7 * nu
        PixelFont.draw(c, n, x, base, text)
        text.textSize = PixelFont.size(lu); text.letterSpacing = PixelFont.tracking(2); text.color = Paper.INK_SOFT
        text.alpha = (255 * alpha).toInt()
        PixelFont.draw(c, "HOLD R1 TO PUSH", x, base + 4 * lu + 7 * lu, text)
        text.textSize = PixelFont.size(nu); text.letterSpacing = 0f
        text.color = if (physics.flagUp) Paper.BLUE else Paper.INK
        if (physics.flagUp) {
            val nw = text.measureText(n)
            text.textSize = PixelFont.size(lu)
            PixelFont.draw(c, "+1", x + nw + 3 * lu, base - 2 * lu, text)
        }
    }

    /** ONE MUST / IMAGINE / SISYPHUS / HAPPY in blue blocks, faded by [a]. */
    private fun drawLine(c: Canvas, a: Float) {
        val u = lineUnit
        val lh = 9 * u
        val top = (height - lh * lines.size + 2 * u) / 2
        fill.color = Color.argb((235 * a).toInt(), Color.red(Paper.BLUE), Color.green(Paper.BLUE), Color.blue(Paper.BLUE))
        val gapPx = max(1, u / 8)
        lines.forEachIndexed { i, (mask, cols) ->
            val x0 = (width - cols * u) / 2f
            val y0 = top + i * lh - 3f * u
            for (row in 0 until mask.height) for (col in 0 until mask.width) {
                if (Color.alpha(mask.getPixel(col, row)) < 128) continue
                val x = x0 + col * u; val y = y0 + row * u
                c.drawRect(x, y, x + u - gapPx, y + u - gapPx, fill)
            }
        }
    }

    private fun drawBoulder(c: Canvas, halo: Boolean, silhouette: Boolean = false) {
        val (cx, cy) = centre(physics.s)
        val r = 11
        val pathLen = (topX - restX)
        val rot = -physics.travelled * pathLen / radius
        val ox = (cx / b).roundToInt() * b.toFloat(); val oy = (cy / b).roundToInt() * b.toFloat()
        for (j in -r - 1..r + 1) for (i in -r - 1..r + 1) {
            val r2 = i * i + j * j
            val x = ox + i * b; val y = oy + j * b
            if (r2 > r * r + r) { if (halo && r2 <= (r + 1) * (r + 1) + r + 1) cell(c, x, y, Paper.GROUND); continue }
            val edge = r2 > (r - 1.2f) * (r - 1.2f)
            val ri = i * cos(rot) - j * sin(rot); val rj = i * sin(rot) + j * cos(rot)
            val crack = kotlin.math.abs(rj - 0.5f * ri) < 0.6f && ri > -6f && ri < 5f
            val speck = Math.floorMod(ri.roundToInt() * 7 + rj.roundToInt() * 13, 23) == 0
            val shade = i + j > 9
            cell(c, x, y, when { silhouette || edge || crack -> Paper.INK; speck || shade -> Paper.INK_SOFT; else -> Paper.WHITE })
        }
    }

    private companion object {
        const val PUSH_LEAD = 0.08f
        const val SHAKE_MS = 420L
        const val DUST_MS = 300L
    }
}

package io.github.twinportgames.sisyphus.core

import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Where the boulder toy's hill, flag and boulder sit on a companion screen of any size (ADR 0023 amendment: no
 * Duo-only layouts). Pure maths, so it is unit-tested at the Duo, Duo Lite, AYN Thor and odd sizes.
 *
 * [b] is the art pixel: every position snaps to it so the pixel art stays sharp. On the Duo's 1280x960 screen the
 * numbers are the ones the toy shipped with; narrow or tall screens get a smaller art pixel and a hill pulled in
 * from the edges so the boulder and flag stay on screen. Below about 480x360 the counter text can touch the slope.
 */
class BoulderGeometry private constructor(
    val width: Int, val height: Int, val b: Int,
    val groundY: Float, val topY: Float, val restX: Float, val slopeX: Float, val topX: Float,
) {
    val radius: Float get() = BOULDER_R * b.toFloat()

    fun snap(v: Float) = ((v / b).roundToInt() * b).toFloat()

    /** Height of the ground surface at screen x. */
    fun groundAt(x: Float): Float = when {
        x <= slopeX -> groundY
        x >= topX -> topY
        else -> groundY - (x - slopeX) / (topX - slopeX) * (groundY - topY)
    }

    /** Screen x for path position [s] (0 = rest, [BoulderPhysics.SLOPE_START] = foot of the slope, 1 = summit). */
    fun xAt(s: Float): Float = if (s <= BoulderPhysics.SLOPE_START) restX + (slopeX - restX) * s / BoulderPhysics.SLOPE_START
        else slopeX + (topX - slopeX) * (s - BoulderPhysics.SLOPE_START) / (1f - BoulderPhysics.SLOPE_START)

    /** Path position for screen x; the inverse of [xAt], clamped to 0..1. */
    fun sAt(x: Float): Float = if (x <= slopeX) ((x - restX) / (slopeX - restX) * BoulderPhysics.SLOPE_START).coerceAtLeast(0f)
        else (BoulderPhysics.SLOPE_START + (x - slopeX) / (topX - slopeX) * (1f - BoulderPhysics.SLOPE_START)).coerceAtMost(1f)

    /** Boulder centre for path position [s]: resting on the ground, pushed out along the slope's normal. */
    fun centre(s: Float): Pair<Float, Float> {
        val x = xAt(s)
        val ang = if (x > slopeX && x < topX) atan((groundY - topY) / (topX - slopeX)) else 0f
        return (x + sin(ang) * radius) to (groundAt(x) - cos(ang) * radius)
    }

    /** The boulder's drawn cells, halo included, at path position [s]: left, top, right, bottom. */
    fun drawnBox(s: Float): FloatArray {
        val (cx, cy) = centre(s)
        val ox = snap(cx); val oy = snap(cy)
        return floatArrayOf(ox - DRAWN_LEFT * b, oy - DRAWN_LEFT * b, ox + DRAWN_RIGHT * b, oy + DRAWN_RIGHT * b)
    }

    /** Flag pole's left edge, and the right edge of the cloth (the flag's widest point). */
    val flagX: Float get() = topX + 4 * b
    val flagRight: Float get() = flagX + FLAG_W * b
    /** Top of the raised flag. */
    val flagTop: Float get() = topY - FLAG_H * b

    /** Pixel size of the SUMMITS label and of the count; the counter block's bottom edge. */
    val labelUnit: Int get() = max(2, b / 2)
    val numberUnit: Int get() = max(3, b)
    val counterBottom: Float get() = COUNTER_TOP * b + 22f * labelUnit + 7f * numberUnit

    companion object {
        const val BOULDER_R = 11
        /** Pole plus cloth, in art pixels. */
        const val FLAG_W = 7
        /** Pole height plus the lift when it is raised. */
        const val FLAG_H = 21
        const val COUNTER_TOP = 5
        /**
         * The boulder as drawn: cells i = -12..12 around the snapped centre, each b wide, drawn when inside the
         * outline or (after a fall) the one-cell halo; so 12 cells left and up, 13 right and down (cell i ends at i+1).
         */
        const val DRAWN_LEFT = BOULDER_R + 1
        const val DRAWN_RIGHT = BOULDER_R + 2

        fun of(w: Int, h: Int): BoulderGeometry {
            // The art pixel follows the height (1/120) but never lets the scene outgrow a narrow screen (1/160 of the width).
            val b = max(3, min(h / 120, w / 160))
            fun snap(v: Float) = ((v / b).roundToInt() * b).toFloat()
            val groundY = snap(h * 0.86f)
            val topY = snap(h * 0.28f)
            // Keep the resting boulder clear of the left edge, and pole and cloth clear of the right one.
            val restX = max(w * 0.11f, (DRAWN_LEFT + 0.5f) * b)
            val slopeX = max(snap(w * 0.22f), snap(restX + 2f * b))
            var topX = min(snap(w * 0.90f), ((w - (4 + FLAG_W + 1) * b) / b * b).toFloat())
            // Just below the summit the boulder sits out along the slope's normal, radius * sin(slope) right of the
            // corner; its drawn cells (halo included) reach DRAWN_RIGHT art pixels past the centre, which snaps by up
            // to half a pixel. Pulling the summit in steepens the slope a little, hence the few passes.
            val r = BOULDER_R * b
            repeat(3) {
                val ang = atan((groundY - topY) / (topX - slopeX))
                topX = min(topX, floor((w - r * sin(ang) - (DRAWN_RIGHT + 0.5f) * b) / b) * b)
            }
            return BoulderGeometry(w, h, b, groundY, topY, restX, slopeX, topX)
        }
    }
}

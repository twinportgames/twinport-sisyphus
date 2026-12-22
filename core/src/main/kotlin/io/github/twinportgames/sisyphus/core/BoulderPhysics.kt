package io.github.twinportgames.sisyphus.core

import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * The launcher toy's rules, free of drawing (ADR 0017, DESIGN.md "The boulder"). Position [s] runs along the hill's
 * path: 0 is the boulder at rest at the foot, [SLOPE_START] is where the climb begins, 1 is the flag.
 *
 * - Dragging pulls the boulder towards the finger like a heavy stone: slow to start, capped in speed uphill, pulled
 *   back by the slope, heavier the higher it is, so a summit takes a few seconds of deliberate pushing.
 * - Reaching the flag counts a summit, holds for a moment with the flag up, then the boulder tips back anyway.
 * - Any roll back from more than [FALL_FROM] of the way up is a fall: the Camus line shows and touch is ignored until
 *   the boulder is at rest again, then the line fades out.
 */
class BoulderPhysics(var summits: Int = 0, private val onSummit: (Int) -> Unit = {}) {
    enum class Phase { REST, DRAG, SUMMIT, ROLL, FALL, FADE }

    var phase = Phase.REST; private set
    var s = 0f; private set
    /** Distance rolled, for the boulder's spin (in path units). */
    var travelled = 0f; private set
    /** 0 to 1: how strongly the Camus line shows. */
    var overlay = 0f; private set
    /** True for a moment after a summit: the flag is up and the count is drawn in blue. */
    val flagUp get() = phase == Phase.SUMMIT

    /** Called once when a falling boulder hits the flat at the foot of the hill (the heavy landing). */
    var onLand: (() -> Unit)? = null
    /** Called once when the boulder reaches the flag. */
    var onSummitReached: (() -> Unit)? = null

    private var v = 0f
    private var target = 0f
    private var timer = 0f

    /** Touch is ignored while the boulder falls and while the line is still on screen. */
    val acceptsTouch get() = phase == Phase.REST || phase == Phase.DRAG || phase == Phase.ROLL

    fun grab(at: Float): Boolean {
        if (!acceptsTouch) return false
        phase = Phase.DRAG; target = at.coerceIn(0f, 1f)
        return true
    }

    fun drag(at: Float) { if (phase == Phase.DRAG) target = at.coerceIn(0f, 1f) }

    fun release() {
        if (phase != Phase.DRAG) return
        startRollBack()
    }

    /** Keeps the stone's own uphill momentum for a moment after the finger lets go. */
    private fun startRollBack() {
        phase = if (s > FALL_FROM) Phase.FALL else Phase.ROLL
    }

    /** Advances by [dt] seconds. Returns true while anything is still moving or fading (keep animating). */
    fun step(dt: Float): Boolean {
        val t = min(dt, 0.05f)
        when (phase) {
            Phase.REST -> return false
            Phase.DRAG -> {
                // A heavy stone on a spring to the finger: it builds speed slowly, can only be pushed so fast uphill
                // (slower the higher it is), and the slope keeps pulling it back, so it sags behind a finger held still.
                val h = max(0f, (s - SLOPE_START) / (1f - SLOPE_START))
                val k = GRIP * (1f - 0.55f * h)
                val onSlope = s > SLOPE_START
                v += (k * (target - s) - (if (onSlope) SLOPE_PULL else 0f) - DAMPING * sqrt(k) * v) * t
                if (onSlope) v = min(v, MAX_PUSH * (1f - 0.5f * h))
                val before = s
                s = (s + v * t).coerceIn(0f, 1f)
                travelled += s - before
                if (s >= SUMMIT_AT) { s = 1f; v = 0f; phase = Phase.SUMMIT; timer = 0f; summits++; onSummit(summits); onSummitReached?.invoke() }
            }
            Phase.SUMMIT -> { timer += t; if (timer >= SUMMIT_HOLD) { s = SUMMIT_AT - 0.001f; v = 0f; startRollBack() } }
            Phase.ROLL, Phase.FALL -> {
                if (phase == Phase.FALL) overlay = min(1f, overlay + t / 0.12f)
                val onSlope = s > SLOPE_START
                v = if (onSlope) v - GRAVITY * t else v * max(0f, 1f - FLAT_DRAG * t)
                val before = s
                s += v * t
                travelled += s - before
                if (phase == Phase.FALL && before > SLOPE_START && s <= SLOPE_START) onLand?.invoke()
                if (s <= 0f || (!onSlope && kotlin.math.abs(v) < 0.02f)) {
                    s = max(0f, s); v = 0f
                    phase = if (phase == Phase.FALL) Phase.FADE else Phase.REST
                }
            }
            Phase.FADE -> {
                overlay = max(0f, overlay - t / FADE_TIME)
                if (overlay == 0f) phase = Phase.REST
            }
        }
        return phase != Phase.REST
    }

    companion object {
        const val SLOPE_START = 0.18f
        const val FALL_FROM = SLOPE_START + 0.2f * (1f - SLOPE_START)
        const val SUMMIT_AT = 0.985f
        const val SUMMIT_HOLD = 0.8f
        const val GRAVITY = 0.9f
        const val FLAT_DRAG = 1.4f
        /** Spring from the finger to the stone at the foot (eases to 45 % of this at the top). */
        const val GRIP = 80f
        /** How hard the slope pulls back while the stone is being pushed. */
        const val SLOPE_PULL = 0.35f
        /** Damping, relative to critical (above 2 the stone never overshoots the finger). */
        const val DAMPING = 2.4f
        /** Fastest uphill push, path units per second at the foot of the slope (half that at the top). */
        const val MAX_PUSH = 0.40f
        const val FADE_TIME = 0.5f
    }
}

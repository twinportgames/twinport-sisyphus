package io.github.twinportgames.sisyphus.core

import kotlin.math.max
import kotlin.math.min

/**
 * The launcher toy's rules, free of drawing (ADR 0017, DESIGN.md "The boulder"). Position [s] runs along the hill's
 * path: 0 is the boulder at rest at the foot, [SLOPE_START] is where the climb begins, 1 is the flag.
 *
 * - Dragging pulls the boulder towards the finger, heavier the higher it is, so a summit needs a long, deliberate drag.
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

    private var v = 0f
    private var target = 0f
    private var timer = 0f

    /** Touch is ignored while the boulder falls and while the line is still on screen. */
    val acceptsTouch get() = phase == Phase.REST || phase == Phase.DRAG || phase == Phase.ROLL

    fun grab(at: Float): Boolean {
        if (!acceptsTouch) return false
        phase = Phase.DRAG; target = at.coerceIn(0f, 1f); v = 0f
        return true
    }

    fun drag(at: Float) { if (phase == Phase.DRAG) target = at.coerceIn(0f, 1f) }

    fun release() {
        if (phase != Phase.DRAG) return
        startRollBack()
    }

    private fun startRollBack() {
        v = 0f
        phase = if (s > FALL_FROM) Phase.FALL else Phase.ROLL
    }

    /** Advances by [dt] seconds. Returns true while anything is still moving or fading (keep animating). */
    fun step(dt: Float): Boolean {
        val t = min(dt, 0.05f)
        when (phase) {
            Phase.REST -> return false
            Phase.DRAG -> {
                // The higher it is, the more it lags the finger: about a quarter of the gap per frame at the foot,
                // a twentieth near the top.
                val heft = 0.25f - 0.20f * max(0f, (s - SLOPE_START) / (1f - SLOPE_START))
                val before = s
                s += (target - s) * min(1f, heft * t * 60f)
                travelled += s - before
                if (s >= SUMMIT_AT) { s = 1f; phase = Phase.SUMMIT; timer = 0f; summits++; onSummit(summits) }
            }
            Phase.SUMMIT -> { timer += t; if (timer >= SUMMIT_HOLD) { s = SUMMIT_AT - 0.001f; startRollBack() } }
            Phase.ROLL, Phase.FALL -> {
                if (phase == Phase.FALL) overlay = min(1f, overlay + t / 0.12f)
                val onSlope = s > SLOPE_START
                v = if (onSlope) v - GRAVITY * t else v * max(0f, 1f - FLAT_DRAG * t)
                val before = s
                s += v * t
                travelled += s - before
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
        const val GRAVITY = 1.1f
        const val FLAT_DRAG = 2.2f
        const val FADE_TIME = 0.5f
    }
}

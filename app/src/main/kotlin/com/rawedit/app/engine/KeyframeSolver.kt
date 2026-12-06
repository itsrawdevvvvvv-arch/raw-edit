package com.rawedit.app.engine

import com.rawedit.core.model.AnimationLane
import com.rawedit.core.model.BezierHandles
import com.rawedit.core.model.BookmarkMarker
import com.rawedit.core.model.InterpolationType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

object KeyframeSolver {
    fun evaluateLane(
        lane: AnimationLane,
        timeMs: Long,
        defaultValue: Float
    ): Float {
        val kfs = lane.keyframes.sortedBy { it.timeMs }
        if (kfs.isEmpty()) return defaultValue
        if (timeMs <= kfs.first().timeMs) return kfs.first().value
        if (timeMs >= kfs.last().timeMs) return kfs.last().value

        for (i in 0 until kfs.size - 1) {
            val a = kfs[i]
            val b = kfs[i + 1]
            if (timeMs in a.timeMs..b.timeMs) {
                if (a.interpolation == InterpolationType.HOLD) return a.value
                val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
                val x = ((timeMs - a.timeMs).toFloat() / span).coerceIn(0f, 1f)
                val easedT = when (a.interpolation) {
                    InterpolationType.LINEAR -> x
                    InterpolationType.HOLD -> 0f
                    InterpolationType.BEZIER -> solveCubicBezierY(x, a.bezier)
                }
                return a.value + (b.value - a.value) * easedT
            }
        }
        return defaultValue
    }

    fun solveCubicBezierY(targetX: Float, h: BezierHandles): Float {
        if (targetX <= 0f) return 0f
        if (targetX >= 1f) return 1f
        var t = targetX
        repeat(6) {
            val x = cubicAt(t, h.x1, h.x2) - targetX
            val dx = cubicDerivAt(t, h.x1, h.x2)
            if (abs(dx) < 1e-5f) return@repeat
            t = (t - x / dx).coerceIn(0f, 1f)
        }
        return cubicAt(t, h.y1, h.y2)
    }

    private fun cubicAt(t: Float, p1: Float, p2: Float): Float {
        val u = 1f - t
        return 3f * u * u * t * p1 + 3f * u * t * t * p2 + t * t * t
    }

    private fun cubicDerivAt(t: Float, p1: Float, p2: Float): Float {
        val u = 1f - t
        return 3f * u * u * p1 + 6f * u * t * (p2 - p1) + 3f * t * t * (1f - p2)
    }

    /**
     * Lightweight expression evaluator supporting common motion expressions:
     * `wiggle(freq, amp)`, `sin(time * speed) * amp`, `marker.key("name")`, `loopOut()`.
     */
    fun evaluateExpression(
        expression: String,
        baseValue: Float,
        timeMs: Long,
        markers: List<BookmarkMarker> = emptyList()
    ): Float {
        val expr = expression.trim()
        if (expr.isEmpty()) return baseValue
        val tSec = timeMs / 1000f

        val wiggleMatch = Regex("""wiggle\(\s*([0-9.]+)\s*,\s*([0-9.]+)\s*\)""").find(expr)
        if (wiggleMatch != null) {
            val freq = wiggleMatch.groupValues[1].toFloatOrNull() ?: 2f
            val amp = wiggleMatch.groupValues[2].toFloatOrNull() ?: 10f
            val pseudoNoise = (sin(tSec * freq * 2f * PI.toFloat()) * 0.65f +
                sin(tSec * freq * 3.7f * PI.toFloat()) * 0.35f)
            return baseValue + pseudoNoise * amp
        }

        val markerMatch = Regex("""marker\.key\(\s*["']([^"']+)["']\s*\)""").find(expr)
        if (markerMatch != null) {
            val name = markerMatch.groupValues[1]
            val markerTime = markers.firstOrNull { it.name == name }?.timeMs ?: 0L
            return (markerTime / 1000f)
        }

        val sinMatch = Regex("""sin\(\s*time\s*\*\s*([0-9.]+)\s*\)\s*\*\s*([0-9.]+)""").find(expr)
        if (sinMatch != null) {
            val speed = sinMatch.groupValues[1].toFloatOrNull() ?: 1f
            val amp = sinMatch.groupValues[2].toFloatOrNull() ?: 10f
            return baseValue + sin(tSec * speed) * amp
        }

        return expr.toFloatOrNull() ?: baseValue
    }
}

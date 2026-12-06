package com.rawedit.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class InterpolationType {
    LINEAR,
    BEZIER,
    HOLD
}

@Serializable
data class BezierHandles(
    val x1: Float = 0.42f,
    val y1: Float = 0.0f,
    val x2: Float = 0.58f,
    val y2: Float = 1.0f
) {
    companion object {
        val LINEAR = BezierHandles(0f, 0f, 1f, 1f)
        val EASE_IN = BezierHandles(0.42f, 0f, 1f, 1f)
        val EASE_OUT = BezierHandles(0f, 0f, 0.58f, 1f)
        val EASE_IN_OUT = BezierHandles(0.42f, 0f, 0.58f, 1f)
        val OVERSHOOT = BezierHandles(0.34f, 1.4f, 0.64f, 1f)
        val SNAP = BezierHandles(0.16f, 1f, 0.3f, 1f)
    }
}

@Serializable
data class Keyframe(
    val id: String,
    val timeMs: Long,
    val value: Float,
    val interpolation: InterpolationType = InterpolationType.BEZIER,
    val bezier: BezierHandles = BezierHandles.EASE_IN_OUT
)

@Serializable
data class AnimationLane(
    val propertyKey: String, // e.g., "transform.x", "transform.scaleX", "effect.<id>.amount"
    val label: String,
    val keyframes: List<Keyframe> = emptyList()
)

@Serializable
data class SpeedRampPoint(
    val timeMs: Long,
    val speed: Float = 1f
)

@Serializable
data class ExpressionSpec(
    val propertyKey: String,
    val source: String,
    val enabled: Boolean = true
)

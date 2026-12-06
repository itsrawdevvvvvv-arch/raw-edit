package com.rawedit.app.ui.motion

import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RenderNode
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import kotlin.math.roundToInt

/**
 * Motion constants & zero-lag rendering primitives inspired by Mochy-Music's fluid Compose engine:
 * - Soft interruptible spring (~0.6s) for opening containers
 * - Fixed smooth ease for closing/back navigation (avoids first-frame layout jump)
 * - RenderNode damageBoundary() + drawWithCache + ModulateAlpha to eliminate scroll/recomposition lag
 */
object RawMotionSpecs {
    const val ContainerOpenDamping = 0.88f
    const val ContainerOpenStiffness = 150f
    const val ContainerCloseMillis = 560
    val ContainerCloseEasing = CubicBezierEasing(0.4f, 0f, 0.1f, 1f)
    val SoftOutEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val HomeCardRadius = 24.dp

    fun <T> openSpring() = spring<T>(
        dampingRatio = ContainerOpenDamping,
        stiffness = ContainerOpenStiffness
    )

    fun <T> closeTween() = tween<T>(
        durationMillis = ContainerCloseMillis,
        easing = ContainerCloseEasing
    )

    fun <S> routeTransition(isForward: (initial: S, target: S) -> Boolean): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        if (isForward(initialState, targetState)) {
            (fadeIn(tween(320, easing = SoftOutEasing)) +
                scaleIn(initialScale = 0.94f, animationSpec = openSpring()))
                .togetherWith(
                    fadeOut(tween(220, easing = FastOutSlowInEasing)) +
                        scaleOut(targetScale = 1.02f, animationSpec = tween(220))
                )
        } else {
            (fadeIn(tween(340, easing = ContainerCloseEasing)) +
                scaleIn(initialScale = 0.97f, animationSpec = closeTween()))
                .togetherWith(
                    fadeOut(tween(240, easing = ContainerCloseEasing)) +
                        scaleOut(targetScale = 0.93f, animationSpec = closeTween())
                )
        }
    }
}

/**
 * Isolates animated subtree repaints into a clipped RenderNode on API 29+ so animating widgets
 * never invalidate the surrounding screen or scroll container.
 */
fun Modifier.damageBoundary(): Modifier =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
        this
    } else {
        this.drawWithCache {
            val width = size.width.toInt()
            val height = size.height.toInt()
            val node = if (width > 0 && height > 0) createDamageNode(width, height) else null
            onDrawWithContent {
                val target = drawContext.canvas
                if (node == null || !target.nativeCanvas.isHardwareAccelerated) {
                    drawContent()
                    return@onDrawWithContent
                }
                drawContext.canvas = Canvas(beginDamageNode(node))
                try {
                    drawContent()
                } finally {
                    drawContext.canvas = target
                    endDamageNode(node)
                }
                drawDamageNode(target.nativeCanvas, node)
            }
        }.graphicsLayer()
    }

@RequiresApi(Build.VERSION_CODES.Q)
private fun createDamageNode(width: Int, height: Int): Any =
    RenderNode("RawDamageBoundary").apply {
        setPosition(0, 0, width, height)
        setClipToBounds(true)
    }

@RequiresApi(Build.VERSION_CODES.Q)
private fun beginDamageNode(node: Any): android.graphics.Canvas = (node as RenderNode).beginRecording()

@RequiresApi(Build.VERSION_CODES.Q)
private fun endDamageNode(node: Any) {
    (node as RenderNode).endRecording()
}

@RequiresApi(Build.VERSION_CODES.Q)
private fun drawDamageNode(canvas: android.graphics.Canvas, node: Any) {
    canvas.drawRenderNode(node as RenderNode)
}

/**
 * Zero-recomposition tactile press spring using graphicsLayer only.
 */
fun Modifier.tactilePressScale(pressedScale: Float = 0.965f): Modifier = composed {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "tactileScale"
    )
    this
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    waitForUpOrCancellation()
                    pressed = false
                }
            }
        }
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
}

private const val GlowStopCount = 12
private val GlowStopPositions = FloatArray(GlowStopCount + 1) { it / GlowStopCount.toFloat() }

/**
 * Smooth dual-corner radial wash at the top of Home, cached in drawWithCache and faded purely
 * via ModulateAlpha graphicsLayer so scrolling never redraws the gradient shaders.
 */
@Composable
fun AmbientTopGlow(
    leftColor: Color,
    rightColor: Color,
    depth: Dp,
    visibility: () -> Float,
    modifier: Modifier = Modifier
) {
    val animLeft by animateColorAsState(leftColor, tween(700), label = "ambientGlowLeft")
    val animRight by animateColorAsState(rightColor, tween(700), label = "ambientGlowRight")
    val leftPaint = remember { Paint().apply { isDither = true } }
    val rightPaint = remember { Paint().apply { isDither = true } }

    Spacer(
        modifier = modifier
            .graphicsLayer {
                alpha = visibility().coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
            }
            .drawWithCache {
                val width = size.width
                val height = depth.toPx()
                if (width <= 0f || height <= 0f) {
                    return@drawWithCache onDrawBehind {}
                }
                leftPaint.shader = buildCornerGlow(animLeft, width * 0.08f, width, height)
                rightPaint.shader = buildCornerGlow(animRight, width * 0.92f, width, height)
                onDrawBehind {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawRect(0f, 0f, width, height, leftPaint)
                        canvas.nativeCanvas.drawRect(0f, 0f, width, height, rightPaint)
                    }
                }
            }
    )
}

private fun buildCornerGlow(color: Color, centerX: Float, width: Float, height: Float): Shader {
    val rgb = color.copy(alpha = 1f).toArgb()
    val stops = IntArray(GlowStopCount + 1) { i ->
        val rem = 1f - GlowStopPositions[i]
        val falloff = rem * rem * (3f - 2f * rem)
        ColorUtils.setAlphaComponent(rgb, (color.alpha * 0.42f * falloff * 255f).roundToInt())
    }
    return RadialGradient(centerX, 0f, height, stops, GlowStopPositions, Shader.TileMode.CLAMP).apply {
        setLocalMatrix(Matrix().apply { setScale(width * 0.95f / height, 1f, centerX, 0f) })
    }
}

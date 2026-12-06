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
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.rawedit.app.ui.theme.RawColors
import kotlin.math.roundToInt

/**
 * Motion constants & zero-lag rendering primitives inspired by Mochy-Music's fluid Compose engine:
 * - Soft interruptible spring (~0.6s) for opening containers & nav pill sliding
 * - Fixed smooth ease for closing/back navigation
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

    fun <T> pillSpring() = spring<T>(
        dampingRatio = 0.78f,
        stiffness = 380f
    )

    fun <T> closeTween() = tween<T>(
        durationMillis = ContainerCloseMillis,
        easing = ContainerCloseEasing
    )

    fun <S> routeTransition(isForward: (initial: S, target: S) -> Boolean): AnimatedContentTransitionScope<S>.() -> ContentTransform = {
        if (isForward(initialState, targetState)) {
            (fadeIn(tween(300, easing = SoftOutEasing)) +
                scaleIn(initialScale = 0.95f, animationSpec = openSpring()))
                .togetherWith(
                    fadeOut(tween(200, easing = FastOutSlowInEasing)) +
                        scaleOut(targetScale = 1.02f, animationSpec = tween(200))
                )
        } else {
            (fadeIn(tween(340, easing = ContainerCloseEasing)) +
                scaleIn(initialScale = 0.97f, animationSpec = closeTween()))
                .togetherWith(
                    fadeOut(tween(240, easing = ContainerCloseEasing)) +
                        scaleOut(targetScale = 0.94f, animationSpec = closeTween())
                )
        }
    }
}

/**
 * Isolates animated subtree repaints into a clipped RenderNode on API 29+.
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
 * Soft monochrome/ambient radial wash at the top of Home, cached in drawWithCache and faded
 * purely via ModulateAlpha graphicsLayer so scrolling never redraws the gradient shaders.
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
        ColorUtils.setAlphaComponent(rgb, (color.alpha * 0.24f * falloff * 255f).roundToInt())
    }
    return RadialGradient(centerX, 0f, height, stops, GlowStopPositions, Shader.TileMode.CLAMP).apply {
        setLocalMatrix(Matrix().apply { setScale(width * 0.95f / height, 1f, centerX, 0f) })
    }
}

data class NavPillTab(
    val id: String,
    val label: String,
    val icon: ImageVector
)

/**
 * Floating pill navigation bar inspired by Mochy-Music's rounded bottom pill with sliding active capsule.
 */
@Composable
fun FloatingPillNavBar(
    tabs: List<NavPillTab>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color(0xFF171719).copy(alpha = 0.95f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.07f)),
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        ) {
            val count = tabs.size.coerceAtLeast(1)
            val tabWidth = maxWidth / count
            val pillOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex.coerceIn(0, count - 1),
                animationSpec = RawMotionSpecs.pillSpring(),
                label = "navPillOffset"
            )

            // Sliding active pill capsule
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(RawColors.PillSelected)
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEachIndexed { idx, tab ->
                    val selected = idx == selectedIndex
                    val iconScale by animateFloatAsState(
                        targetValue = if (selected) 1.08f else 0.95f,
                        animationSpec = RawMotionSpecs.pillSpring(),
                        label = "navIconScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { onSelect(idx) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) Color.White else RawColors.TextSecondary,
                            modifier = Modifier
                                .size(24.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Keyflaw-style horizontal numbered tick-ruler scrubber with highlighted center value pill.
 */
@Composable
fun RulerScrubber(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    decimals: Int = 0,
    suffix: String = ""
) {
    val span = (range.endInclusive - range.start).coerceAtLeast(1e-4f)
    val sensitivity = span / 240f
    val displayText = if (decimals == 0) {
        "${value.roundToInt()}$suffix"
    } else {
        "%.${decimals}f$suffix".format(value)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = RawColors.TextPrimary,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(86.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF101013))
                .pointerInput(range) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val next = (value - dragAmount * sensitivity).coerceIn(range.start, range.endInclusive)
                        onValueChange(next)
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = size.width / 2f
                val stepPx = 12.dp.toPx()
                val fracOffset = ((value - range.start) / span) * 20f
                val subShift = (fracOffset - fracOffset.toInt()) * stepPx

                for (i in -14..14) {
                    val x = center + i * stepPx - subShift
                    if (x in 4f..(size.width - 4f)) {
                        val isMajor = ((i + fracOffset.toInt()) % 5) == 0
                        val tickH = if (isMajor) 14.dp.toPx() else 7.dp.toPx()
                        drawLine(
                            color = Color.White.copy(alpha = if (isMajor) 0.38f else 0.16f),
                            start = Offset(x, size.height - tickH),
                            end = Offset(x, size.height),
                            strokeWidth = if (isMajor) 1.5f else 1f
                        )
                    }
                }
            }

            // Center blue value pill matching Keyflaw's ruler readout
            Surface(
                shape = RoundedCornerShape(7.dp),
                color = RawColors.KeyflawBlue,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp)
            ) {
                Text(
                    text = displayText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 1.dp)
                )
            }
        }
    }
}

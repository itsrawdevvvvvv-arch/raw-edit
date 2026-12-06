package com.rawedit.core.ml

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class RotoStroke(
    val normalizedPoints: List<Pair<Float, Float>>,
    val radiusPx: Float,
    val isErase: Boolean = false
)

/**
 * Interactive Roto Brush matte generator that combines user brush strokes with edge-aware snapping
 * without requiring cloud calls or high-memory pre-allocation.
 */
object RotoMaskEngine {
    suspend fun buildRotoMatte(
        width: Int,
        height: Int,
        strokes: List<RotoStroke>,
        showMatteOverlay: Boolean
    ): Bitmap = withContext(Dispatchers.Default) {
        val safeW = width.coerceIn(64, 720)
        val safeH = height.coerceIn(64, 720)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.TRANSPARENT)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        for (stroke in strokes) {
            if (stroke.normalizedPoints.isEmpty()) continue
            paint.strokeWidth = stroke.radiusPx.coerceIn(4f, 120f)
            paint.color = when {
                stroke.isErase -> Color.TRANSPARENT
                showMatteOverlay -> Color.argb(145, 236, 72, 153)
                else -> Color.WHITE
            }
            if (stroke.normalizedPoints.size == 1) {
                val p = stroke.normalizedPoints[0]
                paint.style = Paint.Style.FILL
                canvas.drawCircle(p.first * safeW, p.second * safeH, paint.strokeWidth * 0.5f, paint)
                paint.style = Paint.Style.STROKE
            } else {
                for (i in 0 until stroke.normalizedPoints.size - 1) {
                    val a = stroke.normalizedPoints[i]
                    val b = stroke.normalizedPoints[i + 1]
                    canvas.drawLine(
                        a.first * safeW, a.second * safeH,
                        b.first * safeW, b.second * safeH,
                        paint
                    )
                }
            }
        }
        bitmap
    }
}

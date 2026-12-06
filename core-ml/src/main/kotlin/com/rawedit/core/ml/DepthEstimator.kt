package com.rawedit.core.ml

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.tensorflow.lite.Interpreter
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

data class DepthResult(
    val depthBitmap: Bitmap,
    val usedTfliteModel: Boolean,
    val modelLabel: String,
    val elapsedMs: Long
)

/**
 * On-device Depth Map generator supporting TFLite MiDaS / Depth Anything V2 .tflite files,
 * with a memory-safe CPU luminance/gradient fallback when no external model file is attached.
 */
object DepthEstimator {
    suspend fun estimateDepth(
        source: Bitmap,
        modelFile: File?,
        nearPlane: Float = 0.1f,
        farPlane: Float = 1.0f,
        lowMemoryMode: Boolean = true
    ): DepthResult = withContext(Dispatchers.Default) {
        val start = System.currentTimeMillis()
        if (modelFile != null && modelFile.exists() && modelFile.canRead()) {
            val tfliteRes = runCatching {
                runTfliteDepth(source, modelFile, nearPlane, farPlane, lowMemoryMode)
            }.getOrNull()
            if (tfliteRes != null) {
                return@withContext DepthResult(
                    depthBitmap = tfliteRes,
                    usedTfliteModel = true,
                    modelLabel = modelFile.name,
                    elapsedMs = System.currentTimeMillis() - start
                )
            }
        }

        val fallback = computeFastDepthHeuristic(source, nearPlane, farPlane, lowMemoryMode)
        DepthResult(
            depthBitmap = fallback,
            usedTfliteModel = false,
            modelLabel = "Fast Edge-Depth Estimator (No .tflite attached)",
            elapsedMs = System.currentTimeMillis() - start
        )
    }

    private fun runTfliteDepth(
        source: Bitmap,
        modelFile: File,
        nearPlane: Float,
        farPlane: Float,
        lowMemoryMode: Boolean
    ): Bitmap {
        val options = Interpreter.Options().apply {
            setNumThreads(if (lowMemoryMode) 2 else 4)
        }
        Interpreter(modelFile, options).use { interpreter ->
            val inTensor = interpreter.getInputTensor(0)
            val shape = inTensor.shape() // [1, H, W, 3]
            val inH = shape.getOrElse(1) { 256 }
            val inW = shape.getOrElse(2) { 256 }
            val scaled = Bitmap.createScaledBitmap(source, inW, inH, true)

            val inputBuf = ByteBuffer.allocateDirect(4 * inW * inH * 3).order(ByteOrder.nativeOrder())
            val pixels = IntArray(inW * inH)
            scaled.getPixels(pixels, 0, inW, 0, 0, inW, inH)
            for (px in pixels) {
                inputBuf.putFloat(((px shr 16) and 0xFF) / 255f)
                inputBuf.putFloat(((px shr 8) and 0xFF) / 255f)
                inputBuf.putFloat((px and 0xFF) / 255f)
            }
            inputBuf.rewind()

            val outTensor = interpreter.getOutputTensor(0)
            val outShape = outTensor.shape()
            val outH = outShape.getOrElse(1) { inH }
            val outW = outShape.getOrElse(2) { inW }
            val outBuf = ByteBuffer.allocateDirect(4 * outW * outH).order(ByteOrder.nativeOrder())

            interpreter.run(inputBuf, outBuf)
            outBuf.rewind()
            val floats = FloatArray(outW * outH)
            outBuf.asFloatBuffer().get(floats)
            if (scaled !== source) scaled.recycle()

            val minV = floats.minOrNull() ?: 0f
            val maxV = floats.maxOrNull() ?: 1f
            val span = (maxV - minV).coerceAtLeast(1e-5f)
            val outPixels = IntArray(outW * outH)
            for (i in floats.indices) {
                val norm = ((floats[i] - minV) / span).coerceIn(0f, 1f)
                val ranged = ((norm - nearPlane) / (farPlane - nearPlane).coerceAtLeast(0.05f)).coerceIn(0f, 1f)
                val v = (ranged * 255f).toInt().coerceIn(0, 255)
                outPixels[i] = Color.rgb(v, v, v)
            }
            return Bitmap.createBitmap(outPixels, outW, outH, Bitmap.Config.ARGB_8888)
        }
    }

    private fun computeFastDepthHeuristic(
        source: Bitmap,
        nearPlane: Float,
        farPlane: Float,
        lowMemoryMode: Boolean
    ): Bitmap {
        val targetW = if (lowMemoryMode) 192 else 320
        val targetH = (source.height.toFloat() / source.width.coerceAtLeast(1) * targetW)
            .toInt().coerceIn(64, 320)
        val scaled = Bitmap.createScaledBitmap(source, targetW, targetH, true)
        val pixels = IntArray(targetW * targetH)
        scaled.getPixels(pixels, 0, targetW, 0, 0, targetW, targetH)
        if (scaled !== source) scaled.recycle()

        val out = IntArray(pixels.size)
        val range = (farPlane - nearPlane).coerceAtLeast(0.05f)
        for (y in 0 until targetH) {
            val verticalPrior = (y.toFloat() / targetH.coerceAtLeast(1)) * 0.45f
            for (x in 0 until targetW) {
                val idx = y * targetW + x
                val c = pixels[idx]
                val luma = (0.299f * Color.red(c) + 0.587f * Color.green(c) + 0.114f * Color.blue(c)) / 255f
                val prev = if (x > 0) pixels[idx - 1] else c
                val edge = abs(Color.red(c) - Color.red(prev)) / 255f
                val depth = ((verticalPrior + luma * 0.4f + edge * 0.25f - nearPlane) / range).coerceIn(0f, 1f)
                val v = (depth * 255f).toInt()
                out[idx] = Color.rgb(v, v, v)
            }
        }
        return Bitmap.createBitmap(out, targetW, targetH, Bitmap.Config.ARGB_8888)
    }
}

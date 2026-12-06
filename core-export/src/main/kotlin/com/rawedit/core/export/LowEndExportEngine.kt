package com.rawedit.core.export

import android.app.ActivityManager
import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.rawedit.core.gl.GlFrameRenderer
import com.rawedit.core.model.LastExportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.yield
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.coroutines.coroutineContext

/**
 * Low-End-Device-Optimized MP4 Exporter:
 * 1. Primary path: Zero-copy EGLSurface -> MediaCodec.createInputSurface() (no CPU 4K YUV OOM).
 * 2. Automatic fallback: Offscreen Pbuffer + streaming row-by-row ByteBuffer YUV420 converter
 *    if a low-end SoC rejects Surface input or HEVC.
 * 3. Active RAM pacing & bounded GL resource cleanup on every export.
 */
object LowEndExportEngine {
    suspend fun exportProject(
        context: Context,
        request: ExportRequest,
        onProgress: (ExportProgress) -> Unit
    ): ExportOutcome = withContext(Dispatchers.Default) {
        val startTime = System.currentTimeMillis()
        val alignedW = DeviceCapabilityProfiler.align16(request.width)
        val alignedH = DeviceCapabilityProfiler.align16(request.height)

        val tempOut = File(context.cacheDir, "rawedit_export_${System.currentTimeMillis()}.mp4")
        val totalFrames = ((request.project.durationMs.coerceAtLeast(500L) / 1000.0) * request.fps)
            .toInt()
            .coerceAtLeast(15)

        var pipelineName = "Zero-Copy Hardware Surface (${request.codec.label})"
        var usedSafeFallback = request.lowEndSafeMode

        val primaryResult = runCatching {
            encodeViaHardwareSurface(
                context = context,
                request = request,
                width = alignedW,
                height = alignedH,
                totalFrames = totalFrames,
                outFile = tempOut,
                onProgress = { idx ->
                    onProgress(
                        ExportProgress(
                            frameIndex = idx,
                            totalFrames = totalFrames,
                            percent = (idx.toFloat() / totalFrames.toFloat()).coerceIn(0f, 1f),
                            stageLabel = "Rendering frame $idx / $totalFrames",
                            pipelineUsed = pipelineName,
                            freeRamMb = availableRamMb(context)
                        )
                    )
                }
            )
        }

        if (primaryResult.isFailure) {
            tempOut.delete()
            usedSafeFallback = true
            val safeW = DeviceCapabilityProfiler.align16(alignedW.coerceAtMost(1280))
            val safeH = DeviceCapabilityProfiler.align16(alignedH.coerceAtMost(1280))
            val safeFps = request.fps.coerceAtMost(30)
            val safeFrames = ((request.project.durationMs.coerceAtLeast(500L) / 1000.0) * safeFps)
                .toInt()
                .coerceAtLeast(15)
            pipelineName = "Low-End Safe ByteBuffer AVC Fallback (${safeW}x${safeH} @ ${safeFps}fps)"

            val fallbackResult = runCatching {
                encodeViaSafeByteBufferFallback(
                    context = context,
                    request = request.copy(
                        fps = safeFps,
                        codec = ExportVideoCodec.H264_AVC,
                        bitrateBps = request.bitrateBps.coerceAtMost(6_000_000)
                    ),
                    width = safeW,
                    height = safeH,
                    totalFrames = safeFrames,
                    outFile = tempOut,
                    onProgress = { idx ->
                        onProgress(
                            ExportProgress(
                                frameIndex = idx,
                                totalFrames = safeFrames,
                                percent = (idx.toFloat() / safeFrames.toFloat()).coerceIn(0f, 1f),
                                stageLabel = "Safe Mode fallback $idx / $safeFrames",
                                pipelineUsed = pipelineName,
                                freeRamMb = availableRamMb(context)
                            )
                        )
                    }
                )
            }

            if (fallbackResult.isFailure) {
                tempOut.delete()
                val err = fallbackResult.exceptionOrNull()?.message
                    ?: primaryResult.exceptionOrNull()?.message
                    ?: "Encoder initialization failed"
                return@withContext ExportOutcome.Failure(
                    errorMessage = err,
                    safeModeSuggestion = "Try 540p / 720p H.264 at 30fps with Low-End Safe Mode enabled."
                )
            }
        }

        val finalUriOrPath = publishToMovies(context, tempOut, request.outputFileName)
        tempOut.delete()

        val elapsed = System.currentTimeMillis() - startTime
        val summary = LastExportSummary(
            exportedAtMs = System.currentTimeMillis(),
            width = alignedW,
            height = alignedH,
            fps = request.fps,
            codec = request.codec.label,
            durationMs = request.project.durationMs,
            elapsedMs = elapsed,
            outputPath = finalUriOrPath,
            safeModeUsed = usedSafeFallback
        )
        ExportOutcome.Success(
            outputPath = finalUriOrPath,
            summary = summary,
            pipelineUsed = pipelineName
        )
    }

    private suspend fun encodeViaHardwareSurface(
        context: Context,
        request: ExportRequest,
        width: Int,
        height: Int,
        totalFrames: Int,
        outFile: File,
        onProgress: (Int) -> Unit
    ) {
        val format = MediaFormat.createVideoFormat(request.codec.mimeType, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, request.bitrateBps)
            setInteger(MediaFormat.KEY_FRAME_RATE, request.fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, if (request.lowEndSafeMode) 2 else 1)
        }

        val encoder = MediaCodec.createEncoderByType(request.codec.mimeType)
        var inputSurface: android.view.Surface? = null
        var muxer: MediaMuxer? = null
        var eglDisplay = EGL14.EGL_NO_DISPLAY
        var eglContext = EGL14.EGL_NO_CONTEXT
        var eglSurface = EGL14.EGL_NO_SURFACE
        val renderer = GlFrameRenderer()

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            inputSurface = encoder.createInputSurface()
            encoder.start()

            eglDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val ver = IntArray(2)
            check(EGL14.eglInitialize(eglDisplay, ver, 0, ver, 1)) { "EGL init failed" }
            val cfgAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGLExt.EGL_RECORDABLE_ANDROID, 1,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val nCfg = IntArray(1)
            check(EGL14.eglChooseConfig(eglDisplay, cfgAttribs, 0, configs, 0, 1, nCfg, 0) && configs[0] != null) {
                "No recordable EGLConfig"
            }
            eglContext = EGL14.eglCreateContext(
                eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
            )
            eglSurface = EGL14.eglCreateWindowSurface(
                eglDisplay, configs[0], inputSurface, intArrayOf(EGL14.EGL_NONE), 0
            )
            check(EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)) {
                "eglMakeCurrent failed"
            }

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()
            val frameDurationNs = 1_000_000_000L / request.fps.coerceAtLeast(1)

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val timeSec = frameIdx.toFloat() / request.fps.toFloat()
                renderer.renderProceduralMotionFrame(
                    width = width,
                    height = height,
                    timeSec = timeSec,
                    bgColorHex = request.project.backgroundColorHex,
                    accentColorHex = request.project.accentColorHex,
                    layerCount = request.project.layers.size
                )
                EGLExt.eglPresentationTimeANDROID(eglDisplay, eglSurface, frameIdx * frameDurationNs)
                EGL14.eglSwapBuffers(eglDisplay, eglSurface)

                if (request.lowEndSafeMode && frameIdx % 12 == 0) {
                    GLES20.glFinish()
                    yield()
                }

                val drainState = drainEncoder(encoder, muxer, bufferInfo, trackIndex, muxerStarted, endOfStream = false)
                trackIndex = drainState.first
                muxerStarted = drainState.second
                onProgress(frameIdx + 1)
            }

            encoder.signalEndOfInputStream()
            val finalState = drainEncoder(encoder, muxer, bufferInfo, trackIndex, muxerStarted, endOfStream = true)
            muxerStarted = finalState.second
            if (muxerStarted) {
                muxer.stop()
            }
        } finally {
            renderer.release()
            if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                EGL14.eglTerminate(eglDisplay)
            }
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { inputSurface?.release() }
            runCatching { muxer?.release() }
        }
    }

    /**
     * Streaming ByteBuffer fallback using a single reused RGBA buffer + in-place YUV420 conversion
     * to avoid CPU OOM on low-end GPUs with unstable Surface input.
     */
    private suspend fun encodeViaSafeByteBufferFallback(
        context: Context,
        request: ExportRequest,
        width: Int,
        height: Int,
        totalFrames: Int,
        outFile: File,
        onProgress: (Int) -> Unit
    ) {
        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
            setInteger(MediaFormat.KEY_BIT_RATE, request.bitrateBps)
            setInteger(MediaFormat.KEY_FRAME_RATE, request.fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }

        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        var muxer: MediaMuxer? = null
        var eglDisplay = EGL14.EGL_NO_DISPLAY
        var eglContext = EGL14.EGL_NO_CONTEXT
        var eglSurface = EGL14.EGL_NO_SURFACE
        val renderer = GlFrameRenderer()

        try {
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            eglDisplay = EGL14.EGL_DEFAULT_DISPLAY.let { EGL14.eglGetDisplay(it) }
            val ver = IntArray(2)
            EGL14.eglInitialize(eglDisplay, ver, 0, ver, 1)
            val configs = arrayOfNulls<EGLConfig>(1)
            val nCfg = IntArray(1)
            EGL14.eglChooseConfig(
                eglDisplay,
                intArrayOf(
                    EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                    EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                    EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8,
                    EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                    EGL14.EGL_NONE
                ),
                0, configs, 0, 1, nCfg, 0
            )
            eglContext = EGL14.eglCreateContext(
                eglDisplay, configs[0], EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
            )
            eglSurface = EGL14.eglCreatePbufferSurface(
                eglDisplay, configs[0],
                intArrayOf(EGL14.EGL_WIDTH, width, EGL14.EGL_HEIGHT, height, EGL14.EGL_NONE), 0
            )
            EGL14.eglMakeCurrent(eglDisplay, eglSurface, eglSurface, eglContext)

            // Single reused pixel buffer (eliminates per-frame GC churn on low-RAM phones)
            val rgbaBuffer = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
            val yuvSize = width * height * 3 / 2
            val yuvScratch = ByteArray(yuvSize)

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            var trackIndex = -1
            var muxerStarted = false
            val bufferInfo = MediaCodec.BufferInfo()
            val frameDurationUs = 1_000_000L / request.fps.coerceAtLeast(1)

            for (frameIdx in 0 until totalFrames) {
                coroutineContext.ensureActive()
                val timeSec = frameIdx.toFloat() / request.fps.toFloat()
                renderer.renderProceduralMotionFrame(
                    width = width,
                    height = height,
                    timeSec = timeSec,
                    bgColorHex = request.project.backgroundColorHex,
                    accentColorHex = request.project.accentColorHex,
                    layerCount = request.project.layers.size
                )
                rgbaBuffer.rewind()
                GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, rgbaBuffer)
                rgbaToNv12Into(rgbaBuffer, yuvScratch, width, height)

                val inIdx = encoder.dequeueInputBuffer(15_000L)
                if (inIdx >= 0) {
                    val inBuf = encoder.getInputBuffer(inIdx)
                    inBuf?.clear()
                    inBuf?.put(yuvScratch, 0, minOf(yuvScratch.size, inBuf.capacity()))
                    encoder.queueInputBuffer(inIdx, 0, yuvScratch.size, frameIdx * frameDurationUs, 0)
                }

                val drainState = drainEncoder(encoder, muxer, bufferInfo, trackIndex, muxerStarted, endOfStream = false)
                trackIndex = drainState.first
                muxerStarted = drainState.second
                if (frameIdx % 10 == 0) yield()
                onProgress(frameIdx + 1)
            }

            val eosIdx = encoder.dequeueInputBuffer(25_000L)
            if (eosIdx >= 0) {
                encoder.queueInputBuffer(eosIdx, 0, 0, totalFrames * frameDurationUs, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            }
            val finalState = drainEncoder(encoder, muxer, bufferInfo, trackIndex, muxerStarted, endOfStream = true)
            if (finalState.second) muxer.stop()
        } finally {
            renderer.release()
            if (eglDisplay !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(eglDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (eglSurface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(eglDisplay, eglSurface)
                if (eglContext !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(eglDisplay, eglContext)
                EGL14.eglTerminate(eglDisplay)
            }
            runCatching { encoder.stop() }
            runCatching { encoder.release() }
            runCatching { muxer?.release() }
        }
    }

    private fun drainEncoder(
        encoder: MediaCodec,
        muxer: MediaMuxer,
        bufferInfo: MediaCodec.BufferInfo,
        currentTrackIndex: Int,
        currentMuxerStarted: Boolean,
        endOfStream: Boolean
    ): Pair<Int, Boolean> {
        var trackIndex = currentTrackIndex
        var muxerStarted = currentMuxerStarted
        var stallCounter = 0

        while (true) {
            val outIdx = encoder.dequeueOutputBuffer(bufferInfo, if (endOfStream) 10_000L else 2_000L)
            when {
                outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream || ++stallCounter > 120) break
                }
                outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxerStarted) {
                        trackIndex = muxer.addTrack(encoder.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                }
                outIdx >= 0 -> {
                    val encodedData = encoder.getOutputBuffer(outIdx)
                    if (encodedData != null && bufferInfo.size > 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 && muxerStarted
                    ) {
                        encodedData.position(bufferInfo.offset)
                        encodedData.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, encodedData, bufferInfo)
                    }
                    encoder.releaseOutputBuffer(outIdx, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                }
            }
        }
        return trackIndex to muxerStarted
    }

    private fun rgbaToNv12Into(rgba: ByteBuffer, yuvOut: ByteArray, width: Int, height: Int) {
        val frameSize = width * height
        var yIdx = 0
        var uvIdx = frameSize
        rgba.rewind()
        for (j in 0 until height) {
            val rowOffset = (height - 1 - j) * width * 4
            for (i in 0 until width) {
                val p = rowOffset + i * 4
                val r = rgba.get(p).toInt() and 0xFF
                val g = rgba.get(p + 1).toInt() and 0xFF
                val b = rgba.get(p + 2).toInt() and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuvOut[yIdx++] = y.coerceIn(0, 255).toByte()
                if (j % 2 == 0 && i % 2 == 0 && uvIdx + 1 < yuvOut.size) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuvOut[uvIdx++] = u.coerceIn(0, 255).toByte()
                    yuvOut[uvIdx++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
    }

    private fun publishToMovies(context: Context, sourceFile: File, desiredName: String): String {
        val cleanName = desiredName.ifBlank { "RawEdit_${System.currentTimeMillis()}" }
            .removeSuffix(".mp4") + ".mp4"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, cleanName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/RawEdit")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            if (uri != null) {
                runCatching {
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { it.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Video.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    return uri.toString()
                }
            }
        }
        val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_MOVIES), "RawEdit")
        outDir.mkdirs()
        val dest = File(outDir, cleanName)
        sourceFile.copyTo(dest, overwrite = true)
        return dest.absolutePath
    }

    private fun availableRamMb(context: Context): Long {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0L
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.availMem / (1024L * 1024L)
    }
}

package com.rawedit.core.export

import android.app.ActivityManager
import android.content.Context
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.os.Build

enum class DeviceTier(val label: String) {
    LOW_END("Low-End Optimized"),
    MID_RANGE("Balanced"),
    HIGH_END("High Performance")
}

data class EncoderCapability(
    val mimeType: String,
    val codecName: String,
    val isHardware: Boolean,
    val maxWidth: Int,
    val maxHeight: Int,
    val maxBitrateBps: Int,
    val supportsSurface: Boolean,
    val supportedYuvFormat: Int?
)

data class DeviceExportProfile(
    val tier: DeviceTier,
    val totalRamMb: Long,
    val availableRamMb: Long,
    val isLowRamFlag: Boolean,
    val avcEncoder: EncoderCapability?,
    val hevcEncoder: EncoderCapability?,
    val recommendedWidth: Int,
    val recommendedHeight: Int,
    val recommendedFps: Int,
    val recommendedBitrateMbps: Float,
    val recommendedCodec: ExportVideoCodec
)

object DeviceCapabilityProfiler {
    fun profile(context: Context, projectWidth: Int, projectHeight: Int, projectFps: Int): DeviceExportProfile {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val isLowRam = am?.isLowRamDevice == true

        val tier = when {
            isLowRam || totalRamMb in 1..3400 || availRamMb in 1..700 -> DeviceTier.LOW_END
            totalRamMb <= 6400 -> DeviceTier.MID_RANGE
            else -> DeviceTier.HIGH_END
        }

        val avc = findBestEncoder(MediaFormat.MIMETYPE_VIDEO_AVC)
        val hevc = findBestEncoder(MediaFormat.MIMETYPE_VIDEO_HEVC)

        val maxSideTarget = when (tier) {
            DeviceTier.LOW_END -> 1280
            DeviceTier.MID_RANGE -> 1920
            DeviceTier.HIGH_END -> 3840
        }

        val capW = (avc?.maxWidth ?: 1920).coerceAtMost(maxSideTarget)
        val capH = (avc?.maxHeight ?: 1920).coerceAtMost(maxSideTarget)
        val (recW, recH) = fitAlignedDimensions(projectWidth, projectHeight, capW, capH)

        val recFps = when (tier) {
            DeviceTier.LOW_END -> projectFps.coerceAtMost(30)
            DeviceTier.MID_RANGE -> projectFps.coerceAtMost(60)
            DeviceTier.HIGH_END -> projectFps.coerceAtMost(60)
        }

        val recBitrateMbps = when {
            tier == DeviceTier.LOW_END -> 6.0f
            recW.coerceAtLeast(recH) >= 2560 -> 20.0f
            recFps >= 50 -> 12.0f
            else -> 8.5f
        }

        return DeviceExportProfile(
            tier = tier,
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            isLowRamFlag = isLowRam,
            avcEncoder = avc,
            hevcEncoder = hevc,
            recommendedWidth = recW,
            recommendedHeight = recH,
            recommendedFps = recFps,
            recommendedBitrateMbps = recBitrateMbps,
            recommendedCodec = ExportVideoCodec.H264_AVC
        )
    }

    fun fitAlignedDimensions(srcW: Int, srcH: Int, maxW: Int, maxH: Int): Pair<Int, Int> {
        val safeSrcW = srcW.coerceAtLeast(64)
        val safeSrcH = srcH.coerceAtLeast(64)
        val scale = minOf(
            1f,
            maxW.toFloat() / safeSrcW.toFloat(),
            maxH.toFloat() / safeSrcH.toFloat()
        )
        val alignedW = align16((safeSrcW * scale).toInt().coerceAtLeast(256))
        val alignedH = align16((safeSrcH * scale).toInt().coerceAtLeast(256))
        return alignedW to alignedH
    }

    fun align16(value: Int): Int = ((value + 8) / 16) * 16

    private fun findBestEncoder(mime: String): EncoderCapability? {
        val list = runCatching { MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos }
            .getOrNull() ?: return null

        val candidates = list.filter { info ->
            info.isEncoder && info.supportedTypes.any { it.equals(mime, ignoreCase = true) }
        }
        if (candidates.isEmpty()) return null

        val preferred = candidates.sortedByDescending { info ->
            var score = 0
            val isHw = if (Build.VERSION.SDK_INT >= 29) info.isHardwareAccelerated else !isSoftwareName(info.name)
            if (isHw) score += 100
            if (Build.VERSION.SDK_INT >= 29 && !info.isAlias) score += 20
            score
        }.first()

        val caps = runCatching { preferred.getCapabilitiesForType(mime) }.getOrNull()
        val videoCaps = caps?.videoCapabilities
        val colorFormats = caps?.colorFormats?.toSet() ?: emptySet()
        val isHw = if (Build.VERSION.SDK_INT >= 29) preferred.isHardwareAccelerated else !isSoftwareName(preferred.name)

        val yuvFormat = listOf(
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420SemiPlanar,
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Planar,
            MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible
        ).firstOrNull { it in colorFormats }

        return EncoderCapability(
            mimeType = mime,
            codecName = preferred.name,
            isHardware = isHw,
            maxWidth = videoCaps?.supportedWidths?.upper ?: 1920,
            maxHeight = videoCaps?.supportedHeights?.upper ?: 1920,
            maxBitrateBps = videoCaps?.bitrateRange?.upper ?: 20_000_000,
            supportsSurface = MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface in colorFormats,
            supportedYuvFormat = yuvFormat
        )
    }

    private fun isSoftwareName(name: String): Boolean {
        val lower = name.lowercase()
        return lower.startsWith("omx.google.") || lower.startsWith("c2.android.") || lower.contains("sw")
    }
}

package com.rawedit.core.export

import com.rawedit.core.model.LastExportSummary
import com.rawedit.core.model.RawProject

enum class ExportVideoCodec(val label: String, val mimeType: String) {
    H264_AVC("H.264 (Max Compatibility)", "video/avc"),
    H265_HEVC("H.265 (HEVC Smaller File)", "video/hevc")
}

enum class ExportResolutionPreset(val label: String, val maxLongEdge: Int) {
    SAFE_540P("540p Ultra-Safe (Low RAM)", 960),
    HD_720P("720p HD (Recommended Low-End)", 1280),
    FHD_1080P("1080p Full HD", 1920),
    UHD_4K("4K Ultra HD (High-End)", 3840)
}

data class ExportRequest(
    val project: RawProject,
    val width: Int,
    val height: Int,
    val fps: Int,
    val bitrateBps: Int,
    val codec: ExportVideoCodec,
    val lowEndSafeMode: Boolean = true,
    val includeAudio: Boolean = true,
    val outputFileName: String
)

data class ExportProgress(
    val frameIndex: Int,
    val totalFrames: Int,
    val percent: Float,
    val stageLabel: String,
    val pipelineUsed: String,
    val freeRamMb: Long
)

sealed class ExportOutcome {
    data class Success(
        val outputPath: String,
        val summary: LastExportSummary,
        val pipelineUsed: String
    ) : ExportOutcome()

    data class Failure(
        val errorMessage: String,
        val safeModeSuggestion: String?
    ) : ExportOutcome()
}

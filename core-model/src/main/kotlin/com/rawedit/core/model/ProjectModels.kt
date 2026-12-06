package com.rawedit.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AspectRatioPreset(
    val label: String,
    val width: Int,
    val height: Int
) {
    PORTRAIT_9_16("9:16", 1080, 1920),
    LANDSCAPE_16_9("16:9", 1920, 1080),
    SQUARE_1_1("1:1", 1080, 1080),
    SOCIAL_4_5("4:5", 1080, 1350),
    CINEMA_21_9("21:9", 2520, 1080),
    CUSTOM("Custom", 1080, 1920)
}

@Serializable
enum class ProjectSortMode(val label: String) {
    RECENT("Recent"),
    NAME("Name"),
    DURATION("Duration")
}

@Serializable
enum class ProjectsViewMode {
    BENTO_GRID,
    COMPACT_LIST
}

@Serializable
data class BookmarkMarker(
    val id: String,
    val timeMs: Long,
    val name: String,
    val colorHex: Long = 0xFFFFB74D
)

@Serializable
data class LastExportSummary(
    val exportedAtMs: Long,
    val width: Int,
    val height: Int,
    val fps: Int,
    val codec: String,
    val durationMs: Long,
    val elapsedMs: Long,
    val outputPath: String,
    val safeModeUsed: Boolean
)

@Serializable
data class RawProject(
    val id: String,
    val title: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
    val lastOpenedAtMs: Long,
    val isPinned: Boolean = false,
    val pinnedOrder: Int = 0,
    val accentColorHex: Long = 0xFF6366F1,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.PORTRAIT_9_16,
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 30,
    val durationMs: Long = 10_000L,
    val backgroundColorHex: Long = 0xFF0A0A0F,
    val thumbnailPath: String? = null,
    val tags: List<String> = emptyList(),
    val layers: List<Layer> = emptyList(),
    val markers: List<BookmarkMarker> = emptyList(),
    val scene3DSettings: Scene3DSettings = Scene3DSettings(),
    val lastExport: LastExportSummary? = null,
    val importedFromFormat: String? = null
)

@Serializable
enum class PreviewQualityMode(val label: String, val scaleFactor: Float) {
    AUTO("Auto (Smart)", 0.75f),
    LOW_END("Performance (1/2)", 0.5f),
    FULL("Full Quality", 1.0f)
}

@Serializable
data class AppUserSettings(
    val previewQuality: PreviewQualityMode = PreviewQualityMode.AUTO,
    val autoLowEndSafeExport: Boolean = true,
    val frameStepMs: Long = 33L,
    val showSafeGuides: Boolean = true,
    val show3DGrid: Boolean = true,
    val projectsViewMode: ProjectsViewMode = ProjectsViewMode.BENTO_GRID,
    val projectsSortMode: ProjectSortMode = ProjectSortMode.RECENT
)

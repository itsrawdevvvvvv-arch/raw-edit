package com.rawedit.app.data

import android.content.Context
import com.rawedit.core.model.AnimationLane
import com.rawedit.core.model.AppUserSettings
import com.rawedit.core.model.AppliedEffect
import com.rawedit.core.model.AspectRatioPreset
import com.rawedit.core.model.BezierHandles
import com.rawedit.core.model.BookmarkMarker
import com.rawedit.core.model.CameraSpec
import com.rawedit.core.model.DepthSpec
import com.rawedit.core.model.InterpolationType
import com.rawedit.core.model.Keyframe
import com.rawedit.core.model.LastExportSummary
import com.rawedit.core.model.Layer
import com.rawedit.core.model.LayerStyle
import com.rawedit.core.model.LayerType
import com.rawedit.core.model.LightSpec
import com.rawedit.core.model.RotoSpec
import com.rawedit.core.model.TextSpec
import com.rawedit.core.model.Transform3D
import com.rawedit.core.model.RawProject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class ProjectRepository(private val baseDir: File) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val projectsFile = File(baseDir, "projects.json")
    private val settingsFile = File(baseDir, "settings.json")

    private val _projects = MutableStateFlow<List<RawProject>>(emptyList())
    val projects: StateFlow<List<RawProject>> = _projects.asStateFlow()

    private val _settings = MutableStateFlow(AppUserSettings())
    val settings: StateFlow<AppUserSettings> = _settings.asStateFlow()

    init {
        baseDir.mkdirs()
        loadAll()
    }

    private fun loadAll() {
        val loaded = if (projectsFile.exists()) {
            runCatching { json.decodeFromString<List<RawProject>>(projectsFile.readText()) }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }
        _projects.value = if (loaded.isEmpty()) starterProjects() else loaded

        if (settingsFile.exists()) {
            runCatching { json.decodeFromString<AppUserSettings>(settingsFile.readText()) }
                .getOrNull()?.let { _settings.value = it }
        }
        persistProjects()
    }

    fun getProject(id: String): RawProject? = _projects.value.firstOrNull { it.id == id }

    fun createProject(
        title: String,
        aspectRatio: AspectRatioPreset,
        customWidth: Int = aspectRatio.width,
        customHeight: Int = aspectRatio.height,
        fps: Int = 30,
        durationMs: Long = 10_000L,
        bgColorHex: Long = 0xFF090B10,
        accentColorHex: Long = 0xFF7C3AED,
        tags: List<String> = emptyList(),
        initialLayers: List<Layer> = defaultLayersForNewProject(title)
    ): RawProject {
        val now = System.currentTimeMillis()
        val project = RawProject(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            title = title.ifBlank { "Untitled Project" },
            createdAtMs = now,
            updatedAtMs = now,
            lastOpenedAtMs = now,
            isPinned = false,
            accentColorHex = accentColorHex,
            aspectRatio = aspectRatio,
            width = if (aspectRatio == AspectRatioPreset.CUSTOM) customWidth else aspectRatio.width,
            height = if (aspectRatio == AspectRatioPreset.CUSTOM) customHeight else aspectRatio.height,
            fps = fps,
            durationMs = durationMs,
            backgroundColorHex = bgColorHex,
            tags = tags,
            layers = initialLayers
        )
        _projects.value = listOf(project) + _projects.value
        persistProjects()
        return project
    }

    fun updateProject(updated: RawProject) {
        val stamped = updated.copy(updatedAtMs = System.currentTimeMillis())
        _projects.value = _projects.value.map { if (it.id == stamped.id) stamped else it }
        persistProjects()
    }

    fun markOpened(projectId: String) {
        val now = System.currentTimeMillis()
        _projects.value = _projects.value.map {
            if (it.id == projectId) it.copy(lastOpenedAtMs = now) else it
        }
        persistProjects()
    }

    fun togglePin(projectId: String) {
        val maxPinnedOrder = _projects.value.filter { it.isPinned }.maxOfOrNull { it.pinnedOrder } ?: 0
        _projects.value = _projects.value.map { p ->
            if (p.id == projectId) {
                val nextPinned = !p.isPinned
                p.copy(
                    isPinned = nextPinned,
                    pinnedOrder = if (nextPinned) maxPinnedOrder + 1 else 0,
                    updatedAtMs = System.currentTimeMillis()
                )
            } else {
                p
            }
        }
        persistProjects()
    }

    fun renameProject(projectId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        _projects.value = _projects.value.map {
            if (it.id == projectId) it.copy(title = clean, updatedAtMs = System.currentTimeMillis()) else it
        }
        persistProjects()
    }

    fun duplicateProject(projectId: String): RawProject? {
        val orig = getProject(projectId) ?: return null
        val now = System.currentTimeMillis()
        val copy = orig.copy(
            id = "proj_${UUID.randomUUID().toString().take(8)}",
            title = "${orig.title} (Copy)",
            createdAtMs = now,
            updatedAtMs = now,
            lastOpenedAtMs = now,
            isPinned = false,
            pinnedOrder = 0
        )
        _projects.value = listOf(copy) + _projects.value
        persistProjects()
        return copy
    }

    fun deleteProject(projectId: String) {
        _projects.value = _projects.value.filterNot { it.id == projectId }
        persistProjects()
    }

    fun recordExportResult(projectId: String, summary: LastExportSummary) {
        _projects.value = _projects.value.map {
            if (it.id == projectId) {
                it.copy(lastExport = summary, updatedAtMs = System.currentTimeMillis())
            } else {
                it
            }
        }
        persistProjects()
    }

    fun importProjectFromBytes(bytes: ByteArray, fileName: String): Result<RawProject> = runCatching {
        val text = bytes.decodeToString()
        val now = System.currentTimeMillis()
        val decoded = runCatching { json.decodeFromString<RawProject>(text) }.getOrNull()
        val imported = if (decoded != null) {
            decoded.copy(
                id = "proj_${UUID.randomUUID().toString().take(8)}",
                title = "${decoded.title} (Imported)",
                createdAtMs = now,
                updatedAtMs = now,
                lastOpenedAtMs = now,
                importedFromFormat = fileName.substringAfterLast('.', "rawproj")
            )
        } else {
            // Wrap .kf or external project bundle cleanly into an editable RawProject shell
            RawProject(
                id = "proj_${UUID.randomUUID().toString().take(8)}",
                title = fileName.substringBeforeLast('.').ifBlank { "Imported Project" },
                createdAtMs = now,
                updatedAtMs = now,
                lastOpenedAtMs = now,
                tags = listOf("Imported", fileName.substringAfterLast('.', "kf").uppercase()),
                layers = defaultLayersForNewProject(fileName.substringBeforeLast('.')),
                importedFromFormat = fileName.substringAfterLast('.', "kf")
            )
        }
        _projects.value = listOf(imported) + _projects.value
        persistProjects()
        imported
    }

    fun exportProjectJson(project: RawProject): String = json.encodeToString(project)

    fun updateSettings(newSettings: AppUserSettings) {
        _settings.value = newSettings
        runCatching { settingsFile.writeText(json.encodeToString(newSettings)) }
    }

    private fun persistProjects() {
        runCatching { projectsFile.writeText(json.encodeToString(_projects.value)) }
    }

    companion object {
        fun create(context: Context): ProjectRepository =
            ProjectRepository(File(context.filesDir, "rawedit_projects"))

        fun defaultLayersForNewProject(title: String): List<Layer> = listOf(
            Layer(
                id = "layer_cam",
                name = "Main 3D Camera",
                type = LayerType.CAMERA_3D,
                endTimeMs = 10_000L,
                is3DEnabled = true,
                cameraSpec = CameraSpec()
            ),
            Layer(
                id = "layer_title",
                name = "Title • $title",
                type = LayerType.TEXT_3D,
                endTimeMs = 10_000L,
                is3DEnabled = true,
                textSpec = TextSpec(text = title.ifBlank { "Raw Edit" }, fontSizeSp = 48f, perChar3D = true),
                style = LayerStyle(glowEnabled = true, glowColorHex = 0xFF7C3AED, glowRadius = 18f),
                animationLanes = listOf(
                    AnimationLane(
                        propertyKey = "transform.scaleX",
                        label = "Scale X",
                        keyframes = listOf(
                            Keyframe("kf_1", 0L, 0.72f, InterpolationType.BEZIER, BezierHandles.OVERSHOOT),
                            Keyframe("kf_2", 900L, 1.0f, InterpolationType.BEZIER, BezierHandles.EASE_OUT)
                        )
                    )
                )
            )
        )

        private fun starterProjects(): List<RawProject> {
            val now = System.currentTimeMillis()
            return listOf(
                RawProject(
                    id = "proj_starter_hero",
                    title = "Neon Depth Reel",
                    createdAtMs = now - 86_400_000L,
                    updatedAtMs = now - 3_600_000L,
                    lastOpenedAtMs = now - 3_600_000L,
                    isPinned = true,
                    pinnedOrder = 1,
                    accentColorHex = 0xFF7C3AED,
                    aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
                    width = 1080,
                    height = 1920,
                    fps = 30,
                    durationMs = 8_000L,
                    tags = listOf("3D", "Depth", "Reel"),
                    markers = listOf(
                        BookmarkMarker("m1", 0L, "Drop"),
                        BookmarkMarker("m2", 2400L, "Beat Hit")
                    ),
                    layers = listOf(
                        Layer(
                            id = "l_cam",
                            name = "3D Orbit Camera",
                            type = LayerType.CAMERA_3D,
                            endTimeMs = 8_000L,
                            is3DEnabled = true,
                            cameraSpec = CameraSpec(fovDeg = 48f)
                        ),
                        Layer(
                            id = "l_depth",
                            name = "AI Depth Map",
                            type = LayerType.DEPTH_MAP,
                            endTimeMs = 8_000L,
                            depthSpec = DepthSpec(modelKind = "MIDAS_SMALL", fogMix = 0.35f)
                        ),
                        Layer(
                            id = "l_text",
                            name = "RAW EDIT 3D",
                            type = LayerType.TEXT_3D,
                            endTimeMs = 8_000L,
                            is3DEnabled = true,
                            textSpec = TextSpec(text = "RAW EDIT", fontSizeSp = 54f, perChar3D = true),
                            style = LayerStyle(glowEnabled = true, glowColorHex = 0xFF06B6D4, glowRadius = 22f),
                            effects = listOf(
                                AppliedEffect(
                                    instanceId = "fx_1",
                                    effectId = "builtin_glow",
                                    displayName = "Bloom Glow",
                                    parameterValues = mapOf("uAmount" to 0.75f, "uThreshold" to 0.5f)
                                )
                            ),
                            animationLanes = listOf(
                                AnimationLane(
                                    propertyKey = "transform.y",
                                    label = "Position Y",
                                    keyframes = listOf(
                                        Keyframe("k1", 0L, 120f, InterpolationType.BEZIER, BezierHandles.OVERSHOOT),
                                        Keyframe("k2", 1200L, 0f, InterpolationType.BEZIER, BezierHandles.EASE_OUT)
                                    )
                                )
                            )
                        ),
                        Layer(
                            id = "l_light",
                            name = "Key Rim Light",
                            type = LayerType.LIGHT_3D,
                            endTimeMs = 8_000L,
                            is3DEnabled = true,
                            transform = Transform3D(x = 180f, y = -220f, z = 250f),
                            lightSpec = LightSpec(kind = "POINT", colorHex = 0xFF38BDF8, intensity = 1.4f)
                        )
                    )
                ),
                RawProject(
                    id = "proj_starter_roto",
                    title = "Roto Brush & FX Test",
                    createdAtMs = now - 172_800_000L,
                    updatedAtMs = now - 72_000_000L,
                    lastOpenedAtMs = now - 72_000_000L,
                    isPinned = false,
                    accentColorHex = 0xFFEC4899,
                    aspectRatio = AspectRatioPreset.LANDSCAPE_16_9,
                    width = 1920,
                    height = 1080,
                    fps = 30,
                    durationMs = 6_000L,
                    tags = listOf("Roto", "Plugins"),
                    layers = listOf(
                        Layer(
                            id = "l_roto",
                            name = "Subject Roto Cutout",
                            type = LayerType.ROTO_MASK,
                            endTimeMs = 6_000L,
                            rotoSpec = RotoSpec(showMatteOverlay = false)
                        ),
                        Layer(
                            id = "l_adj",
                            name = "Cine Halation FX",
                            type = LayerType.ADJUSTMENT,
                            endTimeMs = 6_000L,
                            effects = listOf(
                                AppliedEffect(
                                    instanceId = "fx_hal",
                                    effectId = "cine_halation",
                                    displayName = "Cine Halation",
                                    suiteId = "rawedit.starter.halation",
                                    parameterValues = mapOf("uAmount" to 0.65f, "uSpread" to 0.5f)
                                )
                            )
                        )
                    )
                )
            )
        }
    }
}

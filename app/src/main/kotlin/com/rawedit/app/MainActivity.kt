package com.rawedit.app

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import com.rawedit.app.ui.motion.RawMotionSpecs
import com.rawedit.app.ui.screens.editor.EditorScreen
import com.rawedit.app.ui.screens.home.HomeScreen
import com.rawedit.app.ui.screens.plugins.PluginsScreen
import com.rawedit.app.ui.screens.settings.SettingsScreen
import com.rawedit.app.ui.theme.RawEditTheme
import com.rawedit.core.model.AspectRatioPreset
import com.rawedit.core.model.RawProject
import com.rawedit.core.plugins.PluginSuiteParser
import com.rawedit.core.plugins.SuiteParseResult
import java.io.File

private sealed class AppRoute {
    data class Home(val tabIndex: Int = 0, val customizeSuiteId: String? = null) : AppRoute()
    data class Editor(val projectId: String) : AppRoute()
    data class Plugins(val customizeSuiteId: String? = null) : AppRoute()
    data object Settings : AppRoute()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as RawEditApplication

        setContent {
            RawEditTheme {
                RawEditAppRoot(
                    app = app,
                    initialIntentUri = intent?.data,
                    onShareProject = { project -> shareProjectFile(app, project) },
                    onImportUri = { uri -> handleImportUri(app, uri) }
                )
            }
        }
    }

    private fun handleImportUri(app: RawEditApplication, uri: Uri): String? {
        val fileName = resolveFileName(uri) ?: "imported_file"
        val lower = fileName.lowercase()
        return runCatching {
            contentResolver.openInputStream(uri)?.use { stream ->
                when {
                    lower.endsWith(".kfpack") || lower.endsWith(".kfplug") || lower.endsWith(".rawplug") -> {
                        when (val res = PluginSuiteParser.parseArchive(stream, fileName, uri.toString())) {
                            is SuiteParseResult.Success -> {
                                app.pluginRepository.installOrUpdateSuite(res.suite)
                                Toast.makeText(this, "Installed plugin: ${res.suite.name}", Toast.LENGTH_SHORT).show()
                                "PLUGIN:${res.suite.id}"
                            }
                            is SuiteParseResult.Error -> {
                                Toast.makeText(this, res.message, Toast.LENGTH_LONG).show()
                                null
                            }
                        }
                    }
                    lower.endsWith(".kfpreset") || lower.endsWith(".rawpreset") -> {
                        val txt = stream.readBytes().decodeToString()
                        val res = app.pluginRepository.importPresetJson(txt)
                        if (res.isSuccess) {
                            Toast.makeText(this, "Imported preset: ${res.getOrThrow().name}", Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(this, "Invalid preset file", Toast.LENGTH_SHORT).show()
                        }
                        null
                    }
                    else -> {
                        val bytes = stream.readBytes()
                        val res = app.projectRepository.importProjectFromBytes(bytes, fileName)
                        if (res.isSuccess) {
                            val proj = res.getOrThrow()
                            Toast.makeText(this, "Imported project: ${proj.title}", Toast.LENGTH_SHORT).show()
                            "PROJECT:${proj.id}"
                        } else {
                            Toast.makeText(this, "Could not import project", Toast.LENGTH_SHORT).show()
                            null
                        }
                    }
                }
            }
        }.onFailure {
            Toast.makeText(this, "Import error: ${it.message}", Toast.LENGTH_LONG).show()
        }.getOrNull()
    }

    private fun shareProjectFile(app: RawEditApplication, project: RawProject) {
        runCatching {
            val outDir = File(filesDir, "rawedit_projects").apply { mkdirs() }
            val safeName = project.title.replace(Regex("[^A-Za-z0-9_-]"), "_").ifBlank { "project" }
            val outFile = File(outDir, "$safeName.rawproj")
            outFile.writeText(app.projectRepository.exportProjectJson(project))
            val uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", outFile)
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "application/json"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(shareIntent, "Export .rawproj"))
        }.onFailure {
            Toast.makeText(this, "Share failed: ${it.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun resolveFileName(uri: Uri): String? {
        if (uri.scheme == "content") {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) return c.getString(idx)
                }
            }
        }
        return uri.lastPathSegment
    }
}

@Composable
private fun RawEditAppRoot(
    app: RawEditApplication,
    initialIntentUri: Uri?,
    onShareProject: (RawProject) -> Unit,
    onImportUri: (Uri) -> String?
) {
    val projects by app.projectRepository.projects.collectAsState()
    val settings by app.projectRepository.settings.collectAsState()
    val suites by app.pluginRepository.suites.collectAsState()
    val presets by app.pluginRepository.presets.collectAsState()
    val clipboardEffects by app.pluginRepository.clipboardEffects.collectAsState()

    var route by remember { mutableStateOf<AppRoute>(AppRoute.Home()) }

    LaunchedEffect(initialIntentUri) {
        if (initialIntentUri != null) {
            val outcome = onImportUri(initialIntentUri)
            if (outcome != null && outcome.startsWith("PROJECT:")) {
                route = AppRoute.Editor(outcome.removePrefix("PROJECT:"))
            } else if (outcome != null && outcome.startsWith("PLUGIN:")) {
                route = AppRoute.Home(tabIndex = 2)
            }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val outcome = onImportUri(uri)
            if (outcome != null && outcome.startsWith("PROJECT:")) {
                route = AppRoute.Editor(outcome.removePrefix("PROJECT:"))
            }
        }
    }

    AnimatedContent(
        targetState = route,
        transitionSpec = RawMotionSpecs.routeTransition { _, target -> target !is AppRoute.Home },
        label = "rawEditRouteTransition"
    ) { current ->
        when (current) {
            is AppRoute.Home -> {
                HomeScreen(
                    projects = projects,
                    settings = settings,
                    pluginRepository = app.pluginRepository,
                    suites = suites,
                    presetCount = presets.size,
                    initialTabIndex = current.tabIndex,
                    initialCustomizeSuiteId = current.customizeSuiteId,
                    onOpenProject = { id ->
                        app.projectRepository.markOpened(id)
                        route = AppRoute.Editor(id)
                    },
                    onCreateProject = { title, ratio, w, h, fps, durMs, bg, tags ->
                        val created = app.projectRepository.createProject(
                            title = title,
                            aspectRatio = ratio,
                            customWidth = w,
                            customHeight = h,
                            fps = fps,
                            durationMs = durMs,
                            bgColorHex = bg,
                            tags = tags
                        )
                        route = AppRoute.Editor(created.id)
                    },
                    onQuickStudioProject = { title, layers, tags ->
                        val created = app.projectRepository.createProject(
                            title = title,
                            aspectRatio = AspectRatioPreset.PORTRAIT_9_16,
                            tags = tags,
                            initialLayers = layers
                        )
                        route = AppRoute.Editor(created.id)
                    },
                    onTogglePin = { app.projectRepository.togglePin(it) },
                    onRenameProject = { id, name -> app.projectRepository.renameProject(id, name) },
                    onDuplicateProject = { app.projectRepository.duplicateProject(it) },
                    onDeleteProject = { app.projectRepository.deleteProject(it) },
                    onShareProjectFile = onShareProject,
                    onImportFileClick = { filePicker.launch(arrayOf("*/*")) },
                    onImportPluginClick = { filePicker.launch(arrayOf("*/*")) },
                    onUpdateSettings = { app.projectRepository.updateSettings(it) }
                )
            }

            is AppRoute.Editor -> {
                val proj = projects.firstOrNull { it.id == current.projectId }
                if (proj == null) {
                    route = AppRoute.Home()
                } else {
                    EditorScreen(
                        initialProject = proj,
                        settings = settings,
                        pluginRepository = app.pluginRepository,
                        suites = suites,
                        presets = presets,
                        clipboardEffects = clipboardEffects,
                        onProjectChanged = { app.projectRepository.updateProject(it) },
                        onExportRecorded = { summary -> app.projectRepository.recordExportResult(proj.id, summary) },
                        onUpdateSettings = { app.projectRepository.updateSettings(it) },
                        onOpenPluginCustomizer = { suiteId -> route = AppRoute.Plugins(customizeSuiteId = suiteId) },
                        onOpenPluginsHub = { route = AppRoute.Plugins() },
                        onOpenSettings = { route = AppRoute.Settings },
                        onBack = { route = AppRoute.Home() }
                    )
                }
            }

            is AppRoute.Plugins -> {
                PluginsScreen(
                    suites = suites,
                    pluginRepository = app.pluginRepository,
                    onBack = { route = AppRoute.Home(tabIndex = 2) },
                    onImportPluginClick = { filePicker.launch(arrayOf("*/*")) },
                    initialCustomizeSuiteId = current.customizeSuiteId
                )
            }

            is AppRoute.Settings -> {
                SettingsScreen(
                    settings = settings,
                    onUpdateSettings = { app.projectRepository.updateSettings(it) },
                    onBack = { route = AppRoute.Home(tabIndex = 3) }
                )
            }
        }
    }
}

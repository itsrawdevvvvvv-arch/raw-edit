package com.rawedit.app.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawedit.app.ui.motion.AmbientTopGlow
import com.rawedit.app.ui.motion.FloatingPillNavBar
import com.rawedit.app.ui.motion.NavPillTab
import com.rawedit.app.ui.motion.RawMotionSpecs
import com.rawedit.app.ui.motion.damageBoundary
import com.rawedit.app.ui.motion.tactilePressScale
import com.rawedit.app.ui.screens.plugins.PluginsContent
import com.rawedit.app.ui.screens.settings.SettingsContent
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.export.DeviceCapabilityProfiler
import com.rawedit.core.model.AppUserSettings
import com.rawedit.core.model.AspectRatioPreset
import com.rawedit.core.model.Layer
import com.rawedit.core.model.LayerType
import com.rawedit.core.model.PluginSuite
import com.rawedit.core.model.ProjectSortMode
import com.rawedit.core.model.ProjectsViewMode
import com.rawedit.core.model.RawProject
import com.rawedit.core.plugins.PluginRepository
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    projects: List<RawProject>,
    settings: AppUserSettings,
    pluginRepository: PluginRepository,
    suites: List<PluginSuite>,
    presetCount: Int,
    initialTabIndex: Int = 0,
    initialCustomizeSuiteId: String? = null,
    onOpenProject: (String) -> Unit,
    onCreateProject: (String, AspectRatioPreset, Int, Int, Int, Long, Long, List<String>) -> Unit,
    onQuickStudioProject: (String, List<Layer>, List<String>) -> Unit,
    onTogglePin: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onShareProjectFile: (RawProject) -> Unit,
    onImportFileClick: () -> Unit,
    onImportPluginClick: () -> Unit,
    onUpdateSettings: (AppUserSettings) -> Unit
) {
    val context = LocalContext.current
    val deviceProfile = remember { DeviceCapabilityProfiler.profile(context, 1080, 1920, 30) }

    var selectedTab by remember(initialTabIndex) { mutableIntStateOf(initialTabIndex) }
    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("All") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<RawProject?>(null) }
    var deleteTarget by remember { mutableStateOf<RawProject?>(null) }

    val pinnedProjects = remember(projects) {
        projects.filter { it.isPinned }.sortedByDescending { it.pinnedOrder }
    }
    val latestProject = remember(projects) {
        projects.maxByOrNull { it.lastOpenedAtMs }
    }

    val filteredProjects = remember(projects, searchQuery, activeFilter, settings.projectsSortMode) {
        projects
            .filter { p ->
                val matchesSearch = searchQuery.isBlank() ||
                    p.title.contains(searchQuery, ignoreCase = true) ||
                    p.tags.any { it.contains(searchQuery, ignoreCase = true) } ||
                    p.aspectRatio.label.contains(searchQuery, ignoreCase = true)
                val matchesFilter = when (activeFilter) {
                    "Pinned" -> p.isPinned
                    "9:16" -> p.aspectRatio == AspectRatioPreset.PORTRAIT_9_16
                    "16:9" -> p.aspectRatio == AspectRatioPreset.LANDSCAPE_16_9
                    "3D" -> p.layers.any { it.is3DEnabled || it.type == LayerType.SCENE_3D || it.type == LayerType.CAMERA_3D }
                    "Depth/Roto" -> p.layers.any { it.type == LayerType.DEPTH_MAP || it.type == LayerType.ROTO_MASK }
                    else -> true
                }
                matchesSearch && matchesFilter
            }
            .let { list ->
                when (settings.projectsSortMode) {
                    ProjectSortMode.RECENT -> list.sortedWith(
                        compareByDescending<RawProject> { it.isPinned }.thenByDescending { it.lastOpenedAtMs }
                    )
                    ProjectSortMode.NAME -> list.sortedWith(
                        compareByDescending<RawProject> { it.isPinned }.thenBy { it.title.lowercase() }
                    )
                    ProjectSortMode.DURATION -> list.sortedWith(
                        compareByDescending<RawProject> { it.isPinned }.thenByDescending { it.durationMs }
                    )
                }
            }
    }

    val navTabs = remember {
        listOf(
            NavPillTab("home", "Home", Icons.Default.Home),
            NavPillTab("projects", "Projects", Icons.Default.Layers),
            NavPillTab("plugins", "Plugins", Icons.Default.Extension),
            NavPillTab("studio", "Studio", Icons.Default.Person)
        )
    }

    Scaffold(
        containerColor = RawColors.ObsidianBg
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Subtle Mochy-inspired top corner wash using neutral/subtle studio tint
            AmbientTopGlow(
                leftColor = Color(0xFF3A3A44),
                rightColor = Color(0xFF282832),
                depth = 240.dp,
                visibility = { 0.85f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
            )

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    fadeIn(androidx.compose.animation.core.tween(220)) togetherWith
                        fadeOut(androidx.compose.animation.core.tween(180))
                },
                label = "homeTabSwitch",
                modifier = Modifier.fillMaxSize()
            ) { tab ->
                when (tab) {
                    0 -> HomeDashboardTab(
                        projects = projects,
                        pinnedProjects = pinnedProjects,
                        installedPluginCount = suites.size,
                        presetCount = presetCount,
                        deviceTierLabel = deviceProfile.tier.label,
                        totalRamMb = deviceProfile.totalRamMb,
                        onOpenProject = onOpenProject,
                        onTogglePin = onTogglePin,
                        onCreateClick = { showCreateSheet = true },
                        onImportClick = onImportFileClick,
                        onOpenProjectsTab = { selectedTab = 1 },
                        onOpenPluginsTab = { selectedTab = 2 },
                        onQuickDepthRoto = {
                            onQuickStudioProject(
                                "Depth & Roto Studio",
                                listOf(
                                    Layer("l_depth", "AI Depth Map", LayerType.DEPTH_MAP, endTimeMs = 8000L),
                                    Layer("l_roto", "Roto Brush Cutout", LayerType.ROTO_MASK, endTimeMs = 8000L)
                                ),
                                listOf("Depth", "Roto")
                            )
                        },
                        onQuick3DLab = {
                            onQuickStudioProject(
                                "3D Scene Lab",
                                listOf(
                                    Layer("l_cam", "3D Camera", LayerType.CAMERA_3D, is3DEnabled = true, endTimeMs = 10000L),
                                    Layer("l_scene", "3D Scene Group", LayerType.SCENE_3D, is3DEnabled = true, endTimeMs = 10000L),
                                    Layer("l_light", "Point Light", LayerType.LIGHT_3D, is3DEnabled = true, endTimeMs = 10000L)
                                ),
                                listOf("3D", "Scene")
                            )
                        },
                        onShowAbout = { showAboutDialog = true }
                    )

                    1 -> ProjectsLibraryTab(
                        filteredProjects = filteredProjects,
                        searchQuery = searchQuery,
                        onSearchChange = { searchQuery = it },
                        activeFilter = activeFilter,
                        onFilterChange = { activeFilter = it },
                        settings = settings,
                        onUpdateSettings = onUpdateSettings,
                        onOpenProject = onOpenProject,
                        onCreateClick = { showCreateSheet = true },
                        onImportClick = onImportFileClick,
                        onTogglePin = onTogglePin,
                        onRename = { renameTarget = it },
                        onDuplicate = onDuplicateProject,
                        onShare = onShareProjectFile,
                        onDelete = { deleteTarget = it }
                    )

                    2 -> PluginsContent(
                        suites = suites,
                        pluginRepository = pluginRepository,
                        onImportPluginClick = onImportPluginClick,
                        initialCustomizeSuiteId = initialCustomizeSuiteId,
                        bottomPadding = 148.dp
                    )

                    else -> SettingsContent(
                        settings = settings,
                        deviceTierLabel = deviceProfile.tier.label,
                        totalRamMb = deviceProfile.totalRamMb,
                        encoderName = deviceProfile.avcEncoder?.codecName ?: "MediaCodec AVC",
                        onUpdateSettings = onUpdateSettings,
                        onShowAbout = { showAboutDialog = true },
                        bottomPadding = 148.dp
                    )
                }
            }

            // Floating Quick-Resume Bar + Bottom Pill Navigation Bar (matching Mochy-Music layout)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (latestProject != null) {
                    Surface(
                        onClick = { onOpenProject(latestProject.id) },
                        shape = RoundedCornerShape(22.dp),
                        color = Color(0xFF17171A).copy(alpha = 0.96f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .tactilePressScale()
                            .damageBoundary()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(0xFF282830), Color(0xFF18181D))
                                            )
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.MovieCreation, null, tint = Color.White, modifier = Modifier.size(20.dp))
                                }
                                Column {
                                    Text(
                                        latestProject.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${latestProject.aspectRatio.label} • ${latestProject.fps}fps • ${latestProject.layers.size} layers",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RawColors.TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = { showCreateSheet = true },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Default.Add, "New Project", tint = RawColors.TextSecondary)
                                }
                                IconButton(
                                    onClick = { onOpenProject(latestProject.id) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, "Resume Edit", tint = Color.White)
                                }
                            }
                        }
                    }
                }

                FloatingPillNavBar(
                    tabs = navTabs,
                    selectedIndex = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        }
    }

    if (showCreateSheet) {
        CreateProjectSheet(
            onDismiss = { showCreateSheet = false },
            onCreate = { title, ratio, w, h, fps, durMs, bg, tags ->
                showCreateSheet = false
                onCreateProject(title, ratio, w, h, fps, durMs, bg, tags)
            }
        )
    }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            containerColor = RawColors.SurfaceCard,
            title = { Text("Raw Edit • Studio v1.0.0", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• 100% Free & Ad-Free: All Keyflaw editor features, 3D Scenes, Depth Maps, Roto Brush, Speed Ramps, and Exports unlocked.")
                    Text("• Low-End Optimized Export: Zero-copy EGLSurface + automatic ByteBuffer YUV420 fallback with memory pacing.")
                    Text("• Custom Plugins (.kfpack / .kfplug / .rawplug): Keystore-encrypted API Key Vault + live UI Customizer.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Close") }
            }
        )
    }

    renameTarget?.let { target ->
        var draft by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = RawColors.SurfaceCard,
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(value = draft, onValueChange = { draft = it }, singleLine = true, label = { Text("Title") })
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameProject(target.id, draft)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = RawColors.SurfaceCard,
            title = { Text("Delete '${target.title}'?") },
            text = { Text("This permanently deletes the project from Raw Edit.") },
            confirmButton = {
                TextButton(onClick = {
                    onDeleteProject(target.id)
                    deleteTarget = null
                }) { Text("Delete", color = RawColors.DangerRed) }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun HomeDashboardTab(
    projects: List<RawProject>,
    pinnedProjects: List<RawProject>,
    installedPluginCount: Int,
    presetCount: Int,
    deviceTierLabel: String,
    totalRamMb: Long,
    onOpenProject: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onCreateClick: () -> Unit,
    onImportClick: () -> Unit,
    onOpenProjectsTab: () -> Unit,
    onOpenPluginsTab: () -> Unit,
    onQuickDepthRoto: () -> Unit,
    onQuick3DLab: () -> Unit,
    onShowAbout: () -> Unit
) {
    val listState = rememberLazyListState()

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 152.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Greeting + Studio Icon (Screenshot 1 look)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RawColors.PillSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.MovieCreation, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = RawColors.PillSurface
                    ) {
                        Text(
                            "100% Free • $deviceTierLabel",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = RawColors.TextSecondary
                        )
                    }
                }
                Text(
                    "Raw Edit Studio",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
            }
        }

        // Studio ID / Hero Create Card (Screenshot 1 ID Card look with vertical watermark)
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = RawColors.SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePressScale()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "RAW EDIT",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 3.sp,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 6.dp)
                            .rotate(90f)
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            "WORKSPACE • ${totalRamMb}MB RAM • SAFE EXPORT READY",
                            style = MaterialTheme.typography.labelSmall,
                            color = RawColors.TextSecondary,
                            letterSpacing = 0.8.sp
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(RawColors.KeyflawBlue, Color(0xFF0EA5E9))
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(34.dp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("STUDIO OF", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                                Text("raw edit", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Text(
                                    "${projects.size} projects • $installedPluginCount plugins unlocked",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RawColors.TextSecondary
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Surface(
                                onClick = onCreateClick,
                                shape = RoundedCornerShape(999.dp),
                                color = RawColors.KeyflawBlue,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("New Project", fontWeight = FontWeight.Bold, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            Surface(
                                onClick = onImportClick,
                                shape = RoundedCornerShape(999.dp),
                                color = RawColors.PillSurface,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Import .kf / Pack", fontWeight = FontWeight.SemiBold, color = Color.White, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2x2 Bento Stats Grid (Screenshot 2: Songs/Playlists/Albums/Artists style)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    BentoStatTile(
                        title = "Projects",
                        count = projects.size.toString(),
                        accent = Color(0xFF38BDF8),
                        onClick = onOpenProjectsTab,
                        modifier = Modifier.weight(1f)
                    )
                    BentoStatTile(
                        title = "Pinned",
                        count = pinnedProjects.size.toString(),
                        accent = RawColors.AccentAmber,
                        onClick = onOpenProjectsTab,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    BentoStatTile(
                        title = "Plugins",
                        count = installedPluginCount.toString(),
                        accent = Color(0xFFA78BFA),
                        onClick = onOpenPluginsTab,
                        modifier = Modifier.weight(1f)
                    )
                    BentoStatTile(
                        title = "Presets",
                        count = presetCount.toString(),
                        accent = RawColors.AccentEmerald,
                        onClick = onOpenPluginsTab,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Pinned Projects Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Pinned Projects",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Text(
                        "View all >",
                        style = MaterialTheme.typography.labelMedium,
                        color = RawColors.TextSecondary,
                        modifier = Modifier.clickable { onOpenProjectsTab() }
                    )
                }

                if (pinnedProjects.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = RawColors.SurfaceCard,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Pin any project from the Projects tab to keep it one tap away here.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = RawColors.TextSecondary
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(pinnedProjects, key = { "pin_${it.id}" }) { proj ->
                            PinnedCard(
                                project = proj,
                                onOpen = { onOpenProject(proj.id) },
                                onTogglePin = { onTogglePin(proj.id) }
                            )
                        }
                    }
                }
            }
        }

        // Studio Quick Launch Cards (Depth & Roto, 3D Scene Lab, Version Card)
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                QuickLaunchCard(
                    title = "Depth & Roto",
                    subtitle = "AI Matte",
                    icon = Icons.Default.AutoAwesome,
                    onClick = onQuickDepthRoto,
                    modifier = Modifier.weight(1f)
                )
                QuickLaunchCard(
                    title = "3D Scene Lab",
                    subtitle = "Camera & Light",
                    icon = Icons.Default.ViewInAr,
                    onClick = onQuick3DLab,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Version & About Card (matching Screenshot 1 bottom card)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RawColors.SurfaceCard,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Version & about app", style = MaterialTheme.typography.bodySmall, color = RawColors.TextSecondary)
                        Text("1.0.0", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                    Surface(
                        onClick = onShowAbout,
                        shape = RoundedCornerShape(999.dp),
                        color = RawColors.PillSelected
                    ) {
                        Text(
                            "About app",
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProjectsLibraryTab(
    filteredProjects: List<RawProject>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    activeFilter: String,
    onFilterChange: (String) -> Unit,
    settings: AppUserSettings,
    onUpdateSettings: (AppUserSettings) -> Unit,
    onOpenProject: (String) -> Unit,
    onCreateClick: () -> Unit,
    onImportClick: () -> Unit,
    onTogglePin: (String) -> Unit,
    onRename: (RawProject) -> Unit,
    onDuplicate: (String) -> Unit,
    onShare: (RawProject) -> Unit,
    onDelete: (RawProject) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 152.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Big "Projects" Title + View Toggle (Screenshot 2 Library header)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Projects",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onCreateClick,
                        shape = RoundedCornerShape(999.dp),
                        color = RawColors.KeyflawBlue
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Add, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Text("New", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    Surface(
                        onClick = {
                            val next = if (settings.projectsViewMode == ProjectsViewMode.BENTO_GRID) {
                                ProjectsViewMode.COMPACT_LIST
                            } else {
                                ProjectsViewMode.BENTO_GRID
                            }
                            onUpdateSettings(settings.copy(projectsViewMode = next))
                        },
                        shape = CircleShape,
                        color = RawColors.PillSurface
                    ) {
                        Box(modifier = Modifier.padding(8.dp)) {
                            Icon(
                                if (settings.projectsViewMode == ProjectsViewMode.BENTO_GRID) Icons.Default.ViewList else Icons.Default.GridView,
                                "Toggle layout",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Full-Pill Search Bar (Screenshot 2)
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search your projects", color = RawColors.TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = RawColors.TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Monochrome Pill Filter Row (Screenshot 2: All | Pinned | 9:16 | 16:9 | 3D | Depth/Roto)
        item {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("All", "Pinned", "9:16", "16:9", "3D", "Depth/Roto").forEach { pill ->
                    val selected = activeFilter == pill
                    Surface(
                        onClick = { onFilterChange(pill) },
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) RawColors.PillSelected else RawColors.PillSurface
                    ) {
                        Text(
                            pill,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else RawColors.TextSecondary
                        )
                    }
                }
            }
        }

        // "Import your edits here!" Card (Screenshot 2 icon banner)
        item {
            Surface(
                onClick = onImportClick,
                shape = RoundedCornerShape(22.dp),
                color = RawColors.SurfaceCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .tactilePressScale()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormatBadgeTile(".kf", Color(0xFF1DB954))
                        FormatBadgeTile(".raw", Color(0xFFFA243C))
                        FormatBadgeTile(".pack", Color(0xFF2196F3))
                        FormatBadgeTile(".plug", Color(0xFFFF0033))
                        FormatBadgeTile(".pre", Color(0xFF8B5CF6))
                    }
                    Text(
                        "Import your edits & plugins here!",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }

        // Sort Pill Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${filteredProjects.size} project(s)",
                    style = MaterialTheme.typography.labelLarge,
                    color = RawColors.TextSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProjectSortMode.entries.forEach { mode ->
                        val sel = settings.projectsSortMode == mode
                        Surface(
                            onClick = { onUpdateSettings(settings.copy(projectsSortMode = mode)) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (sel) RawColors.PillSelected else RawColors.PillSurface
                        ) {
                            Text(
                                mode.label,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (sel) Color.White else RawColors.TextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Projects Bento Grid / Compact List
        if (filteredProjects.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = RawColors.SurfaceCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("No projects match", fontWeight = FontWeight.Bold, color = Color.White)
                        Text("Tap + New or clear search/filter pills.", style = MaterialTheme.typography.bodySmall, color = RawColors.TextSecondary)
                    }
                }
            }
        } else if (settings.projectsViewMode == ProjectsViewMode.BENTO_GRID) {
            val rows = filteredProjects.chunked(2)
            items(rows, key = { r -> r.joinToString("_") { it.id } }) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { proj ->
                        BentoProjectCard(
                            project = proj,
                            modifier = Modifier.weight(1f),
                            onOpen = { onOpenProject(proj.id) },
                            onTogglePin = { onTogglePin(proj.id) },
                            onRename = { onRename(proj) },
                            onDuplicate = { onDuplicate(proj.id) },
                            onShare = { onShare(proj) },
                            onDelete = { onDelete(proj) }
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        } else {
            items(filteredProjects, key = { it.id }) { proj ->
                BentoProjectCard(
                    project = proj,
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    isCompactList = true,
                    onOpen = { onOpenProject(proj.id) },
                    onTogglePin = { onTogglePin(proj.id) },
                    onRename = { onRename(proj) },
                    onDuplicate = { onDuplicate(proj.id) },
                    onShare = { onShare(proj) },
                    onDelete = { onDelete(proj) }
                )
            }
        }
    }
}

@Composable
private fun BentoStatTile(
    title: String,
    count: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = RawColors.SurfaceCard,
        modifier = modifier
            .height(94.dp)
            .tactilePressScale()
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = Color.White)
                Spacer(Modifier.height(10.dp))
                Text(count, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = RawColors.TextSecondary)
            }
            // Stacked mini-card thumbnail look (matching Screenshot 2)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(46.dp, 38.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.25f))
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.72f))
                )
            }
        }
    }
}

@Composable
private fun FormatBadgeTile(label: String, bg: Color) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
    }
}

@Composable
private fun QuickLaunchCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = RawColors.SurfaceCard,
        modifier = modifier.tactilePressScale()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(RawColors.PillSurface),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun PinnedCard(
    project: RawProject,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit
) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        color = RawColors.SurfaceCard,
        modifier = Modifier
            .width(220.dp)
            .tactilePressScale()
            .damageBoundary()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(999.dp), color = RawColors.PillSurface) {
                    Text(
                        "${project.aspectRatio.label} • ${project.fps}fps",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = RawColors.TextSecondary
                    )
                }
                IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.PushPin, "Unpin", tint = RawColors.AccentAmber, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                project.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "${formatDuration(project.durationMs)} • ${project.layers.size} layers",
                style = MaterialTheme.typography.labelSmall,
                color = RawColors.TextSecondary
            )
        }
    }
}

@Composable
private fun BentoProjectCard(
    project: RawProject,
    modifier: Modifier = Modifier,
    isCompactList: Boolean = false,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        color = RawColors.SurfaceCard,
        border = if (project.isPinned) BorderStroke(1.dp, RawColors.AccentAmber.copy(alpha = 0.45f)) else null,
        modifier = modifier.tactilePressScale()
    ) {
        Column {
            if (!isCompactList) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF1F2028), Color(0xFF121216))
                            )
                        )
                        .padding(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.Black.copy(alpha = 0.55f),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            project.aspectRatio.label,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(28.dp)
                    ) {
                        Icon(
                            if (project.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            "Pin",
                            tint = if (project.isPinned) RawColors.AccentAmber else Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (project.lastExport != null) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = RawColors.AccentEmerald.copy(alpha = 0.2f),
                            modifier = Modifier.align(Alignment.BottomStart)
                        ) {
                            Text(
                                "Exported ${project.lastExport!!.height}p",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = RawColors.AccentEmerald
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        project.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${formatDuration(project.durationMs)} • ${project.fps}fps • ${project.layers.size} layers",
                        style = MaterialTheme.typography.labelSmall,
                        color = RawColors.TextSecondary,
                        maxLines = 1
                    )
                }

                if (isCompactList) {
                    IconButton(onClick = onTogglePin) {
                        Icon(
                            if (project.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            "Pin",
                            tint = if (project.isPinned) RawColors.AccentAmber else RawColors.TextSecondary
                        )
                    }
                }

                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.MoreVert, "Menu", tint = RawColors.TextSecondary)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.PushPin, null) },
                            text = { Text(if (project.isPinned) "Unpin" else "Pin to Top") },
                            onClick = { menuOpen = false; onTogglePin() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.DriveFileRenameOutline, null) },
                            text = { Text("Rename") },
                            onClick = { menuOpen = false; onRename() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.ContentCopy, null) },
                            text = { Text("Duplicate") },
                            onClick = { menuOpen = false; onDuplicate() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Share, null) },
                            text = { Text("Export .rawproj") },
                            onClick = { menuOpen = false; onShare() }
                        )
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.Delete, null, tint = RawColors.DangerRed) },
                            text = { Text("Delete", color = RawColors.DangerRed) },
                            onClick = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreateProjectSheet(
    onDismiss: () -> Unit,
    onCreate: (String, AspectRatioPreset, Int, Int, Int, Long, Long, List<String>) -> Unit
) {
    var title by remember { mutableStateOf("New Motion Edit") }
    var ratio by remember { mutableStateOf(AspectRatioPreset.PORTRAIT_9_16) }
    var customW by remember { mutableStateOf("1080") }
    var customH by remember { mutableStateOf("1920") }
    var fps by remember { mutableIntStateOf(30) }
    var durationSec by remember { mutableIntStateOf(10) }
    var tagsRaw by remember { mutableStateOf("Motion, Edit") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = RawColors.SurfaceCard) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Create Project", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Project Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Aspect Ratio", style = MaterialTheme.typography.labelLarge, color = RawColors.TextSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AspectRatioPreset.entries.forEach { preset ->
                    val sel = ratio == preset
                    Surface(
                        onClick = { ratio = preset },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) RawColors.PillSelected else RawColors.PillSurface
                    ) {
                        Text(
                            preset.label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = if (sel) Color.White else RawColors.TextSecondary
                        )
                    }
                }
            }

            if (ratio == AspectRatioPreset.CUSTOM) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = customW, onValueChange = { customW = it.filter(Char::isDigit) }, label = { Text("Width") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = customH, onValueChange = { customH = it.filter(Char::isDigit) }, label = { Text("Height") }, modifier = Modifier.weight(1f))
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("FPS:", style = MaterialTheme.typography.labelLarge)
                listOf(24, 30, 60).forEach { f ->
                    val sel = fps == f
                    Surface(
                        onClick = { fps = f },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) RawColors.PillSelected else RawColors.PillSurface
                    ) {
                        Text("${f}fps", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Duration:", style = MaterialTheme.typography.labelLarge)
                listOf(5, 10, 15, 30).forEach { sec ->
                    val sel = durationSec == sec
                    Surface(
                        onClick = { durationSec = sec },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) RawColors.PillSelected else RawColors.PillSurface
                    ) {
                        Text("${sec}s", modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }

            OutlinedTextField(
                value = tagsRaw,
                onValueChange = { tagsRaw = it },
                label = { Text("Tags (comma separated)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f), shape = RoundedCornerShape(999.dp)) { Text("Cancel") }
                Button(
                    onClick = {
                        val tags = tagsRaw.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                        onCreate(
                            title,
                            ratio,
                            customW.toIntOrNull() ?: 1080,
                            customH.toIntOrNull() ?: 1920,
                            fps,
                            durationSec * 1000L,
                            0xFF000000L,
                            tags
                        )
                    },
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RawColors.KeyflawBlue)
                ) {
                    Text("Create & Open", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

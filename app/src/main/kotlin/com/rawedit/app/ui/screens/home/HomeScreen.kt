package com.rawedit.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.rawedit.app.ui.motion.AmbientTopGlow
import com.rawedit.app.ui.motion.RawMotionSpecs
import com.rawedit.app.ui.motion.damageBoundary
import com.rawedit.app.ui.motion.tactilePressScale
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.export.DeviceCapabilityProfiler
import com.rawedit.core.model.AppUserSettings
import com.rawedit.core.model.AspectRatioPreset
import com.rawedit.core.model.Layer
import com.rawedit.core.model.LayerType
import com.rawedit.core.model.ProjectSortMode
import com.rawedit.core.model.ProjectsViewMode
import com.rawedit.core.model.RawProject
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    projects: List<RawProject>,
    settings: AppUserSettings,
    installedPluginCount: Int,
    presetCount: Int,
    onOpenProject: (String) -> Unit,
    onCreateProject: (String, AspectRatioPreset, Int, Int, Int, Long, Long, List<String>) -> Unit,
    onQuickStudioProject: (String, List<Layer>, List<String>) -> Unit,
    onTogglePin: (String) -> Unit,
    onRenameProject: (String, String) -> Unit,
    onDuplicateProject: (String) -> Unit,
    onDeleteProject: (String) -> Unit,
    onShareProjectFile: (RawProject) -> Unit,
    onImportFileClick: () -> Unit,
    onOpenPlugins: () -> Unit,
    onOpenSettings: () -> Unit,
    onUpdateSettings: (AppUserSettings) -> Unit
) {
    val context = LocalContext.current
    val deviceProfile = remember { DeviceCapabilityProfiler.profile(context, 1080, 1920, 30) }

    var searchQuery by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf("All") }
    var showCreateSheet by remember { mutableStateOf(false) }
    var showGuidesDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<RawProject?>(null) }
    var deleteTarget by remember { mutableStateOf<RawProject?>(null) }

    val pinnedProjects = remember(projects) {
        projects.filter { it.isPinned }.sortedByDescending { it.pinnedOrder }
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

    val listState = rememberLazyListState()
    val glowLeftColor = Color(pinnedProjects.firstOrNull()?.accentColorHex ?: 0xFF8B5CF6L)
    val glowRightColor = Color(
        pinnedProjects.getOrNull(1)?.accentColorHex
            ?: projects.firstOrNull()?.accentColorHex
            ?: 0xFF22D3EEL
    )

    Scaffold(
        containerColor = RawColors.ObsidianBg
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            AmbientTopGlow(
                leftColor = glowLeftColor,
                rightColor = glowRightColor,
                depth = 260.dp,
                visibility = {
                    if (listState.firstVisibleItemIndex > 0) 0f
                    else (1f - (listState.firstVisibleItemScrollOffset / 240f)).coerceIn(0f, 1f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            // 1. Studio Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(RawColors.PrimaryViolet, RawColors.AccentCyan)
                                        )
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.MovieCreation, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                "Raw Edit",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = RawColors.TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = RawColors.AccentEmerald.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, RawColors.AccentEmerald.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    "100% FREE",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = RawColors.AccentEmerald
                                )
                            }
                        }
                        Text(
                            "${deviceProfile.tier.label} • ${deviceProfile.totalRamMb} MB RAM • Hardware Export Ready",
                            style = MaterialTheme.typography.labelSmall,
                            color = RawColors.TextSecondary
                        )
                    }

                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, "Settings", tint = RawColors.TextPrimary)
                    }
                }
            }

            // 2. Bento Quick Actions Dashboard (All Keyflaw Home Features + Raw Edit Studio Hubs)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        // Primary Create Project Bento Hero
                        Surface(
                            onClick = { showCreateSheet = true },
                            shape = RoundedCornerShape(RawMotionSpecs.HomeCardRadius),
                            color = Color.Transparent,
                            modifier = Modifier
                                .weight(1.35f)
                                .height(132.dp)
                                .tactilePressScale()
                                .clip(RoundedCornerShape(RawMotionSpecs.HomeCardRadius))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFF4F46E5), Color(0xFF7C3AED), Color(0xFF0EA5E9))
                                    )
                                )
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Default.Add, null, tint = Color.White)
                                    }
                                }
                                Column {
                                    Text(
                                        "Create Project",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text(
                                        "9:16, 16:9, 3D, Keyframes & FX",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        // Right stacked Bento tiles: Plugins & Import
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            BentoActionTile(
                                title = "Plugins & Suites",
                                subtitle = "$installedPluginCount installed • API Keys",
                                icon = Icons.Default.Extension,
                                accent = RawColors.AccentCyan,
                                modifier = Modifier.height(61.dp),
                                onClick = onOpenPlugins
                            )
                            BentoActionTile(
                                title = "Import File",
                                subtitle = ".kf .rawproj .kfpack .kfpreset",
                                icon = Icons.Default.FileOpen,
                                accent = RawColors.AccentAmber,
                                modifier = Modifier.height(61.dp),
                                onClick = onImportFileClick
                            )
                        }
                    }

                    // Secondary Bento Row: Depth & Roto, 3D Scene Lab, Templates & Guides
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        BentoActionTile(
                            title = "Depth & Roto",
                            subtitle = "AI Matte",
                            icon = Icons.Default.AutoAwesome,
                            accent = RawColors.AccentPink,
                            modifier = Modifier.weight(1f).height(68.dp),
                            onClick = {
                                onQuickStudioProject(
                                    "Depth & Roto Studio",
                                    listOf(
                                        Layer("l_depth", "AI Depth Map", LayerType.DEPTH_MAP, endTimeMs = 8000L),
                                        Layer("l_roto", "Roto Brush Cutout", LayerType.ROTO_MASK, endTimeMs = 8000L)
                                    ),
                                    listOf("Depth", "Roto")
                                )
                            }
                        )
                        BentoActionTile(
                            title = "3D Scene Lab",
                            subtitle = "Camera & Light",
                            icon = Icons.Default.ViewInAr,
                            accent = RawColors.PrimaryViolet,
                            modifier = Modifier.weight(1f).height(68.dp),
                            onClick = {
                                onQuickStudioProject(
                                    "3D Scene Lab",
                                    listOf(
                                        Layer("l_cam", "3D Camera", LayerType.CAMERA_3D, is3DEnabled = true, endTimeMs = 10000L),
                                        Layer("l_scene", "3D Scene Group", LayerType.SCENE_3D, is3DEnabled = true, endTimeMs = 10000L),
                                        Layer("l_light", "Point Light", LayerType.LIGHT_3D, is3DEnabled = true, endTimeMs = 10000L)
                                    ),
                                    listOf("3D", "Scene")
                                )
                            }
                        )
                        BentoActionTile(
                            title = "Presets & Docs",
                            subtitle = "$presetCount presets",
                            icon = Icons.Default.MenuBook,
                            accent = RawColors.AccentEmerald,
                            modifier = Modifier.weight(1f).height(68.dp),
                            onClick = { showGuidesDialog = true }
                        )
                    }
                }
            }

            // 3. Pinned Projects Hero Strip
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Default.PushPin, null, tint = RawColors.AccentAmber, modifier = Modifier.size(18.dp))
                            Text(
                                "Pinned Projects",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = RawColors.TextPrimary
                            )
                        }
                        Text(
                            "${pinnedProjects.size} pinned",
                            style = MaterialTheme.typography.labelSmall,
                            color = RawColors.TextSecondary
                        )
                    }

                    if (pinnedProjects.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = RawColors.SurfaceCard,
                            border = BorderStroke(1.dp, RawColors.BorderSubtle),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.PushPin, null, tint = RawColors.TextSecondary)
                                Text(
                                    "Tap the pin icon on any project card below to keep your favorite edits pinned here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RawColors.TextSecondary
                                )
                            }
                        }
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(pinnedProjects, key = { "pin_${it.id}" }) { proj ->
                                PinnedProjectHeroCard(
                                    project = proj,
                                    onOpen = { onOpenProject(proj.id) },
                                    onTogglePin = { onTogglePin(proj.id) }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Search, Filter & Layout Controls for All Projects
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "All Projects (${filteredProjects.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = RawColors.TextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            var showSortMenu by remember { mutableStateOf(false) }
                            Box {
                                AssistChip(
                                    onClick = { showSortMenu = true },
                                    leadingIcon = { Icon(Icons.Default.Sort, null, Modifier.size(16.dp)) },
                                    label = { Text(settings.projectsSortMode.label, style = MaterialTheme.typography.labelSmall) }
                                )
                                DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                                    ProjectSortMode.entries.forEach { mode ->
                                        DropdownMenuItem(
                                            text = { Text("Sort by ${mode.label}") },
                                            onClick = {
                                                onUpdateSettings(settings.copy(projectsSortMode = mode))
                                                showSortMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = {
                                val next = if (settings.projectsViewMode == ProjectsViewMode.BENTO_GRID) {
                                    ProjectsViewMode.COMPACT_LIST
                                } else {
                                    ProjectsViewMode.BENTO_GRID
                                }
                                onUpdateSettings(settings.copy(projectsViewMode = next))
                            }) {
                                Icon(
                                    if (settings.projectsViewMode == ProjectsViewMode.BENTO_GRID) Icons.Default.ViewList else Icons.Default.GridView,
                                    "Toggle Projects Layout",
                                    tint = RawColors.TextPrimary
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search projects, tags, aspect ratio...") },
                        leadingIcon = { Icon(Icons.Default.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("All", "Pinned", "9:16", "16:9", "3D", "Depth/Roto").forEach { chip ->
                            FilterChip(
                                selected = activeFilter == chip,
                                onClick = { activeFilter = chip },
                                label = { Text(chip, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }

            // 5. Projects Bento Grid or Compact List
            if (filteredProjects.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = RawColors.SurfaceCard,
                        border = BorderStroke(1.dp, RawColors.BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Layers, null, tint = RawColors.TextSecondary, modifier = Modifier.size(32.dp))
                            Text("No matching projects", style = MaterialTheme.typography.titleSmall, color = RawColors.TextPrimary)
                            Text("Create a new project or clear filters.", style = MaterialTheme.typography.bodySmall, color = RawColors.TextSecondary)
                        }
                    }
                }
            } else if (settings.projectsViewMode == ProjectsViewMode.BENTO_GRID) {
                val rows = filteredProjects.chunked(2)
                items(rows, key = { row -> row.joinToString("_") { it.id } }) { rowItems ->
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
                                onRename = { renameTarget = proj },
                                onDuplicate = { onDuplicateProject(proj.id) },
                                onShare = { onShareProjectFile(proj) },
                                onDelete = { deleteTarget = proj }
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
                        onRename = { renameTarget = proj },
                        onDuplicate = { onDuplicateProject(proj.id) },
                        onShare = { onShareProjectFile(proj) },
                        onDelete = { deleteTarget = proj }
                    )
                }
            }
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

    if (showGuidesDialog) {
        AlertDialog(
            onDismissRequest = { showGuidesDialog = false },
            title = { Text("Raw Edit Guide & Parity") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("• 100% Free: All Pro effects, 3D Scenes, Depth Maps, Roto Brush, Speed Ramps, and 4K/Safe Exports are unlocked with zero ads or gates.")
                    Text("• Low-End Optimized Export: Uses zero-copy EGLSurface encoding with automatic ByteBuffer YUV420 fallback and RAM pacing.")
                    Text("• Custom Plugins (.kfpack / .kfplug / .rawplug): Attach encrypted API keys per plugin and customize parameter widget types, labels, order, and card themes.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showGuidesDialog = false }) { Text("Got it") }
            }
        )
    }

    renameTarget?.let { target ->
        var draft by remember(target.id) { mutableStateOf(target.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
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
            title = { Text("Delete '${target.title}'?") },
            text = { Text("This removes the project from Raw Edit storage.") },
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
private fun BentoActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = RawColors.SurfaceCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.38f)),
        modifier = modifier.tactilePressScale()
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PinnedProjectHeroCard(
    project: RawProject,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit
) {
    val accent = Color(project.accentColorHex)
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(RawMotionSpecs.HomeCardRadius),
        color = RawColors.SurfaceElevated,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
        modifier = Modifier
            .width(248.dp)
            .tactilePressScale()
            .damageBoundary()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(project.backgroundColorHex), accent.copy(alpha = 0.55f))
                        )
                    )
                    .padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.45f)
                    ) {
                        Text(
                            "${project.aspectRatio.label} • ${project.fps}fps",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.PushPin, "Unpin", tint = RawColors.AccentAmber, modifier = Modifier.size(18.dp))
                    }
                }
            }
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    project.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${project.layers.size} layers • ${formatDuration(project.durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RawColors.TextSecondary
                )
            }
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
    val accent = Color(project.accentColorHex)
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(RawMotionSpecs.HomeCardRadius),
        color = RawColors.SurfaceCard,
        border = BorderStroke(
            width = 1.dp,
            color = if (project.isPinned) RawColors.AccentAmber.copy(alpha = 0.65f) else RawColors.BorderSubtle
        ),
        modifier = modifier.tactilePressScale()
    ) {
        Column {
            if (!isCompactList) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(82.dp)
                        .background(
                            Brush.linearGradient(
                                listOf(Color(project.backgroundColorHex), accent.copy(alpha = 0.45f))
                            )
                        )
                        .padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(shape = RoundedCornerShape(6.dp), color = Color.Black.copy(alpha = 0.5f)) {
                            Text(
                                project.aspectRatio.label,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                        IconButton(onClick = onTogglePin, modifier = Modifier.size(28.dp)) {
                            Icon(
                                if (project.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (project.isPinned) "Unpin" else "Pin",
                                tint = if (project.isPinned) RawColors.AccentAmber else Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (project.lastExport != null) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = RawColors.AccentEmerald.copy(alpha = 0.85f),
                            modifier = Modifier.align(Alignment.BottomStart)
                        ) {
                            Text(
                                "Exported ${project.lastExport!!.height}p",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        project.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${formatDuration(project.durationMs)} • ${project.fps}fps • ${project.layers.size} layers",
                        style = MaterialTheme.typography.labelSmall,
                        color = RawColors.TextSecondary,
                        maxLines = 1
                    )
                    if (project.tags.isNotEmpty()) {
                        Text(
                            project.tags.joinToString(" • "),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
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
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Default.MoreVert, "Project options", tint = RawColors.TextSecondary)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Default.PushPin, null) },
                            text = { Text(if (project.isPinned) "Unpin Project" else "Pin to Top") },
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
    var bgHex by remember { mutableLongStateOf(0xFF090B10L) }
    var tagsRaw by remember { mutableStateOf("Motion, Edit") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RawColors.SurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Create New Project", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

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
                    FilterChip(
                        selected = ratio == preset,
                        onClick = { ratio = preset },
                        label = { Text(preset.label) }
                    )
                }
            }

            if (ratio == AspectRatioPreset.CUSTOM) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customW,
                        onValueChange = { customW = it.filter(Char::isDigit) },
                        label = { Text("Width") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = customH,
                        onValueChange = { customH = it.filter(Char::isDigit) },
                        label = { Text("Height") },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("FPS:", style = MaterialTheme.typography.labelLarge)
                listOf(24, 30, 60).forEach { f ->
                    FilterChip(selected = fps == f, onClick = { fps = f }, label = { Text("${f}fps") })
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Duration:", style = MaterialTheme.typography.labelLarge)
                listOf(5, 10, 15, 30).forEach { sec ->
                    FilterChip(selected = durationSec == sec, onClick = { durationSec = sec }, label = { Text("${sec}s") })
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
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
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
                            bgHex,
                            tags
                        )
                    },
                    modifier = Modifier.weight(1.4f),
                    colors = ButtonDefaults.buttonColors(containerColor = RawColors.PrimaryViolet)
                ) {
                    Text("Create & Open")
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

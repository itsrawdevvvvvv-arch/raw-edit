package com.rawedit.app.ui.screens.editor

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawedit.app.engine.KeyframeSolver
import com.rawedit.app.ui.motion.damageBoundary
import com.rawedit.app.ui.components.BezierCurveEditor
import com.rawedit.app.ui.components.ColorWheelPicker
import com.rawedit.app.ui.components.DynamicPluginParameterCard
import com.rawedit.app.ui.screens.export.ExportSheet
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.gl.ShaderLibrary
import com.rawedit.core.ml.DepthEstimator
import com.rawedit.core.ml.RotoMaskEngine
import com.rawedit.core.ml.RotoStroke
import com.rawedit.core.model.AnchorPreset
import com.rawedit.core.model.AnimationLane
import com.rawedit.core.model.AppUserSettings
import com.rawedit.core.model.AppliedEffect
import com.rawedit.core.model.BezierHandles
import com.rawedit.core.model.BlendMode
import com.rawedit.core.model.BookmarkMarker
import com.rawedit.core.model.CameraSpec
import com.rawedit.core.model.DepthSpec
import com.rawedit.core.model.EffectPreset
import com.rawedit.core.model.ExpressionSpec
import com.rawedit.core.model.InterpolationType
import com.rawedit.core.model.Keyframe
import com.rawedit.core.model.LastExportSummary
import com.rawedit.core.model.Layer
import com.rawedit.core.model.LayerType
import com.rawedit.core.model.LightSpec
import com.rawedit.core.model.PreviewQualityMode
import com.rawedit.core.model.RawProject
import com.rawedit.core.model.RotoSpec
import com.rawedit.core.model.TextSpec
import com.rawedit.core.plugins.PluginRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private enum class InspectorTab(val label: String) {
    TRANSFORM("Transform"),
    STYLE("Style"),
    EFFECTS("Effects & Presets"),
    PLUGINS("Plugins"),
    KEYFRAMES("Graph & Expr"),
    SCENE_3D("3D & Scene"),
    DEPTH_ROTO("Depth & Roto"),
    AUDIO("Audio")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    initialProject: RawProject,
    settings: AppUserSettings,
    pluginRepository: PluginRepository,
    suites: List<com.rawedit.core.model.PluginSuite>,
    presets: List<EffectPreset>,
    clipboardEffects: List<AppliedEffect>,
    onProjectChanged: (RawProject) -> Unit,
    onExportRecorded: (LastExportSummary) -> Unit,
    onUpdateSettings: (AppUserSettings) -> Unit,
    onOpenPluginCustomizer: (String) -> Unit,
    onOpenPluginsHub: () -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var project by remember(initialProject.id) { mutableStateOf(initialProject) }
    val undoStack = remember(initialProject.id) { mutableStateListOf<RawProject>() }
    val redoStack = remember(initialProject.id) { mutableStateListOf<RawProject>() }

    var selectedLayerId by remember(initialProject.id) {
        mutableStateOf(initialProject.layers.firstOrNull()?.id)
    }
    var playheadMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var activeTab by remember { mutableStateOf(InspectorTab.TRANSFORM) }
    var showAddLayerSheet by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showAddMarkerDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Depth & Roto interactive preview bitmaps
    var depthPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rotoMatteBitmap by remember { mutableStateOf<Bitmap?>(null) }
    val rotoStrokes = remember { mutableStateListOf<RotoStroke>() }

    fun commitProject(next: RawProject) {
        undoStack.add(project)
        if (undoStack.size > 30) undoStack.removeAt(0)
        redoStack.clear()
        project = next
        onProjectChanged(next)
    }

    fun updateSelectedLayer(transformFn: (Layer) -> Layer) {
        val targetId = selectedLayerId ?: return
        val updatedLayers = project.layers.map { if (it.id == targetId) transformFn(it) else it }
        commitProject(project.copy(layers = updatedLayers))
    }

    // Playback loop
    LaunchedEffect(isPlaying, project.fps, project.durationMs) {
        val stepMs = (1000L / project.fps.coerceAtLeast(1)).coerceAtLeast(16L)
        while (isPlaying) {
            delay(stepMs)
            val next = playheadMs + stepMs
            playheadMs = if (next >= project.durationMs) 0L else next
        }
    }

    val selectedLayer = project.layers.firstOrNull { it.id == selectedLayerId }

    Scaffold(
        containerColor = RawColors.ObsidianBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1. Top Editor Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Home", tint = RawColors.TextPrimary)
                    }
                    Column {
                        Text(
                            project.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${project.width}×${project.height} • ${project.fps}fps",
                            style = MaterialTheme.typography.labelSmall,
                            color = RawColors.TextSecondary
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    IconButton(
                        enabled = undoStack.isNotEmpty(),
                        onClick = {
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            redoStack.add(project)
                            project = prev
                            onProjectChanged(prev)
                        }
                    ) { Icon(Icons.AutoMirrored.Filled.Undo, "Undo") }

                    IconButton(
                        enabled = redoStack.isNotEmpty(),
                        onClick = {
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            undoStack.add(project)
                            project = next
                            onProjectChanged(next)
                        }
                    ) { Icon(Icons.AutoMirrored.Filled.Redo, "Redo") }

                    AssistChip(
                        onClick = {
                            val modes = PreviewQualityMode.entries
                            val next = modes[(modes.indexOf(settings.previewQuality) + 1) % modes.size]
                            onUpdateSettings(settings.copy(previewQuality = next))
                        },
                        label = { Text(settings.previewQuality.name.take(4), style = MaterialTheme.typography.labelSmall) }
                    )

                    Spacer(Modifier.width(4.dp))
                    Button(
                        onClick = { isPlaying = false; showExportSheet = true },
                        colors = ButtonDefaults.buttonColors(containerColor = RawColors.PrimaryViolet),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.RocketLaunch, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Export", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 2. Interactive 2D / 3D Canvas Viewport
            val canvasAspect = (project.width.toFloat() / project.height.coerceAtLeast(1).toFloat()).coerceIn(0.45f, 2.2f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(215.dp)
                    .background(Color(0xFF050609))
                    .damageBoundary(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(8.dp)
                        .aspectRatio(canvasAspect)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(project.backgroundColorHex))
                        .border(1.dp, RawColors.BorderSubtle, RoundedCornerShape(12.dp))
                        .pointerInput(selectedLayerId) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val target = project.layers.firstOrNull { it.id == selectedLayerId }
                                if (target != null && !target.isLocked) {
                                    updateSelectedLayer { layer ->
                                        layer.copy(
                                            transform = layer.transform.copy(
                                                x = layer.transform.x + dragAmount.x * 0.5f,
                                                y = layer.transform.y + dragAmount.y * 0.5f
                                            )
                                        )
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // 3D Floor & Grid Overlay
                    if (settings.show3DGrid && project.scene3DSettings.floorEnabled) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val step = size.width / 8f
                            for (i in 1..7) {
                                drawLine(
                                    Color.White.copy(alpha = 0.06f),
                                    Offset(i * step, size.height * 0.5f),
                                    Offset(i * step, size.height)
                                )
                            }
                            drawLine(
                                Color.White.copy(alpha = 0.12f),
                                Offset(0f, size.height * 0.72f),
                                Offset(size.width, size.height * 0.72f)
                            )
                        }
                    }

                    // Render Active Layers
                    val anySolo = project.layers.any { it.isSolo }
                    project.layers
                        .filter { l ->
                            l.isVisible && (!anySolo || l.isSolo) &&
                                playheadMs in l.startTimeMs..l.endTimeMs
                        }
                        .forEach { layer ->
                            val posX = evalProp(layer, "transform.x", layer.transform.x, playheadMs, project.markers)
                            val posY = evalProp(layer, "transform.y", layer.transform.y, playheadMs, project.markers)
                            val layerScaleX = evalProp(layer, "transform.scaleX", layer.transform.scaleX, playheadMs, project.markers)
                            val layerScaleY = evalProp(layer, "transform.scaleY", layer.transform.scaleY, playheadMs, project.markers)
                            val layerRotZ = evalProp(layer, "transform.rotationZ", layer.transform.rotationZ, playheadMs, project.markers)
                            val layerOpacity = evalProp(layer, "transform.opacity", layer.transform.opacity, playheadMs, project.markers)
                                .coerceIn(0f, 1f)

                            val isSelected = layer.id == selectedLayerId
                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        translationX = posX
                                        translationY = posY
                                        scaleX = layerScaleX
                                        scaleY = layerScaleY
                                        rotationZ = layerRotZ
                                        rotationX = if (layer.is3DEnabled) layer.transform.rotationX else 0f
                                        rotationY = if (layer.is3DEnabled) layer.transform.rotationY else 0f
                                        alpha = layerOpacity
                                        cameraDistance = 14f * density
                                    }
                                    .then(
                                        if (isSelected) Modifier.border(1.dp, RawColors.AccentCyan.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                                        else Modifier
                                    )
                                    .padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                when (layer.type) {
                                    LayerType.TEXT, LayerType.TEXT_3D -> {
                                        val spec = layer.textSpec ?: TextSpec()
                                        Text(
                                            text = spec.text,
                                            fontSize = (spec.fontSizeSp * 0.45f).sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(spec.colorHex)
                                        )
                                    }
                                    LayerType.VECTOR_SHAPE -> {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(RawColors.PrimaryViolet, RawColors.AccentCyan)
                                                    )
                                                )
                                        )
                                    }
                                    LayerType.LIGHT_3D -> {
                                        Surface(shape = CircleShape, color = Color(layer.lightSpec?.colorHex ?: 0xFFFFD54FL).copy(alpha = 0.25f)) {
                                            Text("☀ ${layer.name}", modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    LayerType.DEPTH_MAP -> {
                                        depthPreviewBitmap?.let { bmp ->
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Depth preview",
                                                modifier = Modifier.size(96.dp).clip(RoundedCornerShape(8.dp)),
                                                alpha = 0.8f
                                            )
                                        }
                                    }
                                    LayerType.ROTO_MASK -> {
                                        rotoMatteBitmap?.let { bmp ->
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Roto matte",
                                                modifier = Modifier.size(110.dp)
                                            )
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(project.accentColorHex).copy(alpha = 0.18f),
                                            border = BorderStroke(1.dp, Color(project.accentColorHex).copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                layer.name,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }

                    // Safe Guides
                    if (settings.showSafeGuides) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(14.dp)
                                .border(0.75.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            // 3. Transport Bar & Timeline Controls
            Surface(color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { playheadMs = (playheadMs - settings.frameStepMs).coerceAtLeast(0L) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ChevronLeft, "Step Back")
                            }
                            IconButton(onClick = { isPlaying = !isPlaying }, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    if (isPlaying) "Pause" else "Play",
                                    tint = RawColors.AccentCyan
                                )
                            }
                            IconButton(onClick = { playheadMs = (playheadMs + settings.frameStepMs).coerceAtMost(project.durationMs) }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.ChevronRight, "Step Forward")
                            }
                            Text(
                                formatTimecode(playheadMs),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = RawColors.AccentCyan
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { showAddMarkerDialog = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Default.BookmarkAdd, "Add Marker", tint = RawColors.AccentAmber)
                            }
                            AssistChip(
                                onClick = { showAddLayerSheet = true },
                                leadingIcon = { Icon(Icons.Default.Add, null, Modifier.size(16.dp)) },
                                label = { Text("Layer", style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Slider(
                        value = playheadMs.toFloat(),
                        onValueChange = { isPlaying = false; playheadMs = it.toLong() },
                        valueRange = 0f..project.durationMs.coerceAtLeast(1000L).toFloat(),
                        modifier = Modifier.height(26.dp)
                    )

                    // Layers Strip
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(project.layers, key = { it.id }) { layer ->
                            val selected = layer.id == selectedLayerId
                            Surface(
                                onClick = { selectedLayerId = layer.id },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) RawColors.PrimaryViolet.copy(alpha = 0.28f) else RawColors.SurfaceElevated,
                                border = BorderStroke(1.dp, if (selected) RawColors.PrimaryViolet else RawColors.BorderSubtle)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(layer.name, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                    Icon(
                                        if (layer.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                        "Visibility",
                                        modifier = Modifier.size(14.dp).clickable {
                                            commitProject(project.copy(layers = project.layers.map {
                                                if (it.id == layer.id) it.copy(isVisible = !it.isVisible) else it
                                            }))
                                        },
                                        tint = if (layer.isVisible) RawColors.TextPrimary else RawColors.TextSecondary
                                    )
                                    Icon(
                                        if (layer.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                        "Lock",
                                        modifier = Modifier.size(14.dp).clickable {
                                            commitProject(project.copy(layers = project.layers.map {
                                                if (it.id == layer.id) it.copy(isLocked = !it.isLocked) else it
                                            }))
                                        },
                                        tint = if (layer.isLocked) RawColors.AccentAmber else RawColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Docked Inspector Tabs
            ScrollableTabRow(
                selectedTabIndex = InspectorTab.entries.indexOf(activeTab),
                containerColor = RawColors.ObsidianBg,
                edgePadding = 8.dp
            ) {
                InspectorTab.entries.forEach { tab ->
                    Tab(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        text = { Text(tab.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            statusBanner?.let { msg ->
                Surface(color = RawColors.SurfaceElevated, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(msg, style = MaterialTheme.typography.labelSmall, color = RawColors.AccentEmerald, modifier = Modifier.weight(1f))
                        Text("Dismiss", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary, modifier = Modifier.clickable { statusBanner = null })
                    }
                }
            }

            // 5. Inspector Content Area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            ) {
                when (activeTab) {
                    InspectorTab.TRANSFORM -> {
                        if (selectedLayer == null) {
                            Text("Select or add a layer to edit Transform.", color = RawColors.TextSecondary)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("${selectedLayer.name} (${selectedLayer.type.displayName})", fontWeight = FontWeight.Bold)
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        FilterChip(
                                            selected = selectedLayer.is3DEnabled,
                                            onClick = { updateSelectedLayer { it.copy(is3DEnabled = !it.is3DEnabled) } },
                                            label = { Text("3D") }
                                        )
                                        FilterChip(
                                            selected = selectedLayer.motionBlurEnabled,
                                            onClick = { updateSelectedLayer { it.copy(motionBlurEnabled = !it.motionBlurEnabled) } },
                                            label = { Text("Motion Blur") }
                                        )
                                        FilterChip(
                                            selected = selectedLayer.isClippingMask,
                                            onClick = { updateSelectedLayer { it.copy(isClippingMask = !it.isClippingMask) } },
                                            label = { Text("Clip Mask") }
                                        )
                                    }
                                }

                                SliderProp("Position X", selectedLayer.transform.x, -400f..400f) { v ->
                                    updateSelectedLayer { it.copy(transform = it.transform.copy(x = v)) }
                                }
                                SliderProp("Position Y", selectedLayer.transform.y, -400f..400f) { v ->
                                    updateSelectedLayer { it.copy(transform = it.transform.copy(y = v)) }
                                }
                                SliderProp("Scale", selectedLayer.transform.scaleX, 0.1f..3f) { v ->
                                    updateSelectedLayer { it.copy(transform = it.transform.copy(scaleX = v, scaleY = v)) }
                                }
                                SliderProp("Rotation Z", selectedLayer.transform.rotationZ, -180f..180f) { v ->
                                    updateSelectedLayer { it.copy(transform = it.transform.copy(rotationZ = v)) }
                                }
                                if (selectedLayer.is3DEnabled) {
                                    SliderProp("Rotation X (3D)", selectedLayer.transform.rotationX, -90f..90f) { v ->
                                        updateSelectedLayer { it.copy(transform = it.transform.copy(rotationX = v)) }
                                    }
                                    SliderProp("Rotation Y (3D)", selectedLayer.transform.rotationY, -90f..90f) { v ->
                                        updateSelectedLayer { it.copy(transform = it.transform.copy(rotationY = v)) }
                                    }
                                }
                                SliderProp("Opacity", selectedLayer.transform.opacity, 0f..1f) { v ->
                                    updateSelectedLayer { it.copy(transform = it.transform.copy(opacity = v)) }
                                }
                                SliderProp("Speed Multiplier", selectedLayer.speedMultiplier, 0.25f..4f) { v ->
                                    updateSelectedLayer { it.copy(speedMultiplier = v) }
                                }

                                Text("Blend Mode", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    BlendMode.entries.forEach { bm ->
                                        FilterChip(
                                            selected = selectedLayer.blendMode == bm,
                                            onClick = { updateSelectedLayer { it.copy(blendMode = bm) } },
                                            label = { Text(bm.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                Text("Anchor Point Preset", style = MaterialTheme.typography.labelLarge)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AnchorPreset.entries.forEach { ap ->
                                        FilterChip(
                                            selected = selectedLayer.transform.anchorPreset == ap,
                                            onClick = { updateSelectedLayer { it.copy(transform = it.transform.copy(anchorPreset = ap)) } },
                                            label = { Text(ap.label, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                if (selectedLayer.type == LayerType.TEXT || selectedLayer.type == LayerType.TEXT_3D) {
                                    val spec = selectedLayer.textSpec ?: TextSpec()
                                    OutlinedTextField(
                                        value = spec.text,
                                        onValueChange = { txt -> updateSelectedLayer { it.copy(textSpec = spec.copy(text = txt)) } },
                                        label = { Text("Text Content") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        val remaining = project.layers.filterNot { it.id == selectedLayer.id }
                                        commitProject(project.copy(layers = remaining))
                                        selectedLayerId = remaining.firstOrNull()?.id
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, null, tint = RawColors.DangerRed)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete Layer", color = RawColors.DangerRed)
                                }
                            }
                        }
                    }

                    InspectorTab.STYLE -> {
                        if (selectedLayer == null) {
                            Text("Select a layer to customize Fill, Stroke, Shadow & Glow.", color = RawColors.TextSecondary)
                        } else {
                            val st = selectedLayer.style
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Glow Effect", fontWeight = FontWeight.SemiBold)
                                    Switch(checked = st.glowEnabled, onCheckedChange = { on -> updateSelectedLayer { it.copy(style = st.copy(glowEnabled = on)) } })
                                }
                                if (st.glowEnabled) {
                                    ColorWheelPicker(st.glowColorHex, { hex -> updateSelectedLayer { it.copy(style = st.copy(glowColorHex = hex)) } })
                                    SliderProp("Glow Radius", st.glowRadius, 2f..48f) { r -> updateSelectedLayer { it.copy(style = st.copy(glowRadius = r)) } }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Stroke / Outline", fontWeight = FontWeight.SemiBold)
                                    Switch(checked = st.strokeEnabled, onCheckedChange = { on -> updateSelectedLayer { it.copy(style = st.copy(strokeEnabled = on)) } })
                                }
                                if (st.strokeEnabled) {
                                    ColorWheelPicker(st.strokeColorHex, { hex -> updateSelectedLayer { it.copy(style = st.copy(strokeColorHex = hex)) } })
                                    SliderProp("Stroke Width", st.strokeWidth, 1f..24f) { w -> updateSelectedLayer { it.copy(style = st.copy(strokeWidth = w)) } }
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("Drop Shadow", fontWeight = FontWeight.SemiBold)
                                    Switch(checked = st.shadowEnabled, onCheckedChange = { on -> updateSelectedLayer { it.copy(style = st.copy(shadowEnabled = on)) } })
                                }
                            }
                        }
                    }

                    InspectorTab.EFFECTS -> {
                        if (selectedLayer == null) {
                            Text("Select a layer to add effects or apply presets.", color = RawColors.TextSecondary)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    AssistChip(
                                        onClick = {
                                            pluginRepository.copyEffectsToClipboard(selectedLayer.effects)
                                            statusBanner = "Copied ${selectedLayer.effects.size} effect(s) to clipboard."
                                        },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, null, Modifier.size(16.dp)) },
                                        label = { Text("Copy Effects") }
                                    )
                                    AssistChip(
                                        onClick = {
                                            if (clipboardEffects.isNotEmpty()) {
                                                updateSelectedLayer { it.copy(effects = it.effects + clipboardEffects.map { fx -> fx.copy(instanceId = "fx_${UUID.randomUUID().toString().take(6)}") }) }
                                                statusBanner = "Pasted ${clipboardEffects.size} effect(s)."
                                            }
                                        },
                                        leadingIcon = { Icon(Icons.Default.ContentPaste, null, Modifier.size(16.dp)) },
                                        label = { Text("Paste (${clipboardEffects.size})") }
                                    )
                                    AssistChip(
                                        onClick = {
                                            if (selectedLayer.effects.isNotEmpty()) {
                                                pluginRepository.savePreset(
                                                    EffectPreset(
                                                        id = "preset_${UUID.randomUUID().toString().take(6)}",
                                                        name = "${selectedLayer.name} Preset",
                                                        effects = selectedLayer.effects,
                                                        createdAtMs = System.currentTimeMillis()
                                                    )
                                                )
                                                statusBanner = "Saved layer effects as preset."
                                            }
                                        },
                                        leadingIcon = { Icon(Icons.Default.Save, null, Modifier.size(16.dp)) },
                                        label = { Text("Save Preset") }
                                    )
                                }

                                Text("Add Built-in GPU Effect", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ShaderLibrary.builtInEffects.forEach { fx ->
                                        AssistChip(
                                            onClick = {
                                                val applied = AppliedEffect(
                                                    instanceId = "fx_${UUID.randomUUID().toString().take(6)}",
                                                    effectId = fx.id,
                                                    displayName = fx.name,
                                                    parameterValues = fx.parameters.associate { it.key to it.defaultValue }
                                                )
                                                updateSelectedLayer { it.copy(effects = it.effects + applied) }
                                            },
                                            label = { Text("+ ${fx.name}", style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }

                                if (presets.isNotEmpty()) {
                                    Text("Saved Presets (.kfpreset)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        presets.forEach { preset ->
                                            AssistChip(
                                                onClick = {
                                                    updateSelectedLayer {
                                                        it.copy(effects = it.effects + preset.effects.map { e ->
                                                            e.copy(instanceId = "fx_${UUID.randomUUID().toString().take(6)}")
                                                        })
                                                    }
                                                },
                                                label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                selectedLayer.effects.filter { it.suiteId == null }.forEach { applied ->
                                    Surface(shape = RoundedCornerShape(12.dp), color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(applied.displayName, fontWeight = FontWeight.Bold)
                                                IconButton(onClick = {
                                                    updateSelectedLayer { l -> l.copy(effects = l.effects.filterNot { it.instanceId == applied.instanceId }) }
                                                }) { Icon(Icons.Default.Delete, "Remove", tint = RawColors.DangerRed) }
                                            }
                                            val def = ShaderLibrary.findBuiltIn(applied.effectId)
                                            def?.parameters?.forEach { p ->
                                                val cur = applied.parameterValues[p.key] ?: p.defaultValue
                                                SliderProp(p.label, cur, p.minValue..p.maxValue) { v ->
                                                    updateSelectedLayer { l ->
                                                        l.copy(effects = l.effects.map {
                                                            if (it.instanceId == applied.instanceId) it.copy(parameterValues = it.parameterValues + (p.key to v)) else it
                                                        })
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    InspectorTab.PLUGINS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Custom Plugin Shelf", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedButton(onClick = onOpenPluginsHub) {
                                    Icon(Icons.Default.Extension, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Manage & API Keys")
                                }
                            }

                            // Add effects from installed suites
                            if (selectedLayer != null) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    suites.filter { it.enabled }.forEach { suite ->
                                        suite.effects.forEach { eff ->
                                            AssistChip(
                                                onClick = {
                                                    val applied = AppliedEffect(
                                                        instanceId = "pfx_${UUID.randomUUID().toString().take(6)}",
                                                        effectId = eff.id,
                                                        displayName = eff.name,
                                                        suiteId = suite.id,
                                                        parameterValues = eff.parameters.associate { it.key to it.defaultValue },
                                                        colorValues = eff.parameters.associate { it.key to it.defaultColorHex },
                                                        textValues = eff.parameters.associate { it.key to it.defaultText }
                                                    )
                                                    updateSelectedLayer { it.copy(effects = it.effects + applied) }
                                                },
                                                label = { Text("+ ${eff.name}", style = MaterialTheme.typography.labelSmall) }
                                            )
                                        }
                                    }
                                }

                                // Render active plugin effects using the user's customized PluginUiConfig!
                                selectedLayer.effects.filter { it.suiteId != null }.forEach { applied ->
                                    val suite = suites.firstOrNull { it.id == applied.suiteId }
                                    val effectDef = suite?.effects?.firstOrNull { it.id == applied.effectId }
                                    if (suite != null && effectDef != null) {
                                        DynamicPluginParameterCard(
                                            suite = suite,
                                            effect = effectDef,
                                            applied = applied,
                                            uiConfig = pluginRepository.getUiConfig(suite),
                                            hasAttachedApiKey = pluginRepository.apiKeyVault.hasAnyKey(suite.id),
                                            onUpdateApplied = { nextApplied ->
                                                updateSelectedLayer { l ->
                                                    l.copy(effects = l.effects.map {
                                                        if (it.instanceId == nextApplied.instanceId) nextApplied else it
                                                    })
                                                }
                                            },
                                            onOpenCustomizer = { onOpenPluginCustomizer(suite.id) },
                                            onOpenApiKeyVault = onOpenPluginsHub
                                        )
                                    }
                                }
                            } else {
                                Text("Select a layer to attach a custom plugin.", color = RawColors.TextSecondary)
                            }
                        }
                    }

                    InspectorTab.KEYFRAMES -> {
                        if (selectedLayer == null) {
                            Text("Select a layer to keyframe properties & curves.", color = RawColors.TextSecondary)
                        } else {
                            val activeLane = selectedLayer.animationLanes.firstOrNull()
                            var bezier by remember(selectedLayer.id) {
                                mutableStateOf(activeLane?.keyframes?.firstOrNull()?.bezier ?: BezierHandles.EASE_IN_OUT)
                            }
                            var exprText by remember(selectedLayer.id) {
                                mutableStateOf(selectedLayer.expressions.firstOrNull()?.source ?: "wiggle(2, 18)")
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = {
                                        val existing = selectedLayer.animationLanes.firstOrNull { it.propertyKey == "transform.x" }
                                        val kf = Keyframe("kf_${System.currentTimeMillis()}", playheadMs, selectedLayer.transform.x, InterpolationType.BEZIER, bezier)
                                        val nextLanes = if (existing == null) {
                                            selectedLayer.animationLanes + AnimationLane("transform.x", "Position X", listOf(kf))
                                        } else {
                                            selectedLayer.animationLanes.map { lane ->
                                                if (lane.propertyKey == "transform.x") lane.copy(keyframes = lane.keyframes.filterNot { it.timeMs == playheadMs } + kf) else lane
                                            }
                                        }
                                        updateSelectedLayer { it.copy(animationLanes = nextLanes) }
                                        statusBanner = "Keyframe added at ${formatTimecode(playheadMs)}"
                                    }) {
                                        Icon(Icons.Default.Diamond, null, Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Key Pos X @ Playhead")
                                    }
                                }

                                Text("Easing Graph Editor", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                BezierCurveEditor(
                                    handles = bezier,
                                    onChange = { nextHandles ->
                                        bezier = nextHandles
                                        updateSelectedLayer { layer ->
                                            layer.copy(animationLanes = layer.animationLanes.map { lane ->
                                                lane.copy(keyframes = lane.keyframes.map { it.copy(bezier = nextHandles) })
                                            })
                                        }
                                    }
                                )

                                Text("Expression (Pos X)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                OutlinedTextField(
                                    value = exprText,
                                    onValueChange = { exprText = it },
                                    label = { Text("e.g. wiggle(2, 18) or marker.key(\"Drop\")") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Button(onClick = {
                                    updateSelectedLayer { layer ->
                                        layer.copy(expressions = listOf(ExpressionSpec("transform.x", exprText, enabled = true)))
                                    }
                                    statusBanner = "Applied expression to ${selectedLayer.name}"
                                }) {
                                    Text("Apply Expression")
                                }
                            }
                        }
                    }

                    InspectorTab.SCENE_3D -> {
                        val s3 = project.scene3DSettings
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("3D Scene Environment", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("3D Floor Grid")
                                Switch(checked = s3.floorEnabled, onCheckedChange = { commitProject(project.copy(scene3DSettings = s3.copy(floorEnabled = it))) })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("3D Atmospheric Fog")
                                Switch(checked = s3.fogEnabled, onCheckedChange = { commitProject(project.copy(scene3DSettings = s3.copy(fogEnabled = it))) })
                            }
                            if (s3.fogEnabled) {
                                SliderProp("Fog Density", s3.fogDensity, 0f..1f) { d ->
                                    commitProject(project.copy(scene3DSettings = s3.copy(fogDensity = d)))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Scene Bloom")
                                Switch(checked = s3.bloomEnabled, onCheckedChange = { commitProject(project.copy(scene3DSettings = s3.copy(bloomEnabled = it))) })
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Lens Flare")
                                Switch(checked = s3.lensFlareEnabled, onCheckedChange = { commitProject(project.copy(scene3DSettings = s3.copy(lensFlareEnabled = it))) })
                            }
                        }
                    }

                    InspectorTab.DEPTH_ROTO -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("AI Depth Map & Roto Brush Studio", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = {
                                    scope.launch {
                                        val sample = Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply {
                                            val c = android.graphics.Canvas(this)
                                            c.drawColor(AndroidColor.rgb(32, 42, 68))
                                            val p = android.graphics.Paint().apply { color = AndroidColor.rgb(220, 235, 255) }
                                            c.drawCircle(128f, 118f, 64f, p)
                                        }
                                        val res = DepthEstimator.estimateDepth(sample, modelFile = null, lowMemoryMode = true)
                                        depthPreviewBitmap = res.depthBitmap
                                        statusBanner = "Generated Depth Map (${res.modelLabel}) in ${res.elapsedMs}ms"
                                    }
                                }) {
                                    Icon(Icons.Default.ViewInAr, null, Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Generate Depth Map")
                                }

                                OutlinedButton(onClick = {
                                    rotoStrokes.clear()
                                    rotoMatteBitmap = null
                                }) { Text("Clear Roto") }
                            }

                            Text("Roto Brush Canvas (Drag to paint subject matte)", style = MaterialTheme.typography.labelMedium, color = RawColors.TextSecondary)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RawColors.SurfaceCard)
                                    .border(1.dp, RawColors.AccentPink.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                    .pointerInput(Unit) {
                                        val currentPts = mutableListOf<Pair<Float, Float>>()
                                        detectDragGestures(
                                            onDragStart = { offset ->
                                                currentPts.clear()
                                                currentPts += (offset.x / size.width) to (offset.y / size.height)
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                currentPts += (change.position.x / size.width) to (change.position.y / size.height)
                                            },
                                            onDragEnd = {
                                                rotoStrokes += RotoStroke(currentPts.toList(), radiusPx = 22f)
                                                scope.launch {
                                                    rotoMatteBitmap = RotoMaskEngine.buildRotoMatte(256, 256, rotoStrokes.toList(), showMatteOverlay = true)
                                                }
                                            }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                rotoMatteBitmap?.let { bmp ->
                                    Image(bitmap = bmp.asImageBitmap(), contentDescription = "Roto Matte", modifier = Modifier.fillMaxSize())
                                } ?: Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Default.Brush, null, tint = RawColors.AccentPink)
                                    Text("Paint here to create Roto Matte", style = MaterialTheme.typography.bodySmall, color = RawColors.TextSecondary)
                                }
                            }
                        }
                    }

                    InspectorTab.AUDIO -> {
                        if (selectedLayer == null) {
                            Text("Select an Audio or Video layer.", color = RawColors.TextSecondary)
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SliderProp("Volume (${selectedLayer.volumePercent.toInt()}% — >100% on export)", selectedLayer.volumePercent, 0f..200f) { v ->
                                    updateSelectedLayer { it.copy(volumePercent = v) }
                                }
                                Button(onClick = {
                                    val audioLayer = Layer(
                                        id = "l_aud_${UUID.randomUUID().toString().take(6)}",
                                        name = "Audio • ${selectedLayer.name}",
                                        type = LayerType.AUDIO,
                                        startTimeMs = selectedLayer.startTimeMs,
                                        endTimeMs = selectedLayer.endTimeMs,
                                        volumePercent = selectedLayer.volumePercent
                                    )
                                    commitProject(project.copy(layers = project.layers + audioLayer))
                                    statusBanner = "Audio extracted to new track."
                                }) {
                                    Text("Extract Audio to New Track")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddLayerSheet) {
        ModalBottomSheet(onDismissRequest = { showAddLayerSheet = false }, containerColor = RawColors.SurfaceCard) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Add Layer", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LayerType.entries.forEach { lType ->
                        AssistChip(
                            onClick = {
                                val newLayer = Layer(
                                    id = "l_${UUID.randomUUID().toString().take(6)}",
                                    name = lType.displayName,
                                    type = lType,
                                    endTimeMs = project.durationMs,
                                    is3DEnabled = lType.supports3D && (lType == LayerType.TEXT_3D || lType == LayerType.CAMERA_3D || lType == LayerType.LIGHT_3D || lType == LayerType.SCENE_3D),
                                    textSpec = if (lType == LayerType.TEXT || lType == LayerType.TEXT_3D) TextSpec() else null,
                                    lightSpec = if (lType == LayerType.LIGHT_3D) LightSpec() else null,
                                    cameraSpec = if (lType == LayerType.CAMERA_3D) CameraSpec() else null,
                                    depthSpec = if (lType == LayerType.DEPTH_MAP) DepthSpec() else null,
                                    rotoSpec = if (lType == LayerType.ROTO_MASK) RotoSpec() else null
                                )
                                commitProject(project.copy(layers = project.layers + newLayer))
                                selectedLayerId = newLayer.id
                                showAddLayerSheet = false
                            },
                            label = { Text(lType.displayName) }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (showAddMarkerDialog) {
        var mName by remember { mutableStateOf("Beat") }
        AlertDialog(
            onDismissRequest = { showAddMarkerDialog = false },
            title = { Text("Add Marker at ${formatTimecode(playheadMs)}") },
            text = {
                OutlinedTextField(value = mName, onValueChange = { mName = it }, label = { Text("Marker Name") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    val m = BookmarkMarker("m_${System.currentTimeMillis()}", playheadMs, mName.ifBlank { "Marker" })
                    commitProject(project.copy(markers = project.markers + m))
                    showAddMarkerDialog = false
                    statusBanner = "Marker '${m.name}' added (reachable via marker.key(\"${m.name}\"))"
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddMarkerDialog = false }) { Text("Cancel") } }
        )
    }

    if (showExportSheet) {
        ExportSheet(
            project = project,
            defaultSafeMode = settings.autoLowEndSafeExport,
            onExportFinished = { summary ->
                onExportRecorded(summary)
                project = project.copy(lastExport = summary)
            },
            onDismiss = { showExportSheet = false }
        )
    }
}

@Composable
private fun SliderProp(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = RawColors.TextPrimary)
            Text("${"%.2f".format(value)}", style = MaterialTheme.typography.labelSmall, color = RawColors.AccentCyan)
        }
        Slider(value = value.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range)
    }
}

private fun evalProp(
    layer: Layer,
    propKey: String,
    fallback: Float,
    timeMs: Long,
    markers: List<BookmarkMarker>
): Float {
    val lane = layer.animationLanes.firstOrNull { it.propertyKey == propKey }
    val keyframed = if (lane != null) KeyframeSolver.evaluateLane(lane, timeMs, fallback) else fallback
    val expr = layer.expressions.firstOrNull { it.propertyKey == propKey && it.enabled }
    return if (expr != null) KeyframeSolver.evaluateExpression(expr.source, keyframed, timeMs, markers) else keyframed
}

private fun formatTimecode(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val millis = ms % 1000L
    return String.format(Locale.US, "%02d:%02d.%03d", mins, secs, millis)
}

package com.rawedit.app.ui.screens.editor

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Square
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawedit.app.engine.KeyframeSolver
import com.rawedit.app.ui.components.BezierCurveEditor
import com.rawedit.app.ui.components.ColorWheelPicker
import com.rawedit.app.ui.components.CurvePresetThumbnail
import com.rawedit.app.ui.components.DynamicPluginParameterCard
import com.rawedit.app.ui.components.FullEffectCatalog
import com.rawedit.app.ui.components.VisualThumbnailFactory
import com.rawedit.app.ui.components.loadMediaBitmapSafely
import com.rawedit.app.ui.motion.RulerScrubber
import com.rawedit.app.ui.motion.damageBoundary
import com.rawedit.app.ui.screens.export.ExportSheet
import com.rawedit.app.ui.theme.RawColors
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
import com.rawedit.core.model.PluginSuite
import com.rawedit.core.model.PreviewQualityMode
import com.rawedit.core.model.RawProject
import com.rawedit.core.model.RotoSpec
import com.rawedit.core.model.TextSpec
import com.rawedit.core.plugins.PluginRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

private enum class ActiveEditorSheet {
    NONE,
    ADD_MEDIA,
    MOVE_ATTRS,
    EDIT_LAYER,
    EFFECTS_BROWSER,
    BLENDING_PICKER,
    SPEED_GRAPH,
    SCENE_3D,
    TEXT_PANEL
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(
    initialProject: RawProject,
    settings: AppUserSettings,
    pluginRepository: PluginRepository,
    suites: List<PluginSuite>,
    presets: List<EffectPreset>,
    clipboardEffects: List<AppliedEffect>,
    onProjectChanged: (RawProject) -> Unit,
    onExportRecorded: (LastExportSummary) -> Unit,
    onUpdateSettings: (AppUserSettings) -> Unit,
    onOpenPluginCustomizer: (String) -> Unit,
    onOpenPluginsHub: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var project by remember(initialProject.id) { mutableStateOf(initialProject) }
    val undoStack = remember(initialProject.id) { mutableStateListOf<RawProject>() }
    val redoStack = remember(initialProject.id) { mutableStateListOf<RawProject>() }

    var selectedLayerId by remember(initialProject.id) { mutableStateOf<String?>(null) }
    var playheadMs by remember { mutableLongStateOf(0L) }
    var isPlaying by remember { mutableStateOf(false) }
    var snapToGrid by remember { mutableStateOf(true) }
    var activeSheet by remember { mutableStateOf(ActiveEditorSheet.NONE) }
    var showExportSheet by remember { mutableStateOf(false) }
    var showAddMarkerDialog by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<String?>(null) }

    // Decoded real media cache per layer ID
    val mediaBitmaps = remember { mutableStateMapOf<String, Bitmap>() }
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

    // Load real bitmaps for VIDEO and IMAGE layers when added or playhead moves
    LaunchedEffect(project.layers, playheadMs / 250L) {
        project.layers.forEach { layer ->
            val uri = layer.mediaUri
            if (uri != null && (layer.type == LayerType.IMAGE || layer.type == LayerType.VIDEO)) {
                val needRefresh = layer.type == LayerType.VIDEO || !mediaBitmaps.containsKey(layer.id)
                if (needRefresh) {
                    val bmp = loadMediaBitmapSafely(
                        context = context,
                        uriString = uri,
                        isVideo = layer.type == LayerType.VIDEO,
                        timeMs = (playheadMs - layer.startTimeMs).coerceAtLeast(0L)
                    )
                    if (bmp != null) mediaBitmaps[layer.id] = bmp
                }
            }
        }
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

    // System picker for real Photos, Videos, Audio
    var pendingMediaType by remember { mutableStateOf(LayerType.IMAGE) }
    var addAllAtOnce by remember { mutableStateOf(true) }
    val mediaPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            var cursorMs = playheadMs
            val created = uris.mapIndexed { idx, uri ->
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }
                val start = if (addAllAtOnce) playheadMs else cursorMs
                val dur = 5000L
                if (!addAllAtOnce) cursorMs += dur
                val displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "${pendingMediaType.displayName} ${idx + 1}"
                Layer(
                    id = "l_${UUID.randomUUID().toString().take(6)}",
                    name = displayName,
                    type = pendingMediaType,
                    startTimeMs = start,
                    endTimeMs = (start + dur).coerceAtMost(project.durationMs.coerceAtLeast(start + dur)),
                    mediaUri = uri.toString()
                )
            }
            commitProject(project.copy(layers = project.layers + created))
            selectedLayerId = created.first().id
            activeSheet = ActiveEditorSheet.NONE
            statusBanner = "Added ${created.size} ${pendingMediaType.displayName.lowercase()} layer(s)."
        }
    }

    Scaffold(containerColor = RawColors.ObsidianBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // 1. KEYFLAW TOP HEADER BAR (Changes between Project mode & Selected Layer mode)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (selectedLayer == null) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Home", tint = Color.White)
                        }
                        Column {
                            Text(
                                project.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${formatClock(playheadMs)} / ${formatClock(project.durationMs)}",
                                fontSize = 11.sp,
                                color = RawColors.TextSecondary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(onClick = { activeSheet = ActiveEditorSheet.SCENE_3D }) {
                            Icon(Icons.Default.ViewInAr, "3D Scene", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = onOpenSettings) {
                            Icon(Icons.Default.Settings, "Settings", tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Button(
                            onClick = { isPlaying = false; showExportSheet = true },
                            shape = RoundedCornerShape(999.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RawColors.KeyflawBlue),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            modifier = Modifier.height(34.dp)
                        ) {
                            Text("Export", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        IconButton(onClick = { selectedLayerId = null; activeSheet = ActiveEditorSheet.NONE }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Deselect", tint = Color.White)
                        }
                        Text(
                            selectedLayer.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Surface(
                            onClick = { updateSelectedLayer { it.copy(is3DEnabled = !it.is3DEnabled) } },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedLayer.is3DEnabled) RawColors.KeyflawBlue else RawColors.PillSurface
                        ) {
                            Text(
                                "3D",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                        IconButton(onClick = { updateSelectedLayer { it.copy(isVisible = !it.isVisible) } }) {
                            Icon(
                                if (selectedLayer.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                "Visibility",
                                tint = if (selectedLayer.isVisible) RawColors.KeyflawBlue else RawColors.TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        var layerMenu by remember { mutableStateOf(false) }
                        Box {
                            IconButton(onClick = { layerMenu = true }) {
                                Icon(Icons.Default.MoreVert, "Layer menu", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            DropdownMenu(expanded = layerMenu, onDismissRequest = { layerMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Duplicate Layer") },
                                    onClick = {
                                        layerMenu = false
                                        val copy = selectedLayer.copy(id = "l_${UUID.randomUUID().toString().take(6)}", name = "${selectedLayer.name} Copy")
                                        commitProject(project.copy(layers = project.layers + copy))
                                        selectedLayerId = copy.id
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Delete Layer", color = RawColors.DangerRed) },
                                    onClick = {
                                        layerMenu = false
                                        commitProject(project.copy(layers = project.layers.filterNot { it.id == selectedLayer.id }))
                                        selectedLayerId = null
                                        activeSheet = ActiveEditorSheet.NONE
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // 2. PREVIEW CANVAS VIEWPORT (Real Media + Shaders + Dashed Selection Box + Gizmos)
            val canvasAspect = (project.width.toFloat() / project.height.coerceAtLeast(1).toFloat()).coerceIn(0.45f, 2.2f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(if (activeSheet == ActiveEditorSheet.NONE) 0.42f else 0.34f)
                    .background(Color.Black)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        selectedLayerId = null
                        activeSheet = ActiveEditorSheet.NONE
                    }
                    .damageBoundary(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .aspectRatio(canvasAspect)
                        .background(Color(project.backgroundColorHex))
                        .pointerInput(selectedLayerId) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val target = project.layers.firstOrNull { it.id == selectedLayerId }
                                if (target != null && !target.isLocked) {
                                    updateSelectedLayer { layer ->
                                        layer.copy(
                                            transform = layer.transform.copy(
                                                x = layer.transform.x + dragAmount.x * 0.6f,
                                                y = layer.transform.y + dragAmount.y * 0.6f
                                            )
                                        )
                                    }
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (settings.show3DGrid && project.scene3DSettings.floorEnabled) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val step = size.width / 8f
                            for (i in 1..7) {
                                drawLine(Color.White.copy(alpha = 0.05f), Offset(i * step, size.height * 0.5f), Offset(i * step, size.height))
                            }
                        }
                    }

                    val anySolo = project.layers.any { it.isSolo }
                    project.layers
                        .filter { l ->
                            l.isVisible && (!anySolo || l.isSolo) &&
                                playheadMs in l.startTimeMs..l.endTimeMs
                        }
                        .forEach { layer ->
                            val posX = evalProp(layer, "transform.x", layer.transform.x, playheadMs, project.markers)
                            val posY = evalProp(layer, "transform.y", layer.transform.y, playheadMs, project.markers)
                            val sX = evalProp(layer, "transform.scaleX", layer.transform.scaleX, playheadMs, project.markers)
                            val sY = evalProp(layer, "transform.scaleY", layer.transform.scaleY, playheadMs, project.markers)
                            val rZ = evalProp(layer, "transform.rotationZ", layer.transform.rotationZ, playheadMs, project.markers)
                            val op = evalProp(layer, "transform.opacity", layer.transform.opacity, playheadMs, project.markers).coerceIn(0f, 1f)
                            val isSelected = layer.id == selectedLayerId

                            // Compute live color filter preview from attached effects
                            val liveColorFilter = buildPreviewColorFilter(layer.effects)

                            Box(
                                modifier = Modifier
                                    .graphicsLayer {
                                        translationX = posX
                                        translationY = posY
                                        scaleX = sX
                                        scaleY = sY
                                        rotationZ = rZ
                                        rotationX = if (layer.is3DEnabled) layer.transform.rotationX else 0f
                                        rotationY = if (layer.is3DEnabled) layer.transform.rotationY else 0f
                                        alpha = op
                                        cameraDistance = 14f * density
                                    }
                                    .clickable { selectedLayerId = layer.id },
                                contentAlignment = Alignment.Center
                            ) {
                                when (layer.type) {
                                    LayerType.IMAGE, LayerType.VIDEO -> {
                                        val bmp = mediaBitmaps[layer.id]
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = layer.name,
                                                contentScale = ContentScale.Fit,
                                                colorFilter = liveColorFilter,
                                                modifier = Modifier.size(160.dp)
                                            )
                                        } else {
                                            Surface(color = RawColors.PillSurface, shape = RoundedCornerShape(8.dp)) {
                                                Text(layer.name, modifier = Modifier.padding(12.dp), fontSize = 12.sp, color = Color.White)
                                            }
                                        }
                                    }
                                    LayerType.TEXT, LayerType.TEXT_3D -> {
                                        val spec = layer.textSpec ?: TextSpec()
                                        Text(
                                            text = spec.text,
                                            fontSize = (spec.fontSizeSp * 0.45f).sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(spec.colorHex)
                                        )
                                    }
                                    LayerType.NULL_OBJECT -> {
                                        Canvas(modifier = Modifier.size(44.dp)) {
                                            val cx = size.width / 2f
                                            val cy = size.height / 2f
                                            drawRect(Color.White.copy(alpha = 0.7f), style = Stroke(2f))
                                            drawLine(Color.Red, Offset(cx, cy), Offset(size.width + 12f, cy), 3f)
                                            drawLine(Color.Green, Offset(cx, cy), Offset(cx, -12f), 3f)
                                            drawCircle(RawColors.KeyflawBlue, 4.dp.toPx(), Offset(cx, cy))
                                        }
                                    }
                                    LayerType.VECTOR_SHAPE -> {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(layer.style.fillColorHex))
                                        )
                                    }
                                    LayerType.DEPTH_MAP -> {
                                        depthPreviewBitmap?.let { bmp ->
                                            Image(bitmap = bmp.asImageBitmap(), contentDescription = "Depth", modifier = Modifier.size(120.dp))
                                        }
                                    }
                                    LayerType.ROTO_MASK -> {
                                        rotoMatteBitmap?.let { bmp ->
                                            Image(bitmap = bmp.asImageBitmap(), contentDescription = "Roto", modifier = Modifier.size(120.dp))
                                        }
                                    }
                                    else -> {}
                                }

                                // Keyflaw Dashed Selection Box + 8 Handles + Center Crosshair
                                if (isSelected) {
                                    Canvas(modifier = Modifier.matchParentSize()) {
                                        drawRect(
                                            color = Color(0xFF90CAF9),
                                            style = Stroke(
                                                width = 1.5f,
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                                            )
                                        )
                                        val handlePts = listOf(
                                            Offset(0f, 0f), Offset(size.width / 2f, 0f), Offset(size.width, 0f),
                                            Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f),
                                            Offset(0f, size.height), Offset(size.width / 2f, size.height), Offset(size.width, size.height)
                                        )
                                        handlePts.forEach { pt ->
                                            drawCircle(Color.White, 3.5.dp.toPx(), pt)
                                        }
                                        drawCircle(Color(0xFF90CAF9), 4.dp.toPx(), Offset(size.width / 2f, size.height / 2f), style = Stroke(2f))
                                    }
                                }
                            }
                        }
                }
            }

            // 3. TIMELINE TOOLBAR STRIP (#, Full, Flag, < >, Layers, Undo/Redo)
            Surface(color = Color(0xFF0C0C0E), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { snapToGrid = !snapToGrid }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.GridOn, "Snap", tint = if (snapToGrid) RawColors.KeyflawBlue else RawColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                        Surface(
                            onClick = {
                                val modes = PreviewQualityMode.entries
                                val next = modes[(modes.indexOf(settings.previewQuality) + 1) % modes.size]
                                onUpdateSettings(settings.copy(previewQuality = next))
                            },
                            shape = RoundedCornerShape(6.dp),
                            color = RawColors.PillSurface
                        ) {
                            Text(
                                if (settings.previewQuality == PreviewQualityMode.LOW_END) "1/2" else "Full",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                fontSize = 11.sp,
                                color = Color.White
                            )
                        }
                        IconButton(onClick = { showAddMarkerDialog = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Bookmark, "Marker", tint = RawColors.TextSecondary, modifier = Modifier.size(16.dp))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { playheadMs = (playheadMs - settings.frameStepMs).coerceAtLeast(0L) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ChevronLeft, "Step Back", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { playheadMs = (playheadMs + settings.frameStepMs).coerceAtMost(project.durationMs) }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.ChevronRight, "Step Forward", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            enabled = undoStack.isNotEmpty(),
                            onClick = {
                                val prev = undoStack.removeAt(undoStack.lastIndex)
                                redoStack.add(project)
                                project = prev
                                onProjectChanged(prev)
                            },
                            modifier = Modifier.size(32.dp)
                        ) { Icon(Icons.AutoMirrored.Filled.Undo, "Undo", modifier = Modifier.size(17.dp)) }
                        IconButton(
                            enabled = redoStack.isNotEmpty(),
                            onClick = {
                                val next = redoStack.removeAt(redoStack.lastIndex)
                                undoStack.add(project)
                                project = next
                                onProjectChanged(next)
                            },
                            modifier = Modifier.size(32.dp)
                        ) { Icon(Icons.AutoMirrored.Filled.Redo, "Redo", modifier = Modifier.size(17.dp)) }
                    }
                }
            }

            // 4. KEYFLAW MULTI-TRACK TIMELINE OR ACTIVE INSPECTOR PANEL
            if (activeSheet == ActiveEditorSheet.NONE) {
                KeyflawTimelinePane(
                    project = project,
                    selectedLayerId = selectedLayerId,
                    playheadMs = playheadMs,
                    onScrub = { isPlaying = false; playheadMs = it },
                    onSelectLayer = { selectedLayerId = it },
                    onToggleLayerVisible = { id ->
                        commitProject(project.copy(layers = project.layers.map {
                            if (it.id == id) it.copy(isVisible = !it.isVisible) else it
                        }))
                    },
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxWidth()
                )
            } else {
                // Active Inline Inspector Panel (Move, Speed/Graph, Text, Edit/Depth/Roto, 3D Scene)
                Box(
                    modifier = Modifier
                        .weight(0.66f)
                        .fillMaxWidth()
                        .background(Color(0xFF0A0A0C))
                ) {
                    when (activeSheet) {
                        ActiveEditorSheet.MOVE_ATTRS -> {
                            MoveAttributesPanel(
                                layer = selectedLayer,
                                onUpdateLayer = ::updateSelectedLayer,
                                onClose = { activeSheet = ActiveEditorSheet.NONE }
                            )
                        }
                        ActiveEditorSheet.SPEED_GRAPH -> {
                            SpeedGraphPanel(
                                layer = selectedLayer,
                                playheadMs = playheadMs,
                                onUpdateLayer = ::updateSelectedLayer,
                                onAddKeyframe = {
                                    if (selectedLayer != null) {
                                        val kf = Keyframe("kf_${System.currentTimeMillis()}", playheadMs, selectedLayer.transform.x, InterpolationType.BEZIER, BezierHandles.EASE_IN_OUT)
                                        val existing = selectedLayer.animationLanes.firstOrNull { it.propertyKey == "transform.x" }
                                        val nextLanes = if (existing == null) {
                                            selectedLayer.animationLanes + AnimationLane("transform.x", "Position X", listOf(kf))
                                        } else {
                                            selectedLayer.animationLanes.map { l ->
                                                if (l.propertyKey == "transform.x") l.copy(keyframes = l.keyframes.filterNot { it.timeMs == playheadMs } + kf) else l
                                            }
                                        }
                                        updateSelectedLayer { it.copy(animationLanes = nextLanes) }
                                        statusBanner = "Keyframe added at ${formatClock(playheadMs)}"
                                    }
                                },
                                onClose = { activeSheet = ActiveEditorSheet.NONE }
                            )
                        }
                        ActiveEditorSheet.TEXT_PANEL -> {
                            TextInspectorPanel(
                                layer = selectedLayer,
                                onUpdateLayer = ::updateSelectedLayer,
                                onClose = { activeSheet = ActiveEditorSheet.NONE }
                            )
                        }
                        ActiveEditorSheet.EDIT_LAYER -> {
                            EditLayerStyleAndDepthRotoPanel(
                                layer = selectedLayer,
                                depthBitmap = depthPreviewBitmap,
                                rotoBitmap = rotoMatteBitmap,
                                rotoStrokes = rotoStrokes,
                                onGenerateDepth = {
                                    scope.launch {
                                        val src = selectedLayer?.let { mediaBitmaps[it.id] }
                                            ?: Bitmap.createBitmap(256, 256, Bitmap.Config.ARGB_8888).apply {
                                                val c = android.graphics.Canvas(this)
                                                c.drawColor(AndroidColor.rgb(28, 36, 56))
                                                val p = android.graphics.Paint().apply { color = AndroidColor.rgb(230, 240, 255) }
                                                c.drawCircle(128f, 120f, 62f, p)
                                            }
                                        val res = DepthEstimator.estimateDepth(src, modelFile = null, lowMemoryMode = true)
                                        depthPreviewBitmap = res.depthBitmap
                                        statusBanner = "Depth Map generated (${res.elapsedMs}ms)"
                                    }
                                },
                                onAddRotoStroke = { stroke ->
                                    rotoStrokes += stroke
                                    scope.launch {
                                        rotoMatteBitmap = RotoMaskEngine.buildRotoMatte(256, 256, rotoStrokes.toList(), showMatteOverlay = true)
                                    }
                                },
                                onClearRoto = { rotoStrokes.clear(); rotoMatteBitmap = null },
                                onUpdateLayer = ::updateSelectedLayer,
                                onClose = { activeSheet = ActiveEditorSheet.NONE }
                            )
                        }
                        ActiveEditorSheet.SCENE_3D -> {
                            Scene3DPanel(
                                project = project,
                                onUpdateProject = ::commitProject,
                                onClose = { activeSheet = ActiveEditorSheet.NONE }
                            )
                        }
                        else -> {}
                    }
                }
            }

            statusBanner?.let { msg ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RawColors.PillSurface)
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(msg, fontSize = 11.sp, color = RawColors.AccentCyan, modifier = Modifier.weight(1f))
                    Text("OK", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.clickable { statusBanner = null })
                }
            }

            // 5. LAYER TRANSPORT + CONTEXTUAL BOTTOM ACTION BAR
            if (selectedLayer != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A0A0D))
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { playheadMs = selectedLayer.startTimeMs }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.SkipPrevious, "Layer start", tint = RawColors.TextSecondary)
                    }
                    IconButton(onClick = { isPlaying = !isPlaying }, modifier = Modifier.size(36.dp)) {
                        Icon(if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow, "Play/Pause", tint = Color.White)
                    }
                    IconButton(onClick = { playheadMs = selectedLayer.endTimeMs }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Default.SkipNext, "Layer end", tint = RawColors.TextSecondary)
                    }
                    IconButton(
                        onClick = {
                            val kf = Keyframe("kf_${System.currentTimeMillis()}", playheadMs, selectedLayer.transform.x, InterpolationType.BEZIER, BezierHandles.EASE_IN_OUT)
                            val existing = selectedLayer.animationLanes.firstOrNull { it.propertyKey == "transform.x" }
                            val nextLanes = if (existing == null) {
                                selectedLayer.animationLanes + AnimationLane("transform.x", "Position X", listOf(kf))
                            } else {
                                selectedLayer.animationLanes.map { l ->
                                    if (l.propertyKey == "transform.x") l.copy(keyframes = l.keyframes.filterNot { it.timeMs == playheadMs } + kf) else l
                                }
                            }
                            updateSelectedLayer { it.copy(animationLanes = nextLanes) }
                            statusBanner = "Recorded keyframe at ${formatClock(playheadMs)}"
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.FiberManualRecord, "Record Keyframe", tint = RawColors.DangerRed, modifier = Modifier.size(18.dp))
                    }
                }

                // Selected Layer Dock: Edit | Move | Effects | Blending | Speed
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A0A0D))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val isText = selectedLayer.type == LayerType.TEXT || selectedLayer.type == LayerType.TEXT_3D
                    DockActionItem(
                        icon = Icons.Default.Edit,
                        label = "Edit",
                        selected = activeSheet == (if (isText) ActiveEditorSheet.TEXT_PANEL else ActiveEditorSheet.EDIT_LAYER),
                        onClick = {
                            activeSheet = if (isText) ActiveEditorSheet.TEXT_PANEL else ActiveEditorSheet.EDIT_LAYER
                        }
                    )
                    DockActionItem(
                        icon = Icons.Default.OpenWith,
                        label = "Move",
                        selected = activeSheet == ActiveEditorSheet.MOVE_ATTRS,
                        onClick = { activeSheet = ActiveEditorSheet.MOVE_ATTRS }
                    )
                    DockActionItem(
                        icon = Icons.Default.AutoFixHigh,
                        label = "Effects",
                        selected = activeSheet == ActiveEditorSheet.EFFECTS_BROWSER,
                        onClick = { activeSheet = ActiveEditorSheet.EFFECTS_BROWSER }
                    )
                    DockActionItem(
                        icon = Icons.Default.Layers,
                        label = "Blending",
                        selected = activeSheet == ActiveEditorSheet.BLENDING_PICKER,
                        onClick = { activeSheet = ActiveEditorSheet.BLENDING_PICKER }
                    )
                    DockActionItem(
                        icon = Icons.Default.Speed,
                        label = "Speed",
                        selected = activeSheet == ActiveEditorSheet.SPEED_GRAPH,
                        onClick = { activeSheet = ActiveEditorSheet.SPEED_GRAPH }
                    )
                }
            } else {
                // Root Creation Dock (Exact 7 Keyflaw items: Media, 3D, Text, Solid, Adjustment, Null, Shape)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A0A0D))
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DockActionItem(Icons.Default.PermMedia, "Media", false) {
                        activeSheet = ActiveEditorSheet.ADD_MEDIA
                    }
                    DockActionItem(Icons.Default.ViewInAr, "3D", false) {
                        val l = Layer("l_${UUID.randomUUID().toString().take(6)}", "3D Text", LayerType.TEXT_3D, startTimeMs = playheadMs, endTimeMs = project.durationMs, is3DEnabled = true, textSpec = TextSpec("3D Layer"))
                        commitProject(project.copy(layers = project.layers + l))
                        selectedLayerId = l.id
                    }
                    DockActionItem(Icons.Default.TextFields, "Text", false) {
                        val l = Layer("l_${UUID.randomUUID().toString().take(6)}", "Keyflaw Text", LayerType.TEXT, startTimeMs = playheadMs, endTimeMs = project.durationMs, textSpec = TextSpec("Raw Edit Text"))
                        commitProject(project.copy(layers = project.layers + l))
                        selectedLayerId = l.id
                        activeSheet = ActiveEditorSheet.TEXT_PANEL
                    }
                    DockActionItem(Icons.Default.Square, "Solid", false) {
                        val l = Layer("l_${UUID.randomUUID().toString().take(6)}", "Solid", LayerType.VECTOR_SHAPE, startTimeMs = playheadMs, endTimeMs = project.durationMs)
                        commitProject(project.copy(layers = project.layers + l))
                        selectedLayerId = l.id
                    }
                    DockActionItem(Icons.Default.Tune, "Adjustment", false) {
                        val l = Layer("l_${UUID.randomUUID().toString().take(6)}", "Adjustment", LayerType.ADJUSTMENT, startTimeMs = playheadMs, endTimeMs = project.durationMs)
                        commitProject(project.copy(layers = project.layers + l))
                        selectedLayerId = l.id
                        activeSheet = ActiveEditorSheet.EFFECTS_BROWSER
                    }
                    DockActionItem(Icons.Default.CenterFocusStrong, "Null", false) {
                        val l = Layer("l_${UUID.randomUUID().toString().take(6)}", "Null Object 1", LayerType.NULL_OBJECT, startTimeMs = playheadMs, endTimeMs = project.durationMs)
                        commitProject(project.copy(layers = project.layers + l))
                        selectedLayerId = l.id
                    }
                    DockActionItem(Icons.Default.Brush, "Shape", false) {
                        val l = Layer("l_${UUID.randomUUID().toString().take(6)}", "Vector Shape", LayerType.VECTOR_SHAPE, startTimeMs = playheadMs, endTimeMs = project.durationMs)
                        commitProject(project.copy(layers = project.layers + l))
                        selectedLayerId = l.id
                    }
                }
            }
        }
    }

    // FULL-HEIGHT SHEETS FOR ADD MEDIA, EFFECTS BROWSER, AND BLENDING PICKER
    if (activeSheet == ActiveEditorSheet.ADD_MEDIA) {
        AddMediaBottomSheet(
            addAllAtOnce = addAllAtOnce,
            onToggleAddAllAtOnce = { addAllAtOnce = it },
            onChoosePhotos = {
                pendingMediaType = LayerType.IMAGE
                mediaPickerLauncher.launch(arrayOf("image/*"))
            },
            onChooseVideos = {
                pendingMediaType = LayerType.VIDEO
                mediaPickerLauncher.launch(arrayOf("video/*"))
            },
            onChooseAudio = {
                pendingMediaType = LayerType.AUDIO
                mediaPickerLauncher.launch(arrayOf("audio/*"))
            },
            onDismiss = { activeSheet = ActiveEditorSheet.NONE }
        )
    }

    if (activeSheet == ActiveEditorSheet.EFFECTS_BROWSER && selectedLayer != null) {
        VisualEffectsBrowserSheet(
            layer = selectedLayer,
            suites = suites,
            presets = presets,
            clipboardEffects = clipboardEffects,
            pluginRepository = pluginRepository,
            onUpdateLayer = ::updateSelectedLayer,
            onCopyEffects = {
                pluginRepository.copyEffectsToClipboard(selectedLayer.effects)
                statusBanner = "Copied ${selectedLayer.effects.size} effect(s)"
            },
            onSavePreset = {
                if (selectedLayer.effects.isNotEmpty()) {
                    pluginRepository.savePreset(
                        EffectPreset(
                            id = "pre_${UUID.randomUUID().toString().take(6)}",
                            name = "${selectedLayer.name} Preset",
                            effects = selectedLayer.effects,
                            createdAtMs = System.currentTimeMillis()
                        )
                    )
                    statusBanner = "Saved preset to library"
                }
            },
            onOpenPluginCustomizer = onOpenPluginCustomizer,
            onOpenPluginsHub = onOpenPluginsHub,
            onDismiss = { activeSheet = ActiveEditorSheet.NONE }
        )
    }

    if (activeSheet == ActiveEditorSheet.BLENDING_PICKER && selectedLayer != null) {
        VisualBlendingPickerSheet(
            selectedMode = selectedLayer.blendMode,
            onSelectMode = { mode ->
                updateSelectedLayer { it.copy(blendMode = mode) }
            },
            onDismiss = { activeSheet = ActiveEditorSheet.NONE }
        )
    }

    if (showAddMarkerDialog) {
        var mName by remember { mutableStateOf("Beat") }
        AlertDialog(
            onDismissRequest = { showAddMarkerDialog = false },
            containerColor = RawColors.SurfaceCard,
            title = { Text("Add Marker at ${formatClock(playheadMs)}") },
            text = { OutlinedTextField(value = mName, onValueChange = { mName = it }, label = { Text("Marker Name") }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    val m = BookmarkMarker("m_${System.currentTimeMillis()}", playheadMs, mName.ifBlank { "Marker" })
                    commitProject(project.copy(markers = project.markers + m))
                    showAddMarkerDialog = false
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
private fun DockActionItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) RawColors.KeyflawBlue else Color.White,
            modifier = Modifier.size(20.dp)
        )
        Text(
            label,
            fontSize = 10.sp,
            color = if (selected) RawColors.KeyflawBlue else RawColors.TextSecondary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun KeyflawTimelinePane(
    project: RawProject,
    selectedLayerId: String?,
    playheadMs: Long,
    onScrub: (Long) -> Unit,
    onSelectLayer: (String) -> Unit,
    onToggleLayerVisible: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val totalMs = project.durationMs.coerceAtLeast(2000L)
    val secTicks = (totalMs / 1000L).toInt().coerceIn(2, 60)

    Column(modifier = modifier.background(Color(0xFF060608))) {
        // Time Ruler + Blue Timecode Pill
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Color(0xFF0C0C10))
                .pointerInput(totalMs) {
                    detectHorizontalDragGestures { change, dragAmount ->
                        change.consume()
                        val deltaMs = (dragAmount / size.width.coerceAtLeast(1)) * totalMs
                        onScrub((playheadMs + deltaMs.toLong()).coerceIn(0L, totalMs))
                    }
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 52.dp, end = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (s in 0..minOf(secTicks, 8)) {
                    Text("${s}s", fontSize = 10.sp, color = RawColors.TextSecondary)
                }
            }
            val frac = (playheadMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = RawColors.KeyflawBlue,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = (52f + frac * 220f).dp)
            ) {
                Text(
                    formatClock(playheadMs),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        // Layer Bars with Keyframe Diamonds
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(project.layers, key = { it.id }) { layer ->
                val isSelected = layer.id == selectedLayerId
                val barColor = when (layer.type) {
                    LayerType.NULL_OBJECT -> RawColors.TrackRed
                    LayerType.ADJUSTMENT -> RawColors.TrackOlive
                    LayerType.CAMERA_3D, LayerType.LIGHT_3D, LayerType.SCENE_3D -> RawColors.TrackPurple
                    LayerType.DEPTH_MAP, LayerType.ROTO_MASK -> RawColors.TrackTeal
                    else -> RawColors.TrackBlue
                }
                val startFrac = (layer.startTimeMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 0.9f)
                val widthFrac = ((layer.endTimeMs - layer.startTimeMs).toFloat() / totalMs.toFloat()).coerceIn(0.1f, 1f - startFrac)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(34.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Track Visibility / Icon Column
                    Row(
                        modifier = Modifier.width(44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            if (layer.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            "Toggle visibility",
                            tint = if (layer.isVisible) RawColors.TextSecondary else Color.DarkGray,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { onToggleLayerVisible(layer.id) }
                        )
                    }

                    // Layer Bar Track
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(startFrac + widthFrac)
                                .padding(start = (startFrac * 240f).dp)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(8.dp))
                                .background(barColor)
                                .then(
                                    if (isSelected) Modifier.border(1.5.dp, Color.White, RoundedCornerShape(8.dp))
                                    else Modifier
                                )
                                .clickable { onSelectLayer(layer.id) }
                                .padding(horizontal = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    layer.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val kfCount = layer.animationLanes.sumOf { it.keyframes.size }
                                if (kfCount > 0) {
                                    Text("◇$kfCount", fontSize = 10.sp, color = Color.White.copy(alpha = 0.9f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MoveAttributesPanel(
    layer: Layer?,
    onUpdateLayer: ((Layer) -> Layer) -> Unit,
    onClose: () -> Unit
) {
    if (layer == null) return
    var subTab by remember { mutableIntStateOf(0) } // 0 = Attributes, 1 = Anchor & Align

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Attributes",
                    fontWeight = if (subTab == 0) FontWeight.Bold else FontWeight.Normal,
                    color = if (subTab == 0) Color.White else RawColors.TextSecondary,
                    modifier = Modifier.clickable { subTab = 0 }
                )
                Text(
                    "Anchor & Align",
                    fontWeight = if (subTab == 1) FontWeight.Bold else FontWeight.Normal,
                    color = if (subTab == 1) Color.White else RawColors.TextSecondary,
                    modifier = Modifier.clickable { subTab = 1 }
                )
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) {
                Icon(Icons.Default.Close, "Close", tint = RawColors.TextSecondary)
            }
        }

        if (subTab == 0) {
            RulerScrubber("Position X", layer.transform.x, -400f..400f, { v -> onUpdateLayer { it.copy(transform = it.transform.copy(x = v)) } })
            RulerScrubber("Position Y", layer.transform.y, -400f..400f, { v -> onUpdateLayer { it.copy(transform = it.transform.copy(y = v)) } })
            RulerScrubber("Scale (%)", layer.transform.scaleX * 100f, 10f..300f, { v -> val s = v / 100f; onUpdateLayer { it.copy(transform = it.transform.copy(scaleX = s, scaleY = s)) } }, suffix = "%")
            RulerScrubber("Rotation", layer.transform.rotationZ, -360f..360f, { v -> onUpdateLayer { it.copy(transform = it.transform.copy(rotationZ = v)) } }, suffix = "°")
            RulerScrubber("Opacity (%)", layer.transform.opacity * 100f, 0f..100f, { v -> onUpdateLayer { it.copy(transform = it.transform.copy(opacity = v / 100f)) } }, suffix = "%")
        } else {
            Text("Preset Anchor", style = MaterialTheme.typography.labelMedium, color = RawColors.TextSecondary)
            val rows = AnchorPreset.entries.chunked(3)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                rows.forEach { rowPresets ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        rowPresets.forEach { ap ->
                            val sel = layer.transform.anchorPreset == ap
                            Surface(
                                onClick = { onUpdateLayer { it.copy(transform = it.transform.copy(anchorPreset = ap)) } },
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) RawColors.KeyflawBlue else RawColors.PillSurface,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    ap.label,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = TextAlign.Center,
                                    fontSize = 11.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
            OutlinedButton(
                onClick = { onUpdateLayer { it.copy(transform = it.transform.copy(x = 0f, y = 0f)) } },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Center to Canvas (0, 0)")
            }
        }
    }
}

@Composable
private fun SpeedGraphPanel(
    layer: Layer?,
    playheadMs: Long,
    onUpdateLayer: ((Layer) -> Layer) -> Unit,
    onAddKeyframe: () -> Unit,
    onClose: () -> Unit
) {
    if (layer == null) return
    var subTab by remember { mutableIntStateOf(0) } // Ease | Value | Speed | Position
    var handles by remember(layer.id) {
        mutableStateOf(layer.animationLanes.firstOrNull()?.keyframes?.firstOrNull()?.bezier ?: BezierHandles.EASE_IN_OUT)
    }
    val presets = listOf(
        BezierHandles.LINEAR,
        BezierHandles.EASE_IN,
        BezierHandles.EASE_OUT,
        BezierHandles.EASE_IN_OUT,
        BezierHandles.OVERSHOOT,
        BezierHandles.SNAP
    )

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                listOf("Ease", "Value", "Speed", "Position").forEachIndexed { i, lbl ->
                    Text(
                        lbl,
                        fontSize = 13.sp,
                        fontWeight = if (subTab == i) FontWeight.Bold else FontWeight.Normal,
                        color = if (subTab == i) Color.White else RawColors.TextSecondary,
                        modifier = Modifier.clickable { subTab = i }
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Close, "Close", tint = RawColors.TextSecondary) }
        }

        if (subTab == 2) {
            RulerScrubber("Speed (%)", layer.speedMultiplier * 100f, 25f..400f, { v ->
                onUpdateLayer { it.copy(speedMultiplier = v / 100f) }
            }, suffix = "%")
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    BezierCurveEditor(
                        handles = handles,
                        onChange = { next ->
                            handles = next
                            onUpdateLayer { l ->
                                l.copy(animationLanes = l.animationLanes.map { lane ->
                                    lane.copy(keyframes = lane.keyframes.map { it.copy(bezier = next) })
                                })
                            }
                        }
                    )
                }
                // Keyflaw's right-hand column of visual curve preset thumbnails
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.forEach { preset ->
                        CurvePresetThumbnail(
                            handles = preset,
                            selected = handles == preset,
                            onClick = {
                                handles = preset
                                onUpdateLayer { l ->
                                    l.copy(animationLanes = l.animationLanes.map { lane ->
                                        lane.copy(keyframes = lane.keyframes.map { it.copy(bezier = preset) })
                                    })
                                }
                            }
                        )
                    }
                }
            }
            Button(
                onClick = onAddKeyframe,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RawColors.KeyflawBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add Keyframe @ ${formatClock(playheadMs)}")
            }
        }
    }
}

@Composable
private fun TextInspectorPanel(
    layer: Layer?,
    onUpdateLayer: ((Layer) -> Layer) -> Unit,
    onClose: () -> Unit
) {
    if (layer == null) return
    val spec = layer.textSpec ?: TextSpec()
    var subTab by remember { mutableIntStateOf(0) } // Text | Style | Layout | Animator

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                listOf("Text", "Style", "Layout", "Animator").forEachIndexed { idx, lbl ->
                    Text(
                        lbl,
                        fontSize = 13.sp,
                        fontWeight = if (subTab == idx) FontWeight.Bold else FontWeight.Normal,
                        color = if (subTab == idx) Color.White else RawColors.TextSecondary,
                        modifier = Modifier.clickable { subTab = idx }
                    )
                }
            }
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Close, "Close", tint = RawColors.TextSecondary) }
        }

        when (subTab) {
            0 -> {
                OutlinedTextField(
                    value = spec.text,
                    onValueChange = { t -> onUpdateLayer { it.copy(textSpec = spec.copy(text = t)) } },
                    label = { Text("Text Content") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Light", "Regular", "Medium", "SemiBold").forEach { w ->
                        Surface(
                            onClick = { onUpdateLayer { it.copy(textSpec = spec.copy(fontFamily = w)) } },
                            shape = RoundedCornerShape(10.dp),
                            color = if (spec.fontFamily == w) RawColors.KeyflawBlue else RawColors.PillSurface
                        ) {
                            Text(w, modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
                RulerScrubber("Size", spec.fontSizeSp, 12f..140f, { s ->
                    onUpdateLayer { it.copy(textSpec = spec.copy(fontSizeSp = s)) }
                })
            }
            1 -> {
                Text("Text Color", style = MaterialTheme.typography.labelMedium, color = RawColors.TextSecondary)
                ColorWheelPicker(spec.colorHex, { hex -> onUpdateLayer { it.copy(textSpec = spec.copy(colorHex = hex)) } })
            }
            2 -> {
                RulerScrubber("Spacing", spec.letterSpacing, -5f..25f, { sp ->
                    onUpdateLayer { it.copy(textSpec = spec.copy(letterSpacing = sp)) }
                })
                RulerScrubber("Line", spec.lineHeightMultiplier, 0.8f..2.5f, { lh ->
                    onUpdateLayer { it.copy(textSpec = spec.copy(lineHeightMultiplier = lh)) }
                }, decimals = 1)
            }
            3 -> {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Per-Character 3D Animator", color = Color.White)
                    Switch(checked = spec.perChar3D, onCheckedChange = { on -> onUpdateLayer { it.copy(textSpec = spec.copy(perChar3D = on)) } })
                }
            }
        }
    }
}

@Composable
private fun EditLayerStyleAndDepthRotoPanel(
    layer: Layer?,
    depthBitmap: Bitmap?,
    rotoBitmap: Bitmap?,
    rotoStrokes: List<RotoStroke>,
    onGenerateDepth: () -> Unit,
    onAddRotoStroke: (RotoStroke) -> Unit,
    onClearRoto: () -> Unit,
    onUpdateLayer: ((Layer) -> Layer) -> Unit,
    onClose: () -> Unit
) {
    if (layer == null) return
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Edit • ${layer.name}", fontWeight = FontWeight.Bold, color = Color.White)
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Close, "Close", tint = RawColors.TextSecondary) }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = onGenerateDepth, shape = RoundedCornerShape(999.dp), colors = ButtonDefaults.buttonColors(containerColor = RawColors.KeyflawBlue)) {
                Text("AI Depth Map")
            }
            OutlinedButton(onClick = onClearRoto, shape = RoundedCornerShape(999.dp)) {
                Text("Clear Roto (${rotoStrokes.size})")
            }
        }

        Text("Roto Brush Canvas (Paint matte directly)", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RawColors.SurfaceCard)
                .pointerInput(Unit) {
                    val pts = mutableListOf<Pair<Float, Float>>()
                    detectDragGestures(
                        onDragStart = { off -> pts.clear(); pts += (off.x / size.width) to (off.y / size.height) },
                        onDrag = { c, _ -> c.consume(); pts += (c.position.x / size.width) to (c.position.y / size.height) },
                        onDragEnd = { onAddRotoStroke(RotoStroke(pts.toList(), radiusPx = 22f)) }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            rotoBitmap?.let { Image(bitmap = it.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize()) }
                ?: Text("Drag to paint Roto Brush matte", fontSize = 12.sp, color = RawColors.TextSecondary)
        }

        depthBitmap?.let { bmp ->
            Text("Generated Depth Map", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
            Image(bitmap = bmp.asImageBitmap(), contentDescription = null, modifier = Modifier.size(110.dp).clip(RoundedCornerShape(10.dp)))
        }

        RulerScrubber("Audio Gain", layer.volumePercent, 0f..200f, { v ->
            onUpdateLayer { it.copy(volumePercent = v) }
        }, suffix = "%")
    }
}

@Composable
private fun Scene3DPanel(
    project: RawProject,
    onUpdateProject: (RawProject) -> Unit,
    onClose: () -> Unit
) {
    val s3 = project.scene3DSettings
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("3D Scene Environment", fontWeight = FontWeight.Bold, color = Color.White)
            IconButton(onClick = onClose, modifier = Modifier.size(28.dp)) { Icon(Icons.Default.Close, "Close", tint = RawColors.TextSecondary) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("3D Floor Grid", color = Color.White)
            Switch(checked = s3.floorEnabled, onCheckedChange = { onUpdateProject(project.copy(scene3DSettings = s3.copy(floorEnabled = it))) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("3D Fog", color = Color.White)
            Switch(checked = s3.fogEnabled, onCheckedChange = { onUpdateProject(project.copy(scene3DSettings = s3.copy(fogEnabled = it))) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Scene Bloom", color = Color.White)
            Switch(checked = s3.bloomEnabled, onCheckedChange = { onUpdateProject(project.copy(scene3DSettings = s3.copy(bloomEnabled = it))) })
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Lens Flare", color = Color.White)
            Switch(checked = s3.lensFlareEnabled, onCheckedChange = { onUpdateProject(project.copy(scene3DSettings = s3.copy(lensFlareEnabled = it))) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMediaBottomSheet(
    addAllAtOnce: Boolean,
    onToggleAddAllAtOnce: (Boolean) -> Unit,
    onChoosePhotos: () -> Unit,
    onChooseVideos: () -> Unit,
    onChooseAudio: () -> Unit,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableIntStateOf(0) } // Photos | Videos | Audio
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF0E0E10)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Add Media", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close", tint = Color.White) }
            }

            // Photos | Videos | Audio pill tabs
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Photos", "Videos", "Audio").forEachIndexed { idx, lbl ->
                    val sel = tab == idx
                    Surface(
                        onClick = { tab = idx },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) RawColors.KeyflawBlue else RawColors.PillSurface
                    ) {
                        Text(lbl, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), fontWeight = FontWeight.Bold, color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            if (tab < 2) {
                Text("When adding several files", fontSize = 12.sp, color = RawColors.TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        onClick = { onToggleAddAllAtOnce(false) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (!addAllAtOnce) RawColors.KeyflawBlue.copy(alpha = 0.25f) else RawColors.PillSurface,
                        border = if (!addAllAtOnce) BorderStroke(1.5.dp, RawColors.KeyflawBlue) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("One after another", modifier = Modifier.padding(14.dp), textAlign = TextAlign.Center, color = Color.White, fontSize = 13.sp)
                    }
                    Surface(
                        onClick = { onToggleAddAllAtOnce(true) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (addAllAtOnce) RawColors.KeyflawBlue.copy(alpha = 0.25f) else RawColors.PillSurface,
                        border = if (addAllAtOnce) BorderStroke(1.5.dp, RawColors.KeyflawBlue) else null,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("All at once", modifier = Modifier.padding(14.dp), textAlign = TextAlign.Center, color = Color.White, fontSize = 13.sp)
                    }
                }
            }

            Text(
                "Media is opened using Android's system picker—Raw Edit never demands broad gallery access.",
                fontSize = 12.sp,
                color = RawColors.TextSecondary
            )

            Button(
                onClick = {
                    when (tab) {
                        0 -> onChoosePhotos()
                        1 -> onChooseVideos()
                        else -> onChooseAudio()
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RawColors.KeyflawBlue),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Choose from device", fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisualEffectsBrowserSheet(
    layer: Layer,
    suites: List<PluginSuite>,
    presets: List<EffectPreset>,
    clipboardEffects: List<AppliedEffect>,
    pluginRepository: PluginRepository,
    onUpdateLayer: ((Layer) -> Layer) -> Unit,
    onCopyEffects: () -> Unit,
    onSavePreset: () -> Unit,
    onOpenPluginCustomizer: (String) -> Unit,
    onOpenPluginsHub: () -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF0B0B0D)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(580.dp)
                .padding(horizontal = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Effects", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onCopyEffects) { Icon(Icons.Default.ContentCopy, "Copy FX", tint = Color.White, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = {
                        if (clipboardEffects.isNotEmpty()) {
                            onUpdateLayer { it.copy(effects = it.effects + clipboardEffects.map { e -> e.copy(instanceId = "fx_${UUID.randomUUID().toString().take(6)}") }) }
                        }
                    }) { Icon(Icons.Default.ContentPaste, "Paste FX", tint = Color.White, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onSavePreset) { Icon(Icons.Default.Save, "Save Preset", tint = Color.White, modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close", tint = Color.White) }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search effects or plugins...", color = RawColors.TextSecondary) },
                leadingIcon = { Icon(Icons.Default.Search, null, tint = RawColors.TextSecondary) },
                singleLine = true,
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.fillMaxWidth()
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FullEffectCatalog.categories) { cat ->
                    val sel = selectedCategory == cat
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = RoundedCornerShape(999.dp),
                        color = if (sel) Color.White else RawColors.PillSurface
                    ) {
                        Text(
                            cat,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (sel) Color.Black else Color.White
                        )
                    }
                }
            }

            // Active Effects on this layer (including custom plugins with customized UI!)
            if (layer.effects.isNotEmpty()) {
                Text("Active on ${layer.name} (${layer.effects.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RawColors.KeyflawBlue)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(layer.effects, key = { it.instanceId }) { fx ->
                        Surface(shape = RoundedCornerShape(999.dp), color = RawColors.PillSelected) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(fx.displayName, fontSize = 11.sp, color = Color.White)
                                Icon(
                                    Icons.Default.Close,
                                    "Remove",
                                    tint = RawColors.DangerRed,
                                    modifier = Modifier.size(14.dp).clickable {
                                        onUpdateLayer { l -> l.copy(effects = l.effects.filterNot { it.instanceId == fx.instanceId }) }
                                    }
                                )
                            }
                        }
                    }
                }
                // Render customized UI cards for any attached plugin effects
                layer.effects.filter { it.suiteId != null }.take(1).forEach { applied ->
                    val suite = suites.firstOrNull { it.id == applied.suiteId }
                    val def = suite?.effects?.firstOrNull { it.id == applied.effectId }
                    if (suite != null && def != null) {
                        DynamicPluginParameterCard(
                            suite = suite,
                            effect = def,
                            applied = applied,
                            uiConfig = pluginRepository.getUiConfig(suite),
                            hasAttachedApiKey = pluginRepository.apiKeyVault.hasAnyKey(suite.id),
                            onUpdateApplied = { next ->
                                onUpdateLayer { l -> l.copy(effects = l.effects.map { if (it.instanceId == next.instanceId) next else it }) }
                            },
                            onOpenCustomizer = { onOpenPluginCustomizer(suite.id) },
                            onOpenApiKeyVault = onOpenPluginsHub
                        )
                    }
                }
            }

            // 3-Column Visual Thumbnail Effects Grid (matching Keyflaw 00:40-00:56)
            if (selectedCategory == "Plugins") {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                    items(suites.filter { it.enabled }) { suite ->
                        suite.effects.forEach { eff ->
                            Surface(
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
                                    onUpdateLayer { it.copy(effects = it.effects + applied) }
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = RawColors.SurfaceCard,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    val thumb = remember { VisualThumbnailFactory.getEffectPreview("chromatic") }
                                    Image(bitmap = thumb.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(64.dp, 50.dp).clip(RoundedCornerShape(10.dp)))
                                    Column(Modifier.weight(1f)) {
                                        Text(eff.name, fontWeight = FontWeight.Bold, color = Color.White)
                                        Text("${suite.name} • ${suite.sourceFormat}", fontSize = 11.sp, color = RawColors.TextSecondary)
                                    }
                                    Text("+ Add", fontWeight = FontWeight.Bold, color = RawColors.KeyflawBlue, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            } else {
                val filtered = FullEffectCatalog.allEffects.filter { item ->
                    (selectedCategory == "All" || item.category == selectedCategory) &&
                        (query.isBlank() || item.name.contains(query, ignoreCase = true))
                }
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val bmp = remember(item.previewStyle) { VisualThumbnailFactory.getEffectPreview(item.previewStyle) }
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val applied = AppliedEffect(
                                        instanceId = "fx_${UUID.randomUUID().toString().take(6)}",
                                        effectId = item.id,
                                        displayName = item.name,
                                        parameterValues = item.parameters.associate { it.key to it.defaultValue }
                                    )
                                    onUpdateLayer { it.copy(effects = it.effects + applied) }
                                },
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = item.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            )
                            Text(
                                item.name,
                                fontSize = 11.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VisualBlendingPickerSheet(
    selectedMode: BlendMode,
    onSelectMode: (BlendMode) -> Unit,
    onDismiss: () -> Unit
) {
    val groups = listOf(
        "Normal" to listOf(BlendMode.NORMAL),
        "Darken" to listOf(BlendMode.MULTIPLY),
        "Lighten" to listOf(BlendMode.ADD, BlendMode.SCREEN),
        "Contrast" to listOf(BlendMode.OVERLAY, BlendMode.SOFT_LIGHT, BlendMode.HARD_LIGHT),
        "Difference" to listOf(BlendMode.DIFFERENCE)
    )

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = Color(0xFF0E0E11)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Blending", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.White)
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, "Close", tint = Color.White) }
            }

            groups.forEach { (groupName, modes) ->
                Surface(shape = RoundedCornerShape(14.dp), color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(groupName, fontWeight = FontWeight.SemiBold, color = RawColors.KeyflawBlue, fontSize = 13.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            modes.forEach { mode ->
                                val sel = mode == selectedMode
                                val bmp = remember(mode) { VisualThumbnailFactory.getBlendPreview(mode) }
                                Column(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onSelectMode(mode) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = mode.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(64.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .then(if (sel) Modifier.border(2.dp, RawColors.KeyflawBlue, RoundedCornerShape(10.dp)) else Modifier)
                                    )
                                    Text(
                                        mode.label,
                                        fontSize = 11.sp,
                                        color = if (sel) RawColors.KeyflawBlue else Color.White,
                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

private fun buildPreviewColorFilter(effects: List<AppliedEffect>): ColorFilter? {
    if (effects.isEmpty()) return null
    val matrix = ColorMatrix()
    var modified = false
    for (fx in effects) {
        if (!fx.enabled) continue
        when (fx.effectId) {
            "builtin_invert" -> {
                matrix.set(
                    ColorMatrix(
                        floatArrayOf(
                            -1f, 0f, 0f, 0f, 255f,
                            0f, -1f, 0f, 0f, 255f,
                            0f, 0f, -1f, 0f, 255f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                modified = true
            }
            "builtin_hsl", "builtin_threshold", "builtin_posterize" -> {
                val amt = fx.parameterValues["uAmount"] ?: 0.5f
                matrix.setToSaturation((1.5f - amt).coerceIn(0f, 2f))
                modified = true
            }
            "builtin_color_grade", "builtin_gamma" -> {
                val exp = fx.parameterValues["uExposure"] ?: fx.parameterValues["uAmount"] ?: 0.5f
                val scale = 0.6f + exp * 0.9f
                matrix.setToScale(scale, scale, scale, 1f)
                modified = true
            }
        }
    }
    return if (modified) ColorFilter.colorMatrix(matrix) else null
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

private fun formatClock(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val millis = (ms % 1000L) / 10L
    return String.format(Locale.US, "%02d:%02d:%02d", mins, secs, millis)
}

package com.rawedit.app.ui.screens.export

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.export.DeviceCapabilityProfiler
import com.rawedit.core.export.DeviceTier
import com.rawedit.core.export.ExportOutcome
import com.rawedit.core.export.ExportProgress
import com.rawedit.core.export.ExportRequest
import com.rawedit.core.export.ExportResolutionPreset
import com.rawedit.core.export.ExportVideoCodec
import com.rawedit.core.export.LowEndExportEngine
import com.rawedit.core.model.LastExportSummary
import com.rawedit.core.model.RawProject
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExportSheet(
    project: RawProject,
    defaultSafeMode: Boolean,
    onExportFinished: (LastExportSummary) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profile = remember(project.id) {
        DeviceCapabilityProfiler.profile(context, project.width, project.height, project.fps)
    }

    var resPreset by remember {
        mutableStateOf(
            when (profile.tier) {
                DeviceTier.LOW_END -> ExportResolutionPreset.HD_720P
                DeviceTier.MID_RANGE -> ExportResolutionPreset.FHD_1080P
                DeviceTier.HIGH_END -> ExportResolutionPreset.FHD_1080P
            }
        )
    }
    var selectedFps by remember { mutableIntStateOf(profile.recommendedFps) }
    var selectedCodec by remember { mutableStateOf(profile.recommendedCodec) }
    var bitrateMbps by remember { mutableFloatStateOf(profile.recommendedBitrateMbps) }
    var lowEndSafeMode by remember {
        mutableStateOf(defaultSafeMode || profile.tier == DeviceTier.LOW_END)
    }
    var fileName by remember(project.id) {
        mutableStateOf(project.title.replace(Regex("[^A-Za-z0-9_-]"), "_"))
    }

    var exportJob by remember { mutableStateOf<Job?>(null) }
    var progress by remember { mutableStateOf<ExportProgress?>(null) }
    var outcome by remember { mutableStateOf<ExportOutcome?>(null) }

    val (targetW, targetH) = remember(resPreset, project.width, project.height) {
        DeviceCapabilityProfiler.fitAlignedDimensions(
            project.width,
            project.height,
            resPreset.maxLongEdge,
            resPreset.maxLongEdge
        )
    }

    fun launchExport(forceUltraSafe: Boolean = false) {
        val effW = if (forceUltraSafe) DeviceCapabilityProfiler.fitAlignedDimensions(project.width, project.height, 960, 960).first else targetW
        val effH = if (forceUltraSafe) DeviceCapabilityProfiler.fitAlignedDimensions(project.width, project.height, 960, 960).second else targetH
        val effFps = if (forceUltraSafe) 24 else selectedFps
        val effCodec = if (forceUltraSafe) ExportVideoCodec.H264_AVC else selectedCodec
        val effBitrate = if (forceUltraSafe) 4_000_000 else (bitrateMbps * 1_000_000f).toInt()

        outcome = null
        progress = ExportProgress(0, 1, 0f, "Preparing hardware encoder...", "Initializing", profile.availableRamMb)
        exportJob = scope.launch {
            val res = LowEndExportEngine.exportProject(
                context = context,
                request = ExportRequest(
                    project = project,
                    width = effW,
                    height = effH,
                    fps = effFps,
                    bitrateBps = effBitrate,
                    codec = effCodec,
                    lowEndSafeMode = lowEndSafeMode || forceUltraSafe,
                    outputFileName = fileName
                ),
                onProgress = { progress = it }
            )
            outcome = res
            if (res is ExportOutcome.Success) {
                onExportFinished(res.summary)
            }
        }
    }

    ModalBottomSheet(onDismissRequest = { if (exportJob?.isActive != true) onDismiss() }, containerColor = RawColors.SurfaceCard) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Export Video (100% Free • No Watermark)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            // Device Profiler Telemetry Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RawColors.SurfaceElevated,
                border = BorderStroke(1.dp, RawColors.AccentCyan.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Memory, null, tint = RawColors.AccentCyan)
                    Column {
                        Text(
                            "${profile.tier.label} • ${profile.availableRamMb} / ${profile.totalRamMb} MB Free RAM",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Encoder: ${profile.avcEncoder?.codecName ?: "MediaCodec AVC"} • Max ${profile.avcEncoder?.maxWidth ?: 1920}x${profile.avcEncoder?.maxHeight ?: 1080}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RawColors.TextSecondary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("Output MP4 Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Resolution (${targetW}×${targetH} aligned to 16px)", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportResolutionPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = resPreset == preset,
                        onClick = { resPreset = preset },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("FPS:", style = MaterialTheme.typography.labelLarge)
                listOf(24, 30, 60).forEach { f ->
                    FilterChip(selected = selectedFps == f, onClick = { selectedFps = f }, label = { Text("${f}fps") })
                }
            }

            Text("Codec", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ExportVideoCodec.entries.forEach { c ->
                    FilterChip(
                        selected = selectedCodec == c,
                        onClick = { selectedCodec = c },
                        label = { Text(c.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text("Bitrate: ${"%.1f".format(bitrateMbps)} Mbps", style = MaterialTheme.typography.labelLarge)
            Slider(value = bitrateMbps, onValueChange = { bitrateMbps = it }, valueRange = 2f..24f)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Low-End Safe Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Zero-copy EGLSurface + GL pacing + automatic ByteBuffer YUV420 fallback if SoC rejects Surface.",
                        style = MaterialTheme.typography.labelSmall,
                        color = RawColors.TextSecondary
                    )
                }
                Switch(checked = lowEndSafeMode, onCheckedChange = { lowEndSafeMode = it })
            }

            progress?.let { p ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RawColors.ObsidianBg,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(p.stageLabel, style = MaterialTheme.typography.labelLarge, color = RawColors.AccentCyan)
                        LinearProgressIndicator(progress = { p.percent }, modifier = Modifier.fillMaxWidth())
                        Text(
                            "${p.pipelineUsed} • Free RAM: ${p.freeRamMb} MB",
                            style = MaterialTheme.typography.labelSmall,
                            color = RawColors.TextSecondary
                        )
                    }
                }
            }

            outcome?.let { res ->
                when (res) {
                    is ExportOutcome.Success -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RawColors.AccentEmerald.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, RawColors.AccentEmerald),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Default.CheckCircle, null, tint = RawColors.AccentEmerald)
                                Column {
                                    Text("Export Complete in ${res.summary.elapsedMs} ms!", fontWeight = FontWeight.Bold, color = RawColors.AccentEmerald)
                                    Text("Saved to Movies/RawEdit • ${res.pipelineUsed}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }

                    is ExportOutcome.Failure -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RawColors.DangerRed.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, RawColors.DangerRed),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Default.ErrorOutline, null, tint = RawColors.DangerRed)
                                    Text("Export Error: ${res.errorMessage}", style = MaterialTheme.typography.bodySmall, color = RawColors.DangerRed)
                                }
                                res.safeModeSuggestion?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                                }
                                OutlinedButton(onClick = { launchExport(forceUltraSafe = true) }) {
                                    Text("Retry in 540p Ultra-Safe Mode")
                                }
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = {
                        exportJob?.cancel()
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (exportJob?.isActive == true) "Cancel" else "Close")
                }
                Button(
                    onClick = { launchExport(forceUltraSafe = false) },
                    enabled = exportJob?.isActive != true,
                    modifier = Modifier.weight(1.5f),
                    colors = ButtonDefaults.buttonColors(containerColor = RawColors.PrimaryViolet)
                ) {
                    Icon(Icons.Default.RocketLaunch, null, Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Export MP4 (${targetW}×${targetH})", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }
}

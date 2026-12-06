package com.rawedit.app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.model.AppUserSettings
import com.rawedit.core.model.PreviewQualityMode

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AppUserSettings,
    onUpdateSettings: (AppUserSettings) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var cacheNotice by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = RawColors.ObsidianBg,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = RawColors.ObsidianBg),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = RawColors.TextPrimary)
                    }
                },
                title = { Text("Raw Edit Settings", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(shape = RoundedCornerShape(16.dp), color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Performance & Low-End Optimization", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Preview Resolution Scale", style = MaterialTheme.typography.labelLarge, color = RawColors.TextSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PreviewQualityMode.entries.forEach { mode ->
                            FilterChip(
                                selected = settings.previewQuality == mode,
                                onClick = { onUpdateSettings(settings.copy(previewQuality = mode)) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Auto Low-End Safe Export", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Enable zero-copy EGLSurface + ByteBuffer YUV420 fallback automatically.", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                        }
                        Switch(
                            checked = settings.autoLowEndSafeExport,
                            onCheckedChange = { onUpdateSettings(settings.copy(autoLowEndSafeExport = it)) }
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Safe Guides on Canvas", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.showSafeGuides,
                            onCheckedChange = { onUpdateSettings(settings.copy(showSafeGuides = it)) }
                        )
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Show 3D Floor Grid", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = settings.show3DGrid,
                            onCheckedChange = { onUpdateSettings(settings.copy(show3DGrid = it)) }
                        )
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Storage & Cache", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    OutlinedButton(onClick = {
                        val cleared = context.cacheDir.deleteRecursively()
                        context.cacheDir.mkdirs()
                        cacheNotice = if (cleared) "Temporary render cache cleared." else "Cache already clean."
                    }) {
                        Text("Clear Render & Export Cache")
                    }
                    cacheNotice?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = RawColors.AccentEmerald)
                    }
                }
            }

            Surface(shape = RoundedCornerShape(16.dp), color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("About Raw Edit", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Version 1.0.0 • 100% Free • Ad-Free • Offline-Capable", style = MaterialTheme.typography.bodySmall, color = RawColors.AccentEmerald)
                    Text("All pro-grade motion tools—3D Scene Lab, Bezier Graph Editor, Expressions, Depth Map, Roto Brush, Custom Plugins with Encrypted API Key Vault, and Low-End Safe Export—are completely unlocked.", style = MaterialTheme.typography.bodySmall, color = RawColors.TextSecondary)
                }
            }
        }
    }
}

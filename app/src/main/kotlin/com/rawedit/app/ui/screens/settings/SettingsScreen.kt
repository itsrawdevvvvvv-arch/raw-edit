package com.rawedit.app.ui.screens.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.model.AppUserSettings
import com.rawedit.core.model.PreviewQualityMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppUserSettings,
    onUpdateSettings: (AppUserSettings) -> Unit,
    onBack: () -> Unit
) {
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
                title = { Text("Studio Settings", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            SettingsContent(
                settings = settings,
                deviceTierLabel = "Auto-Detected",
                totalRamMb = 0L,
                encoderName = "MediaCodec AVC",
                onUpdateSettings = onUpdateSettings,
                onShowAbout = {},
                bottomPadding = 24.dp
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsContent(
    settings: AppUserSettings,
    deviceTierLabel: String,
    totalRamMb: Long,
    encoderName: String,
    onUpdateSettings: (AppUserSettings) -> Unit,
    onShowAbout: () -> Unit,
    bottomPadding: Dp = 24.dp
) {
    val context = LocalContext.current
    var cacheNotice by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Studio & Settings",
            fontSize = 30.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )

        Surface(shape = RoundedCornerShape(22.dp), color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Performance & Low-End Safe Export", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                Text(
                    "$deviceTierLabel${if (totalRamMb > 0) " • ${totalRamMb} MB RAM" else ""} • $encoderName",
                    style = MaterialTheme.typography.labelSmall,
                    color = RawColors.TextSecondary
                )
                Text("Preview Resolution Scale", style = MaterialTheme.typography.labelLarge, color = RawColors.TextSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PreviewQualityMode.entries.forEach { mode ->
                        val sel = settings.previewQuality == mode
                        Surface(
                            onClick = { onUpdateSettings(settings.copy(previewQuality = mode)) },
                            shape = RoundedCornerShape(999.dp),
                            color = if (sel) RawColors.PillSelected else RawColors.PillSurface
                        ) {
                            Text(
                                mode.label,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (sel) Color.White else RawColors.TextSecondary
                            )
                        }
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Auto Low-End Safe Export", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
                        Text("Zero-copy EGLSurface + ByteBuffer YUV420 fallback.", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                    }
                    Switch(
                        checked = settings.autoLowEndSafeExport,
                        onCheckedChange = { onUpdateSettings(settings.copy(autoLowEndSafeExport = it)) }
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show Safe Guides on Canvas", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Switch(
                        checked = settings.showSafeGuides,
                        onCheckedChange = { onUpdateSettings(settings.copy(showSafeGuides = it)) }
                    )
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Show 3D Floor Grid", style = MaterialTheme.typography.bodyMedium, color = Color.White)
                    Switch(
                        checked = settings.show3DGrid,
                        onCheckedChange = { onUpdateSettings(settings.copy(show3DGrid = it)) }
                    )
                }
            }
        }

        Surface(shape = RoundedCornerShape(22.dp), color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Storage & Cache", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.White)
                OutlinedButton(
                    onClick = {
                        val cleared = context.cacheDir.deleteRecursively()
                        context.cacheDir.mkdirs()
                        cacheNotice = if (cleared) "Temporary render cache cleared." else "Cache already clean."
                    },
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text("Clear Render & Export Cache")
                }
                cacheNotice?.let {
                    Text(it, style = MaterialTheme.typography.labelSmall, color = RawColors.AccentEmerald)
                }
            }
        }

        Surface(shape = RoundedCornerShape(22.dp), color = RawColors.SurfaceCard, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Version & about app", style = MaterialTheme.typography.bodySmall, color = RawColors.TextSecondary)
                    Text("1.0.0", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White)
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
                        color = Color.White
                    )
                }
            }
        }
    }
}

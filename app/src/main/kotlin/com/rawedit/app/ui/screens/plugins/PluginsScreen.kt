package com.rawedit.app.ui.screens.plugins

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rawedit.app.ui.components.DynamicPluginParameterCard
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.gl.ShaderValidator
import com.rawedit.core.model.AppliedEffect
import com.rawedit.core.model.PluginApiKeyEntry
import com.rawedit.core.model.PluginCardDensity
import com.rawedit.core.model.PluginControlWidget
import com.rawedit.core.model.PluginParamUiOverride
import com.rawedit.core.model.PluginSuite
import com.rawedit.core.model.PluginUiConfig
import com.rawedit.core.plugins.DiscoveredPackageFile
import com.rawedit.core.plugins.PluginRepository
import com.rawedit.core.plugins.PluginStorageScanner
import com.rawedit.core.plugins.PluginSuiteParser
import com.rawedit.core.plugins.SuiteParseResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginsScreen(
    suites: List<PluginSuite>,
    pluginRepository: PluginRepository,
    onBack: () -> Unit,
    onImportPluginClick: () -> Unit,
    initialCustomizeSuiteId: String? = null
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
                title = {
                    Column {
                        Text("Plugins & Suites", fontWeight = FontWeight.Bold, color = RawColors.TextPrimary)
                        Text(
                            ".kfpack • .kfplug • API Keys & Custom UI",
                            style = MaterialTheme.typography.labelSmall,
                            color = RawColors.TextSecondary
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            PluginsContent(
                suites = suites,
                pluginRepository = pluginRepository,
                onImportPluginClick = onImportPluginClick,
                initialCustomizeSuiteId = initialCustomizeSuiteId,
                bottomPadding = 24.dp
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginsContent(
    suites: List<PluginSuite>,
    pluginRepository: PluginRepository,
    onImportPluginClick: () -> Unit,
    initialCustomizeSuiteId: String? = null,
    bottomPadding: Dp = 24.dp
) {
    val scope = rememberCoroutineScope()
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var scannedFiles by remember { mutableStateOf<List<DiscoveredPackageFile>>(emptyList()) }
    var showScanDialog by remember { mutableStateOf(false) }

    var apiKeyTarget by remember {
        mutableStateOf<PluginSuite?>(null)
    }
    var customizeTarget by remember(initialCustomizeSuiteId, suites) {
        mutableStateOf(suites.firstOrNull { it.id == initialCustomizeSuiteId })
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                "Plugins & Suites",
                fontSize = 30.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onImportPluginClick,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = RawColors.KeyflawBlue)
                ) {
                    Icon(Icons.Default.FileOpen, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Import .kfpack")
                }
                Surface(
                    onClick = {
                        scope.launch {
                            scannedFiles = PluginStorageScanner.scanDeviceStorage()
                            showScanDialog = true
                        }
                    },
                    shape = RoundedCornerShape(999.dp),
                    color = RawColors.PillSurface,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.FolderOpen, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Scan Storage", style = MaterialTheme.typography.labelLarge, color = Color.White)
                    }
                }
            }
        }

            statusMessage?.let { msg ->
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RawColors.SurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            msg,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = RawColors.TextPrimary
                        )
                    }
                }
            }

            items(suites, key = { it.id }) { suite ->
                val uiConfig = pluginRepository.getUiConfig(suite)
                val keyCount = pluginRepository.apiKeyVault.listKeysForPlugin(suite.id).size
                val accent = Color(uiConfig.accentColorHex)

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = RawColors.SurfaceCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    uiConfig.customTitle?.takeIf { it.isNotBlank() } ?: suite.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Text(
                                    "${suite.author} • v${suite.version} • ${suite.sourceFormat} • ${suite.effects.size} effect(s)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                            Switch(
                                checked = suite.enabled,
                                onCheckedChange = { pluginRepository.toggleSuiteEnabled(suite.id) }
                            )
                        }

                        if (suite.description.isNotBlank()) {
                            Text(suite.description, style = MaterialTheme.typography.bodySmall, color = RawColors.TextSecondary)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                onClick = { apiKeyTarget = suite },
                                shape = RoundedCornerShape(999.dp),
                                color = RawColors.PillSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.Key, null, Modifier.size(14.dp), tint = Color.White)
                                    Text(
                                        if (keyCount > 0) "Keys ($keyCount)" else "API Key",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                onClick = { customizeTarget = suite },
                                shape = RoundedCornerShape(999.dp),
                                color = RawColors.PillSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Default.Palette, null, Modifier.size(14.dp), tint = Color.White)
                                    Text("Customize UI", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                            Surface(
                                onClick = {
                                    scope.launch {
                                        val shader = suite.effects.firstOrNull()?.fragmentShader ?: ""
                                        val res = withContext(Dispatchers.Default) {
                                            ShaderValidator.testCompileFragmentShader(shader)
                                        }
                                        statusMessage = "${suite.name}: ${res.log}"
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = RawColors.PillSurface
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.PlayArrow, null, Modifier.size(14.dp), tint = Color.White)
                                    Text("Test GLSL", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                }
                            }
                            if (!suite.id.startsWith("rawedit.starter.")) {
                                IconButton(onClick = { pluginRepository.removeSuite(suite.id) }) {
                                    Icon(Icons.Default.Delete, "Remove plugin", tint = RawColors.DangerRed)
                                }
                            }
                        }
                    }
                }
            }
    }

    apiKeyTarget?.let { suite ->
        ApiKeyVaultSheet(
            suite = suite,
            pluginRepository = pluginRepository,
            onDismiss = { apiKeyTarget = null }
        )
    }

    customizeTarget?.let { suite ->
        PluginUiCustomizerSheet(
            suite = suite,
            initialConfig = pluginRepository.getUiConfig(suite),
            onSave = { updated ->
                pluginRepository.saveUiConfig(updated)
                customizeTarget = null
                statusMessage = "Saved custom UI layout for '${suite.name}'."
            },
            onReset = {
                pluginRepository.resetUiConfig(suite)
                customizeTarget = null
                statusMessage = "Reset '${suite.name}' UI to defaults."
            },
            onDismiss = { customizeTarget = null }
        )
    }

    if (showScanDialog) {
        AlertDialog(
            onDismissRequest = { showScanDialog = false },
            title = { Text("Storage Scan Results (${scannedFiles.size})") },
            text = {
                if (scannedFiles.isEmpty()) {
                    Text("No .kfpack, .kfplug, .rawplug, or .kfpreset files found in Downloads, Documents, or Telegram folders.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        scannedFiles.take(12).forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.file.name, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                                    Text(item.sourceFolder, style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                                }
                                TextButton(onClick = {
                                    runCatching {
                                        item.file.inputStream().use { ins ->
                                            when (val res = PluginSuiteParser.parseArchive(ins, item.file.name, item.file.absolutePath)) {
                                                is SuiteParseResult.Success -> {
                                                    pluginRepository.installOrUpdateSuite(res.suite)
                                                    statusMessage = "Installed '${res.suite.name}'"
                                                }
                                                is SuiteParseResult.Error -> statusMessage = res.message
                                            }
                                        }
                                    }.onFailure { statusMessage = it.message }
                                    showScanDialog = false
                                }) {
                                    Text("Install")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showScanDialog = false }) { Text("Close") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ApiKeyVaultSheet(
    suite: PluginSuite,
    pluginRepository: PluginRepository,
    onDismiss: () -> Unit
) {
    var entries by remember(suite.id) { mutableStateOf(pluginRepository.apiKeyVault.listKeysForPlugin(suite.id)) }
    var slotName by remember(suite.id) { mutableStateOf(suite.apiKeySlots.firstOrNull() ?: "PLUGIN_API_KEY") }
    var secretInput by remember { mutableStateOf("") }
    var endpointInput by remember { mutableStateOf("") }
    var showSecret by remember { mutableStateOf(false) }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = RawColors.SurfaceCard) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Key, null, tint = RawColors.AccentCyan)
                Text("Encrypted API Key Vault", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            Text(
                "Attach API keys to '${suite.name}'. Stored with Android Keystore AES-GCM and injected safely via rawedit.getApiKey(slot). Keys are never exported with projects or presets.",
                style = MaterialTheme.typography.bodySmall,
                color = RawColors.TextSecondary
            )

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (suite.apiKeySlots + listOf("GEMINI_API_KEY", "OPENAI_API_KEY", "CUSTOM_TOKEN"))
                    .distinct()
                    .forEach { presetSlot ->
                        FilterChip(
                            selected = slotName == presetSlot,
                            onClick = { slotName = presetSlot },
                            label = { Text(presetSlot, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
            }

            OutlinedTextField(
                value = slotName,
                onValueChange = { slotName = it },
                label = { Text("Key Slot Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = secretInput,
                onValueChange = { secretInput = it },
                label = { Text("API Key / Bearer Token") },
                singleLine = true,
                visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { showSecret = !showSecret }) {
                        Icon(if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility, "Toggle visibility")
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = endpointInput,
                onValueChange = { endpointInput = it },
                label = { Text("Custom Endpoint URL (Optional)") },
                placeholder = { Text("https://api.example.com/v1") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = {
                    if (slotName.isNotBlank() && secretInput.isNotBlank()) {
                        pluginRepository.apiKeyVault.saveApiKey(
                            suiteId = suite.id,
                            slotName = slotName,
                            secretValue = secretInput,
                            endpointOverride = endpointInput
                        )
                        entries = pluginRepository.apiKeyVault.listKeysForPlugin(suite.id)
                        secretInput = ""
                        endpointInput = ""
                    }
                },
                enabled = slotName.isNotBlank() && secretInput.isNotBlank(),
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = RawColors.AccentCyan, contentColor = Color.Black)
            ) {
                Icon(Icons.Default.CheckCircle, null, Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Save Encrypted Key", fontWeight = FontWeight.Bold)
            }

            if (entries.isNotEmpty()) {
                Text("Attached Keys", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                entries.forEach { entry: PluginApiKeyEntry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RawColors.SurfaceElevated,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.slotName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Text(entry.maskedPreview, style = MaterialTheme.typography.bodySmall, color = RawColors.AccentEmerald)
                                entry.endpointOverride?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                                }
                            }
                            IconButton(onClick = {
                                pluginRepository.apiKeyVault.removeApiKey(suite.id, entry.slotName)
                                entries = pluginRepository.apiKeyVault.listKeysForPlugin(suite.id)
                            }) {
                                Icon(Icons.Default.Delete, "Remove key", tint = RawColors.DangerRed)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PluginUiCustomizerSheet(
    suite: PluginSuite,
    initialConfig: PluginUiConfig,
    onSave: (PluginUiConfig) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit
) {
    var config by remember(suite.id) { mutableStateOf(initialConfig) }
    val firstEffect = suite.effects.firstOrNull()
    var previewApplied by remember(suite.id) {
        mutableStateOf(
            AppliedEffect(
                instanceId = "preview",
                effectId = firstEffect?.id ?: "fx",
                displayName = firstEffect?.name ?: suite.name
            )
        )
    }

    val accentOptions = listOf(
        0xFF7C3AEDL, 0xFF0EA5E9L, 0xFF10B981L, 0xFFF59E0BL, 0xFFEC4899L, 0xFFEF4444L
    )

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = RawColors.SurfaceCard) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Customize Plugin Interface", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

            if (firstEffect != null) {
                Text("Live Preview", style = MaterialTheme.typography.labelMedium, color = RawColors.TextSecondary)
                DynamicPluginParameterCard(
                    suite = suite,
                    effect = firstEffect,
                    applied = previewApplied,
                    uiConfig = config,
                    hasAttachedApiKey = false,
                    onUpdateApplied = { previewApplied = it }
                )
            }

            OutlinedTextField(
                value = config.customTitle ?: "",
                onValueChange = { config = config.copy(customTitle = it) },
                label = { Text("Custom Card Title (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Text("Accent Color", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                accentOptions.forEach { hex ->
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .border(
                                width = if (config.accentColorHex == hex) 2.5.dp else 1.dp,
                                color = if (config.accentColorHex == hex) Color.White else RawColors.BorderSubtle,
                                shape = CircleShape
                            )
                            .clickable { config = config.copy(accentColorHex = hex) }
                    )
                }
            }

            Text("Card Density", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PluginCardDensity.entries.forEach { d ->
                    FilterChip(
                        selected = config.density == d,
                        onClick = { config = config.copy(density = d) },
                        label = { Text(d.label) }
                    )
                }
            }

            Text("Corner Radius: ${config.cornerRadiusDp}dp", style = MaterialTheme.typography.labelLarge)
            Slider(
                value = config.cornerRadiusDp.toFloat(),
                onValueChange = { config = config.copy(cornerRadiusDp = it.toInt()) },
                valueRange = 8f..26f
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show API Key Badge", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = config.showApiBadge, onCheckedChange = { config = config.copy(showApiBadge = it) })
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Show Shader Format Badge", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = config.showShaderBadge, onCheckedChange = { config = config.copy(showShaderBadge = it) })
            }

            // Parameter Order, Labels, Visibility & Control Types
            val baseParams = suite.effects.flatMap { it.parameters }.distinctBy { it.key }
            val currentOverrides = config.paramOverrides.ifEmpty {
                baseParams.mapIndexed { i, p ->
                    PluginParamUiOverride(p.key, widget = PluginRepository.defaultWidgetFor(p.type), orderIndex = i)
                }
            }.sortedBy { it.orderIndex }

            Text("Controls Order, Labels & Widget Types", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            currentOverrides.forEachIndexed { idx, ov ->
                val paramDef = baseParams.firstOrNull { it.key == ov.paramKey }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RawColors.SurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                paramDef?.label ?: ov.paramKey,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val mutable = currentOverrides.toMutableList()
                                        val prev = mutable[idx - 1]
                                        mutable[idx - 1] = ov.copy(orderIndex = idx - 1)
                                        mutable[idx] = prev.copy(orderIndex = idx)
                                        config = config.copy(paramOverrides = mutable)
                                    }
                                ) { Icon(Icons.Default.ArrowUpward, "Move up", modifier = Modifier.size(18.dp)) }
                                IconButton(
                                    enabled = idx < currentOverrides.lastIndex,
                                    onClick = {
                                        val mutable = currentOverrides.toMutableList()
                                        val next = mutable[idx + 1]
                                        mutable[idx + 1] = ov.copy(orderIndex = idx + 1)
                                        mutable[idx] = next.copy(orderIndex = idx)
                                        config = config.copy(paramOverrides = mutable)
                                    }
                                ) { Icon(Icons.Default.ArrowDownward, "Move down", modifier = Modifier.size(18.dp)) }
                                Switch(
                                    checked = !ov.hidden,
                                    onCheckedChange = { visible ->
                                        val mutable = currentOverrides.toMutableList()
                                        mutable[idx] = ov.copy(hidden = !visible)
                                        config = config.copy(paramOverrides = mutable)
                                    }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = ov.customLabel ?: "",
                            onValueChange = { lbl ->
                                val mutable = currentOverrides.toMutableList()
                                mutable[idx] = ov.copy(customLabel = lbl)
                                config = config.copy(paramOverrides = mutable)
                            },
                            label = { Text("Custom Display Label") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            PluginControlWidget.entries.forEach { w ->
                                FilterChip(
                                    selected = (ov.widget ?: PluginControlWidget.SLIDER) == w,
                                    onClick = {
                                        val mutable = currentOverrides.toMutableList()
                                        mutable[idx] = ov.copy(widget = w)
                                        config = config.copy(paramOverrides = mutable)
                                    },
                                    label = { Text(w.label, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = onReset, modifier = Modifier.weight(1f)) { Text("Reset") }
                Button(
                    onClick = { onSave(config) },
                    modifier = Modifier.weight(1.4f),
                    colors = ButtonDefaults.buttonColors(containerColor = RawColors.PrimaryViolet)
                ) { Text("Save UI Layout") }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

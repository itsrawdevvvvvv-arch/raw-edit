package com.rawedit.core.plugins

import android.content.Context
import com.rawedit.core.model.AppliedEffect
import com.rawedit.core.model.EffectPreset
import com.rawedit.core.model.PluginCardDensity
import com.rawedit.core.model.PluginControlWidget
import com.rawedit.core.model.PluginEffect
import com.rawedit.core.model.PluginParamType
import com.rawedit.core.model.PluginParamUiOverride
import com.rawedit.core.model.PluginParameter
import com.rawedit.core.model.PluginSuite
import com.rawedit.core.model.PluginUiConfig
import com.rawedit.core.security.PluginApiKeyVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class PluginRepository(
    private val storageDir: File,
    val apiKeyVault: PluginApiKeyVault
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    private val suitesFile = File(storageDir, "installed_suites.json")
    private val uiConfigsFile = File(storageDir, "plugin_ui_configs.json")
    private val presetsFile = File(storageDir, "effect_presets.json")

    private val _suites = MutableStateFlow<List<PluginSuite>>(emptyList())
    val suites: StateFlow<List<PluginSuite>> = _suites.asStateFlow()

    private val _uiConfigs = MutableStateFlow<Map<String, PluginUiConfig>>(emptyMap())
    val uiConfigs: StateFlow<Map<String, PluginUiConfig>> = _uiConfigs.asStateFlow()

    private val _presets = MutableStateFlow<List<EffectPreset>>(emptyList())
    val presets: StateFlow<List<EffectPreset>> = _presets.asStateFlow()

    private val _clipboardEffects = MutableStateFlow<List<AppliedEffect>>(emptyList())
    val clipboardEffects: StateFlow<List<AppliedEffect>> = _clipboardEffects.asStateFlow()

    init {
        storageDir.mkdirs()
        loadInitialState()
    }

    private fun loadInitialState() {
        val loadedSuites = if (suitesFile.exists()) {
            runCatching { json.decodeFromString<List<PluginSuite>>(suitesFile.readText()) }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }
        _suites.value = if (loadedSuites.isEmpty()) defaultStarterSuites() else loadedSuites

        val loadedConfigs = if (uiConfigsFile.exists()) {
            runCatching { json.decodeFromString<Map<String, PluginUiConfig>>(uiConfigsFile.readText()) }
                .getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
        _uiConfigs.value = loadedConfigs

        val loadedPresets = if (presetsFile.exists()) {
            runCatching { json.decodeFromString<List<EffectPreset>>(presetsFile.readText()) }
                .getOrDefault(emptyList())
        } else {
            emptyList()
        }
        _presets.value = if (loadedPresets.isEmpty()) defaultStarterPresets() else loadedPresets
        persistAll()
    }

    fun installOrUpdateSuite(suite: PluginSuite) {
        val current = _suites.value.toMutableList()
        val idx = current.indexOfFirst { it.id == suite.id }
        if (idx >= 0) current[idx] = suite else current.add(0, suite)
        _suites.value = current
        persistSuites()
    }

    fun toggleSuiteEnabled(suiteId: String) {
        _suites.value = _suites.value.map {
            if (it.id == suiteId) it.copy(enabled = !it.enabled) else it
        }
        persistSuites()
    }

    fun removeSuite(suiteId: String) {
        _suites.value = _suites.value.filterNot { it.id == suiteId }
        val updated = _uiConfigs.value.toMutableMap()
        updated.remove(suiteId)
        _uiConfigs.value = updated
        apiKeyVault.clearPluginKeys(suiteId)
        persistAll()
    }

    fun getUiConfig(suite: PluginSuite): PluginUiConfig {
        val existing = _uiConfigs.value[suite.id]
        if (existing != null) return existing
        val allParams = suite.effects.flatMap { it.parameters }.distinctBy { it.key }
        return PluginUiConfig(
            suiteId = suite.id,
            accentColorHex = if (suite.requiresApiKey) 0xFF0EA5E9 else 0xFF7C3AED,
            density = PluginCardDensity.STANDARD,
            paramOverrides = allParams.mapIndexed { idx, param ->
                PluginParamUiOverride(
                    paramKey = param.key,
                    widget = defaultWidgetFor(param.type),
                    orderIndex = idx
                )
            }
        )
    }

    fun saveUiConfig(config: PluginUiConfig) {
        val updated = _uiConfigs.value.toMutableMap()
        updated[config.suiteId] = config
        _uiConfigs.value = updated
        persistConfigs()
    }

    fun resetUiConfig(suite: PluginSuite) {
        val updated = _uiConfigs.value.toMutableMap()
        updated.remove(suite.id)
        _uiConfigs.value = updated
        persistConfigs()
    }

    fun savePreset(preset: EffectPreset) {
        val list = _presets.value.toMutableList()
        val idx = list.indexOfFirst { it.id == preset.id }
        if (idx >= 0) list[idx] = preset else list.add(0, preset)
        _presets.value = list
        persistPresets()
    }

    fun deletePreset(presetId: String) {
        _presets.value = _presets.value.filterNot { it.id == presetId }
        persistPresets()
    }

    fun importPresetJson(rawJson: String): Result<EffectPreset> = runCatching {
        val parsed = json.decodeFromString<EffectPreset>(rawJson)
        savePreset(parsed)
        parsed
    }

    fun exportPresetJson(preset: EffectPreset): String = json.encodeToString(preset)

    fun copyEffectsToClipboard(effects: List<AppliedEffect>) {
        _clipboardEffects.value = effects
    }

    private fun persistAll() {
        persistSuites()
        persistConfigs()
        persistPresets()
    }

    private fun persistSuites() {
        runCatching { suitesFile.writeText(json.encodeToString(_suites.value)) }
    }

    private fun persistConfigs() {
        runCatching { uiConfigsFile.writeText(json.encodeToString(_uiConfigs.value)) }
    }

    private fun persistPresets() {
        runCatching { presetsFile.writeText(json.encodeToString(_presets.value)) }
    }

    companion object {
        fun create(context: Context): PluginRepository {
            val dir = File(context.filesDir, "rawedit_plugins")
            return PluginRepository(dir, PluginApiKeyVault.createAndroidVault(context))
        }

        fun defaultWidgetFor(type: PluginParamType): PluginControlWidget = when (type) {
            PluginParamType.FLOAT -> PluginControlWidget.SLIDER
            PluginParamType.COLOR -> PluginControlWidget.COLOR_WHEEL
            PluginParamType.VEC2 -> PluginControlWidget.XY_PAD
            PluginParamType.BOOL -> PluginControlWidget.TOGGLE
            PluginParamType.INT_CHOICE -> PluginControlWidget.SEGMENTED_PILL
            PluginParamType.STRING_PROMPT -> PluginControlWidget.TEXT_INPUT
        }

        private fun defaultStarterSuites(): List<PluginSuite> = listOf(
            PluginSuite(
                id = "rawedit.starter.halation",
                name = "Cine Halation & Split",
                version = "1.0.0",
                author = "Raw Edit Built-In",
                description = "Filmic halation bloom with adjustable chroma offset and tint.",
                sourceFormat = ".rawplug",
                requiresApiKey = false,
                effects = listOf(
                    PluginEffect(
                        id = "cine_halation",
                        name = "Cine Halation",
                        category = "Glow & Film",
                        fragmentShader = """
                            precision mediump float;
                            varying vec2 vTex;
                            uniform sampler2D uTexture;
                            uniform vec2 uTexelSize;
                            uniform float uAmount;
                            uniform float uSpread;
                            uniform vec3 uTintColor;
                            void main() {
                                vec4 base = texture2D(uTexture, vTex);
                                vec2 off = uTexelSize * (uSpread * 8.0);
                                vec4 s1 = texture2D(uTexture, vTex + vec2(off.x, 0.0));
                                vec4 s2 = texture2D(uTexture, vTex - vec2(off.x, 0.0));
                                vec4 s3 = texture2D(uTexture, vTex + vec2(0.0, off.y));
                                vec4 s4 = texture2D(uTexture, vTex - vec2(0.0, off.y));
                                vec3 glow = max(((s1 + s2 + s3 + s4).rgb * 0.25) - 0.55, 0.0) * 2.2;
                                vec3 outRgb = base.rgb + glow * uTintColor * uAmount;
                                gl_FragColor = vec4(clamp(outRgb, 0.0, 1.0), base.a);
                            }
                        """.trimIndent(),
                        parameters = listOf(
                            PluginParameter("uAmount", "Halation Intensity", "uAmount", PluginParamType.FLOAT, 0.65f, 0f, 1.5f),
                            PluginParameter("uSpread", "Spread Radius", "uSpread", PluginParamType.FLOAT, 0.5f, 0f, 1f),
                            PluginParameter("uTintColor", "Halation Tint", "uTintColor", PluginParamType.COLOR, defaultColorHex = 0xFFFF5A36)
                        )
                    )
                )
            ),
            PluginSuite(
                id = "rawedit.starter.ai_grade",
                name = "AI LUT & Prompt Bridge",
                version = "1.0.0",
                author = "Raw Edit Extensible",
                description = "Attach your own Gemini / OpenAI / custom endpoint API key to drive shader grades from prompts.",
                sourceFormat = ".rawplug",
                requiresApiKey = true,
                apiKeySlots = listOf("GEMINI_API_KEY", "CUSTOM_ENDPOINT_TOKEN"),
                effects = listOf(
                    PluginEffect(
                        id = "ai_grade_bridge",
                        name = "Prompt Color Grade",
                        category = "AI & API Plugins",
                        fragmentShader = """
                            precision mediump float;
                            varying vec2 vTex;
                            uniform sampler2D uTexture;
                            uniform float uWarmth;
                            uniform float uContrast;
                            uniform vec2 uBalanceXY;
                            uniform float uPreserveSkin;
                            void main() {
                                vec4 c = texture2D(uTexture, vTex);
                                vec3 rgb = (c.rgb - 0.5) * (0.8 + uContrast * 0.8) + 0.5;
                                rgb.r += (uWarmth - 0.5) * 0.18 + (uBalanceXY.x - 0.5) * 0.12;
                                rgb.b -= (uWarmth - 0.5) * 0.18 - (uBalanceXY.y - 0.5) * 0.12;
                                gl_FragColor = vec4(clamp(rgb, 0.0, 1.0), c.a);
                            }
                        """.trimIndent(),
                        parameters = listOf(
                            PluginParameter("uPrompt", "Look Prompt", "uPrompt", PluginParamType.STRING_PROMPT, defaultText = "Teal and orange cinematic"),
                            PluginParameter("uWarmth", "Temperature", "uWarmth", PluginParamType.FLOAT, 0.58f, 0f, 1f),
                            PluginParameter("uContrast", "Punch / Contrast", "uContrast", PluginParamType.FLOAT, 0.45f, 0f, 1f),
                            PluginParameter("uBalanceXY", "Color Shift XY", "uBalanceXY", PluginParamType.VEC2, 0.5f, 0f, 1f),
                            PluginParameter("uPreserveSkin", "Protect Skin Tones", "uPreserveSkin", PluginParamType.BOOL, 1f)
                        ),
                        jsHookScript = """
                            var hasKey = rawedit.hasApiKey("GEMINI_API_KEY");
                            var warmth = rawedit.param("uWarmth", 0.5);
                            rawedit.setUniform("uWarmth", rawedit.clamp(warmth, 0.0, 1.0));
                        """.trimIndent()
                    )
                )
            )
        )

        private fun defaultStarterPresets(): List<EffectPreset> = listOf(
            EffectPreset(
                id = "preset_neon_glow",
                name = "Cyber Halation Glow",
                category = "Built-in Presets",
                createdAtMs = 1700000000000L,
                effects = listOf(
                    AppliedEffect(
                        instanceId = "preset_fx_1",
                        effectId = "builtin_glow",
                        displayName = "Bloom Glow",
                        parameterValues = mapOf("uAmount" to 0.7f, "uThreshold" to 0.55f)
                    ),
                    AppliedEffect(
                        instanceId = "preset_fx_2",
                        effectId = "builtin_chromatic",
                        displayName = "Chromatic Split",
                        parameterValues = mapOf("uAmount" to 0.35f)
                    )
                )
            )
        )
    }
}

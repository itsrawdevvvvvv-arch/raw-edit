package com.rawedit.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class PluginParamType {
    FLOAT,
    COLOR,
    VEC2,
    BOOL,
    INT_CHOICE,
    STRING_PROMPT
}

@Serializable
enum class PluginControlWidget(val label: String) {
    SLIDER("Slider"),
    STEPPER("Fine Stepper"),
    COLOR_WHEEL("Color Wheel"),
    XY_PAD("2D XY Pad"),
    TOGGLE("Toggle Switch"),
    SEGMENTED_PILL("Segmented Pill"),
    TEXT_INPUT("Text / Prompt Input")
}

@Serializable
enum class PluginCardDensity(val label: String) {
    COMPACT("Compact"),
    STANDARD("Standard"),
    EXPANDED("Expanded Cards")
}

@Serializable
data class PluginParameter(
    val key: String,
    val label: String,
    val uniformName: String,
    val type: PluginParamType = PluginParamType.FLOAT,
    val defaultValue: Float = 0.5f,
    val minValue: Float = 0f,
    val maxValue: Float = 1f,
    val defaultColorHex: Long = 0xFFFFFFFF,
    val defaultText: String = "",
    val choices: List<String> = emptyList(),
    val description: String = ""
)

@Serializable
data class PluginEffect(
    val id: String,
    val name: String,
    val category: String = "Custom",
    val fragmentShader: String,
    val parameters: List<PluginParameter> = emptyList(),
    val jsHookScript: String? = null
)

@Serializable
data class PluginSuite(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val author: String = "Community",
    val description: String = "",
    val sourceFormat: String = ".kfpack", // .kfpack, .kfplug, .rawplug
    val sourcePath: String? = null,
    val requiresApiKey: Boolean = false,
    val apiKeySlots: List<String> = emptyList(), // e.g., ["OPENAI_API_KEY", "ENDPOINT_URL"]
    val effects: List<PluginEffect> = emptyList(),
    val enabled: Boolean = true,
    val installedAtMs: Long = 0L
)

@Serializable
data class PluginParamUiOverride(
    val paramKey: String,
    val customLabel: String? = null,
    val widget: PluginControlWidget? = null,
    val orderIndex: Int = 0,
    val hidden: Boolean = false,
    val sectionName: String = "Controls"
)

@Serializable
data class PluginUiConfig(
    val suiteId: String,
    val accentColorHex: Long = 0xFF7C3AED,
    val density: PluginCardDensity = PluginCardDensity.STANDARD,
    val cornerRadiusDp: Int = 16,
    val showApiBadge: Boolean = true,
    val showShaderBadge: Boolean = true,
    val customTitle: String? = null,
    val paramOverrides: List<PluginParamUiOverride> = emptyList()
)

@Serializable
data class PluginApiKeyEntry(
    val slotName: String,
    val maskedPreview: String,
    val endpointOverride: String? = null,
    val updatedAtMs: Long
)

@Serializable
data class EffectPreset(
    val id: String,
    val name: String,
    val category: String = "User Presets",
    val effects: List<AppliedEffect>,
    val createdAtMs: Long
)

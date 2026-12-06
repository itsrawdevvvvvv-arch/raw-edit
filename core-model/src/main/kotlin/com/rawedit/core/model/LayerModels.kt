package com.rawedit.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class LayerType(val displayName: String, val supports3D: Boolean = true) {
    VIDEO("Video"),
    IMAGE("Photo / Image"),
    AUDIO("Audio", supports3D = false),
    TEXT("Text"),
    TEXT_3D("3D Text"),
    VECTOR_SHAPE("Vector / Shape"),
    NULL_OBJECT("Null Object"),
    ADJUSTMENT("Adjustment Layer", supports3D = false),
    LIGHT_3D("3D Light"),
    CAMERA_3D("3D Camera"),
    MODEL_3D("3D Model (.glb)"),
    SCENE_3D("3D Scene"),
    DEPTH_MAP("Depth Map"),
    ROTO_MASK("Roto Brush Layer")
}

@Serializable
enum class BlendMode(val label: String) {
    NORMAL("Normal"),
    ADD("Add"),
    MULTIPLY("Multiply"),
    SCREEN("Screen"),
    OVERLAY("Overlay"),
    SOFT_LIGHT("Soft Light"),
    HARD_LIGHT("Hard Light"),
    DIFFERENCE("Difference")
}

@Serializable
enum class AnchorPreset(val label: String, val nx: Float, val ny: Float) {
    TOP_LEFT("Top Left", 0f, 0f),
    TOP_CENTER("Top", 0.5f, 0f),
    TOP_RIGHT("Top Right", 1f, 0f),
    CENTER_LEFT("Left", 0f, 0.5f),
    CENTER("Center", 0.5f, 0.5f),
    CENTER_RIGHT("Right", 1f, 0.5f),
    BOTTOM_LEFT("Bottom Left", 0f, 1f),
    BOTTOM_CENTER("Bottom", 0.5f, 1f),
    BOTTOM_RIGHT("Bottom Right", 1f, 1f)
}

@Serializable
data class Transform3D(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val scaleX: Float = 1f,
    val scaleY: Float = 1f,
    val scaleZ: Float = 1f,
    val rotationX: Float = 0f,
    val rotationY: Float = 0f,
    val rotationZ: Float = 0f,
    val anchorPreset: AnchorPreset = AnchorPreset.CENTER,
    val opacity: Float = 1f
)

@Serializable
data class LayerStyle(
    val fillEnabled: Boolean = false,
    val fillColorHex: Long = 0xFFFFFFFF,
    val strokeEnabled: Boolean = false,
    val strokeColorHex: Long = 0xFF000000,
    val strokeWidth: Float = 4f,
    val shadowEnabled: Boolean = false,
    val shadowColorHex: Long = 0x99000000,
    val shadowOffsetX: Float = 6f,
    val shadowOffsetY: Float = 8f,
    val shadowBlur: Float = 12f,
    val glowEnabled: Boolean = false,
    val glowColorHex: Long = 0xFF6366F1,
    val glowRadius: Float = 16f
)

@Serializable
data class MaskSpec(
    val id: String,
    val name: String = "Mask 1",
    val inverted: Boolean = false,
    val feather: Float = 0f,
    val opacity: Float = 1f,
    val expansion: Float = 0f,
    val pointsNormalized: List<Pair<Float, Float>> = emptyList(),
    val isRotoMask: Boolean = false
)

@Serializable
data class TextSpec(
    val text: String = "Raw Edit",
    val fontFamily: String = "sans-serif",
    val fontSizeSp: Float = 44f,
    val colorHex: Long = 0xFFFFFFFF,
    val letterSpacing: Float = 0f,
    val lineHeightMultiplier: Float = 1.2f,
    val extrudeDepth: Float = 12f,
    val bevelSize: Float = 2f,
    val perChar3D: Boolean = false,
    val animatorEnabled: Boolean = false,
    val animatorRangeStart: Float = 0f,
    val animatorRangeEnd: Float = 1f,
    val animatorOffsetY: Float = 24f
)

@Serializable
data class LightSpec(
    val kind: String = "POINT", // POINT, AMBIENT, DIRECTIONAL
    val colorHex: Long = 0xFFFFFFFF,
    val intensity: Float = 1.2f,
    val radius: Float = 600f,
    val castShadows: Boolean = false
)

@Serializable
data class CameraSpec(
    val fovDeg: Float = 45f,
    val zoom: Float = 1f,
    val nearPlane: Float = 0.1f,
    val farPlane: Float = 2000f,
    val motionBlurShutterAngle: Float = 180f
)

@Serializable
data class Scene3DSettings(
    val floorEnabled: Boolean = true,
    val floorOffsetY: Float = 220f,
    val fogEnabled: Boolean = false,
    val fogColorHex: Long = 0xFF0E111B,
    val fogDensity: Float = 0.25f,
    val fogNear: Float = 100f,
    val fogFar: Float = 1200f,
    val bloomEnabled: Boolean = false,
    val bloomIntensity: Float = 0.5f,
    val lensFlareEnabled: Boolean = false,
    val flareColorHex: Long = 0xFFFFD54F
)

@Serializable
data class DepthSpec(
    val modelKind: String = "MIDAS_SMALL", // MIDAS_SMALL, DEPTH_ANYTHING_V2_SMALL
    val customModelPath: String? = null,
    val depthScale: Float = 1f,
    val nearPlane: Float = 0.1f,
    val farPlane: Float = 1f,
    val fogMix: Float = 0f
)

@Serializable
data class RotoSpec(
    val enabled: Boolean = true,
    val brushRadiusPx: Float = 28f,
    val featherPx: Float = 4f,
    val showMatteOverlay: Boolean = false,
    val confidenceThreshold: Float = 0.5f,
    val customModelPath: String? = null
)

@Serializable
data class AppliedEffect(
    val instanceId: String,
    val effectId: String,
    val displayName: String,
    val suiteId: String? = null, // null = built-in shader
    val enabled: Boolean = true,
    val mix: Float = 1f,
    val parameterValues: Map<String, Float> = emptyMap(),
    val colorValues: Map<String, Long> = emptyMap(),
    val textValues: Map<String, String> = emptyMap(),
    val toggleValues: Map<String, Boolean> = emptyMap()
)

@Serializable
data class Layer(
    val id: String,
    val name: String,
    val type: LayerType,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 5_000L,
    val mediaUri: String? = null,
    val audioOffsetMs: Long = 0L,
    val volumePercent: Float = 100f, // Supports >100% export gain
    val speedMultiplier: Float = 1f,
    val speedRamp: List<SpeedRampPoint> = emptyList(),
    val parentLayerId: String? = null,
    val sceneId: String? = null,
    val isVisible: Boolean = true,
    val isLocked: Boolean = false,
    val isSolo: Boolean = false,
    val is3DEnabled: Boolean = false,
    val isClippingMask: Boolean = false,
    val motionBlurEnabled: Boolean = false,
    val blendMode: BlendMode = BlendMode.NORMAL,
    val transform: Transform3D = Transform3D(),
    val style: LayerStyle = LayerStyle(),
    val masks: List<MaskSpec> = emptyList(),
    val textSpec: TextSpec? = null,
    val lightSpec: LightSpec? = null,
    val cameraSpec: CameraSpec? = null,
    val depthSpec: DepthSpec? = null,
    val rotoSpec: RotoSpec? = null,
    val effects: List<AppliedEffect> = emptyList(),
    val animationLanes: List<AnimationLane> = emptyList(),
    val expressions: List<ExpressionSpec> = emptyList()
)

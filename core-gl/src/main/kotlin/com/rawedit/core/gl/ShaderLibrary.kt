package com.rawedit.core.gl

import com.rawedit.core.model.PluginEffect
import com.rawedit.core.model.PluginParamType
import com.rawedit.core.model.PluginParameter

object ShaderLibrary {
    const val DEFAULT_VERTEX_SHADER = """
        attribute vec4 aPosition;
        attribute vec2 aTexCoord;
        varying vec2 vTex;
        void main() {
            gl_Position = aPosition;
            vTex = aTexCoord;
        }
    """

    const val PASSTHROUGH_FRAGMENT_SHADER = """
        precision mediump float;
        varying vec2 vTex;
        uniform sampler2D uTexture;
        uniform float uOpacity;
        void main() {
            vec4 c = texture2D(uTexture, vTex);
            gl_FragColor = vec4(c.rgb, c.a * uOpacity);
        }
    """

    val builtInEffects: List<PluginEffect> = listOf(
        PluginEffect(
            id = "builtin_glow",
            name = "Bloom Glow",
            category = "Glow & Light",
            fragmentShader = """
                precision mediump float;
                varying vec2 vTex;
                uniform sampler2D uTexture;
                uniform vec2 uTexelSize;
                uniform float uAmount;
                uniform float uThreshold;
                void main() {
                    vec4 base = texture2D(uTexture, vTex);
                    vec2 o = uTexelSize * 4.0;
                    vec3 acc = vec3(0.0);
                    acc += texture2D(uTexture, vTex + vec2(o.x, o.y)).rgb;
                    acc += texture2D(uTexture, vTex + vec2(-o.x, o.y)).rgb;
                    acc += texture2D(uTexture, vTex + vec2(o.x, -o.y)).rgb;
                    acc += texture2D(uTexture, vTex + vec2(-o.x, -o.y)).rgb;
                    vec3 bloom = max((acc * 0.25) - uThreshold, 0.0) * (1.0 / max(1.0 - uThreshold, 0.05));
                    gl_FragColor = vec4(clamp(base.rgb + bloom * uAmount, 0.0, 1.0), base.a);
                }
            """.trimIndent(),
            parameters = listOf(
                PluginParameter("uAmount", "Glow Intensity", "uAmount", PluginParamType.FLOAT, 0.6f, 0f, 2f),
                PluginParameter("uThreshold", "Threshold", "uThreshold", PluginParamType.FLOAT, 0.55f, 0.1f, 0.95f)
            )
        ),
        PluginEffect(
            id = "builtin_chromatic",
            name = "Chromatic Aberration",
            category = "Distortion & RGB",
            fragmentShader = """
                precision mediump float;
                varying vec2 vTex;
                uniform sampler2D uTexture;
                uniform float uAmount;
                uniform float uAngle;
                void main() {
                    float rad = radians(uAngle);
                    vec2 dir = vec2(cos(rad), sin(rad)) * (uAmount * 0.025);
                    float r = texture2D(uTexture, clamp(vTex + dir, 0.0, 1.0)).r;
                    float g = texture2D(uTexture, vTex).g;
                    float b = texture2D(uTexture, clamp(vTex - dir, 0.0, 1.0)).b;
                    float a = texture2D(uTexture, vTex).a;
                    gl_FragColor = vec4(r, g, b, a);
                }
            """.trimIndent(),
            parameters = listOf(
                PluginParameter("uAmount", "RGB Split", "uAmount", PluginParamType.FLOAT, 0.35f, 0f, 1.5f),
                PluginParameter("uAngle", "Angle (deg)", "uAngle", PluginParamType.FLOAT, 0f, 0f, 360f)
            )
        ),
        PluginEffect(
            id = "builtin_zoom_blur",
            name = "Zoom Blur",
            category = "Blur & Motion",
            fragmentShader = """
                precision mediump float;
                varying vec2 vTex;
                uniform sampler2D uTexture;
                uniform float uAmount;
                uniform vec2 uCenter;
                void main() {
                    vec2 delta = (vTex - uCenter) * (uAmount * 0.06);
                    vec4 sum = vec4(0.0);
                    for (int i = 0; i < 6; i++) {
                        float t = float(i) / 5.0;
                        sum += texture2D(uTexture, clamp(vTex - delta * t, 0.0, 1.0));
                    }
                    gl_FragColor = sum / 6.0;
                }
            """.trimIndent(),
            parameters = listOf(
                PluginParameter("uAmount", "Blur Strength", "uAmount", PluginParamType.FLOAT, 0.4f, 0f, 1.5f),
                PluginParameter("uCenter", "Focal Center", "uCenter", PluginParamType.VEC2, 0.5f, 0f, 1f)
            )
        ),
        PluginEffect(
            id = "builtin_chroma_key",
            name = "Chroma Key",
            category = "Keying & Matte",
            fragmentShader = """
                precision mediump float;
                varying vec2 vTex;
                uniform sampler2D uTexture;
                uniform vec3 uKeyColor;
                uniform float uSimilarity;
                uniform float uSmoothness;
                void main() {
                    vec4 c = texture2D(uTexture, vTex);
                    float d = distance(c.rgb, uKeyColor);
                    float alpha = smoothstep(uSimilarity, uSimilarity + max(uSmoothness, 0.01), d);
                    gl_FragColor = vec4(c.rgb, c.a * alpha);
                }
            """.trimIndent(),
            parameters = listOf(
                PluginParameter("uKeyColor", "Key Color", "uKeyColor", PluginParamType.COLOR, defaultColorHex = 0xFF00D64F),
                PluginParameter("uSimilarity", "Similarity", "uSimilarity", PluginParamType.FLOAT, 0.25f, 0.01f, 0.9f),
                PluginParameter("uSmoothness", "Edge Smoothness", "uSmoothness", PluginParamType.FLOAT, 0.12f, 0.01f, 0.5f)
            )
        ),
        PluginEffect(
            id = "builtin_color_grade",
            name = "Exposure & Grade",
            category = "Color",
            fragmentShader = """
                precision mediump float;
                varying vec2 vTex;
                uniform sampler2D uTexture;
                uniform float uExposure;
                uniform float uSaturation;
                uniform float uContrast;
                void main() {
                    vec4 c = texture2D(uTexture, vTex);
                    vec3 rgb = c.rgb * pow(2.0, (uExposure - 0.5) * 2.0);
                    rgb = (rgb - 0.5) * (0.5 + uContrast) + 0.5;
                    float luma = dot(rgb, vec3(0.299, 0.587, 0.114));
                    rgb = mix(vec3(luma), rgb, uSaturation * 2.0);
                    gl_FragColor = vec4(clamp(rgb, 0.0, 1.0), c.a);
                }
            """.trimIndent(),
            parameters = listOf(
                PluginParameter("uExposure", "Exposure", "uExposure", PluginParamType.FLOAT, 0.5f, 0f, 1f),
                PluginParameter("uSaturation", "Saturation", "uSaturation", PluginParamType.FLOAT, 0.5f, 0f, 1f),
                PluginParameter("uContrast", "Contrast", "uContrast", PluginParamType.FLOAT, 0.5f, 0f, 1f)
            )
        ),
        PluginEffect(
            id = "builtin_depth_fog",
            name = "3D Depth Fog & Vignette",
            category = "3D & Depth",
            fragmentShader = """
                precision mediump float;
                varying vec2 vTex;
                uniform sampler2D uTexture;
                uniform float uFogDensity;
                uniform float uVignette;
                uniform vec3 uFogColor;
                void main() {
                    vec4 c = texture2D(uTexture, vTex);
                    float dist = distance(vTex, vec2(0.5));
                    float vig = smoothstep(0.9, 0.25, dist * (0.6 + uVignette));
                    vec3 graded = mix(c.rgb * vig, uFogColor, clamp(uFogDensity * dist * 1.4, 0.0, 0.85));
                    gl_FragColor = vec4(graded, c.a);
                }
            """.trimIndent(),
            parameters = listOf(
                PluginParameter("uFogDensity", "Fog Density", "uFogDensity", PluginParamType.FLOAT, 0.25f, 0f, 1f),
                PluginParameter("uVignette", "Vignette", "uVignette", PluginParamType.FLOAT, 0.4f, 0f, 1f),
                PluginParameter("uFogColor", "Fog Color", "uFogColor", PluginParamType.COLOR, defaultColorHex = 0xFF101828)
            )
        )
    )

    fun findBuiltIn(effectId: String): PluginEffect? = builtInEffects.firstOrNull { it.id == effectId }
}

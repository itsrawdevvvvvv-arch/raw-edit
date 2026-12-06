package com.rawedit.core.plugins

import com.rawedit.core.security.PluginApiKeyVault
import org.mozilla.javascript.ClassShutter
import org.mozilla.javascript.Context
import org.mozilla.javascript.ScriptableObject

/**
 * Sandboxed Mozilla Rhino JS runner for plugin hooks and parameter expressions.
 * Provides safe, read-only access to the plugin's own attached API keys via `rawedit.getApiKey(slot)`.
 */
class PluginJsRuntime(
    private val apiKeyVault: PluginApiKeyVault
) {
    private val sandboxShutter = ClassShutter { fullClassName ->
        // Block arbitrary Java reflection, Runtime, File, Process, Network classes from scripts
        fullClassName.startsWith("java.lang.Math") ||
            fullClassName == "java.lang.String" ||
            fullClassName == "java.lang.Number"
    }

    data class ScriptEvalResult(
        val uniforms: Map<String, Float> = emptyMap(),
        val logLine: String? = null,
        val error: String? = null
    )

    fun evaluatePluginScript(
        suiteId: String,
        scriptSource: String,
        timeSec: Float,
        params: Map<String, Float>,
        textParams: Map<String, String> = emptyMap()
    ): ScriptEvalResult {
        if (scriptSource.isBlank()) return ScriptEvalResult()
        val rhino = Context.enter()
        return try {
            rhino.optimizationLevel = -1 // Interpreted mode required on Android Dalvik/ART
            rhino.maximumInterpreterStackDepth = 64
            rhino.setClassShutter(sandboxShutter)

            val scope = rhino.initStandardObjects()
            val bridge = HostBridge(suiteId, apiKeyVault, timeSec, params, textParams)
            ScriptableObject.putProperty(scope, "rawedit", Context.javaToJS(bridge, scope))
            ScriptableObject.putProperty(scope, "time", timeSec.toDouble())

            rhino.evaluateString(scope, scriptSource, "plugin_$suiteId.js", 1, null)
            ScriptEvalResult(
                uniforms = bridge.outputUniforms.toMap(),
                logLine = bridge.logs.lastOrNull()
            )
        } catch (t: Throwable) {
            ScriptEvalResult(error = t.message ?: "Plugin script error")
        } finally {
            Context.exit()
        }
    }

    class HostBridge(
        private val suiteId: String,
        private val vault: PluginApiKeyVault,
        val time: Float,
        private val params: Map<String, Float>,
        private val textParams: Map<String, String>
    ) {
        val outputUniforms = linkedMapOf<String, Float>()
        val logs = mutableListOf<String>()

        fun getApiKey(slotName: String): String = vault.getRawSecret(suiteId, slotName) ?: ""

        fun getEndpoint(slotName: String): String = vault.getEndpointOverride(suiteId, slotName) ?: ""

        fun hasApiKey(slotName: String): Boolean = !vault.getRawSecret(suiteId, slotName).isNullOrBlank()

        fun param(key: String, fallback: Double = 0.0): Double =
            (params[key]?.toDouble()) ?: fallback

        fun textParam(key: String, fallback: String = ""): String =
            textParams[key] ?: fallback

        fun setUniform(name: String, value: Double) {
            if (value.isFinite()) {
                outputUniforms[name] = value.toFloat()
            }
        }

        fun clamp(v: Double, lo: Double, hi: Double): Double = v.coerceIn(lo, hi)

        fun mix(a: Double, b: Double, t: Double): Double = a + (b - a) * t

        fun log(msg: String) {
            if (logs.size < 16) logs.add(msg.take(200))
        }
    }
}

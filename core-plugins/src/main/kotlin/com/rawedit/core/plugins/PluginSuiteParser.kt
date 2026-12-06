package com.rawedit.core.plugins

import com.rawedit.core.model.PluginEffect
import com.rawedit.core.model.PluginParamType
import com.rawedit.core.model.PluginParameter
import com.rawedit.core.model.PluginSuite
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.floatOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

sealed class SuiteParseResult {
    data class Success(val suite: PluginSuite) : SuiteParseResult()
    data class Error(val message: String) : SuiteParseResult()
}

/**
 * Parses .kfpack, .kfplug, and .rawplug ZIP archives containing suite.json + GLSL shaders.
 */
object PluginSuiteParser {
    private const val MAX_PACKAGE_BYTES = 4 * 1024 * 1024
    private val json = Json { ignoreUnknownKeys = true }

    private val uniformRegex = Regex(
        """\buniform\s+(?:(?:lowp|mediump|highp)\s+)?([A-Za-z_]\w*)\s+([^;]+);"""
    )

    private val systemUniforms = setOf(
        "uTexture", "uInput", "uPrev", "uTime", "uTexelSize", "uResolution",
        "uMvp", "uDepth", "uDepthTex", "uHasDepth", "uShowMatte"
    )

    fun parseArchive(
        inputStream: InputStream,
        fileName: String,
        sourcePath: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ): SuiteParseResult {
        val rawBytes = inputStream.readBytes()
        if (rawBytes.isEmpty()) {
            return SuiteParseResult.Error("Not a valid plugin file (empty archive).")
        }
        if (rawBytes.size > MAX_PACKAGE_BYTES) {
            return SuiteParseResult.Error("Plugin archive exceeds the 4 MB safety limit.")
        }

        val entries = linkedMapOf<String, String>()
        runCatching {
            ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    if (!entry.isDirectory) {
                        val cleanName = entry.name.trimStart('/')
                        if (cleanName.endsWith(".json", true) ||
                            cleanName.endsWith(".glsl", true) ||
                            cleanName.endsWith(".frag", true) ||
                            cleanName.endsWith(".js", true)
                        ) {
                            entries[cleanName] = zis.readBytes().decodeToString()
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        }.onFailure {
            return SuiteParseResult.Error("Corrupted plugin ZIP archive: ${it.message}")
        }

        if (entries.isEmpty()) {
            return SuiteParseResult.Error("Not a plugin file (no readable entries).")
        }

        val suiteJsonKey = entries.keys.firstOrNull {
            it.equals("suite.json", true) || it.endsWith("/suite.json", true)
        } ?: return SuiteParseResult.Error(
            "Invalid plugin package ($fileName missing suite.json)."
        )

        val rootObj = runCatching {
            json.parseToJsonElement(entries[suiteJsonKey]!!).jsonObject
        }.getOrElse {
            return SuiteParseResult.Error("Failed to parse suite metadata from suite.json.")
        }

        val suiteId = rootObj.str("id")
            ?: return SuiteParseResult.Error("Invalid suite package: missing or empty suite.json ID.")
        val suiteName = rootObj.str("name") ?: rootObj.str("title") ?: suiteId
        val version = rootObj.str("version") ?: "1.0.0"
        val author = rootObj.str("author") ?: "Community"
        val description = rootObj.str("description") ?: ""

        val apiSlots = mutableListOf<String>()
        rootObj["apiKeySlots"]?.let { el ->
            if (el is JsonArray) {
                el.mapNotNullTo(apiSlots) { it.jsonPrimitive.contentOrNull?.trim() }
            }
        }
        val requiresApiKey = rootObj["requiresApiKey"]?.jsonPrimitive?.booleanOrNull
            ?: apiSlots.isNotEmpty()
        if (requiresApiKey && apiSlots.isEmpty()) {
            apiSlots.add("PLUGIN_API_KEY")
        }

        val baseDir = suiteJsonKey.substringBeforeLast('/', "")
        val defaultJs = entries.entries.firstOrNull {
            it.key.endsWith("plugin.js", true)
        }?.value

        val parsedEffects = mutableListOf<PluginEffect>()
        val effectsArray = rootObj["effects"] as? JsonArray

        if (effectsArray != null && effectsArray.isNotEmpty()) {
            effectsArray.forEachIndexed { idx, elem ->
                val effObj = elem as? JsonObject ?: return@forEachIndexed
                val effId = effObj.str("id") ?: "${suiteId}_fx_$idx"
                val effName = effObj.str("name") ?: effObj.str("title") ?: "Effect ${idx + 1}"
                val category = effObj.str("category") ?: "Plugin FX"
                val shaderRel = effObj.str("shader") ?: effObj.str("shaderPath") ?: "shader.glsl"
                val inlineShader = effObj.str("fragmentShader")
                val shaderCode = inlineShader
                    ?: resolveTextEntry(entries, baseDir, shaderRel)
                    ?: resolveTextEntry(entries, baseDir, "shader.glsl")
                    ?: ""

                if (shaderCode.isBlank()) {
                    return SuiteParseResult.Error("Effect '$effName' has empty shader.glsl.")
                }

                val jsRel = effObj.str("script") ?: effObj.str("js")
                val jsCode = effObj.str("jsHookScript")
                    ?: jsRel?.let { resolveTextEntry(entries, baseDir, it) }
                    ?: defaultJs

                val explicitParams = parseParameters(effObj["parameters"] ?: effObj["params"])
                val params = explicitParams.ifEmpty { extractUniformParameters(shaderCode) }

                parsedEffects += PluginEffect(
                    id = effId,
                    name = effName,
                    category = category,
                    fragmentShader = shaderCode,
                    parameters = params,
                    jsHookScript = jsCode
                )
            }
        } else {
            val shaderRel = rootObj.str("shader") ?: "shader.glsl"
            val shaderCode = resolveTextEntry(entries, baseDir, shaderRel)
                ?: entries.entries.firstOrNull {
                    it.key.endsWith(".glsl", true) || it.key.endsWith(".frag", true)
                }?.value
                ?: ""
            if (shaderCode.isBlank()) {
                return SuiteParseResult.Error(
                    "Invalid effect suite package ($fileName missing valid shader.glsl)."
                )
            }
            val explicitParams = parseParameters(rootObj["parameters"] ?: rootObj["params"])
            val params = explicitParams.ifEmpty { extractUniformParameters(shaderCode) }
            parsedEffects += PluginEffect(
                id = "${suiteId}_main",
                name = suiteName,
                category = rootObj.str("category") ?: "Custom Shader",
                fragmentShader = shaderCode,
                parameters = params,
                jsHookScript = defaultJs
            )
        }

        val format = when {
            fileName.endsWith(".kfplug", true) -> ".kfplug"
            fileName.endsWith(".rawplug", true) -> ".rawplug"
            else -> ".kfpack"
        }

        return SuiteParseResult.Success(
            PluginSuite(
                id = suiteId,
                name = suiteName,
                version = version,
                author = author,
                description = description,
                sourceFormat = format,
                sourcePath = sourcePath,
                requiresApiKey = requiresApiKey,
                apiKeySlots = apiSlots.distinct(),
                effects = parsedEffects,
                enabled = true,
                installedAtMs = nowMs
            )
        )
    }

    fun extractUniformParameters(glsl: String): List<PluginParameter> {
        val out = mutableListOf<PluginParameter>()
        for (match in uniformRegex.findAll(glsl)) {
            val type = match.groupValues[1]
            val namesPart = match.groupValues[2]
            for (rawName in namesPart.split(',')) {
                val name = rawName.trim().substringBefore('[').trim()
                if (name.isEmpty() || name in systemUniforms) continue
                val cleanLabel = name
                    .removePrefix("u")
                    .replace(Regex("([a-z])([A-Z])"), "$1 $2")
                    .replace('_', ' ')
                    .trim()
                    .replaceFirstChar { it.uppercase() }
                    .ifEmpty { name }

                val paramType = when (type) {
                    "vec3", "vec4" -> if (name.contains("color", true)) PluginParamType.COLOR else PluginParamType.VEC2
                    "vec2" -> PluginParamType.VEC2
                    "bool" -> PluginParamType.BOOL
                    else -> PluginParamType.FLOAT
                }
                out += PluginParameter(
                    key = name,
                    label = cleanLabel,
                    uniformName = name,
                    type = paramType,
                    defaultValue = if (name.contains("amount", true) || name.contains("mix", true)) 0.5f else 0.35f,
                    minValue = 0f,
                    maxValue = if (name.contains("angle", true)) 360f else 1f
                )
            }
        }
        return out.distinctBy { it.key }
    }

    private fun parseParameters(element: JsonElement?): List<PluginParameter> {
        val arr = element as? JsonArray ?: return emptyList()
        return arr.mapIndexedNotNull { idx, item ->
            val obj = item as? JsonObject ?: return@mapIndexedNotNull null
            val key = obj.str("key") ?: obj.str("uniform") ?: obj.str("name") ?: "param_$idx"
            val label = obj.str("label") ?: obj.str("title") ?: key
            val uniformName = obj.str("uniform") ?: obj.str("uniformName") ?: key
            val typeStr = obj.str("type")?.uppercase() ?: "FLOAT"
            val pType = when (typeStr) {
                "COLOR" -> PluginParamType.COLOR
                "VEC2", "XY" -> PluginParamType.VEC2
                "BOOL", "BOOLEAN", "TOGGLE" -> PluginParamType.BOOL
                "CHOICE", "INT_CHOICE", "ENUM" -> PluginParamType.INT_CHOICE
                "STRING", "PROMPT", "TEXT", "STRING_PROMPT" -> PluginParamType.STRING_PROMPT
                else -> PluginParamType.FLOAT
            }
            val choices = (obj["choices"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                ?: emptyList()

            PluginParameter(
                key = key,
                label = label,
                uniformName = uniformName,
                type = pType,
                defaultValue = obj["default"]?.jsonPrimitive?.floatOrNull
                    ?: obj["defaultValue"]?.jsonPrimitive?.floatOrNull ?: 0.5f,
                minValue = obj["min"]?.jsonPrimitive?.floatOrNull
                    ?: obj["minValue"]?.jsonPrimitive?.floatOrNull ?: 0f,
                maxValue = obj["max"]?.jsonPrimitive?.floatOrNull
                    ?: obj["maxValue"]?.jsonPrimitive?.floatOrNull ?: 1f,
                defaultText = obj.str("defaultText") ?: "",
                choices = choices,
                description = obj.str("description") ?: ""
            )
        }
    }

    private fun resolveTextEntry(
        entries: Map<String, String>,
        baseDir: String,
        relPath: String
    ): String? {
        val cleanRel = relPath.trimStart('/')
        val candidate = if (baseDir.isEmpty()) cleanRel else "$baseDir/$cleanRel"
        return entries[candidate] ?: entries[cleanRel]
            ?: entries.entries.firstOrNull { it.key.endsWith("/$cleanRel", true) }?.value
    }

    private fun JsonObject.str(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
}

package com.rawedit.core.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.rawedit.core.model.PluginApiKeyEntry
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
private data class StoredKeyRecord(
    val slotName: String,
    val secretValue: String,
    val endpointOverride: String? = null,
    val updatedAtMs: Long
)

interface SecretBackingStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun remove(key: String)
    fun allKeys(): Set<String>
}

class SharedPrefsSecretBackingStore(
    private val prefs: SharedPreferences
) : SecretBackingStore {
    override fun getString(key: String): String? = prefs.getString(key, null)

    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }

    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }

    override fun allKeys(): Set<String> = prefs.all.keys
}

/**
 * Hardware-backed encrypted per-plugin API key vault.
 * Keys are strictly scoped by plugin suite ID and never written to project/preset exports.
 */
class PluginApiKeyVault(
    private val store: SecretBackingStore
) {
    private val json = Json { ignoreUnknownKeys = true }

    fun saveApiKey(
        suiteId: String,
        slotName: String,
        secretValue: String,
        endpointOverride: String? = null,
        nowMs: Long = System.currentTimeMillis()
    ) {
        require(suiteId.isNotBlank()) { "suiteId cannot be blank" }
        require(slotName.isNotBlank()) { "slotName cannot be blank" }
        require(secretValue.isNotBlank()) { "API key value cannot be blank" }

        val cleanSlot = slotName.trim()
        val record = StoredKeyRecord(
            slotName = cleanSlot,
            secretValue = secretValue.trim(),
            endpointOverride = endpointOverride?.trim()?.takeIf { it.isNotEmpty() },
            updatedAtMs = nowMs
        )
        store.putString(storageKey(suiteId, cleanSlot), json.encodeToString(record))
    }

    fun getRawSecret(suiteId: String, slotName: String): String? {
        val raw = store.getString(storageKey(suiteId, slotName.trim())) ?: return null
        return runCatching { json.decodeFromString<StoredKeyRecord>(raw).secretValue }.getOrNull()
    }

    fun getEndpointOverride(suiteId: String, slotName: String): String? {
        val raw = store.getString(storageKey(suiteId, slotName.trim())) ?: return null
        return runCatching { json.decodeFromString<StoredKeyRecord>(raw).endpointOverride }.getOrNull()
    }

    fun listKeysForPlugin(suiteId: String): List<PluginApiKeyEntry> {
        val prefix = keyPrefix(suiteId)
        return store.allKeys()
            .filter { it.startsWith(prefix) }
            .mapNotNull { fullKey ->
                val raw = store.getString(fullKey) ?: return@mapNotNull null
                runCatching {
                    val rec = json.decodeFromString<StoredKeyRecord>(raw)
                    PluginApiKeyEntry(
                        slotName = rec.slotName,
                        maskedPreview = maskSecret(rec.secretValue),
                        endpointOverride = rec.endpointOverride,
                        updatedAtMs = rec.updatedAtMs
                    )
                }.getOrNull()
            }
            .sortedBy { it.slotName }
    }

    fun removeApiKey(suiteId: String, slotName: String) {
        store.remove(storageKey(suiteId, slotName.trim()))
    }

    fun clearPluginKeys(suiteId: String) {
        val prefix = keyPrefix(suiteId)
        store.allKeys()
            .filter { it.startsWith(prefix) }
            .forEach { store.remove(it) }
    }

    fun hasAnyKey(suiteId: String): Boolean {
        val prefix = keyPrefix(suiteId)
        return store.allKeys().any { it.startsWith(prefix) }
    }

    companion object {
        fun createAndroidVault(context: Context): PluginApiKeyVault {
            val masterKey = MasterKey.Builder(context.applicationContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            val prefs = EncryptedSharedPreferences.create(
                context.applicationContext,
                "rawedit_plugin_api_vault",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            return PluginApiKeyVault(SharedPrefsSecretBackingStore(prefs))
        }

        fun maskSecret(secret: String): String {
            val trimmed = secret.trim()
            if (trimmed.length <= 6) return "••••••"
            val prefix = trimmed.take(4)
            val suffix = trimmed.takeLast(3)
            return "$prefix••••••$suffix"
        }

        private fun keyPrefix(suiteId: String) = "plugin_key::$suiteId::"
        private fun storageKey(suiteId: String, slotName: String) = "${keyPrefix(suiteId)}$slotName"
    }
}

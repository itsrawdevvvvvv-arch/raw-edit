package com.rawedit.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemorySecretStore : SecretBackingStore {
    private val map = linkedMapOf<String, String>()
    override fun getString(key: String): String? = map[key]
    override fun putString(key: String, value: String) {
        map[key] = value
    }
    override fun remove(key: String) {
        map.remove(key)
    }
    override fun allKeys(): Set<String> = map.keys.toSet()
}

class PluginApiKeyVaultTest {
    @Test
    fun `stores masks and isolates api keys per plugin`() {
        val vault = PluginApiKeyVault(InMemorySecretStore())
        vault.saveApiKey(
            suiteId = "suite.ai.style",
            slotName = "GEMINI_API_KEY",
            secretValue = "AIzaTestKey123456789XYZ",
            endpointOverride = "https://generativelanguage.googleapis.com",
            nowMs = 1000L
        )
        vault.saveApiKey(
            suiteId = "suite.other",
            slotName = "CUSTOM_TOKEN",
            secretValue = "tok_987654321",
            nowMs = 2000L
        )

        val entries = vault.listKeysForPlugin("suite.ai.style")
        assertEquals(1, entries.size)
        assertEquals("AIza••••••XYZ", entries[0].maskedPreview)
        assertEquals("https://generativelanguage.googleapis.com", entries[0].endpointOverride)
        assertEquals("AIzaTestKey123456789XYZ", vault.getRawSecret("suite.ai.style", "GEMINI_API_KEY"))
        assertNull(vault.getRawSecret("suite.other", "GEMINI_API_KEY"))

        vault.clearPluginKeys("suite.ai.style")
        assertFalse(vault.hasAnyKey("suite.ai.style"))
        assertTrue(vault.hasAnyKey("suite.other"))
    }
}

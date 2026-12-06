package com.rawedit.core.plugins

import com.rawedit.core.model.PluginParamType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PluginSuiteParserTest {
    @Test
    fun `parses kfpack archive with suite json and shader glsl`() {
        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("suite.json"))
            zos.write(
                """
                {
                  "id": "com.test.chromatic",
                  "name": "Test Chromatic Suite",
                  "version": "1.2.0",
                  "author": "Tester",
                  "requiresApiKey": true,
                  "apiKeySlots": ["MY_TOKEN"],
                  "shader": "shader.glsl"
                }
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("shader.glsl"))
            zos.write(
                """
                precision mediump float;
                uniform sampler2D uTexture;
                uniform float uAmount;
                uniform vec3 uTintColor;
                varying vec2 vTex;
                void main() {
                    gl_FragColor = texture2D(uTexture, vTex) * vec4(uTintColor, 1.0);
                }
                """.trimIndent().toByteArray()
            )
            zos.closeEntry()
        }

        val result = PluginSuiteParser.parseArchive(
            baos.toByteArray().inputStream(),
            fileName = "chromatic.kfpack"
        )
        assertTrue(result is SuiteParseResult.Success)
        val suite = (result as SuiteParseResult.Success).suite
        assertEquals("com.test.chromatic", suite.id)
        assertEquals(".kfpack", suite.sourceFormat)
        assertTrue(suite.requiresApiKey)
        assertEquals(listOf("MY_TOKEN"), suite.apiKeySlots)
        assertEquals(1, suite.effects.size)
        val params = suite.effects[0].parameters
        assertEquals(2, params.size)
        assertEquals(PluginParamType.FLOAT, params[0].type)
        assertEquals(PluginParamType.COLOR, params[1].type)
    }
}

package com.rawedit.core.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Lightweight OpenGL ES 2.0 quad & shader program cache with bounded resource cleanup
 * designed for low-RAM devices during frame-by-frame export.
 */
class GlFrameRenderer {
    private val quadVertices: FloatBuffer = ByteBuffer
        .allocateDirect(16 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(
                floatArrayOf(
                    // X, Y, U, V
                    -1f, -1f, 0f, 0f,
                     1f, -1f, 1f, 0f,
                    -1f,  1f, 0f, 1f,
                     1f,  1f, 1f, 1f
                )
            )
            position(0)
        }

    private val programCache = HashMap<String, Int>()

    fun renderProceduralMotionFrame(
        width: Int,
        height: Int,
        timeSec: Float,
        bgColorHex: Long,
        accentColorHex: Long,
        layerCount: Int
    ) {
        GLES20.glViewport(0, 0, width, height)
        val r = ((bgColorHex shr 16) and 0xFF) / 255f
        val g = ((bgColorHex shr 8) and 0xFF) / 255f
        val b = (bgColorHex and 0xFF) / 255f
        GLES20.glClearColor(r, g, b, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)

        val frag = """
            precision mediump float;
            varying vec2 vTex;
            uniform float uTime;
            uniform vec3 uAccent;
            uniform float uLayers;
            void main() {
                vec2 uv = vTex - 0.5;
                float wave = 0.5 + 0.5 * sin(uv.x * 6.2831 + uTime * 2.2 + cos(uv.y * 5.0 - uTime));
                float ring = smoothstep(0.45, 0.12, length(uv) - 0.04 * sin(uTime * 3.0));
                vec3 col = mix(vec3(0.05, 0.06, 0.10), uAccent, (wave * 0.35 + ring * 0.55) * min(1.0, 0.4 + uLayers * 0.12));
                gl_FragColor = vec4(col, 1.0);
            }
        """.trimIndent()

        val program = getOrCompileProgram("procedural_bg", frag) ?: return
        GLES20.glUseProgram(program)

        val posLoc = GLES20.glGetAttribLocation(program, "aPosition")
        val texLoc = GLES20.glGetAttribLocation(program, "aTexCoord")

        quadVertices.position(0)
        GLES20.glEnableVertexAttribArray(posLoc)
        GLES20.glVertexAttribPointer(posLoc, 2, GLES20.GL_FLOAT, false, 16, quadVertices)

        quadVertices.position(2)
        GLES20.glEnableVertexAttribArray(texLoc)
        GLES20.glVertexAttribPointer(texLoc, 2, GLES20.GL_FLOAT, false, 16, quadVertices)

        val ar = ((accentColorHex shr 16) and 0xFF) / 255f
        val ag = ((accentColorHex shr 8) and 0xFF) / 255f
        val ab = (accentColorHex and 0xFF) / 255f

        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uTime"), timeSec)
        GLES20.glUniform3f(GLES20.glGetUniformLocation(program, "uAccent"), ar, ag, ab)
        GLES20.glUniform1f(GLES20.glGetUniformLocation(program, "uLayers"), layerCount.toFloat())

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

        GLES20.glDisableVertexAttribArray(posLoc)
        GLES20.glDisableVertexAttribArray(texLoc)
    }

    private fun getOrCompileProgram(key: String, fragSource: String): Int? {
        programCache[key]?.let { return it }
        val vs = compile(GLES20.GL_VERTEX_SHADER, ShaderLibrary.DEFAULT_VERTEX_SHADER)
        val fs = compile(GLES20.GL_FRAGMENT_SHADER, fragSource)
        if (vs == 0 || fs == 0) return null
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        programCache[key] = program
        return program
    }

    private fun compile(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, src)
        GLES20.glCompileShader(s)
        val ok = IntArray(1)
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0)
        if (ok[0] == 0) {
            GLES20.glDeleteShader(s)
            return 0
        }
        return s
    }

    fun release() {
        programCache.values.forEach { GLES20.glDeleteProgram(it) }
        programCache.clear()
    }
}

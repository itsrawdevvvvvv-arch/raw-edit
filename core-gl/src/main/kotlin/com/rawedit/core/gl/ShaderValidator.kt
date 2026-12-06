package com.rawedit.core.gl

import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20

data class ShaderValidationResult(
    val valid: Boolean,
    val log: String
)

/**
 * Offscreen EGL14 validator to test-compile custom .kfpack/.kfplug fragment shaders safely.
 */
object ShaderValidator {
    fun testCompileFragmentShader(fragmentSource: String): ShaderValidationResult {
        var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var context: EGLContext = EGL14.EGL_NO_CONTEXT
        var surface: EGLSurface = EGL14.EGL_NO_SURFACE
        return try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                return ShaderValidationResult(false, "EGL initialization failed")
            }

            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfigs = IntArray(1)
            if (!EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfigs, 0) || configs[0] == null) {
                return ShaderValidationResult(false, "No EGL ES2 config available")
            }

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            context = EGL14.eglCreateContext(display, configs[0], EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            val pbufferAttribs = intArrayOf(EGL14.EGL_WIDTH, 16, EGL14.EGL_HEIGHT, 16, EGL14.EGL_NONE)
            surface = EGL14.eglCreatePbufferSurface(display, configs[0], pbufferAttribs, 0)
            EGL14.eglMakeCurrent(display, surface, surface, context)

            val vs = compileShader(GLES20.GL_VERTEX_SHADER, ShaderLibrary.DEFAULT_VERTEX_SHADER)
            val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
            if (vs.first == 0) return ShaderValidationResult(false, "Vertex shader error: ${vs.second}")
            if (fs.first == 0) {
                GLES20.glDeleteShader(vs.first)
                return ShaderValidationResult(false, fs.second)
            }

            val program = GLES20.glCreateProgram()
            GLES20.glAttachShader(program, vs.first)
            GLES20.glAttachShader(program, fs.first)
            GLES20.glLinkProgram(program)

            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
            val linkLog = GLES20.glGetProgramInfoLog(program)

            GLES20.glDeleteShader(vs.first)
            GLES20.glDeleteShader(fs.first)
            GLES20.glDeleteProgram(program)

            if (linkStatus[0] == GLES20.GL_TRUE) {
                ShaderValidationResult(true, "Shader compiled and linked cleanly.")
            } else {
                ShaderValidationResult(false, linkLog.ifBlank { "Program link failed" })
            }
        } catch (t: Throwable) {
            ShaderValidationResult(false, t.message ?: "Shader validation error")
        } finally {
            if (display !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (surface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                if (context !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                EGL14.eglTerminate(display)
            }
        }
    }

    private fun compileShader(type: Int, source: String): Pair<Int, String> {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        return if (compiled[0] == GLES20.GL_TRUE) {
            shader to "OK"
        } else {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            0 to log.ifBlank { "Compile error" }
        }
    }
}

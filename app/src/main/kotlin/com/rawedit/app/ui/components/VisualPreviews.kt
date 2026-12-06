package com.rawedit.app.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.rawedit.app.engine.KeyframeSolver
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.model.BezierHandles
import com.rawedit.core.model.BlendMode
import com.rawedit.core.model.PluginParamType
import com.rawedit.core.model.PluginParameter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.cos
import kotlin.math.sin

data class CatalogEffectItem(
    val id: String,
    val name: String,
    val category: String,
    val previewStyle: String,
    val parameters: List<PluginParameter>
)

object FullEffectCatalog {
    private val amt = PluginParameter("uAmount", "Amount", "uAmount", PluginParamType.FLOAT, 0.55f, 0f, 1.5f)
    private val rad = PluginParameter("uRadius", "Radius", "uRadius", PluginParamType.FLOAT, 0.45f, 0f, 1f)
    private val ang = PluginParameter("uAngle", "Angle", "uAngle", PluginParamType.FLOAT, 45f, 0f, 360f)

    val allEffects: List<CatalogEffectItem> = listOf(
        // Popular / Transition / Stylize
        CatalogEffectItem("builtin_glow", "Glow", "Stylize", "glow", listOf(amt, PluginParameter("uThreshold", "Threshold", "uThreshold", PluginParamType.FLOAT, 0.5f, 0.1f, 0.95f))),
        CatalogEffectItem("builtin_gaussian_blur", "Gaussian Blur", "Blur", "blur", listOf(rad)),
        CatalogEffectItem("builtin_zoom_blur", "Zoom Blur", "Blur", "zoom_blur", listOf(amt, PluginParameter("uCenter", "Center", "uCenter", PluginParamType.VEC2, 0.5f, 0f, 1f))),
        CatalogEffectItem("builtin_edge_softness", "Edge Softness", "Blur", "blur", listOf(rad)),
        CatalogEffectItem("builtin_drop_shadow", "Drop Shadow", "Stylize", "shadow", listOf(amt, rad)),
        CatalogEffectItem("builtin_jolt", "Jolt", "Distort", "chromatic", listOf(amt)),
        CatalogEffectItem("builtin_shatter", "Shatter", "Stylize", "shatter", listOf(amt, rad)),
        CatalogEffectItem("builtin_linear_wipe", "Linear Wipe", "Stylize", "wipe", listOf(amt, ang)),
        CatalogEffectItem("builtin_fill", "Fill", "Color", "fill", listOf(PluginParameter("uColor", "Color", "uColor", PluginParamType.COLOR, defaultColorHex = 0xFF2196F3), amt)),
        CatalogEffectItem("builtin_vignette", "Vignette", "Stylize", "vignette", listOf(amt, rad)),

        // Color
        CatalogEffectItem("builtin_color_grade", "Levels", "Color", "contrast", listOf(amt, rad)),
        CatalogEffectItem("builtin_gamma", "Gamma & Exposure", "Color", "exposure", listOf(amt)),
        CatalogEffectItem("builtin_hsl", "HSL Colors", "Color", "hue", listOf(amt, rad)),
        CatalogEffectItem("builtin_invert", "Invert", "Color", "invert", listOf(amt)),
        CatalogEffectItem("builtin_spot_exp", "Spot Exposure", "Color", "exposure", listOf(amt, rad)),
        CatalogEffectItem("builtin_grad_exp", "Gradient Exposure", "Color", "vignette", listOf(amt)),
        CatalogEffectItem("builtin_posterize", "Posterize", "Color", "posterize", listOf(amt)),
        CatalogEffectItem("builtin_threshold", "Threshold", "Color", "threshold", listOf(amt)),
        CatalogEffectItem("builtin_noise", "Noise", "Stylize", "noise", listOf(amt)),
        CatalogEffectItem("builtin_change_color", "Change to Color", "Color", "hue", listOf(amt)),
        CatalogEffectItem("builtin_color_neutral", "Color Neutralizer", "Color", "exposure", listOf(amt)),
        CatalogEffectItem("builtin_chromatic", "Color Offset", "Color", "chromatic", listOf(amt, ang)),
        CatalogEffectItem("builtin_kernel", "Kernel", "Stylize", "sharpen", listOf(amt)),
        CatalogEffectItem("builtin_spectral", "Spectral Map", "Color", "spectral", listOf(amt)),

        // Distort & 3D
        CatalogEffectItem("builtin_bend", "Bend", "Distort", "warp", listOf(amt, ang)),
        CatalogEffectItem("builtin_curl", "Curl", "Distort", "warp", listOf(amt)),
        CatalogEffectItem("builtin_bender", "Bender", "Distort", "warp", listOf(amt)),
        CatalogEffectItem("builtin_page_turn", "Page Turn", "Distort", "wipe", listOf(amt)),
        CatalogEffectItem("builtin_squeeze", "Squeeze", "Distort", "warp", listOf(amt)),
        CatalogEffectItem("builtin_disp_map", "Displacement Map", "Distort", "ripple", listOf(amt)),
        CatalogEffectItem("builtin_offset", "Offset", "Distort", "offset", listOf(amt)),
        CatalogEffectItem("builtin_ripple", "Circular Ripple", "Distort", "ripple", listOf(amt, rad)),
        CatalogEffectItem("builtin_swirl", "Swirl", "Distort", "ripple", listOf(amt, ang)),
        CatalogEffectItem("builtin_corner_pin", "Corner Pin", "Distort", "warp", listOf(amt)),
        CatalogEffectItem("builtin_mirror", "Mirror", "Distort", "mirror", listOf(amt)),
        CatalogEffectItem("builtin_optics", "Optics Comp.", "Distort", "vignette", listOf(amt)),

        // 3D & Depth
        CatalogEffectItem("builtin_constellation", "Constellation", "3D & Depth", "constellation", listOf(amt)),
        CatalogEffectItem("builtin_water_floor", "Water Floor", "3D & Depth", "water", listOf(amt)),
        CatalogEffectItem("builtin_depth_fog", "Depth Map", "3D & Depth", "depth", listOf(amt, rad)),
        CatalogEffectItem("builtin_drizzle", "Drizzle", "3D & Depth", "noise", listOf(amt)),
        CatalogEffectItem("builtin_caustics", "Caustics", "3D & Depth", "spectral", listOf(amt)),

        // Keying
        CatalogEffectItem("builtin_chroma_key", "Chroma Key", "Keying", "chroma", listOf(PluginParameter("uKeyColor", "Key Color", "uKeyColor", PluginParamType.COLOR, defaultColorHex = 0xFF00D64F), amt)),
        CatalogEffectItem("builtin_luma_key", "Luma Key", "Keying", "threshold", listOf(amt)),
        CatalogEffectItem("builtin_simple_choker", "Simple Choker", "Keying", "chroma", listOf(amt)),
        CatalogEffectItem("builtin_matte_choker", "Matte Choker", "Keying", "chroma", listOf(amt)),
        CatalogEffectItem("builtin_set_matte", "Set Matte", "Keying", "chroma", listOf(amt))
    )

    val categories = listOf("All", "Presets", "Blur", "Color", "Stylize", "Distort", "3D & Depth", "Keying", "Plugins")
}

object VisualThumbnailFactory {
    private val cache = HashMap<String, Bitmap>()

    fun getEffectPreview(styleKey: String): Bitmap {
        cache["fx_$styleKey"]?.let { return it }
        val w = 180
        val h = 140
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        drawBaseArt(c, w, h)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        when (styleKey) {
            "glow" -> {
                paint.shader = RadialGradient(w * 0.55f, h * 0.4f, w * 0.5f, intArrayOf(AndroidColor.argb(210, 255, 220, 120), AndroidColor.TRANSPARENT), null, Shader.TileMode.CLAMP)
                c.drawCircle(w * 0.55f, h * 0.4f, w * 0.5f, paint)
            }
            "chromatic" -> {
                paint.color = AndroidColor.argb(110, 255, 40, 90)
                c.drawCircle(w * 0.48f, h * 0.46f, 34f, paint)
                paint.color = AndroidColor.argb(110, 40, 220, 255)
                c.drawCircle(w * 0.58f, h * 0.46f, 34f, paint)
            }
            "invert" -> {
                paint.colorFilter = ColorMatrixColorFilter(
                    ColorMatrix(
                        floatArrayOf(
                            -1f, 0f, 0f, 0f, 255f,
                            0f, -1f, 0f, 0f, 255f,
                            0f, 0f, -1f, 0f, 255f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                )
                c.drawBitmap(bmp.copy(Bitmap.Config.ARGB_8888, false), 0f, 0f, paint)
            }
            "hue", "spectral" -> {
                val cm = ColorMatrix().apply { setRotate(0, 130f); setRotate(2, -90f) }
                paint.colorFilter = ColorMatrixColorFilter(cm)
                c.drawBitmap(bmp.copy(Bitmap.Config.ARGB_8888, false), 0f, 0f, paint)
            }
            "threshold", "posterize" -> {
                val cm = ColorMatrix().apply { setSaturation(0f) }
                paint.colorFilter = ColorMatrixColorFilter(cm)
                c.drawBitmap(bmp.copy(Bitmap.Config.ARGB_8888, false), 0f, 0f, paint)
                paint.colorFilter = null
                paint.color = AndroidColor.argb(90, 255, 255, 255)
                c.drawRect(0f, 0f, w.toFloat(), h * 0.35f, paint)
            }
            "vignette" -> {
                paint.shader = RadialGradient(w / 2f, h / 2f, w * 0.65f, intArrayOf(AndroidColor.TRANSPARENT, AndroidColor.argb(215, 0, 0, 0)), null, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            "ripple", "warp" -> {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 3f
                for (r in 14..70 step 14) {
                    paint.color = AndroidColor.argb(140, 120, 220, 255)
                    c.drawCircle(w / 2f, h / 2f, r.toFloat(), paint)
                }
            }
            "wipe" -> {
                paint.color = AndroidColor.argb(200, 18, 18, 22)
                c.drawRect(w * 0.52f, 0f, w.toFloat(), h.toFloat(), paint)
            }
            "chroma" -> {
                c.drawColor(AndroidColor.rgb(24, 150, 72))
                paint.color = AndroidColor.rgb(255, 196, 150)
                c.drawCircle(w / 2f, h * 0.42f, 24f, paint)
                paint.color = AndroidColor.rgb(40, 120, 240)
                c.drawRoundRect(w * 0.3f, h * 0.6f, w * 0.7f, h.toFloat(), 20f, 20f, paint)
            }
            "depth" -> {
                paint.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), AndroidColor.rgb(20, 20, 25), AndroidColor.rgb(235, 235, 245), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
                paint.shader = null
                paint.color = AndroidColor.WHITE
                c.drawCircle(w * 0.5f, h * 0.5f, 30f, paint)
            }
            "constellation" -> {
                c.drawColor(AndroidColor.rgb(8, 10, 18))
                paint.color = AndroidColor.WHITE
                paint.strokeWidth = 1.5f
                val pts = listOf(30f to 30f, 80f to 24f, 140f to 52f, 55f to 95f, 120f to 108f)
                for (i in 0 until pts.size - 1) {
                    c.drawLine(pts[i].first, pts[i].second, pts[i + 1].first, pts[i + 1].second, paint)
                    c.drawCircle(pts[i].first, pts[i].second, 3.5f, paint)
                }
            }
            "shatter" -> {
                paint.color = AndroidColor.argb(170, 255, 255, 255)
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 2f
                c.drawLine(20f, 20f, 150f, 115f, paint)
                c.drawLine(140f, 15f, 45f, 120f, paint)
                c.drawLine(90f, 10f, 90f, 130f, paint)
            }
            "blur", "zoom_blur" -> {
                val small = Bitmap.createScaledBitmap(bmp, 22, 18, true)
                val blurred = Bitmap.createScaledBitmap(small, w, h, true)
                c.drawBitmap(blurred, 0f, 0f, null)
                small.recycle()
                blurred.recycle()
            }
            else -> {
                paint.color = AndroidColor.argb(60, 33, 150, 243)
                c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
            }
        }
        cache["fx_$styleKey"] = bmp
        return bmp
    }

    fun getBlendPreview(mode: BlendMode): Bitmap {
        cache["bm_${mode.name}"]?.let { return it }
        val w = 130
        val h = 110
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        drawBaseArt(c, w, h)

        val overlay = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), AndroidColor.rgb(255, 94, 58), AndroidColor.rgb(56, 189, 248), Shader.TileMode.CLAMP)
            xfermode = PorterDuffXfermode(
                when (mode) {
                    BlendMode.NORMAL -> PorterDuff.Mode.SRC_OVER
                    BlendMode.ADD -> PorterDuff.Mode.ADD
                    BlendMode.MULTIPLY -> PorterDuff.Mode.MULTIPLY
                    BlendMode.SCREEN -> PorterDuff.Mode.SCREEN
                    BlendMode.OVERLAY, BlendMode.SOFT_LIGHT, BlendMode.HARD_LIGHT -> PorterDuff.Mode.OVERLAY
                    BlendMode.DIFFERENCE -> PorterDuff.Mode.XOR
                }
            )
        }
        c.drawCircle(w * 0.56f, h * 0.48f, w * 0.34f, overlay)
        cache["bm_${mode.name}"] = bmp
        return bmp
    }

    private fun drawBaseArt(c: AndroidCanvas, w: Int, h: Int) {
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), AndroidColor.rgb(18, 28, 56), AndroidColor.rgb(92, 36, 118), Shader.TileMode.CLAMP)
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val orb = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(w * 0.45f, h * 0.42f, w * 0.36f, intArrayOf(AndroidColor.rgb(255, 190, 92), AndroidColor.rgb(236, 72, 153), AndroidColor.TRANSPARENT), null, Shader.TileMode.CLAMP)
        }
        c.drawCircle(w * 0.45f, h * 0.42f, w * 0.36f, orb)

        val ridge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.rgb(15, 22, 36)
        }
        val path = android.graphics.Path().apply {
            moveTo(0f, h.toFloat())
            lineTo(0f, h * 0.72f)
            lineTo(w * 0.35f, h * 0.52f)
            lineTo(w * 0.68f, h * 0.76f)
            lineTo(w.toFloat(), h * 0.58f)
            lineTo(w.toFloat(), h.toFloat())
            close()
        }
        c.drawPath(path, ridge)
    }
}

@Composable
fun CurvePresetThumbnail(
    handles: BezierHandles,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) RawColors.KeyflawBlue.copy(alpha = 0.28f) else Color(0xFF141418))
            .border(
                1.dp,
                if (selected) RawColors.KeyflawBlue else Color.White.copy(alpha = 0.1f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(0f, h)
                for (i in 1..20) {
                    val x = i / 20f
                    val y = KeyframeSolver.solveCubicBezierY(x, handles)
                    lineTo(x * w, (1f - y) * h)
                }
            }
            drawPath(path, color = if (selected) Color.White else RawColors.TextSecondary, style = Stroke(width = 2.dp.toPx()))
        }
    }
}

suspend fun loadMediaBitmapSafely(
    context: Context,
    uriString: String,
    isVideo: Boolean,
    timeMs: Long,
    maxSizePx: Int = 720
): Bitmap? = withContext(Dispatchers.IO) {
    val uri = runCatching { Uri.parse(uriString) }.getOrNull() ?: return@withContext null
    if (isVideo) {
        val mmr = MediaMetadataRetriever()
        return@withContext try {
            mmr.setDataSource(context, uri)
            val raw = mmr.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.frameAtTime
            if (raw != null && (raw.width > maxSizePx || raw.height > maxSizePx)) {
                val scale = maxSizePx.toFloat() / maxOf(raw.width, raw.height).toFloat()
                val scaled = Bitmap.createScaledBitmap(
                    raw,
                    (raw.width * scale).toInt().coerceAtLeast(1),
                    (raw.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                raw.recycle()
                scaled
            } else {
                raw
            }
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { mmr.release() }
        }
    } else {
        return@withContext runCatching {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, boundsOpts)
            }
            var sampleSize = 1
            while (boundsOpts.outWidth / sampleSize > maxSizePx || boundsOpts.outHeight / sampleSize > maxSizePx) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            }
        }.getOrNull()
    }
}

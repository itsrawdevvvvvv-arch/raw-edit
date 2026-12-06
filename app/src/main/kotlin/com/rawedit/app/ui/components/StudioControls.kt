package com.rawedit.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rawedit.app.engine.KeyframeSolver
import com.rawedit.app.ui.theme.RawColors
import com.rawedit.core.model.AppliedEffect
import com.rawedit.core.model.BezierHandles
import com.rawedit.core.model.PluginCardDensity
import com.rawedit.core.model.PluginControlWidget
import com.rawedit.core.model.PluginEffect
import com.rawedit.core.model.PluginParamType
import com.rawedit.core.model.PluginSuite
import com.rawedit.core.model.PluginUiConfig
import com.rawedit.core.plugins.PluginRepository
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.roundToInt

@Composable
fun ColorWheelPicker(
    selectedColorHex: Long,
    onColorSelected: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val swatches = listOf(
        0xFFFFFFFFL, 0xFFEF4444L, 0xFFF59E0BL, 0xFF10B981L,
        0xFF06B6D4L, 0xFF6366F1L, 0xFFEC4899L, 0xFF000000L
    )
    var hue by remember(selectedColorHex) { mutableFloatStateOf(210f) }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Canvas(
                modifier = Modifier
                    .size(72.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            val angle = ((atan2(offset.y - cy, offset.x - cx) * 180f / PI.toFloat()) + 360f) % 360f
                            hue = angle
                            val rgb = android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.85f, 0.95f))
                            onColorSelected(rgb.toLong() and 0xFFFFFFFFL)
                        }
                    }
            ) {
                val spectrum = listOf(
                    Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                )
                drawCircle(
                    brush = Brush.sweepGradient(spectrum),
                    style = Stroke(width = 16.dp.toPx())
                )
                drawCircle(
                    color = Color(selectedColorHex),
                    radius = size.minDimension * 0.24f
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = String.format(Locale.US, "#%06X", selectedColorHex and 0xFFFFFF),
                    style = MaterialTheme.typography.labelLarge,
                    color = RawColors.TextPrimary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    swatches.forEach { hex ->
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    width = if (hex == selectedColorHex) 2.dp else 1.dp,
                                    color = if (hex == selectedColorHex) Color.White else RawColors.BorderSubtle,
                                    shape = CircleShape
                                )
                                .clickable { onColorSelected(hex) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun XyPadControl(
    x: Float,
    y: Float,
    accentColor: Color,
    onValueChange: (Float, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RawColors.ObsidianBg)
                .border(1.dp, RawColors.BorderSubtle, RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    detectDragGestures { change, _ ->
                        change.consume()
                        val nx = (change.position.x / size.width).coerceIn(0f, 1f)
                        val ny = (change.position.y / size.height).coerceIn(0f, 1f)
                        onValueChange(nx, ny)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures { pos ->
                        val nx = (pos.x / size.width).coerceIn(0f, 1f)
                        val ny = (pos.y / size.height).coerceIn(0f, 1f)
                        onValueChange(nx, ny)
                    }
                }
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val px = x.coerceIn(0f, 1f) * size.width
                val py = y.coerceIn(0f, 1f) * size.height
                drawLine(RawColors.BorderSubtle, Offset(size.width / 2f, 0f), Offset(size.width / 2f, size.height))
                drawLine(RawColors.BorderSubtle, Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f))
                drawLine(accentColor.copy(alpha = 0.4f), Offset(px, 0f), Offset(px, size.height))
                drawLine(accentColor.copy(alpha = 0.4f), Offset(0f, py), Offset(size.width, py))
                drawCircle(accentColor, radius = 9.dp.toPx(), center = Offset(px, py))
                drawCircle(Color.White, radius = 4.dp.toPx(), center = Offset(px, py))
            }
        }
        Text(
            text = String.format(Locale.US, "X: %.2f  •  Y: %.2f", x, y),
            style = MaterialTheme.typography.labelSmall,
            color = RawColors.TextSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BezierCurveEditor(
    handles: BezierHandles,
    onChange: (BezierHandles) -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = listOf(
        "Linear" to BezierHandles.LINEAR,
        "Ease In" to BezierHandles.EASE_IN,
        "Ease Out" to BezierHandles.EASE_OUT,
        "Ease In-Out" to BezierHandles.EASE_IN_OUT,
        "Overshoot" to BezierHandles.OVERSHOOT,
        "Snap" to BezierHandles.SNAP
    )

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            presets.forEach { (name, preset) ->
                FilterChip(
                    selected = handles == preset,
                    onClick = { onChange(preset) },
                    label = { Text(name, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(RawColors.ObsidianBg)
                .border(1.dp, RawColors.BorderSubtle, RoundedCornerShape(12.dp))
                .padding(14.dp)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                fun pt(nx: Float, ny: Float) = Offset(nx * w, (1f - ny) * h)

                drawLine(RawColors.BorderSubtle, pt(0f, 0f), pt(1f, 1f), strokeWidth = 1f)
                val path = Path().apply {
                    moveTo(0f, h)
                    for (step in 1..40) {
                        val x = step / 40f
                        val y = KeyframeSolver.solveCubicBezierY(x, handles)
                        val p = pt(x, y)
                        lineTo(p.x, p.y)
                    }
                }
                drawPath(path, color = RawColors.AccentCyan, style = Stroke(width = 3.dp.toPx()))
                val c1 = pt(handles.x1, handles.y1)
                val c2 = pt(handles.x2, handles.y2)
                drawLine(RawColors.PrimaryViolet.copy(alpha = 0.6f), pt(0f, 0f), c1, strokeWidth = 2f)
                drawLine(RawColors.AccentAmber.copy(alpha = 0.6f), pt(1f, 1f), c2, strokeWidth = 2f)
                drawCircle(RawColors.PrimaryViolet, 7.dp.toPx(), c1)
                drawCircle(RawColors.AccentAmber, 7.dp.toPx(), c2)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f)) {
                Text("In X1: ${"%.2f".format(handles.x1)}", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                Slider(value = handles.x1, onValueChange = { onChange(handles.copy(x1 = it)) }, valueRange = 0f..1f)
                Text("In Y1: ${"%.2f".format(handles.y1)}", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                Slider(value = handles.y1, onValueChange = { onChange(handles.copy(y1 = it)) }, valueRange = -0.3f..1.5f)
            }
            Column(Modifier.weight(1f)) {
                Text("Out X2: ${"%.2f".format(handles.x2)}", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                Slider(value = handles.x2, onValueChange = { onChange(handles.copy(x2 = it)) }, valueRange = 0f..1f)
                Text("Out Y2: ${"%.2f".format(handles.y2)}", style = MaterialTheme.typography.labelSmall, color = RawColors.TextSecondary)
                Slider(value = handles.y2, onValueChange = { onChange(handles.copy(y2 = it)) }, valueRange = -0.3f..1.5f)
            }
        }
    }
}

@Composable
fun DynamicPluginParameterCard(
    suite: PluginSuite,
    effect: PluginEffect,
    applied: AppliedEffect,
    uiConfig: PluginUiConfig,
    hasAttachedApiKey: Boolean,
    onUpdateApplied: (AppliedEffect) -> Unit,
    onOpenCustomizer: (() -> Unit)? = null,
    onOpenApiKeyVault: (() -> Unit)? = null
) {
    val accent = Color(uiConfig.accentColorHex)
    val verticalPad = when (uiConfig.density) {
        PluginCardDensity.COMPACT -> 8.dp
        PluginCardDensity.STANDARD -> 12.dp
        PluginCardDensity.EXPANDED -> 16.dp
    }

    Surface(
        shape = RoundedCornerShape(uiConfig.cornerRadiusDp.dp),
        color = RawColors.SurfaceCard,
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(verticalPad),
            verticalArrangement = Arrangement.spacedBy(if (uiConfig.density == PluginCardDensity.COMPACT) 6.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = uiConfig.customTitle?.takeIf { it.isNotBlank() } ?: effect.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = RawColors.TextPrimary
                    )
                    if (uiConfig.showShaderBadge) {
                        Text(
                            text = "${suite.name} • ${suite.sourceFormat}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (uiConfig.showApiBadge && suite.requiresApiKey) {
                        AssistChip(
                            onClick = { onOpenApiKeyVault?.invoke() },
                            leadingIcon = { Icon(Icons.Default.Key, null, modifier = Modifier.size(14.dp)) },
                            label = {
                                Text(
                                    if (hasAttachedApiKey) "Key Ready" else "Attach Key",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                    if (onOpenCustomizer != null) {
                        AssistChip(
                            onClick = onOpenCustomizer,
                            label = { Text("Customize UI", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
            }

            val overrideMap = uiConfig.paramOverrides.associateBy { it.paramKey }
            val orderedParams = effect.parameters
                .mapIndexed { idx, p ->
                    val ov = overrideMap[p.key]
                    Triple(p, ov, ov?.orderIndex ?: idx)
                }
                .filter { (_, ov, _) -> ov?.hidden != true }
                .sortedBy { it.third }

            val grouped = orderedParams.groupBy { (_, ov, _) -> ov?.sectionName ?: "Controls" }
            grouped.forEach { (section, items) ->
                if (grouped.size > 1) {
                    Text(
                        text = section.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                items.forEach { (param, ov, _) ->
                    val label = ov?.customLabel?.takeIf { it.isNotBlank() } ?: param.label
                    val widget = ov?.widget ?: PluginRepository.defaultWidgetFor(param.type)
                    val curFloat = applied.parameterValues[param.key] ?: param.defaultValue

                    when (widget) {
                        PluginControlWidget.SLIDER -> {
                            Column {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(label, style = MaterialTheme.typography.bodySmall, color = RawColors.TextPrimary)
                                    Text("${"%.2f".format(curFloat)}", style = MaterialTheme.typography.labelSmall, color = accent)
                                }
                                Slider(
                                    value = curFloat.coerceIn(param.minValue, param.maxValue),
                                    onValueChange = { v ->
                                        onUpdateApplied(
                                            applied.copy(parameterValues = applied.parameterValues + (param.key to v))
                                        )
                                    },
                                    valueRange = param.minValue..param.maxValue,
                                    colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent)
                                )
                            }
                        }

                        PluginControlWidget.STEPPER -> {
                            val step = ((param.maxValue - param.minValue) / 20f).coerceAtLeast(0.01f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = RawColors.TextPrimary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        val next = (curFloat - step).coerceIn(param.minValue, param.maxValue)
                                        onUpdateApplied(applied.copy(parameterValues = applied.parameterValues + (param.key to next)))
                                    }) { Icon(Icons.Default.Remove, "Decrease", tint = accent) }
                                    Text("${"%.2f".format(curFloat)}", style = MaterialTheme.typography.labelMedium)
                                    IconButton(onClick = {
                                        val next = (curFloat + step).coerceIn(param.minValue, param.maxValue)
                                        onUpdateApplied(applied.copy(parameterValues = applied.parameterValues + (param.key to next)))
                                    }) { Icon(Icons.Default.Add, "Increase", tint = accent) }
                                }
                            }
                        }

                        PluginControlWidget.COLOR_WHEEL -> {
                            val colorHex = applied.colorValues[param.key] ?: param.defaultColorHex
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = RawColors.TextPrimary)
                                ColorWheelPicker(
                                    selectedColorHex = colorHex,
                                    onColorSelected = { hex ->
                                        onUpdateApplied(applied.copy(colorValues = applied.colorValues + (param.key to hex)))
                                    }
                                )
                            }
                        }

                        PluginControlWidget.XY_PAD -> {
                            val xVal = applied.parameterValues["${param.key}.x"] ?: curFloat
                            val yVal = applied.parameterValues["${param.key}.y"] ?: curFloat
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = RawColors.TextPrimary)
                                XyPadControl(
                                    x = xVal,
                                    y = yVal,
                                    accentColor = accent,
                                    onValueChange = { nx, ny ->
                                        onUpdateApplied(
                                            applied.copy(
                                                parameterValues = applied.parameterValues +
                                                    ("${param.key}.x" to nx) +
                                                    ("${param.key}.y" to ny) +
                                                    (param.key to nx)
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        PluginControlWidget.TOGGLE -> {
                            val checked = applied.toggleValues[param.key] ?: (curFloat >= 0.5f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = RawColors.TextPrimary)
                                Switch(
                                    checked = checked,
                                    onCheckedChange = { on ->
                                        onUpdateApplied(
                                            applied.copy(
                                                toggleValues = applied.toggleValues + (param.key to on),
                                                parameterValues = applied.parameterValues + (param.key to if (on) 1f else 0f)
                                            )
                                        )
                                    }
                                )
                            }
                        }

                        PluginControlWidget.SEGMENTED_PILL -> {
                            val choices = param.choices.ifEmpty { listOf("Low", "Med", "High") }
                            val selectedIdx = curFloat.roundToInt().coerceIn(0, choices.lastIndex)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(label, style = MaterialTheme.typography.bodySmall, color = RawColors.TextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    choices.forEachIndexed { idx, cLabel ->
                                        FilterChip(
                                            selected = selectedIdx == idx,
                                            onClick = {
                                                onUpdateApplied(
                                                    applied.copy(parameterValues = applied.parameterValues + (param.key to idx.toFloat()))
                                                )
                                            },
                                            label = { Text(cLabel, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }

                        PluginControlWidget.TEXT_INPUT -> {
                            val txt = applied.textValues[param.key] ?: param.defaultText
                            OutlinedTextField(
                                value = txt,
                                onValueChange = { next ->
                                    onUpdateApplied(applied.copy(textValues = applied.textValues + (param.key to next)))
                                },
                                label = { Text(label) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.mevonics.hyperdetect.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mevonics.hyperdetect.data.model.SpectralBand
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Spectral signature as vertical bars, with the absorption peak called out in
 * violet.
 *
 * Bars (not a line) because each band is a discrete measurement — a connecting
 * line would imply we sampled the continuum between them, which we did not.
 */
@Composable
fun SpectralBarChart(
    bands: List<SpectralBand>,
    modifier: Modifier = Modifier,
    highlightWavelengthNm: Int? = null,
    barColor: Color = Spectra.Cyan,
    highlightColor: Color = Spectra.Violet,
) {
    if (bands.isEmpty()) {
        EmptyChartState(modifier, "No spectral data")
        return
    }

    val maxReflectance = remember(bands) { bands.maxOf { it.reflectance }.coerceAtLeast(0.001f) }
    val reveal by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(700),
        label = "barReveal",
    )

    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(150.dp),
        ) {
            val gap = size.width / bands.size * 0.28f
            val barWidth = (size.width / bands.size) - gap

            // Faint gridlines at 25/50/75% so the eye can compare heights.
            listOf(0.25f, 0.5f, 0.75f).forEach { fraction ->
                val y = size.height * (1f - fraction)
                drawLine(
                    color = Spectra.BorderSoft,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
            }

            bands.forEachIndexed { index, band ->
                val normalized = (band.reflectance / maxReflectance).coerceIn(0f, 1f) * reveal
                val barHeight = size.height * normalized
                val x = index * (barWidth + gap) + gap / 2f
                val isPeak = highlightWavelengthNm == band.wavelengthNm

                drawRoundRect(
                    color = if (isPeak) highlightColor else barColor.copy(alpha = 0.85f),
                    topLeft = Offset(x, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(3f, 3f),
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val labelIndices = listOf(0, bands.size / 2, bands.lastIndex).distinct()
            labelIndices.forEach { index ->
                Text(
                    text = "${bands[index].wavelengthNm}NM",
                    style = MonoReadout.copy(fontSize = 9.sp),
                    color = Spectra.TextTertiary,
                )
            }
        }
    }
}

/**
 * Multi-series reflectance curves (400–2500nm module in the physics screen).
 * Smoothed with cubic segments so the curves read as continuous spectra.
 */
@Composable
fun ReflectanceCurveChart(
    series: List<CurveSeries>,
    modifier: Modifier = Modifier,
) {
    if (series.isEmpty()) {
        EmptyChartState(modifier, "No curves")
        return
    }
    val reveal by animateFloatAsState(1f, tween(900), label = "curveReveal")

    Column(modifier) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(180.dp),
        ) {
            // Grid
            for (i in 0..3) {
                val y = size.height * i / 3f
                drawLine(Spectra.BorderSoft, Offset(0f, y), Offset(size.width, y), 1f)
            }
            for (i in 0..4) {
                val x = size.width * i / 4f
                drawLine(Spectra.BorderSoft, Offset(x, 0f), Offset(x, size.height), 1f)
            }

            series.forEach { curve ->
                if (curve.points.size < 2) return@forEach
                val path = Path()
                val visibleCount = (curve.points.size * reveal).toInt().coerceAtLeast(2)

                curve.points.take(visibleCount).forEachIndexed { index, value ->
                    val x = size.width * index / (curve.points.lastIndex).coerceAtLeast(1)
                    val y = size.height * (1f - value.coerceIn(0f, 1f))
                    if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }

                drawPath(
                    path = path,
                    color = curve.color,
                    style = Stroke(
                        width = curve.strokeWidth,
                        cap = StrokeCap.Round,
                        pathEffect = if (curve.dashed) {
                            PathEffect.dashPathEffect(floatArrayOf(8f, 10f))
                        } else null,
                    ),
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            series.forEach { curve ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(curve.color),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        curve.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = Spectra.TextSecondary,
                    )
                }
            }
        }
    }
}

data class CurveSeries(
    val label: String,
    val points: List<Float>,
    val color: Color,
    val dashed: Boolean = false,
    val strokeWidth: Float = 3f,
)

/**
 * Circular gauge — the "Confidence Index" and "Core Engine Load" dials.
 * The arc sweeps from 12 o'clock so the reading is intuitive without a scale.
 */
@Composable
fun RingGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    accent: Color = Spectra.Cyan,
    strokeWidth: androidx.compose.ui.unit.Dp = 12.dp,
    trackColor: Color = Spectra.SurfaceRaised,
    content: @Composable () -> Unit,
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(1000),
        label = "gauge",
    )

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(size.width - stroke, size.height - stroke)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            // Wide soft pass underneath produces the neon bloom without a shader.
            drawArc(
                color = accent.copy(alpha = 0.22f),
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke * 2.1f, cap = StrokeCap.Round),
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

/**
 * Scrolling ECG-style trace for the network-stability panel. Purely a status
 * indicator — it animates continuously to show the link is live.
 */
@Composable
fun TelemetryWaveform(
    modifier: Modifier = Modifier,
    accent: Color = Spectra.Cyan,
    spikes: List<Float> = DEFAULT_SPIKES,
) {
    val transition = rememberInfiniteTransition(label = "waveform")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase",
    )

    Canvas(modifier.fillMaxWidth().height(90.dp)) {
        val midY = size.height / 2f
        val path = Path()
        val steps = 160

        for (i in 0..steps) {
            val t = i / steps.toFloat()
            // Base line with a small idle ripple.
            var y = midY + sin((t * 14f + phase * 6.28f)) * 1.6f

            // Superimpose the spikes at fixed positions, offset by the phase so
            // the whole trace appears to scroll.
            spikes.forEachIndexed { index, amplitude ->
                val center = ((index + 1) / (spikes.size + 1f) + phase) % 1f
                val distance = kotlin.math.abs(t - center)
                if (distance < 0.02f) {
                    val falloff = 1f - distance / 0.02f
                    y -= amplitude * midY * 0.8f * falloff * cos(distance * 120f)
                }
            }

            val x = size.width * t
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(path, accent.copy(alpha = 0.25f), style = Stroke(width = 7f, cap = StrokeCap.Round))
        drawPath(path, accent, style = Stroke(width = 2.2f, cap = StrokeCap.Round))
    }
}

private val DEFAULT_SPIKES = listOf(0.9f, 0.45f, 1f, 0.3f)

/**
 * Smooth trend line with a gradient fill — the "Accuracy over time" card.
 * Uses quadratic smoothing between midpoints, which avoids the overshoot that
 * naive cubic interpolation produces on noisy series.
 */
@Composable
fun TrendChart(
    values: List<Float>,
    modifier: Modifier = Modifier,
    lineBrush: Brush = Spectra.AccentSweep,
    fillColor: Color = Spectra.Cyan,
) {
    if (values.size < 2) {
        EmptyChartState(modifier, "Not enough samples")
        return
    }
    val reveal by animateFloatAsState(1f, tween(1000), label = "trendReveal")

    Canvas(modifier.fillMaxWidth().height(150.dp)) {
        val minValue = values.min()
        val maxValue = values.max()
        val range = (maxValue - minValue).coerceAtLeast(0.0001f)

        fun pointAt(index: Int): Offset {
            val x = size.width * index / values.lastIndex
            val y = size.height * (1f - (values[index] - minValue) / range) * 0.82f + size.height * 0.09f
            return Offset(x, y)
        }

        for (i in 0..2) {
            val y = size.height * (i + 1) / 4f
            drawLine(Spectra.BorderSoft, Offset(0f, y), Offset(size.width, y), 1f)
        }

        val visible = (values.size * reveal).toInt().coerceIn(2, values.size)
        val line = Path().apply {
            moveTo(pointAt(0).x, pointAt(0).y)
            for (i in 1 until visible) {
                val previous = pointAt(i - 1)
                val current = pointAt(i)
                val midX = (previous.x + current.x) / 2f
                quadraticTo(previous.x, previous.y, midX, (previous.y + current.y) / 2f)
                quadraticTo(current.x, current.y, current.x, current.y)
            }
        }

        val fill = Path().apply {
            addPath(line)
            lineTo(pointAt(visible - 1).x, size.height)
            lineTo(0f, size.height)
            close()
        }

        drawPath(
            path = fill,
            brush = Brush.verticalGradient(
                listOf(fillColor.copy(alpha = 0.22f), Color.Transparent),
            ),
        )
        drawPath(line, brush = lineBrush, style = Stroke(width = 3.5f, cap = StrokeCap.Round))
    }
}

/** Horizontal labelled bar — "OBJECT DETECTION  98.2%". */
@Composable
fun LabeledBar(
    label: String,
    value: Float,
    valueLabel: String,
    modifier: Modifier = Modifier,
    accent: Color = Spectra.Cyan,
) {
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.TextSecondary,
            )
            Text(text = valueLabel, style = MonoReadout, color = accent)
        }
        Spacer(Modifier.height(8.dp))
        ProgressBar(progress = value, accent = accent, height = 6.dp)
    }
}

@Composable
private fun EmptyChartState(modifier: Modifier, message: String) {
    Box(
        modifier
            .fillMaxWidth()
            .height(120.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Spectra.SurfaceSunken),
        contentAlignment = Alignment.Center,
    ) {
        Text(message, style = MonoReadout, color = Spectra.TextTertiary)
    }
}

/**
 * Segmented step indicator for onboarding and the analysis pipeline. The active
 * segment widens rather than merely changing colour, so progress is legible
 * without relying on hue.
 */
@Composable
fun StepIndicator(
    count: Int,
    activeIndex: Int,
    modifier: Modifier = Modifier,
    accent: Color = Spectra.Cyan,
    onStepClick: ((Int) -> Unit)? = null,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        repeat(count) { index ->
            val active = index == activeIndex
            val width by animateFloatAsState(
                targetValue = if (active) 30f else 8f,
                animationSpec = tween(300),
                label = "stepWidth",
            )
            Box(
                Modifier
                    .width(width.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (active) accent else Spectra.SurfaceRaised)
                    .then(
                        if (onStepClick != null) {
                            Modifier.clickable { onStepClick(index) }
                        } else Modifier
                    ),
            )
        }
    }
}

/** Utility used by several canvases for safe normalisation. */
internal fun normalize(value: Float, minValue: Float, maxValue: Float): Float =
    ((value - minValue) / max(maxValue - minValue, 0.0001f)).coerceIn(0f, 1f)

internal fun Float.clamp01(): Float = min(1f, max(0f, this))

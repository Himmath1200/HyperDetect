package com.mevonics.hyperdetect.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mevonics.hyperdetect.data.model.Detection
import com.mevonics.hyperdetect.ui.theme.SpectraMono
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Draws detection boxes over an image.
 *
 * Boxes arrive in normalised coordinates, so this composable is resolution-
 * independent: the same record renders correctly in a 90dp history thumbnail and
 * a full-screen inspector.
 */
@Composable
fun DetectionOverlay(
    image: ImageBitmap,
    detections: List<Detection>,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = TextStyle(fontFamily = SpectraMono, fontSize = 9.sp, color = Spectra.TextOnAccent)

    Box(modifier) {
        Image(
            bitmap = image,
            contentDescription = "Hyperspectral scan",
            contentScale = contentScale,
            modifier = Modifier.fillMaxSize(),
        )

        Canvas(Modifier.fillMaxSize()) {
            detections.forEach { detection ->
                val accent = accentFor(detection.confidence)
                val left = detection.box.left * size.width
                val top = detection.box.top * size.height
                val width = detection.box.width * size.width
                val height = detection.box.height * size.height

                // Soft halo, then the crisp box: cheap neon without a blur pass.
                drawRect(
                    color = accent.copy(alpha = 0.18f),
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    style = Stroke(width = 7f),
                )
                drawRect(
                    color = accent,
                    topLeft = Offset(left, top),
                    size = Size(width, height),
                    style = Stroke(width = 2.2f),
                )

                // Corner ticks read as a targeting reticle rather than a plain box.
                val tick = minOf(width, height) * 0.22f
                listOf(
                    Offset(left, top) to listOf(Offset(left + tick, top), Offset(left, top + tick)),
                    Offset(left + width, top) to listOf(Offset(left + width - tick, top), Offset(left + width, top + tick)),
                    Offset(left, top + height) to listOf(Offset(left + tick, top + height), Offset(left, top + height - tick)),
                    Offset(left + width, top + height) to listOf(Offset(left + width - tick, top + height), Offset(left + width, top + height - tick)),
                ).forEach { (corner, ends) ->
                    ends.forEach { end ->
                        drawLine(accent, corner, end, strokeWidth = 3.5f, cap = StrokeCap.Round)
                    }
                }

                if (showLabels && width > 60f) {
                    val text = "${detection.label.uppercase()} ${"%.0f".format(detection.confidencePercent)}%"
                    val measured = textMeasurer.measure(text, labelStyle, maxLines = 1, overflow = TextOverflow.Clip)
                    val labelHeight = measured.size.height + 8f
                    val labelTop = (top - labelHeight).coerceAtLeast(0f)

                    drawRect(
                        color = accent,
                        topLeft = Offset(left, labelTop),
                        size = Size(measured.size.width + 12f, labelHeight),
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(left + 6f, labelTop + 4f),
                    )
                }
            }
        }
    }
}

/** Confidence drives hue: cyan for solid detections, amber when marginal. */
private fun accentFor(confidence: Float): Color = when {
    confidence >= 0.85f -> Spectra.Alert
    confidence >= 0.6f -> Spectra.Cyan
    else -> Spectra.Warn
}

/**
 * Draggable before/after wipe between the raw scan and its heatmap overlay.
 *
 * A wipe rather than a fade: side-by-side at the same position is the only way
 * to judge whether a hot region actually lines up with a physical feature.
 */
@Composable
fun CompareSlider(
    original: ImageBitmap,
    overlay: ImageBitmap,
    modifier: Modifier = Modifier,
    leftLabel: String = "ORIGINAL HYPERSPECTRAL SCAN",
    rightLabel: String = "ANOMALY HEATMAP OVERLAY",
) {
    var position by remember { mutableFloatStateOf(0.5f) }

    BoxWithConstraints(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    position = (change.position.x / size.width).coerceIn(0.04f, 0.96f)
                }
            },
    ) {
        val trackWidth = maxWidth

        Image(
            bitmap = overlay,
            contentDescription = rightLabel,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // The original is clipped to the left of the handle.
        Image(
            bitmap = original,
            contentDescription = leftLabel,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(right = size.width * position) { this@drawWithContent.drawContent() }
                },
        )

        Canvas(Modifier.fillMaxSize()) {
            val x = size.width * position
            drawLine(
                color = Spectra.Cyan.copy(alpha = 0.35f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 10f,
            )
            drawLine(
                color = Spectra.Cyan,
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 2.5f,
            )
        }

        // Grab handle, centred on the wipe line.
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = trackWidth * position - HandleSize / 2)
                .size(HandleSize)
                .clip(RoundedCornerShape(50))
                .background(Spectra.Chrome.copy(alpha = 0.92f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.UnfoldMore,
                contentDescription = "Drag to compare",
                tint = Spectra.Cyan,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(90f),
            )
        }

        CornerTag(leftLabel, Modifier.align(Alignment.TopStart))
        CornerTag(rightLabel, Modifier.align(Alignment.TopEnd))
    }
}

private val HandleSize = 38.dp

@Composable
private fun CornerTag(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .padding(10.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Spectra.Void.copy(alpha = 0.72f))
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(
            text = text,
            style = TextStyle(fontFamily = SpectraMono, fontSize = 8.sp, letterSpacing = 0.8.sp),
            color = Spectra.Cyan,
            maxLines = 2,
        )
    }
}

/**
 * Animated scanline sweeping down a framed region. Used on live-analysis panels
 * to show the pipeline is actively working on the frame.
 */
@Composable
fun ScanlineFrame(
    modifier: Modifier = Modifier,
    accent: Color = Spectra.Cyan,
    active: Boolean = true,
    content: @Composable () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "scanline")
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "sweep",
    )

    Box(modifier.clip(RoundedCornerShape(14.dp))) {
        content()

        Canvas(Modifier.fillMaxSize()) {
            // Reticle corners
            val corner = minOf(size.width, size.height) * 0.10f
            val inset = 10f
            listOf(
                Offset(inset, inset) to listOf(Offset(inset + corner, inset), Offset(inset, inset + corner)),
                Offset(size.width - inset, inset) to listOf(
                    Offset(size.width - inset - corner, inset),
                    Offset(size.width - inset, inset + corner),
                ),
                Offset(inset, size.height - inset) to listOf(
                    Offset(inset + corner, size.height - inset),
                    Offset(inset, size.height - inset - corner),
                ),
                Offset(size.width - inset, size.height - inset) to listOf(
                    Offset(size.width - inset - corner, size.height - inset),
                    Offset(size.width - inset, size.height - inset - corner),
                ),
            ).forEach { (origin, ends) ->
                ends.forEach { drawLine(accent, origin, it, strokeWidth = 3f, cap = StrokeCap.Round) }
            }

            // Grid thirds
            for (i in 1..2) {
                drawLine(
                    accent.copy(alpha = 0.12f),
                    Offset(size.width * i / 3f, 0f),
                    Offset(size.width * i / 3f, size.height),
                    strokeWidth = 1f,
                )
                drawLine(
                    accent.copy(alpha = 0.12f),
                    Offset(0f, size.height * i / 3f),
                    Offset(size.width, size.height * i / 3f),
                    strokeWidth = 1f,
                )
            }

            if (active) {
                val y = size.height * sweep
                drawLine(
                    color = accent.copy(alpha = 0.5f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 14f,
                )
                drawLine(
                    color = accent,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2f,
                )
            }
        }
    }
}

/**
 * Concentric rotating rings behind the processing percentage. Two rings turning
 * at different speeds and directions reads as "working" far better than a plain
 * spinner.
 */
@Composable
fun OrbitalLoader(
    modifier: Modifier = Modifier,
    progress: Float = 0f,
    primary: Color = Spectra.Cyan,
    secondary: Color = Spectra.Violet,
    content: @Composable () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "orbital")
    val outer by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing)),
        label = "outerRing",
    )
    val inner by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing)),
        label = "innerRing",
    )

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 3.5f

            drawArc(
                color = secondary.copy(alpha = 0.85f),
                startAngle = outer,
                sweepAngle = 110f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = secondary.copy(alpha = 0.35f),
                startAngle = outer + 180f,
                sweepAngle = 60f,
                useCenter = false,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            val innerInset = size.minDimension * 0.12f
            drawArc(
                color = primary,
                startAngle = inner,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(innerInset, innerInset),
                size = Size(size.width - innerInset * 2, size.height - innerInset * 2),
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )

            // Innermost ring shows real progress rather than spinning.
            val progressInset = size.minDimension * 0.24f
            drawArc(
                color = primary.copy(alpha = 0.20f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(progressInset, progressInset),
                size = Size(size.width - progressInset * 2, size.height - progressInset * 2),
                style = Stroke(width = 2f),
            )
            drawArc(
                color = primary,
                startAngle = -90f,
                sweepAngle = 360f * progress.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(progressInset, progressInset),
                size = Size(size.width - progressInset * 2, size.height - progressInset * 2),
                style = Stroke(width = 3f, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

/** Faint blueprint grid used as a page backdrop on gateway screens. */
@Composable
fun GridBackdrop(modifier: Modifier = Modifier, color: Color = Spectra.Cyan) {
    Canvas(modifier.fillMaxSize()) {
        val spacing = 42f
        var x = 0f
        while (x < size.width) {
            drawLine(color.copy(alpha = 0.05f), Offset(x, 0f), Offset(x, size.height), 1f)
            x += spacing
        }
        var y = 0f
        while (y < size.height) {
            drawLine(color.copy(alpha = 0.05f), Offset(0f, y), Offset(size.width, y), 1f)
            y += spacing
        }
    }
}

package com.mevonics.hyperdetect.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * The workhorse container: a slightly-raised dark panel with a hairline border.
 *
 * Nearly every block in the app is one of these, so it owns the standard
 * padding, radius and border rather than each screen re-deriving them.
 */
@Composable
fun SpectraCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    background: Color = Spectra.Surface,
    borderColor: Color = Spectra.Border,
    contentPadding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * A card with a coloured spine down its left edge — the pattern the mockups use
 * to encode severity or category at a glance (cyan = nominal, salmon = alert,
 * violet = model activity).
 */
@Composable
fun AccentSpineCard(
    accent: Color,
    modifier: Modifier = Modifier,
    background: Color = Spectra.Surface,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        // IntrinsicSize.Min lets the spine stretch to the content's height without
        // the caller having to know it.
        modifier = modifier
            .height(IntrinsicSize.Min)
            .clip(shape)
            .background(background)
            .border(1.dp, Spectra.BorderSoft, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Box(
            Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accent),
        )
        Column(Modifier.padding(16.dp), content = content)
    }
}

/**
 * A card that sits on the accent gradient rather than the flat surface. Reserved
 * for one hero element per screen — used more than that, it stops reading as
 * emphasis.
 */
@Composable
fun GradientPanel(
    modifier: Modifier = Modifier,
    brush: Brush = Spectra.PanelWash,
    borderColor: Color = Spectra.Border,
    contentPadding: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .border(1.dp, borderColor, shape)
            .padding(contentPadding),
        content = content,
    )
}

/** Small uppercase caption that labels a section. */
@Composable
fun SectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Spectra.TextTertiary,
) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = color,
        modifier = modifier,
    )
}

/** Monospace status chip: `SECURE-RSA`, `250ms LATENCY`, `L2-PROCESSED`. */
@Composable
fun StatusChip(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = Spectra.TextTertiary,
    filled: Boolean = false,
) {
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (filled) accent.copy(alpha = 0.16f) else Color.Transparent)
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text.uppercase(),
            style = MonoReadout.copy(fontSize = 9.sp),
            color = accent,
        )
    }
}

/**
 * The pulsing "live" dot. Its animation is the only motion on most screens, so
 * it carries a real signal: something is actively running.
 */
@Composable
fun LivePulseDot(
    modifier: Modifier = Modifier,
    color: Color = Spectra.Cyan,
    size: Dp = 8.dp,
) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulseAlpha",
    )
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = alpha)),
    )
}

/** Icon + label + value row used throughout the metadata panels. */
@Composable
fun MetadataRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    valueColor: Color = Spectra.TextPrimary,
    trailing: @Composable (() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        SectionLabel(label)
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Spectra.TextTertiary, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = value,
                style = MonoReadout,
                color = valueColor,
                modifier = Modifier.weight(1f),
            )
            trailing?.invoke()
        }
    }
}

/** Hairline divider matched to the panel borders. */
@Composable
fun HairlineDivider(modifier: Modifier = Modifier, color: Color = Spectra.BorderSoft) {
    Box(modifier.fillMaxWidth().height(1.dp).background(color))
}

/**
 * Key/value metric tile ("IMAGES PROCESSED / 982"). Two of these side by side is
 * the app's standard stat row.
 */
@Composable
fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = Spectra.Cyan,
    caption: String? = null,
) {
    SpectraCard(modifier = modifier, contentPadding = 16.dp) {
        if (icon != null) {
            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.height(14.dp))
        }
        SectionLabel(label)
        Spacer(Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.headlineLarge,
            color = accent,
            fontWeight = FontWeight.Bold,
        )
        if (caption != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = caption,
                style = MaterialTheme.typography.bodySmall,
                color = Spectra.TextTertiary,
            )
        }
    }
}

/** Two tiles in a row with the standard gutter. */
@Composable
fun MetricRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

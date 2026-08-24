package com.mevonics.hyperdetect.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Primary call to action: full-bleed, gradient or solid neon, dark label.
 *
 * There is at most one of these per screen. Anything secondary uses
 * [GhostButton] so the eye always has a single obvious target.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
    trailingIcon: ImageVector? = null,
    brush: Brush? = null,
) {
    val shape = RoundedCornerShape(30.dp)
    val interactive = enabled && !loading
    val background = when {
        !interactive -> SolidColor(Spectra.SurfaceRaised)
        brush != null -> brush
        else -> SolidColor(Spectra.Cyan)
    }
    val labelColor = if (interactive) Spectra.TextOnAccent else Spectra.TextTertiary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(58.dp)
            .clip(shape)
            .background(background)
            .clickable(enabled = interactive, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Spectra.TextOnAccent,
                strokeWidth = 2.dp,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = labelColor, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = text.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    color = labelColor,
                    fontWeight = FontWeight.Bold,
                )
                if (trailingIcon != null) {
                    Spacer(Modifier.width(12.dp))
                    Icon(trailingIcon, contentDescription = null, tint = labelColor, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

/** Secondary action: outlined, transparent, quieter. */
@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = Spectra.TextSecondary,
    enabled: Boolean = true,
) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = modifier
            .height(52.dp)
            .clip(shape)
            .border(1.dp, accent.copy(alpha = 0.4f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 22.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) accent else Spectra.TextTertiary,
            )
        }
    }
}

/**
 * Text input styled as a terminal field.
 *
 * Password fields get a reveal toggle because a 12-character "access key" typed
 * on a phone keyboard is otherwise a guessing game.
 */
@Composable
fun SpectraTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: ImageVector? = null,
    isPassword: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    errorMessage: String? = null,
    enabled: Boolean = true,
) {
    var revealed by remember { mutableStateOf(false) }
    val hasError = !errorMessage.isNullOrBlank()

    Column(modifier.fillMaxWidth()) {
        SectionLabel(label, color = if (hasError) Spectra.Alert else Spectra.TextSecondary)
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            textStyle = MonoReadout.copy(color = Spectra.TextPrimary),
            placeholder = {
                Text(placeholder, style = MonoReadout, color = Spectra.TextTertiary)
            },
            leadingIcon = leadingIcon?.let {
                {
                    Icon(it, contentDescription = null, tint = Spectra.TextTertiary, modifier = Modifier.size(18.dp))
                }
            },
            trailingIcon = if (isPassword) {
                {
                    Icon(
                        imageVector = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = if (revealed) "Hide access key" else "Show access key",
                        tint = Spectra.TextTertiary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { revealed = !revealed },
                    )
                }
            } else null,
            visualTransformation = if (isPassword && !revealed) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = if (isPassword) KeyboardType.Password else keyboardType,
            ),
            isError = hasError,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Spectra.Cyan,
                unfocusedBorderColor = Spectra.Border,
                errorBorderColor = Spectra.Alert,
                focusedContainerColor = Spectra.SurfaceSunken,
                unfocusedContainerColor = Spectra.SurfaceSunken,
                errorContainerColor = Spectra.SurfaceSunken,
                cursorColor = Spectra.Cyan,
            ),
            modifier = Modifier.fillMaxWidth(),
        )

        if (hasError) {
            Spacer(Modifier.height(6.dp))
            Text(errorMessage!!, style = MaterialTheme.typography.bodySmall, color = Spectra.Alert)
        }
    }
}

/** Labelled switch row: icon tile, title, subtitle, toggle. */
@Composable
fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    accent: Color = Spectra.Cyan,
) {
    val spine by animateColorAsState(
        targetValue = if (checked) accent else Color.Transparent,
        label = "toggleSpine",
    )
    AccentSpineCard(accent = spine, modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (checked) accent.copy(alpha = 0.14f) else Spectra.SurfaceRaised),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (checked) accent else Spectra.TextTertiary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = Spectra.TextPrimary)
                Spacer(Modifier.height(3.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Spectra.TextTertiary)
            }
            Spacer(Modifier.width(12.dp))
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = accent,
                    checkedBorderColor = accent,
                    uncheckedThumbColor = Spectra.TextTertiary,
                    uncheckedTrackColor = Spectra.SurfaceRaised,
                    uncheckedBorderColor = Spectra.Border,
                ),
            )
        }
    }
}

/** Pill filter used by the History screen ("All Scans" / "Anomalies" / "Normal"). */
@Composable
fun FilterPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(24.dp)
    val border by animateColorAsState(
        targetValue = if (selected) Spectra.Cyan else Spectra.Border,
        label = "pillBorder",
    )
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (selected) Spectra.Cyan.copy(alpha = 0.10f) else Spectra.Surface)
            .border(1.dp, border, shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 20.dp, vertical = 12.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) Spectra.Cyan else Spectra.TextSecondary,
        )
    }
}

/** Thin labelled progress bar used in pipelines and abundance readouts. */
@Composable
fun ProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    accent: Color = Spectra.Cyan,
    height: androidx.compose.ui.unit.Dp = 5.dp,
    track: Color = Spectra.SurfaceRaised,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(shape)
            .background(track),
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(shape)
                .background(accent),
        )
    }
}

/** Error/notice strip. Never a dialog — the operator is often mid-task. */
@Composable
fun NoticeBanner(
    message: String,
    modifier: Modifier = Modifier,
    accent: Color = Spectra.Alert,
    icon: ImageVector? = null,
) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(accent.copy(alpha = 0.08f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        }
        Text(message, style = MaterialTheme.typography.bodySmall, color = accent)
    }
}

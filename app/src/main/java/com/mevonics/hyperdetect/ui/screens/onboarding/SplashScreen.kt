package com.mevonics.hyperdetect.ui.screens.onboarding

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.BootState
import com.mevonics.hyperdetect.ui.components.GridBackdrop
import com.mevonics.hyperdetect.ui.components.ProgressBar
import com.mevonics.hyperdetect.ui.navigation.Routes
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import kotlinx.coroutines.delay

/**
 * Cold-start screen.
 *
 * The progress bar tracks real boot work (session restore, model warm-up) rather
 * than a fixed timer — but we hold for a minimum beat so it never flashes past
 * on a fast device and leaves the user disoriented.
 */
@Composable
fun SplashScreen(
    viewModel: AppViewModel,
    onDestination: (String) -> Unit,
) {
    val bootState by viewModel.bootState.collectAsStateWithLifecycle()

    val progress by animateFloatAsState(
        targetValue = if (bootState is BootState.Loading) 0.74f else 1f,
        animationSpec = tween(1400),
        label = "bootProgress",
    )

    LaunchedEffect(bootState) {
        if (bootState is BootState.Loading) return@LaunchedEffect
        delay(MINIMUM_DWELL_MS)
        onDestination(
            when (bootState) {
                BootState.NeedsOnboarding -> Routes.ONBOARDING
                BootState.NeedsAuth -> Routes.LOGIN
                BootState.NeedsBiometric -> Routes.GATEWAY
                else -> Routes.HOME
            }
        )
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Spectra.GatewayWash),
        contentAlignment = Alignment.Center,
    ) {
        GridBackdrop()

        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            PulsingMark()

            Spacer(Modifier.height(48.dp))

            Text(
                text = "SPECTRA_AI",
                style = MaterialTheme.typography.headlineMedium,
                color = Spectra.Cyan,
                fontWeight = FontWeight.Black,
                letterSpacing = MaterialTheme.typography.labelLarge.letterSpacing * 3,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "NEURAL INTELLIGENCE SYSTEM",
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.TextSecondary,
                textAlign = TextAlign.Center,
            )
        }

        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 40.dp, vertical = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            ProgressBar(progress = progress, accent = Spectra.Cyan, height = 4.dp)
            Spacer(Modifier.height(16.dp))
            Text(
                text = "SYNCHRONIZING NODES... [${(progress * 100).toInt()}%]",
                style = MonoReadout,
                color = Spectra.TextTertiary,
            )
            Spacer(Modifier.height(26.dp))
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .border(1.dp, Spectra.BorderSoft, RoundedCornerShape(50))
                    .padding(horizontal = 20.dp, vertical = 11.dp),
            ) {
                Text(
                    text = "Secure Terminal Connection • v4.0.2",
                    style = MaterialTheme.typography.bodySmall,
                    color = Spectra.TextTertiary,
                )
            }
        }
    }
}

@Composable
private fun PulsingMark() {
    val transition = rememberInfiniteTransition(label = "mark")
    val halo by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(tween(1800), RepeatMode.Reverse),
        label = "halo",
    )
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000)),
        label = "orbit",
    )

    Box(contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(190.dp)
                .scale(halo)
                .clip(RoundedCornerShape(50))
                .background(Spectra.CyanGlow),
        )
        Box(
            Modifier
                .size(132.dp)
                .clip(RoundedCornerShape(50))
                .border(1.dp, Spectra.TextTertiary.copy(alpha = 0.5f), RoundedCornerShape(50)),
        )
        // Satellite dot tracing the ring.
        Box(
            Modifier
                .size(132.dp)
                .rotate(orbit),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Box(
                Modifier
                    .size(8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Spectra.TextPrimary),
            )
        }
        Box(
            Modifier
                .size(88.dp)
                .rotate(45f)
                .clip(RoundedCornerShape(24.dp))
                .background(Spectra.AccentSweep),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Hub,
                contentDescription = null,
                tint = Spectra.Void,
                modifier = Modifier
                    .size(40.dp)
                    .rotate(-45f),
            )
        }
    }
}

private const val MINIMUM_DWELL_MS = 900L

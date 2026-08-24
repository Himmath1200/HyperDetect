package com.mevonics.hyperdetect.ui.screens.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesomeMotion
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mevonics.hyperdetect.ui.components.AccentSpineCard
import com.mevonics.hyperdetect.ui.components.GridBackdrop
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.SectionLabel
import com.mevonics.hyperdetect.ui.components.SpectraCard
import com.mevonics.hyperdetect.ui.components.StepIndicator
import com.mevonics.hyperdetect.ui.theme.MonoReadout
import com.mevonics.hyperdetect.ui.theme.Spectra
import kotlinx.coroutines.launch

/**
 * Four-page introduction to the system, matching the mockups' progression:
 * detection -> compression -> calibration -> deployment.
 */
@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val pages = rememberOnboardingPages()
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Box(
        Modifier
            .fillMaxSize()
            .background(Spectra.PageWash),
    ) {
        GridBackdrop()

        Column(Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f),
            ) { index ->
                OnboardingPage(pages[index])
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Spectra.Chrome)
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (pagerState.currentPage > 0) {
                    Text(
                        text = "BACK",
                        style = MaterialTheme.typography.labelMedium,
                        color = Spectra.TextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                            .padding(8.dp),
                    )
                    Spacer(Modifier.width(16.dp))
                }

                StepIndicator(
                    count = pages.size,
                    activeIndex = pagerState.currentPage,
                    onStepClick = { target -> scope.launch { pagerState.animateScrollToPage(target) } },
                )

                Spacer(Modifier.weight(1f))

                val isLast = pagerState.currentPage == pages.lastIndex
                Box(Modifier.width(190.dp)) {
                    PrimaryButton(
                        text = if (isLast) "Get Started" else "Next",
                        trailingIcon = if (isLast) Icons.Default.RocketLaunch else Icons.Default.ArrowForward,
                        brush = if (isLast) Spectra.AccentSweep else null,
                        onClick = {
                            if (isLast) {
                                onFinished()
                            } else {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPage(page: OnboardingPageData) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 28.dp),
    ) {
        Box(
            Modifier
                .clip(RoundedCornerShape(50))
                .border(1.dp, page.accent.copy(alpha = 0.4f), RoundedCornerShape(50))
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            Text(
                text = page.eyebrow.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = page.accent,
            )
        }

        Spacer(Modifier.height(26.dp))

        Text(
            text = page.title,
            style = MaterialTheme.typography.displayMedium,
            color = Spectra.TextPrimary,
        )

        Spacer(Modifier.height(16.dp))

        Text(
            text = page.body,
            style = MaterialTheme.typography.bodyLarge,
            color = Spectra.TextSecondary,
        )

        Spacer(Modifier.height(30.dp))

        // Hero visual: a framed diagram built from primitives rather than a
        // bitmap, so it stays crisp at any density and adds no APK weight.
        HeroVisual(page)

        Spacer(Modifier.height(30.dp))

        page.features.forEach { feature ->
            AccentSpineCard(
                accent = feature.accent,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(feature.accent.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(feature.icon, null, tint = feature.accent, modifier = Modifier.size(19.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            feature.title,
                            style = MaterialTheme.typography.titleLarge,
                            color = Spectra.TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            feature.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Spectra.TextSecondary,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun HeroVisual(page: OnboardingPageData) {
    SpectraCard(
        modifier = Modifier.fillMaxWidth(),
        background = Spectra.SurfaceSunken,
        contentPadding = 20.dp,
    ) {
        Text(page.visualCaption.uppercase(), style = MonoReadout, color = Spectra.TextTertiary)
        Spacer(Modifier.height(18.dp))

        Box(
            Modifier
                .fillMaxWidth()
                .height(170.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Spectra.Void),
            contentAlignment = Alignment.Center,
        ) {
            GridBackdrop(color = page.accent)
            Box(
                Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(page.accent.copy(alpha = 0.85f), Spectra.VioletDeep.copy(alpha = 0.7f)),
                        )
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(page.visualIcon, null, tint = Spectra.Void, modifier = Modifier.size(44.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            page.stats.forEach { (label, value) ->
                Column(Modifier.weight(1f)) {
                    SectionLabel(label)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        value,
                        style = MaterialTheme.typography.headlineMedium,
                        color = page.accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

// ---- Content --------------------------------------------------------------

private data class FeatureItem(
    val title: String,
    val body: String,
    val icon: ImageVector,
    val accent: Color,
)

private data class OnboardingPageData(
    val eyebrow: String,
    val title: String,
    val body: String,
    val accent: Color,
    val visualIcon: ImageVector,
    val visualCaption: String,
    val stats: List<Pair<String, String>>,
    val features: List<FeatureItem>,
)

@Composable
private fun rememberOnboardingPages(): List<OnboardingPageData> = remember {
    listOf(
        OnboardingPageData(
            eyebrow = "System Protocol 01",
            title = "Advanced Detection",
            body = "Identify sub-pixel anomalies with 99.4% accuracy using a proprietary " +
                "synthetic intelligence core trained on millions of clean spectral signatures.",
            accent = Spectra.Cyan,
            visualIcon = Icons.Default.ViewInAr,
            visualCaption = "scan_active",
            stats = listOf("Accuracy" to "99.4%", "Latency" to "12ms"),
            features = listOf(
                FeatureItem(
                    "Sub-Pixel Analysis",
                    "Identify mixed materials inside a single pixel using spectral unmixing.",
                    Icons.Default.CenterFocusStrong,
                    Spectra.Cyan,
                ),
                FeatureItem(
                    "Contiguous Banding",
                    "300+ spectral channels give a continuous curve of reflectance data.",
                    Icons.Default.Layers,
                    Spectra.Violet,
                ),
            ),
        ),
        OnboardingPageData(
            eyebrow = "System Protocol 02",
            title = "Neural Insight",
            body = "Unlock the potential of autoencoder compression. High-dimensional data " +
                "cubes are distilled into a concentrated latent space.",
            accent = Spectra.Violet,
            visualIcon = Icons.Default.AutoAwesomeMotion,
            visualCaption = "spectral_decomposition_v4.0",
            stats = listOf("Compression" to "128:1", "Bands" to "300+"),
            features = listOf(
                FeatureItem(
                    "Dimensional Reduction",
                    "Shedding redundant noise to reveal the underlying architecture of your data.",
                    Icons.Default.CenterFocusStrong,
                    Spectra.Cyan,
                ),
                FeatureItem(
                    "Latent Mapping",
                    "Meaningful signatures are isolated and cross-referenced within neural nodes.",
                    Icons.Default.Hub,
                    Spectra.Violet,
                ),
            ),
        ),
        OnboardingPageData(
            eyebrow = "Phase 03: Neural Calibration",
            title = "Training Overview",
            body = "A CNN and autoencoder stack undergoes rigorous adversarial training to " +
                "ensure peak predictive performance under field conditions.",
            accent = Spectra.Cyan,
            visualIcon = Icons.Default.Insights,
            visualCaption = "core_system_active // optimizing nodes",
            stats = listOf("Precision" to "99.2%", "Latency" to "<14ms"),
            features = listOf(
                FeatureItem(
                    "CNN Layer",
                    "Extracting spatial hierarchies through deep convolutional feature mapping.",
                    Icons.Default.Layers,
                    Spectra.Cyan,
                ),
                FeatureItem(
                    "Autoencoder",
                    "Unsupervised dimensionality reduction for noise-resistant inference.",
                    Icons.Default.Hub,
                    Spectra.Violet,
                ),
                FeatureItem(
                    "Stability",
                    "Adversarial robustness testing against high-variance interference.",
                    Icons.Default.Shield,
                    Spectra.Alert,
                ),
            ),
        ),
        OnboardingPageData(
            eyebrow = "Phase 04: Deployment",
            title = "Field Ready",
            body = "Inference runs entirely on-device, so analysis continues with no signal. " +
                "Results sync to your team the moment coverage returns.",
            accent = Spectra.Ok,
            visualIcon = Icons.Default.Bolt,
            visualCaption = "edge_runtime // offline_capable",
            stats = listOf("On-device" to "100%", "Power draw" to "2.4W"),
            features = listOf(
                FeatureItem(
                    "Edge Inference",
                    "Local processing for zero-latency execution without a network round-trip.",
                    Icons.Default.Bolt,
                    Spectra.Cyan,
                ),
                FeatureItem(
                    "Deferred Sync",
                    "Scans queue locally and upload automatically once a connection is available.",
                    Icons.Default.Hub,
                    Spectra.Violet,
                ),
            ),
        ),
    )
}

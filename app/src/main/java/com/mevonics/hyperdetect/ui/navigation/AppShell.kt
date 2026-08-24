package com.mevonics.hyperdetect.ui.navigation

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.mevonics.hyperdetect.ui.components.HairlineDivider
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Top chrome: the SPECTRA_AI wordmark, an optional back affordance, an optional
 * status pill, and the operator avatar.
 */
@Composable
fun SpectraTopBar(
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    statusText: String? = null,
    avatarUrl: String? = null,
    onAvatarClick: () -> Unit = {},
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Spectra.Chrome)
            .statusBarsPadding(),
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Spectra.TextSecondary,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable(onClick = onBack),
                )
                Spacer(Modifier.width(14.dp))
            } else {
                Icon(
                    Icons.Default.GridView,
                    contentDescription = null,
                    tint = Spectra.Cyan,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(10.dp))
            }

            Text(
                text = "SPECTRA_AI",
                style = MaterialTheme.typography.labelLarge,
                color = Spectra.Cyan,
                fontWeight = FontWeight.Black,
            )

            if (statusText != null) {
                Spacer(Modifier.width(12.dp))
                StatusPill(statusText)
            }

            Spacer(Modifier.weight(1f))

            Box(
                Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Spectra.SurfaceRaised)
                    .border(1.dp, Spectra.Cyan.copy(alpha = 0.4f), RoundedCornerShape(50))
                    .clickable(onClick = onAvatarClick),
                contentAlignment = Alignment.Center,
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = "Operator profile",
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(50)),
                    )
                } else {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Operator profile",
                        tint = Spectra.TextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        HairlineDivider(color = Spectra.BorderSoft)
    }
}

@Composable
private fun StatusPill(text: String) {
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .clip(shape)
            .border(1.dp, Spectra.Cyan.copy(alpha = 0.35f), shape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        com.mevonics.hyperdetect.ui.components.LivePulseDot(size = 6.dp)
        Spacer(Modifier.width(7.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = Spectra.Cyan,
        )
    }
}

/**
 * Bottom tab bar.
 *
 * The active tab is marked by colour *and* a lit backdrop, so it stays legible
 * for anyone who cannot separate cyan from grey.
 */
@Composable
fun SpectraBottomBar(
    selected: BottomTab?,
    onSelect: (BottomTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(Spectra.Chrome),
    ) {
        HairlineDivider(color = Spectra.BorderSoft)
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            BottomTab.entries.forEach { tab ->
                BottomTabItem(
                    tab = tab,
                    selected = tab == selected,
                    onClick = { onSelect(tab) },
                )
            }
        }
    }
}

@Composable
private fun BottomTabItem(
    tab: BottomTab,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val tint by animateColorAsState(
        targetValue = if (selected) Spectra.Cyan else Spectra.TextTertiary,
        label = "tabTint",
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) {
        Box(
            Modifier
                .size(width = 42.dp, height = 26.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (selected) Spectra.Cyan.copy(alpha = 0.12f) else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
        )
    }
}

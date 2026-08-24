package com.mevonics.hyperdetect.ui.screens.auth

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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.AuthUiState
import com.mevonics.hyperdetect.ui.components.GridBackdrop
import com.mevonics.hyperdetect.ui.components.NoticeBanner
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.SpectraTextField
import com.mevonics.hyperdetect.ui.theme.Spectra

/** Operator registration. */
@Composable
fun RegisterScreen(
    viewModel: AppViewModel,
    onAuthenticated: () -> Unit,
    onSignIn: () -> Unit,
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var organization by remember { mutableStateOf("") }
    var accessKey by remember { mutableStateOf("") }
    var enrollBiometrics by remember { mutableStateOf(false) }

    val biometricAvailable = remember { BiometricGate.isAvailable(context) }
    val working = authState is AuthUiState.Working

    LaunchedEffect(authState) {
        if (authState is AuthUiState.Authenticated) {
            viewModel.biometricEnabled = enrollBiometrics && biometricAvailable
            onAuthenticated()
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Spectra.PageWash),
    ) {
        GridBackdrop(color = Spectra.Violet)

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 32.dp),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Spectra.Surface.copy(alpha = 0.8f))
                    .border(1.dp, Spectra.Border, RoundedCornerShape(24.dp))
                    .padding(24.dp),
            ) {
                Text(
                    text = "SECURITY PROTOCOL 09-X",
                    style = MaterialTheme.typography.labelMedium,
                    color = Spectra.Cyan,
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "Operator\nRegistration",
                    style = MaterialTheme.typography.displayMedium,
                    color = Spectra.TextPrimary,
                )

                Spacer(Modifier.height(32.dp))

                SpectraTextField(
                    value = fullName,
                    onValueChange = { fullName = it; viewModel.clearAuthMessage() },
                    label = "Identity Designation",
                    placeholder = "Full Name",
                    leadingIcon = Icons.Default.Person,
                    enabled = !working,
                )

                Spacer(Modifier.height(18.dp))

                SpectraTextField(
                    value = email,
                    onValueChange = { email = it; viewModel.clearAuthMessage() },
                    label = "Organization Node",
                    placeholder = "name@corporation.ai",
                    leadingIcon = Icons.Default.Business,
                    keyboardType = KeyboardType.Email,
                    enabled = !working,
                )

                Spacer(Modifier.height(18.dp))

                SpectraTextField(
                    value = organization,
                    onValueChange = { organization = it },
                    label = "Organization",
                    placeholder = "Optional",
                    leadingIcon = Icons.Default.Business,
                    enabled = !working,
                )

                Spacer(Modifier.height(18.dp))

                SpectraTextField(
                    value = accessKey,
                    onValueChange = { accessKey = it; viewModel.clearAuthMessage() },
                    label = "Access Key",
                    placeholder = "Minimum 8 characters",
                    leadingIcon = Icons.Default.Key,
                    isPassword = true,
                    enabled = !working,
                )

                Spacer(Modifier.height(22.dp))

                BiometricEnrollmentRow(
                    checked = enrollBiometrics,
                    available = biometricAvailable,
                    unavailableReason = remember { BiometricGate.unavailableReason(context) },
                    onCheckedChange = { enrollBiometrics = it },
                )

                (authState as? AuthUiState.Error)?.let {
                    Spacer(Modifier.height(18.dp))
                    NoticeBanner(it.message, icon = Icons.Default.WarningAmber)
                }

                Spacer(Modifier.height(28.dp))

                PrimaryButton(
                    text = "Register Account",
                    trailingIcon = Icons.Default.ArrowForward,
                    brush = Spectra.AccentSweep,
                    loading = working,
                    onClick = { viewModel.register(fullName, email, accessKey, organization) },
                )

                Spacer(Modifier.height(24.dp))

                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Already verified? ",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Spectra.TextSecondary,
                    )
                    Text(
                        text = "Sign In",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Spectra.Cyan,
                        fontWeight = FontWeight.Bold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onSignIn)
                            .padding(horizontal = 4.dp, vertical = 6.dp),
                    )
                }
            }

            Spacer(Modifier.height(30.dp))

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                listOf("PRIVACY SHIELD", "OPERATOR TERMS", "V2.4.0-FINAL").forEach {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = Spectra.TextTertiary,
                    )
                }
            }

            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun BiometricEnrollmentRow(
    checked: Boolean,
    available: Boolean,
    unavailableReason: String?,
    onCheckedChange: (Boolean) -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(Spectra.SurfaceSunken)
                .border(1.dp, Spectra.Border, shape)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.Fingerprint,
                contentDescription = null,
                tint = if (available) Spectra.Violet else Spectra.TextTertiary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Biometric Enrollment",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (available) Spectra.TextPrimary else Spectra.TextTertiary,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "Secure hardware-level validation",
                    style = MaterialTheme.typography.bodySmall,
                    color = Spectra.TextTertiary,
                )
            }
            Switch(
                checked = checked && available,
                enabled = available,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Spectra.Cyan,
                    checkedBorderColor = Spectra.Cyan,
                    uncheckedThumbColor = Spectra.TextTertiary,
                    uncheckedTrackColor = Spectra.SurfaceRaised,
                    uncheckedBorderColor = Spectra.Border,
                ),
            )
        }

        if (!available && unavailableReason != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = unavailableReason,
                style = MaterialTheme.typography.bodySmall,
                color = Spectra.TextTertiary,
            )
        }
    }
}

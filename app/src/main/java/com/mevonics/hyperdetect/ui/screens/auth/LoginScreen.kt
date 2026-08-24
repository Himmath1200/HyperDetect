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
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mevonics.hyperdetect.ui.AppViewModel
import com.mevonics.hyperdetect.ui.AuthUiState
import com.mevonics.hyperdetect.ui.components.GridBackdrop
import com.mevonics.hyperdetect.ui.components.NoticeBanner
import com.mevonics.hyperdetect.ui.components.PrimaryButton
import com.mevonics.hyperdetect.ui.components.SpectraTextField
import com.mevonics.hyperdetect.ui.theme.Spectra

/**
 * Neural Gateway sign-in.
 *
 * Biometric unlock is offered only when the device actually has an enrolled
 * biometric *and* the operator previously opted in — showing a dead button
 * would be worse than showing none.
 */
@Composable
fun LoginScreen(
    viewModel: AppViewModel,
    onAuthenticated: () -> Unit,
    onRegister: () -> Unit,
) {
    val authState by viewModel.authState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var email by remember { mutableStateOf("") }
    var accessKey by remember { mutableStateOf("") }

    val biometricAvailable = remember { BiometricGate.isAvailable(context) }
    val working = authState is AuthUiState.Working

    LaunchedEffect(authState) {
        if (authState is AuthUiState.Authenticated) onAuthenticated()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Spectra.GatewayWash),
    ) {
        GridBackdrop()

        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 26.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))

            Text(
                text = "SPECTRA_AI",
                style = MaterialTheme.typography.displayMedium,
                color = Spectra.Cyan,
                fontWeight = FontWeight.Black,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = "NEURAL GATEWAY ACCESS",
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.TextSecondary,
            )

            Spacer(Modifier.height(40.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Spectra.Surface.copy(alpha = 0.72f))
                    .border(1.dp, Spectra.Border, RoundedCornerShape(22.dp))
                    .padding(24.dp),
            ) {
                SpectraTextField(
                    value = email,
                    onValueChange = { email = it; viewModel.clearAuthMessage() },
                    label = "Email Terminal",
                    placeholder = "u.name@spectra.ai",
                    leadingIcon = Icons.Default.AlternateEmail,
                    keyboardType = KeyboardType.Email,
                    enabled = !working,
                )

                Spacer(Modifier.height(20.dp))

                SpectraTextField(
                    value = accessKey,
                    onValueChange = { accessKey = it; viewModel.clearAuthMessage() },
                    label = "Access Key",
                    placeholder = "••••••••••••",
                    leadingIcon = Icons.Default.Key,
                    isPassword = true,
                    enabled = !working,
                )

                (authState as? AuthUiState.Error)?.let {
                    Spacer(Modifier.height(16.dp))
                    NoticeBanner(it.message, icon = Icons.Default.WarningAmber)
                }
                (authState as? AuthUiState.Message)?.let {
                    Spacer(Modifier.height(16.dp))
                    NoticeBanner(it.text, accent = Spectra.Cyan)
                }

                Spacer(Modifier.height(26.dp))

                PrimaryButton(
                    text = "Initiate Uplink",
                    trailingIcon = Icons.Default.Bolt,
                    brush = Spectra.AccentSweep,
                    loading = working,
                    onClick = { viewModel.signIn(email, accessKey) },
                )

                if (biometricAvailable && viewModel.biometricEnabled) {
                    Spacer(Modifier.height(26.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Box(Modifier.weight(1f).height(1.dp).background(Spectra.BorderSoft))
                        Text(
                            "  OR  ",
                            style = MaterialTheme.typography.labelSmall,
                            color = Spectra.TextTertiary,
                        )
                        Box(Modifier.weight(1f).height(1.dp).background(Spectra.BorderSoft))
                    }

                    Spacer(Modifier.height(22.dp))

                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Spectra.Cyan.copy(alpha = 0.07f))
                                .border(1.dp, Spectra.Cyan.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable {
                                    (context as? FragmentActivity)?.let { activity ->
                                        BiometricGate.prompt(activity, onSuccess = onAuthenticated)
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Default.Fingerprint,
                                contentDescription = "Biometric authentication",
                                tint = Spectra.Cyan,
                                modifier = Modifier.size(36.dp),
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "BIOMETRIC AUTHENTICATION",
                            style = MaterialTheme.typography.labelSmall,
                            color = Spectra.TextTertiary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(30.dp))

            Text(
                text = "FORGOT COMMAND PROTOCOL?",
                style = MaterialTheme.typography.labelMedium,
                color = Spectra.TextTertiary,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { viewModel.sendPasswordReset(email) }
                    .padding(10.dp),
            )

            Spacer(Modifier.height(18.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "New operator? ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextSecondary,
                )
                Text(
                    text = "Register Account",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Spectra.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onRegister)
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }

            viewModel.configurationWarning?.let { warning ->
                Spacer(Modifier.height(28.dp))
                NoticeBanner(
                    message = warning,
                    accent = Spectra.Warn,
                    icon = Icons.Default.WarningAmber,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Sign-in still works — the session is kept on this device only.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Spectra.TextTertiary,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(40.dp))
        }
    }
}

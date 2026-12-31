package com.example.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.TotpKeystoreStorage
import com.example.core.TotpManager
import com.example.data.UserProfile
import com.example.ui.components.VaultCard
import com.example.ui.theme.NegativeRed
import com.example.ui.viewmodel.WealthViewModel
import kotlinx.coroutines.delay

@Composable
fun TotpVerifyScreen(
    uid: String,
    profile: UserProfile,
    viewModel: WealthViewModel,
    onVerified: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val hasLocalSecret = remember(uid) { TotpKeystoreStorage.hasSecret(context, uid) }
    var useRecoveryMode by remember { mutableStateOf(!hasLocalSecret) }
    var codeInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(profile.totpLockoutUntilMs) {
        while (TotpManager.isLockedOut(profile.totpLockoutUntilMs, nowMs)) {
            delay(1_000L)
            nowMs = System.currentTimeMillis()
        }
    }

    val isLocked = TotpManager.isLockedOut(profile.totpLockoutUntilMs, nowMs)
    val lockoutSecs = ((profile.totpLockoutUntilMs - nowMs) / 1000L).coerceAtLeast(0L)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Lock,
                            contentDescription = "Two-factor verification required",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Text(
                    text = "Two-Factor Verification",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (useRecoveryMode) {
                        "Enter one of your single-use recovery codes (${profile.totpRecoveryHashes.size} remaining)."
                    } else {
                        "Enter the 6-digit code from your authenticator app to unlock WealthVault."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                VaultCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (!hasLocalSecret && !useRecoveryMode) {
                            Text(
                                "No authenticator secret is stored on this device. Because TOTP secrets are encrypted in Android Keystore on the enrolled device, use a recovery code below to unlock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedTextField(
                            value = codeInput,
                            onValueChange = { raw ->
                                codeInput = if (useRecoveryMode) raw.take(12) else raw.filter { it.isDigit() }.take(6)
                                errorMsg = null
                            },
                            label = {
                                Text(if (useRecoveryMode) "Recovery Code (e.g. ABCD-EF23)" else "6-Digit Code")
                            },
                            singleLine = true,
                            enabled = !isLocked,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (useRecoveryMode) KeyboardType.Text else KeyboardType.NumberPassword
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("totp_verify_input")
                        )

                        if (isLocked) {
                            Text(
                                "Too many failed attempts. Try again in ${lockoutSecs}s.",
                                style = MaterialTheme.typography.bodySmall,
                                color = NegativeRed
                            )
                        } else if (errorMsg != null) {
                            Text(
                                errorMsg!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = NegativeRed
                            )
                        }

                        Button(
                            onClick = {
                                val currentNow = System.currentTimeMillis()
                                nowMs = currentNow
                                if (TotpManager.isLockedOut(profile.totpLockoutUntilMs, currentNow)) {
                                    errorMsg = "Account temporarily locked. Please wait."
                                    return@Button
                                }
                                if (useRecoveryMode) {
                                    val matched = TotpManager.findMatchingRecoveryHash(codeInput, profile.totpRecoveryHashes)
                                    if (matched != null) {
                                        val remaining = profile.totpRecoveryHashes.filterNot { it == matched }
                                        viewModel.consumeRecoveryCode(remaining) { ok ->
                                            if (ok) onVerified() else errorMsg = "Could not verify recovery code. Try again."
                                        }
                                    } else {
                                        val nextFails = profile.totpFailedAttempts + 1L
                                        val lockUntil = TotpManager.computeLockoutUntilMs(nextFails, currentNow)
                                        viewModel.recordTotpFailure(nextFails, lockUntil)
                                        errorMsg = "Invalid or already used recovery code."
                                    }
                                } else {
                                    val secret = TotpKeystoreStorage.getSecret(context, uid)
                                    if (secret.isNullOrBlank()) {
                                        useRecoveryMode = true
                                        errorMsg = "Local secret unavailable on this device. Use a recovery code."
                                        return@Button
                                    }
                                    val check = TotpManager.verifyCode(
                                        secretBase32 = secret,
                                        candidateCode = codeInput,
                                        nowMs = currentNow,
                                        lastUsedStep = profile.totpLastUsedStep
                                    )
                                    when {
                                        check.valid && check.matchedStep != null -> {
                                            viewModel.recordTotpSuccess(check.matchedStep)
                                            onVerified()
                                        }
                                        check.replayed -> {
                                            errorMsg = "That code was already used. Wait for the next 30-second code."
                                        }
                                        else -> {
                                            val nextFails = profile.totpFailedAttempts + 1L
                                            val lockUntil = TotpManager.computeLockoutUntilMs(nextFails, currentNow)
                                            viewModel.recordTotpFailure(nextFails, lockUntil)
                                            errorMsg = if (lockUntil > currentNow) {
                                                "Too many failed attempts. Locked temporarily."
                                            } else {
                                                "Invalid code. Attempt $nextFails of ${TotpManager.MAX_FAILED_ATTEMPTS}."
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = !isLocked && codeInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("totp_verify_submit_btn")
                        ) {
                            Text("Verify & Unlock")
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (hasLocalSecret) {
                                TextButton(
                                    onClick = {
                                        useRecoveryMode = !useRecoveryMode
                                        codeInput = ""
                                        errorMsg = null
                                    },
                                    modifier = Modifier.testTag("totp_toggle_recovery_btn")
                                ) {
                                    Text(if (useRecoveryMode) "Use Authenticator" else "Use Recovery Code")
                                }
                            } else {
                                Spacer(Modifier.height(1.dp))
                            }

                            TextButton(onClick = onSignOut) {
                                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Sign Out")
                            }
                        }
                    }
                }

                Text(
                    "Note: This app-level 2FA lock protects WealthVault inside the app using your device's Keystore-encrypted TOTP secret and SHA-256 recovery hashes.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

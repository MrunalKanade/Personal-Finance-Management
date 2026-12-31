package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.QrCodeHelper
import com.example.core.TotpKeystoreStorage
import com.example.core.TotpManager
import com.example.data.UserProfile
import com.example.ui.components.VaultCard
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PositiveGreen
import com.example.ui.viewmodel.WealthViewModel

private enum class TotpDialogStep {
    ENROLL_QR,
    SHOW_RECOVERY,
    MANAGE_ACTIVE,
    CONFIRM_ACTION // regenerate or disable
}

@Composable
fun TotpSettingsDialog(
    uid: String,
    profile: UserProfile,
    viewModel: WealthViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var step by remember(profile.totpEnabled) {
        mutableStateOf(if (profile.totpEnabled) TotpDialogStep.MANAGE_ACTIVE else TotpDialogStep.ENROLL_QR)
    }

    // Enrollment state
    val pendingSecret = remember { TotpManager.generateSecretBase32() }
    val accountLabel = profile.email.ifBlank { profile.displayName.ifBlank { "owner" } }
    val otpAuthUri = remember(pendingSecret, accountLabel) {
        TotpManager.buildOtpAuthUri(issuer = "WealthVault", accountLabel = accountLabel, secretBase32 = pendingSecret)
    }
    val qrBitmap = remember(otpAuthUri) { QrCodeHelper.generateQrBitmap(otpAuthUri, 512) }

    var verifyCode by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var generatedCodes by remember { mutableStateOf<List<String>>(emptyList()) }
    var savedCheckbox by remember { mutableStateOf(false) }

    // Manage active state
    var pendingAction by remember { mutableStateOf<String?>(null) } // "REGEN" or "DISABLE"
    var actionVerifyCode by remember { mutableStateOf("") }
    var actionUseRecovery by remember { mutableStateOf(!TotpKeystoreStorage.hasSecret(context, uid)) }

    AlertDialog(
        onDismissRequest = {
            if (step == TotpDialogStep.SHOW_RECOVERY && !savedCheckbox) return@AlertDialog
            onDismiss()
        },
        icon = { Icon(Icons.Outlined.Security, contentDescription = null) },
        title = {
            Text(
                when (step) {
                    TotpDialogStep.ENROLL_QR -> "Set Up Authenticator 2FA"
                    TotpDialogStep.SHOW_RECOVERY -> "Save Recovery Codes"
                    TotpDialogStep.MANAGE_ACTIVE -> "Two-Factor Authentication"
                    TotpDialogStep.CONFIRM_ACTION -> if (pendingAction == "DISABLE") "Disable 2FA" else "Regenerate Recovery Codes"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (step) {
                    TotpDialogStep.ENROLL_QR -> {
                        Text(
                            "Scan this QR code with Google Authenticator, Microsoft Authenticator, or Authy. Your secret is encrypted locally using Android Keystore (AES-256-GCM) and is never uploaded in plaintext.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (qrBitmap != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "Authenticator setup QR code",
                                    modifier = Modifier
                                        .size(200.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .padding(8.dp)
                                )
                            }
                        }
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Manual Setup Key", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        TotpManager.formatSecretForDisplay(pendingSecret),
                                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = { clipboard.setText(AnnotatedString(pendingSecret)) },
                                        modifier = Modifier.testTag("totp_copy_key_btn")
                                    ) {
                                        Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy setup key", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Copy")
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = verifyCode,
                            onValueChange = { verifyCode = it.filter { c -> c.isDigit() }.take(6); errorMsg = null },
                            label = { Text("Enter 6-digit code to activate *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            modifier = Modifier.fillMaxWidth().testTag("totp_enroll_code_input")
                        )
                        if (errorMsg != null) {
                            Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = NegativeRed)
                        }
                    }

                    TotpDialogStep.SHOW_RECOVERY -> {
                        Text(
                            "Store these 8 single-use recovery codes somewhere safe. They are shown only once and hashed with SHA-256 on the server.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                generatedCodes.chunked(2).forEach { pair ->
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        pair.forEach { code ->
                                            Text(
                                                code,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = { clipboard.setText(AnnotatedString(generatedCodes.joinToString("\n"))) },
                            modifier = Modifier.fillMaxWidth().testTag("totp_copy_all_codes_btn")
                        ) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Copy All Recovery Codes")
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = savedCheckbox,
                                onCheckedChange = { savedCheckbox = it },
                                modifier = Modifier.testTag("totp_saved_checkbox")
                            )
                            Text(
                                "I have saved these recovery codes securely.",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    TotpDialogStep.MANAGE_ACTIVE -> {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Status: Enabled", style = MaterialTheme.typography.titleSmall, color = PositiveGreen)
                                Text(
                                    "Recovery codes remaining: ${profile.totpRecoveryHashes.size}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (profile.totpEnrolledAt.isNotBlank()) {
                                    Text(
                                        "Enrolled: ${profile.totpEnrolledAt}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        Text(
                            "This is an app-level second-factor lock backed by Android Keystore AES-256-GCM. It protects access inside WealthVault; Google account sign-in remains managed by Google.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                pendingAction = "REGEN"
                                actionVerifyCode = ""
                                errorMsg = null
                                step = TotpDialogStep.CONFIRM_ACTION
                            },
                            modifier = Modifier.fillMaxWidth().testTag("totp_regen_btn")
                        ) {
                            Text("Regenerate Recovery Codes")
                        }
                        OutlinedButton(
                            onClick = {
                                pendingAction = "DISABLE"
                                actionVerifyCode = ""
                                errorMsg = null
                                step = TotpDialogStep.CONFIRM_ACTION
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NegativeRed),
                            modifier = Modifier.fillMaxWidth().testTag("totp_disable_btn")
                        ) {
                            Text("Disable 2FA")
                        }
                    }

                    TotpDialogStep.CONFIRM_ACTION -> {
                        Text(
                            if (pendingAction == "DISABLE") {
                                "Confirm with a current authenticator code or recovery code to disable 2FA and erase the local Keystore secret."
                            } else {
                                "Confirm with a current authenticator code or recovery code to invalidate old codes and issue 8 new recovery codes."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = actionVerifyCode,
                            onValueChange = { raw ->
                                actionVerifyCode = if (actionUseRecovery) raw.take(12) else raw.filter { it.isDigit() }.take(6)
                                errorMsg = null
                            },
                            label = {
                                Text(if (actionUseRecovery) "Recovery Code" else "6-Digit Authenticator Code")
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = if (actionUseRecovery) KeyboardType.Text else KeyboardType.NumberPassword
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("totp_action_verify_input")
                        )
                        if (TotpKeystoreStorage.hasSecret(context, uid)) {
                            TextButton(onClick = { actionUseRecovery = !actionUseRecovery; actionVerifyCode = ""; errorMsg = null }) {
                                Text(if (actionUseRecovery) "Use Authenticator Code" else "Use Recovery Code")
                            }
                        }
                        if (errorMsg != null) {
                            Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = NegativeRed)
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (step) {
                TotpDialogStep.ENROLL_QR -> {
                    Button(
                        onClick = {
                            val check = TotpManager.verifyCode(pendingSecret, verifyCode)
                            if (!check.valid) {
                                errorMsg = "Code does not match. Check your device clock and try again."
                                return@Button
                            }
                            val saved = TotpKeystoreStorage.saveSecret(context, uid, pendingSecret)
                            if (!saved) {
                                errorMsg = "Could not store secret securely in Android Keystore."
                                return@Button
                            }
                            val rawCodes = TotpManager.generateRecoveryCodes(8)
                            val hashes = rawCodes.map { TotpManager.hashRecoveryCode(it) }
                            viewModel.enableTotp(hashes) { ok ->
                                if (ok) {
                                    generatedCodes = rawCodes
                                    savedCheckbox = false
                                    step = TotpDialogStep.SHOW_RECOVERY
                                } else {
                                    TotpKeystoreStorage.clearSecret(context, uid)
                                    errorMsg = "Failed to save 2FA settings to cloud."
                                }
                            }
                        },
                        enabled = verifyCode.length == 6,
                        modifier = Modifier.testTag("totp_activate_btn")
                    ) { Text("Verify & Enable") }
                }
                TotpDialogStep.SHOW_RECOVERY -> {
                    Button(
                        onClick = onDismiss,
                        enabled = savedCheckbox,
                        modifier = Modifier.testTag("totp_done_btn")
                    ) { Text("Done") }
                }
                TotpDialogStep.MANAGE_ACTIVE -> {
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
                TotpDialogStep.CONFIRM_ACTION -> {
                    Button(
                        onClick = {
                            val verified = if (actionUseRecovery) {
                                TotpManager.findMatchingRecoveryHash(actionVerifyCode, profile.totpRecoveryHashes) != null
                            } else {
                                val sec = TotpKeystoreStorage.getSecret(context, uid)
                                !sec.isNullOrBlank() && TotpManager.verifyCode(sec, actionVerifyCode, lastUsedStep = profile.totpLastUsedStep).valid
                            }
                            if (!verified) {
                                errorMsg = "Verification failed. Enter a valid current code."
                                return@Button
                            }
                            if (pendingAction == "DISABLE") {
                                viewModel.disableTotp { ok ->
                                    if (ok) {
                                        TotpKeystoreStorage.clearSecret(context, uid)
                                        onDismiss()
                                    } else {
                                        errorMsg = "Could not disable 2FA."
                                    }
                                }
                            } else {
                                val rawCodes = TotpManager.generateRecoveryCodes(8)
                                val hashes = rawCodes.map { TotpManager.hashRecoveryCode(it) }
                                viewModel.regenerateRecoveryCodes(hashes) { ok ->
                                    if (ok) {
                                        generatedCodes = rawCodes
                                        savedCheckbox = false
                                        step = TotpDialogStep.SHOW_RECOVERY
                                    } else {
                                        errorMsg = "Failed to update recovery codes."
                                    }
                                }
                            }
                        },
                        colors = if (pendingAction == "DISABLE") ButtonDefaults.buttonColors(containerColor = NegativeRed) else ButtonDefaults.buttonColors(),
                        modifier = Modifier.testTag("totp_confirm_action_btn")
                    ) {
                        Text(if (pendingAction == "DISABLE") "Confirm Disable" else "Generate New Codes")
                    }
                }
            }
        },
        dismissButton = {
            if (step == TotpDialogStep.ENROLL_QR || step == TotpDialogStep.CONFIRM_ACTION) {
                TextButton(onClick = {
                    if (step == TotpDialogStep.CONFIRM_ACTION) {
                        step = TotpDialogStep.MANAGE_ACTIVE
                    } else {
                        onDismiss()
                    }
                }) { Text("Cancel") }
            }
        }
    )
}

package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.UserProfile
import com.example.ui.components.DatePickerField
import com.example.ui.theme.NegativeRed

@Composable
fun EditProfileDialog(
    profile: UserProfile,
    onSave: (Map<String, Any>) -> Unit,
    onDismiss: () -> Unit
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var phone by remember { mutableStateOf(profile.phoneNumber) }
    var dob by remember { mutableStateOf(profile.dateOfBirth) }
    var address by remember { mutableStateOf(profile.address) }
    var country by remember { mutableStateOf(profile.country.ifBlank { "India" }) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it; error = null },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(32) },
                    label = { Text("Phone Number (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField("Date of Birth (Optional)", dob, { dob = it })
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(300) },
                    label = { Text("Address (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = country,
                    onValueChange = { country = it.take(80) },
                    label = { Text("Country") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = NegativeRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (displayName.trim().isBlank()) {
                        error = "Name cannot be empty."
                    } else {
                        onSave(
                            mapOf(
                                "displayName" to displayName.trim(),
                                "phoneNumber" to phone.trim(),
                                "dateOfBirth" to dob.trim(),
                                "address" to address.trim(),
                                "country" to country.trim().ifBlank { "India" }
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("profile_save_btn")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DisableSecurityAlertsDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Disable Security Alerts?") },
        text = {
            Text(
                "Security alerts notify you about sensitive actions like 2FA changes and session revocations. Are you sure you want to turn them off?",
                style = MaterialTheme.typography.bodySmall
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = NegativeRed)
            ) { Text("Turn Off") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Keep On") } }
    )
}

@Composable
fun DeleteAccountDialog(
    busy: Boolean,
    reauthenticated: Boolean,
    onRequestReauth: () -> Unit,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmText by remember { mutableStateOf("") }
    val ready = confirmText.trim() == "DELETE" && reauthenticated && !busy

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text("Delete WealthVault Data & Account?", color = NegativeRed) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "This permanently deletes your profile, all assets, properties, FDs, investments, SIPs, transactions, loans, documents metadata, reminders, snapshots, Recycle Bin items, and login session logs. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onRequestReauth,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("delete_account_reauth_btn")
                ) {
                    Text(if (reauthenticated) "Google Identity Confirmed" else "1. Re-authenticate with Google")
                }
                OutlinedTextField(
                    value = confirmText,
                    onValueChange = { confirmText = it },
                    label = { Text("2. Type DELETE to confirm") },
                    singleLine = true,
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth().testTag("delete_account_confirm_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = ready,
                colors = ButtonDefaults.buttonColors(containerColor = NegativeRed),
                modifier = Modifier.testTag("delete_account_final_btn")
            ) {
                Text(if (busy) "Deleting..." else "Permanently Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Cancel") }
        }
    )
}

package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.AppPrefsStore
import com.example.core.IndianFormatters
import com.example.core.TotpKeystoreStorage
import com.example.data.UserProfile
import com.example.data.WealthConstants
import com.example.ui.components.DropdownSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.VaultSectionHeader
import com.example.ui.theme.IceBlue
import com.example.ui.theme.Navy900
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.NegativeRedContainer
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.WealthUiState
import com.example.ui.viewmodel.WealthViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    state: WealthUiState,
    viewModel: WealthViewModel,
    currentDeviceId: String,
    onSignOut: () -> Unit,
    onRequestGoogleReauth: (onSuccess: () -> Unit) -> Unit,
    onOpenReports: () -> Unit,
    onOpenRecycleBin: () -> Unit,
    onThemeModeChanged: (String) -> Unit,
    onBackToDashboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val currentUser = remember { Firebase.auth.currentUser }
    val uid = currentUser?.uid.orEmpty()
    val profile = state.profile ?: UserProfile(
        userId = uid,
        displayName = currentUser?.displayName ?: "WealthVault Owner",
        email = currentUser?.email.orEmpty()
    )

    val categories = listOf(
        "Profile",
        "Account",
        "Security",
        "Appearance",
        "Financial",
        "Notifications",
        "Data & Privacy"
    )
    var selectedCategory by remember { mutableIntStateOf(0) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showTotpDialog by remember { mutableStateOf(false) }
    var showDisableSecAlerts by remember { mutableStateOf(false) }
    var showDeleteAccount by remember { mutableStateOf(false) }
    var deleteReauthed by remember { mutableStateOf(false) }
    var deleteBusy by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }

    BackHandler {
        if (selectedCategory != 0) selectedCategory = 0 else onBackToDashboard()
    }

    // Android Photo Picker (zero broad storage permissions required)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Non-persistable URI is still readable for the active session
            }
            viewModel.updateFullProfile(mapOf("photoLocalUri" to uri.toString()), "Profile photo updated")
        }
    }

    // SAF JSON Backup Creator
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = pendingExportJson
        pendingExportJson = null
        if (uri != null && json != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                } ?: throw java.io.IOException("Unable to open output stream.")
                android.widget.Toast.makeText(context, "Backup exported successfully.", android.widget.Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                android.widget.Toast.makeText(context, "Backup export failed: ${e.message ?: "Unknown error"}", android.widget.Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(pendingExportJson) {
        if (pendingExportJson != null) {
            val fileName = "wealthvault_backup_${IndianFormatters.todayIso()}.json"
            exportLauncher.launch(fileName)
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp
        val hPad = if (isWide) 24.dp else 16.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Category Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = hPad, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categories.forEachIndexed { idx, label ->
                    FilterChip(
                        selected = selectedCategory == idx,
                        onClick = { selectedCategory = idx },
                        label = { Text(label) },
                        modifier = Modifier.testTag("settings_cat_$idx")
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = hPad, end = hPad, top = 4.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedCategory) {
                    // --- 1. PROFILE ---
                    0 -> item {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                VaultSectionHeader(
                                    title = "Profile",
                                    subtitle = "Personal details shown inside WealthVault"
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    if (profile.photoLocalUri.isNotBlank()) {
                                        AsyncImage(
                                            model = Uri.parse(profile.photoLocalUri),
                                            contentDescription = "Profile photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Outlined.Person,
                                                contentDescription = "Default avatar",
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            profile.displayName.ifBlank { "WealthVault Owner" },
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            profile.email.ifBlank { currentUser?.email.orEmpty() },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        val isVerified = currentUser?.isEmailVerified == true
                                        StatusPill(
                                            text = if (isVerified) "Email Verified" else "Unverified",
                                            backgroundColor = if (isVerified) PositiveGreenContainer else WarningAmberContainer,
                                            contentColor = if (isVerified) PositiveGreen else WarningAmber
                                        )
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        modifier = Modifier.testTag("settings_pick_photo_btn")
                                    ) {
                                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Change Photo")
                                    }
                                    if (profile.photoLocalUri.isNotBlank()) {
                                        TextButton(
                                            onClick = {
                                                viewModel.updateFullProfile(mapOf("photoLocalUri" to ""), "Profile photo removed")
                                            },
                                            colors = ButtonDefaults.textButtonColors(contentColor = NegativeRed)
                                        ) { Text("Remove") }
                                    }
                                }
                                HorizontalDivider()
                                SettingsInfoRow("Phone", profile.phoneNumber.ifBlank { "Not set" })
                                SettingsInfoRow("Date of Birth", if (profile.dateOfBirth.isNotBlank()) IndianFormatters.isoToDisplay(profile.dateOfBirth) else "Not set")
                                SettingsInfoRow("Address", profile.address.ifBlank { "Not set" })
                                SettingsInfoRow("Country", profile.country.ifBlank { "India" })
                                SettingsInfoRow("Base Currency", profile.baseCurrency)
                                SettingsInfoRow("Date Format", profile.dateFormat)
                                Button(
                                    onClick = { showEditProfile = true },
                                    modifier = Modifier.fillMaxWidth().testTag("settings_edit_profile_btn")
                                ) {
                                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit Profile Details")
                                }
                            }
                        }
                    }

                    // --- 2. ACCOUNT ---
                    1 -> {
                        item {
                            val fmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US) }
                            val createdStr = currentUser?.metadata?.creationTimestamp?.takeIf { it > 0L }?.let { fmt.format(Date(it)) } ?: "—"
                            val lastLoginStr = currentUser?.metadata?.lastSignInTimestamp?.takeIf { it > 0L }?.let { fmt.format(Date(it)) } ?: "—"
                            VaultCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader(
                                        title = "Account Information",
                                        subtitle = "Managed via Google Sign-In & Firebase Auth"
                                    )
                                    SettingsInfoRow("Registered Email", currentUser?.email ?: profile.email.ifBlank { "—" })
                                    SettingsInfoRow("Account Status", "Active")
                                    SettingsInfoRow("Created On", createdStr)
                                    SettingsInfoRow("Last Sign-In", lastLoginStr)
                                    SettingsInfoRow("Current Device ID", currentDeviceId)
                                    HorizontalDivider()
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { viewModel.revokeOtherSessions(currentDeviceId) },
                                            modifier = Modifier.weight(1f).testTag("settings_revoke_others_btn")
                                        ) {
                                            Text("Revoke Other App Sessions", maxLines = 1)
                                        }
                                        Button(
                                            onClick = onSignOut,
                                            colors = ButtonDefaults.buttonColors(containerColor = NegativeRed),
                                            modifier = Modifier.testTag("settings_signout_btn")
                                        ) {
                                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Sign Out")
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text("Tracked App Sessions (${state.loginSessions.size})", style = MaterialTheme.typography.titleSmall)
                        }
                        if (state.loginSessions.isEmpty()) {
                            item {
                                VaultCard {
                                    Text("No session records logged yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        } else {
                            items(state.loginSessions.sortedByDescending { it.lastActiveIso }, key = { it.id }) { s ->
                                val isCurrent = s.deviceId == currentDeviceId || s.id == currentDeviceId
                                VaultCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Text(s.deviceName.ifBlank { "Android Device" }, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
                                                if (isCurrent) {
                                                    StatusPill("THIS DEVICE", IceBlue, Navy900)
                                                }
                                            }
                                            Text(
                                                "${s.platform} • v${s.appVersion} • Last active ${IndianFormatters.isoToDisplay(s.lastActiveIso)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        if (s.status == "ACTIVE" && !isCurrent) {
                                            TextButton(
                                                onClick = { viewModel.revokeLoginSession(s.id) },
                                                colors = ButtonDefaults.textButtonColors(contentColor = NegativeRed)
                                            ) { Text("Revoke") }
                                        } else {
                                            StatusPill(
                                                text = s.status,
                                                backgroundColor = if (s.status == "ACTIVE") PositiveGreenContainer else NegativeRedContainer,
                                                contentColor = if (s.status == "ACTIVE") PositiveGreen else NegativeRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // --- 3. SECURITY ---
                    2 -> item {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                VaultSectionHeader(
                                    title = "Security & 2FA",
                                    subtitle = "Authenticator app lock & Google Account protection"
                                )
                                VaultCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(
                                                    Icons.Outlined.VerifiedUser,
                                                    contentDescription = null,
                                                    tint = if (profile.totpEnabled) PositiveGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Text("Two-Factor Authentication (TOTP)", style = MaterialTheme.typography.titleSmall)
                                            }
                                            Text(
                                                if (profile.totpEnabled) {
                                                    "Enabled • ${profile.totpRecoveryHashes.size} recovery codes remaining"
                                                } else {
                                                    "Protect WealthVault with Google Authenticator, Microsoft Authenticator, or Authy"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Button(
                                            onClick = { showTotpDialog = true },
                                            modifier = Modifier.testTag("settings_totp_btn")
                                        ) {
                                            Text(if (profile.totpEnabled) "Manage" else "Enable")
                                        }
                                    }
                                }
                                SettingsToggleRow(
                                    title = "Security Alerts",
                                    subtitle = "Highlight 2FA changes & session revocations in activity log",
                                    checked = profile.notifSecurity,
                                    onCheckedChange = { enable ->
                                        if (!enable) {
                                            showDisableSecAlerts = true
                                        } else {
                                            viewModel.updateFullProfile(mapOf("notifSecurity" to true), "Security alerts enabled")
                                        }
                                    }
                                )
                                HorizontalDivider()
                                Text(
                                    "Password, Reset & Google Device Sessions",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "WealthVault uses Google Sign-In so your password is never stored here. Use Google Account Security to change your password, recover access, or revoke Google-signed devices remotely.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/security"))
                                        runCatching { context.startActivity(intent) }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("settings_google_security_btn")
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Open Google Account Security")
                                }
                                HorizontalDivider()
                                Text(
                                    "Recent Security Events (${state.auditLogs.count { it.entityType == "SECURITY" }})",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                val secLogs = state.auditLogs
                                    .filter { it.entityType == "SECURITY" || it.action.startsWith("2FA") || it.action.startsWith("SESSION") }
                                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                                    .take(5)
                                if (secLogs.isEmpty()) {
                                    Text("No security events recorded yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    secLogs.forEach { log ->
                                        Text(
                                            "• ${log.entitySummary}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // --- 4. APPEARANCE ---
                    3 -> item {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                VaultSectionHeader(
                                    title = "Appearance",
                                    subtitle = "Theme & Dashboard visibility preferences"
                                )
                                DropdownSelector(
                                    label = "Theme Mode",
                                    options = WealthConstants.themeModes,
                                    selected = profile.themeMode.ifBlank { "SYSTEM" },
                                    onSelected = { mode ->
                                        onThemeModeChanged(mode)
                                        scope.launch { AppPrefsStore.setThemeMode(context, mode) }
                                        viewModel.updateFullProfile(mapOf("themeMode" to mode), "Theme updated to $mode")
                                    },
                                    formatOption = {
                                        when (it) {
                                            "LIGHT" -> "Light"
                                            "DARK" -> "Dark"
                                            else -> "Follow System"
                                        }
                                    }
                                )
                                SettingsToggleRow(
                                    title = "Compact Navigation Sidebar",
                                    subtitle = "Use slimmer sidebar layout on wide/desktop screens",
                                    checked = profile.sidebarCompact,
                                    onCheckedChange = { viewModel.updateFullProfile(mapOf("sidebarCompact" to it), "Sidebar preference saved") }
                                )
                                SettingsToggleRow(
                                    title = "Hide Balances by Default",
                                    subtitle = "Mask currency amounts across dashboards & reports",
                                    checked = profile.hideBalances,
                                    onCheckedChange = { viewModel.toggleHideBalances() }
                                )
                                HorizontalDivider()
                                Text("Dashboard Sections", style = MaterialTheme.typography.titleSmall)
                                SettingsToggleRow(
                                    title = "Show Quick Actions",
                                    subtitle = "Display Add SIP, FD, Property, Income & Expense shortcuts",
                                    checked = profile.dashShowQuickActions,
                                    onCheckedChange = { viewModel.updateFullProfile(mapOf("dashShowQuickActions" to it)) }
                                )
                                SettingsToggleRow(
                                    title = "Show Charts & Analytics",
                                    subtitle = "Display trend and allocation visualizations",
                                    checked = profile.dashShowCharts,
                                    onCheckedChange = { viewModel.updateFullProfile(mapOf("dashShowCharts" to it)) }
                                )
                                SettingsToggleRow(
                                    title = "Show Recent Activity",
                                    subtitle = "Display latest transactions and updates feed",
                                    checked = profile.dashShowRecentActivity,
                                    onCheckedChange = { viewModel.updateFullProfile(mapOf("dashShowRecentActivity" to it)) }
                                )
                            }
                        }
                    }

                    // --- 5. FINANCIAL PREFERENCES ---
                    4 -> item {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                VaultSectionHeader(
                                    title = "Financial Preferences",
                                    subtitle = "Formatting, financial year & reporting defaults"
                                )
                                DropdownSelector(
                                    label = "Base Currency",
                                    options = WealthConstants.currencies,
                                    selected = profile.baseCurrency.ifBlank { "INR" },
                                    onSelected = { viewModel.updateFullProfile(mapOf("baseCurrency" to it), "Currency updated") },
                                    formatOption = {
                                        when (it) {
                                            "USD" -> "USD ($)"
                                            "EUR" -> "EUR (€)"
                                            else -> "INR (₹)"
                                        }
                                    }
                                )
                                DropdownSelector(
                                    label = "Number Format",
                                    options = WealthConstants.numberFormats,
                                    selected = profile.numberFormat.ifBlank { "INDIAN" },
                                    onSelected = { viewModel.updateFullProfile(mapOf("numberFormat" to it), "Number format updated") },
                                    formatOption = { if (it == "INTL") "International (1,234,567)" else "Indian (12,34,567)" }
                                )
                                DropdownSelector(
                                    label = "Date Format",
                                    options = WealthConstants.dateFormats,
                                    selected = profile.dateFormat.ifBlank { "DD/MM/YYYY" },
                                    onSelected = { viewModel.updateFullProfile(mapOf("dateFormat" to it), "Date format updated") },
                                    formatOption = { it }
                                )
                                DropdownSelector(
                                    label = "Financial Year Start",
                                    options = WealthConstants.financialYears,
                                    selected = profile.financialYearStart.ifBlank { "APRIL" },
                                    onSelected = { viewModel.updateFullProfile(mapOf("financialYearStart" to it), "Financial year updated") },
                                    formatOption = { if (it == "JANUARY") "January – December" else "April – March (India FY)" }
                                )
                                DropdownSelector(
                                    label = "Default Dashboard Period",
                                    options = WealthConstants.dashboardPeriods.filter { it != "CUSTOM" },
                                    selected = profile.defaultDashboardPeriod.takeIf { it != "CUSTOM" } ?: "THIS_MONTH",
                                    onSelected = { p ->
                                        viewModel.updateFullProfile(mapOf("defaultDashboardPeriod" to p), "Default period updated")
                                        viewModel.setDashboardPeriod(p)
                                    },
                                    formatOption = {
                                        when (it) {
                                            "LAST_MONTH" -> "Last Month"
                                            "LAST_3_MONTHS" -> "Last 3 Months"
                                            "THIS_FY" -> "This Financial Year"
                                            "LAST_FY" -> "Last Financial Year"
                                            else -> "This Month"
                                        }
                                    }
                                )
                            }
                        }
                    }

                    // --- 6. NOTIFICATIONS ---
                    5 -> item {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                VaultSectionHeader(
                                    title = "Notification Preferences",
                                    subtitle = "Control which reminder alerts are highlighted"
                                )
                                SettingsToggleRow("SIP Installment Alerts", "Upcoming & overdue SIP cycles", profile.notifSip) {
                                    viewModel.updateFullProfile(mapOf("notifSip" to it))
                                }
                                SettingsToggleRow("FD Maturity Alerts", "Fixed deposits maturing within 90 days", profile.notifFd) {
                                    viewModel.updateFullProfile(mapOf("notifFd" to it))
                                }
                                SettingsToggleRow("Loan EMI Alerts", "Upcoming & overdue EMI schedules", profile.notifEmi) {
                                    viewModel.updateFullProfile(mapOf("notifEmi" to it))
                                }
                                SettingsToggleRow("Bills & Utilities", "Electricity, water & recurring expenses", profile.notifBills) {
                                    viewModel.updateFullProfile(mapOf("notifBills" to it))
                                }
                                SettingsToggleRow("Tax Deadlines", "Income tax & advance tax reminders", profile.notifTax) {
                                    viewModel.updateFullProfile(mapOf("notifTax" to it))
                                }
                                SettingsToggleRow("Investment Reviews", "Valuation & portfolio check-ins", profile.notifInvestments) {
                                    viewModel.updateFullProfile(mapOf("notifInvestments" to it))
                                }
                                HorizontalDivider()
                                SettingsToggleRow("Security Alerts", "Important 2FA and session changes", profile.notifSecurity) { enable ->
                                    if (!enable) showDisableSecAlerts = true
                                    else viewModel.updateFullProfile(mapOf("notifSecurity" to true), "Security alerts enabled")
                                }
                            }
                        }
                    }

                    // --- 7. DATA & PRIVACY ---
                    6 -> item {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                VaultSectionHeader(
                                    title = "Data & Privacy",
                                    subtitle = "Backups, Recycle Bin, privacy details & account deletion"
                                )
                                Button(
                                    onClick = {
                                        viewModel.exportAllDataJson { res ->
                                            res.onSuccess { json -> pendingExportJson = json }
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("settings_export_json_btn")
                                ) {
                                    Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Export Full JSON Backup")
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onOpenReports, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Outlined.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Reports")
                                    }
                                    OutlinedButton(onClick = onOpenRecycleBin, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Recycle Bin (${state.recycleBin.size})")
                                    }
                                }
                                HorizontalDivider()
                                Text(
                                    "Privacy Summary",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    "Your financial records are strictly isolated under your authenticated Google UID in Cloud Firestore. TOTP secrets are encrypted locally in Android Keystore and are excluded from JSON exports. Document files remain on your device (only metadata is stored in the cloud).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                HorizontalDivider()
                                Text("Danger Zone", style = MaterialTheme.typography.titleSmall, color = NegativeRed)
                                OutlinedButton(
                                    onClick = {
                                        deleteReauthed = false
                                        showDeleteAccount = true
                                    },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NegativeRed),
                                    modifier = Modifier.fillMaxWidth().testTag("settings_delete_account_btn")
                                ) {
                                    Icon(Icons.Outlined.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Delete All Data & Account")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditProfile) {
        EditProfileDialog(
            profile = profile,
            onSave = { updates ->
                viewModel.updateFullProfile(updates, "Profile updated")
                showEditProfile = false
            },
            onDismiss = { showEditProfile = false }
        )
    }

    if (showTotpDialog && uid.isNotBlank()) {
        TotpSettingsDialog(
            uid = uid,
            profile = profile,
            viewModel = viewModel,
            onDismiss = { showTotpDialog = false }
        )
    }

    if (showDisableSecAlerts) {
        DisableSecurityAlertsDialog(
            onConfirm = {
                viewModel.updateFullProfile(mapOf("notifSecurity" to false), "Security alerts disabled")
                showDisableSecAlerts = false
            },
            onDismiss = { showDisableSecAlerts = false }
        )
    }

    if (showDeleteAccount) {
        DeleteAccountDialog(
            busy = deleteBusy,
            reauthenticated = deleteReauthed,
            onRequestReauth = {
                onRequestGoogleReauth { deleteReauthed = true }
            },
            onConfirmDelete = {
                deleteBusy = true
                viewModel.deleteAllUserData { res ->
                    deleteBusy = false
                    res.onSuccess {
                        if (uid.isNotBlank()) TotpKeystoreStorage.clearSecret(context, uid)
                        showDeleteAccount = false
                        onSignOut()
                    }
                }
            },
            onDismiss = { showDeleteAccount = false }
        )
    }
}

@Composable
private fun SettingsInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

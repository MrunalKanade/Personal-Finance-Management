package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.GroupAdd
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import com.example.R
import com.example.core.FinancialCalculators
import com.example.core.IndianFormatters
import com.example.core.ReportExporter
import com.example.core.ReportType
import com.example.core.SecurityValidators
import com.example.data.DocumentRecord
import com.example.data.FamilyMember
import com.example.data.ReminderRecord
import com.example.data.WealthConstants
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.VaultSectionHeader
import com.example.ui.components.WealthEmptyState
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.NegativeRedContainer
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.WealthUiState
import com.example.ui.viewmodel.WealthViewModel

@Composable
fun VaultAndToolsScreen(
    state: WealthUiState,
    viewModel: WealthViewModel,
    userEmail: String,
    userDisplayName: String,
    onSignOut: () -> Unit,
    onFeedback: (String) -> Unit,
    initialTab: Int = 0,
    onTabChanged: (Int) -> Unit = {},
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val recycleLabel = if (state.recycleBin.isNotEmpty()) "Recycle Bin (${state.recycleBin.size})" else "Recycle Bin"
    val tabs = listOf("Reminders", "Documents", "Reports", "Security & Family", recycleLabel)
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, tabs.lastIndex)
    }
    val context = LocalContext.current

    var showReminderForm by remember { mutableStateOf(false) }
    var editingReminder by remember { mutableStateOf<ReminderRecord?>(null) }
    var snoozingReminder by remember { mutableStateOf<ReminderRecord?>(null) }
    var showDocForm by remember { mutableStateOf(false) }
    var pickedDocInfo by remember { mutableStateOf<Triple<String, String, Long>?>(null) }
    var pickedDocUri by remember { mutableStateOf("") }
    var showFamilyForm by remember { mutableStateOf(false) }
    var showSavingsDialog by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    var pendingReport by remember { mutableStateOf<Pair<ReportType, Boolean>?>(null) } // Boolean: true = PDF, false = CSV

    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
            }
            var fileName = "financial_document"
            var fileSize = 0L
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                    if (sizeIdx >= 0) fileSize = cursor.getLong(sizeIdx)
                }
            }
            val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val validationErr = SecurityValidators.validateDocumentMetadata(fileName, mime, fileSize, uri.toString())
            if (validationErr != null) {
                onFeedback(validationErr)
            } else {
                pickedDocInfo = Triple(SecurityValidators.sanitizeFileName(fileName), mime, fileSize)
                pickedDocUri = uri.toString()
                showDocForm = true
            }
        }
    }

    val pdfExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        val req = pendingReport
        if (uri != null && req != null) {
            ReportExporter.writePdfReport(
                context, uri, req.first, userDisplayName.ifBlank { userEmail },
                state.properties, state.fixedDeposits, state.investments,
                state.transactions, state.liabilities, state.savingsBalance,
                sipPlans = state.sipPlans, otherAssets = state.otherAssets,
                sipInstallments = state.sipInstallments
            ).onSuccess { onFeedback("${req.first.title} PDF exported") }
                .onFailure { onFeedback("Export failed: ${it.localizedMessage}") }
        }
        pendingReport = null
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        val req = pendingReport
        if (uri != null && req != null) {
            ReportExporter.writeCsvReport(
                context, uri, req.first, userDisplayName.ifBlank { userEmail },
                state.properties, state.fixedDeposits, state.investments,
                state.transactions, state.liabilities, state.savingsBalance,
                sipPlans = state.sipPlans, otherAssets = state.otherAssets,
                sipInstallments = state.sipInstallments
            ).onSuccess { onFeedback("${req.first.title} CSV exported (Excel-compatible)") }
                .onFailure { onFeedback("Export failed: ${it.localizedMessage}") }
        }
        pendingReport = null
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            when (selectedTab) {
                0 -> FloatingActionButton(
                    onClick = { editingReminder = null; showReminderForm = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("reminder_add_fab")
                ) { Icon(Icons.Outlined.Add, contentDescription = "Add reminder") }

                1 -> FloatingActionButton(
                    onClick = {
                        openDocLauncher.launch(arrayOf("application/pdf", "image/*", "text/plain", "text/csv"))
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("document_add_fab")
                ) { Icon(Icons.Outlined.UploadFile, contentDescription = "Link document") }

                3 -> FloatingActionButton(
                    onClick = { showFamilyForm = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Icon(Icons.Outlined.GroupAdd, contentDescription = "Add family member") }
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            selectedTab = idx
                            onTabChanged(idx)
                        },
                        text = { Text(title, maxLines = 1) },
                        modifier = Modifier.testTag("vault_tab_$idx")
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 820.dp
                when (selectedTab) {
                    0 -> RemindersTab(
                        reminders = state.reminders,
                        hideBalances = state.hideBalances,
                        isWide = isWide,
                        onToggle = { r -> viewModel.toggleReminder(r.id, !r.completed) },
                        onAdd = { editingReminder = null; showReminderForm = true },
                        onEdit = { r -> editingReminder = r; showReminderForm = true },
                        onSnooze = { r -> snoozingReminder = r },
                        onSyncSchedules = { viewModel.syncScheduleReminders() },
                        onDelete = { r ->
                            deleteConfirm = Triple("Delete Reminder?", "Move \"${r.title}\" to Recycle Bin?") {
                                viewModel.deleteReminder(r.id)
                            }
                        }
                    )

                    1 -> DocumentsTab(
                        documents = state.documents,
                        isWide = isWide,
                        onPickDoc = {
                            openDocLauncher.launch(arrayOf("application/pdf", "image/*", "text/plain", "text/csv"))
                        },
                        onOpenDoc = { doc ->
                            if (doc.localUri.isBlank()) {
                                onFeedback("No local file attached to this record.")
                            } else {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(doc.localUri), doc.mimeType)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(intent)
                                } catch (_: Exception) {
                                    onFeedback("Could not open document on this device.")
                                }
                            }
                        },
                        onDelete = { doc ->
                            deleteConfirm = Triple("Remove Document?", "Delete metadata for \"${doc.title}\"? (Device file is untouched.)") {
                                viewModel.deleteDocument(doc.id, doc.title)
                            }
                        }
                    )

                    2 -> ReportsTab(
                        isWide = isWide,
                        onExportPdf = { type ->
                            pendingReport = type to true
                            pdfExportLauncher.launch("${type.fileSlug}_${IndianFormatters.todayIso()}.pdf")
                        },
                        onExportCsv = { type ->
                            pendingReport = type to false
                            csvExportLauncher.launch("${type.fileSlug}_${IndianFormatters.todayIso()}.csv")
                        }
                    )

                    3 -> SecurityAndFamilyTab(
                        state = state,
                        isWide = isWide,
                        userDisplayName = userDisplayName,
                        userEmail = userEmail,
                        onToggleHideBalances = viewModel::toggleHideBalances,
                        onEditSavings = { showSavingsDialog = true },
                        onToggleAiConsent = viewModel::setAiConsent,
                        onAddFamilyMember = { showFamilyForm = true },
                        onDeleteFamilyMember = { m ->
                            deleteConfirm = Triple("Remove Family Member?", "Move permission record for ${m.name} to Recycle Bin?") {
                                viewModel.deleteFamilyMember(m.id, m.name)
                            }
                        },
                        onSignOut = onSignOut,
                        onOpenSettings = onOpenSettings
                    )

                    4 -> RecycleBinTab(
                        items = state.recycleBin,
                        isWide = isWide,
                        onRestore = { item -> viewModel.restoreFromRecycleBin(item) },
                        onDeletePermanently = { item ->
                            deleteConfirm = Triple(
                                "Delete Permanently?",
                                "Permanently remove \"${item.title}\"? This cannot be undone."
                            ) {
                                viewModel.permanentlyDeleteFromRecycleBin(item)
                            }
                        },
                        onEmptyBin = {
                            deleteConfirm = Triple(
                                "Empty Recycle Bin?",
                                "Permanently delete all ${state.recycleBin.size} items in Recycle Bin? This cannot be undone."
                            ) {
                                viewModel.emptyRecycleBin()
                            }
                        }
                    )
                }
            }
        }
    }

    if (showReminderForm) {
        ReminderFormDialog(
            existing = editingReminder,
            onSave = { viewModel.saveReminder(it); showReminderForm = false; editingReminder = null },
            onDismiss = { showReminderForm = false; editingReminder = null }
        )
    }

    snoozingReminder?.let { rem ->
        ReminderSnoozeDialog(
            reminder = rem,
            onSnooze = { newDate ->
                viewModel.snoozeReminder(rem.id, newDate)
                snoozingReminder = null
            },
            onDismiss = { snoozingReminder = null }
        )
    }

    if (showDocForm && pickedDocInfo != null) {
        val (fileName, mime, size) = pickedDocInfo!!
        DocumentMetaDialog(
            fileName = fileName,
            mimeType = mime,
            fileSize = size,
            localUri = pickedDocUri,
            onSave = { viewModel.saveDocument(it); showDocForm = false; pickedDocInfo = null },
            onDismiss = { showDocForm = false; pickedDocInfo = null }
        )
    }

    if (showFamilyForm) {
        FamilyMemberDialog(
            onSave = { viewModel.saveFamilyMember(it); showFamilyForm = false },
            onDismiss = { showFamilyForm = false }
        )
    }

    if (showSavingsDialog) {
        SavingsBalanceDialog(
            currentBalance = state.savingsBalance,
            onSave = { viewModel.updateSavingsBalance(it); showSavingsDialog = false },
            onDismiss = { showSavingsDialog = false }
        )
    }

    deleteConfirm?.let { (t, m, action) ->
        ConfirmDeleteDialog(
            title = t,
            message = m,
            onConfirm = { action(); deleteConfirm = null },
            onDismiss = { deleteConfirm = null }
        )
    }
}

@Composable
private fun RemindersTab(
    reminders: List<ReminderRecord>,
    hideBalances: Boolean,
    isWide: Boolean,
    onToggle: (ReminderRecord) -> Unit,
    onAdd: () -> Unit,
    onEdit: (ReminderRecord) -> Unit,
    onSnooze: (ReminderRecord) -> Unit,
    onSyncSchedules: () -> Unit,
    onDelete: (ReminderRecord) -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    val sorted = reminders.sortedWith(compareBy<ReminderRecord> { it.completed }.thenBy { it.dueDate })

    val renderReminderCard: @Composable (ReminderRecord) -> Unit = { rem ->
        val days = IndianFormatters.daysFromToday(rem.dueDate)
        val overdue = !rem.completed && days != null && days < 0
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    IconButton(onClick = { onToggle(rem) }) {
                        Icon(
                            imageVector = if (rem.completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = if (rem.completed) "Mark incomplete" else "Mark completed",
                            tint = if (rem.completed) PositiveGreen else MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(rem.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${rem.category.replace('_', ' ')} • Due ${IndianFormatters.isoToDisplay(rem.dueDate)}" +
                                if (rem.recurringFreq != "NONE") " • ${rem.recurringFreq.lowercase()}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            StatusPill(
                                text = when {
                                    rem.completed -> "Completed"
                                    overdue -> "Overdue"
                                    days == 0L -> "Due Today"
                                    days != null -> "${days}d left"
                                    else -> "Scheduled"
                                },
                                backgroundColor = when {
                                    rem.completed -> PositiveGreenContainer
                                    overdue -> NegativeRedContainer
                                    else -> WarningAmberContainer
                                },
                                contentColor = when {
                                    rem.completed -> PositiveGreen
                                    overdue -> NegativeRed
                                    else -> WarningAmber
                                }
                            )
                            if (rem.sourceKey.isNotBlank()) {
                                StatusPill(
                                    text = "Auto-synced",
                                    backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            rem.amount?.let { amt ->
                                if (amt > 0) {
                                    StatusPill(
                                        text = IndianFormatters.formatCompactInr(amt, hideBalances),
                                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (!rem.completed) {
                        TextButton(onClick = { onSnooze(rem) }) {
                            Icon(Icons.Outlined.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Snooze")
                        }
                    }
                    IconButton(onClick = { onEdit(rem) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit reminder", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onDelete(rem) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete reminder", tint = NegativeRed, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VaultSectionHeader(
                title = "Reminders & Due Dates",
                subtitle = "Dismissing or snoozing a reminder never marks a payment as paid",
                actionLabel = "Sync Schedules",
                onAction = onSyncSchedules
            )
        }
        if (sorted.isEmpty()) {
            item {
                WealthEmptyState(
                    title = "No reminders scheduled",
                    description = "Tap Sync Schedules to pull dates from your SIPs, FDs, EMIs, and recurring bills — or add a custom reminder.",
                    actionLabel = "Create Reminder",
                    onAction = onAdd
                )
            }
        } else if (isWide) {
            items(sorted.chunked(2), key = { it.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { rem -> Box(modifier = Modifier.weight(1f)) { renderReminderCard(rem) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(sorted, key = { it.id }) { rem -> renderReminderCard(rem) }
        }
    }
}

@Composable
private fun DocumentsTab(
    documents: List<DocumentRecord>,
    isWide: Boolean,
    onPickDoc: () -> Unit,
    onOpenDoc: (DocumentRecord) -> Unit,
    onDelete: (DocumentRecord) -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    val sorted = documents.sortedByDescending { it.uploadDate }

    val renderDocCard: @Composable (DocumentRecord) -> Unit = { doc ->
        VaultCard {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Outlined.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(doc.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${doc.category.replace('_', ' ')} • ${doc.fileName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${IndianFormatters.formatFileSize(doc.fileSizeBytes)} • ${IndianFormatters.isoToDisplay(doc.uploadDate)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onOpenDoc(doc) }) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = "Open document")
                }
                IconButton(onClick = { onDelete(doc) }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove document", tint = NegativeRed)
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VaultCard(containerColor = MaterialTheme.colorScheme.secondaryContainer) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        stringResource(R.string.vault_storage_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
        if (sorted.isEmpty()) {
            item {
                WealthEmptyState(
                    title = "Document Vault is empty",
                    description = "Catalog sale deeds, FD receipts, insurance policies, bank statements, and tax receipts using Android's zero-permission file picker.",
                    actionLabel = "Select Document",
                    onAction = onPickDoc
                )
            }
        } else if (isWide) {
            items(sorted.chunked(2), key = { it.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { doc -> Box(modifier = Modifier.weight(1f)) { renderDocCard(doc) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(sorted, key = { it.id }) { doc -> renderDocCard(doc) }
        }
    }
}

@Composable
private fun ReportsTab(
    isWide: Boolean,
    onExportPdf: (ReportType) -> Unit,
    onExportCsv: (ReportType) -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    val renderReportCard: @Composable (ReportType) -> Unit = { report ->
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Outlined.Download, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(report.title, style = MaterialTheme.typography.titleSmall)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onExportPdf(report) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.PictureAsPdf, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("PDF")
                    }
                    OutlinedButton(
                        onClick = { onExportCsv(report) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Outlined.TableChart, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Excel CSV")
                    }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(horizontal = hPad, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            VaultSectionHeader(
                title = "Downloadable Financial Reports",
                subtitle = "Generated directly from your live account records as PDF or Excel-compatible CSV"
            )
        }
        if (isWide) {
            items(ReportType.entries.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { report -> Box(modifier = Modifier.weight(1f)) { renderReportCard(report) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(ReportType.entries) { report -> renderReportCard(report) }
        }
    }
}

@Composable
private fun SecurityAndFamilyTab(
    state: WealthUiState,
    isWide: Boolean,
    userDisplayName: String,
    userEmail: String,
    onToggleHideBalances: () -> Unit,
    onEditSavings: () -> Unit,
    onToggleAiConsent: (Boolean) -> Unit,
    onAddFamilyMember: () -> Unit,
    onDeleteFamilyMember: (FamilyMember) -> Unit,
    onSignOut: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    val recentLogs = state.auditLogs.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(10)

    val accountCard: @Composable () -> Unit = {
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(userDisplayName.ifBlank { "WealthVault Account" }, style = MaterialTheme.typography.titleMedium)
                Text(userEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Mask sensitive balances", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.hideBalances, onCheckedChange = { onToggleHideBalances() })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Allow AI Financial Assistant", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = state.aiConsentAccepted, onCheckedChange = onToggleAiConsent)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onEditSavings, modifier = Modifier.weight(1f)) {
                        Text("Edit Savings")
                    }
                    Button(
                        onClick = onSignOut,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.weight(1f).testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.fillMaxWidth().testTag("vault_open_settings_btn")
                ) {
                    Text("Open Full Settings & 2FA")
                }
            }
        }
    }

    val familySectionCard: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VaultSectionHeader(
                title = "Family Wealth Access (Future-Ready)",
                subtitle = "Prepare permission flags; no account sees your data without explicit future sharing",
                actionLabel = "Add",
                onAction = onAddFamilyMember
            )
            if (state.familyMembers.isEmpty()) {
                VaultCard {
                    Text(
                        "No family profiles configured yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                state.familyMembers.forEach { m ->
                    VaultCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${m.name} (${m.relationship})", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    buildList {
                                        if (m.canViewAssets) add("Assets")
                                        if (m.canViewLiabilities) add("Loans")
                                        if (m.canViewDocuments) add("Docs")
                                    }.ifEmpty { listOf("No access") }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                text = m.status,
                                backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(onClick = { onDeleteFamilyMember(m) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove family member", tint = NegativeRed)
                            }
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (isWide) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Box(modifier = Modifier.weight(1f)) { accountCard() }
                    Box(modifier = Modifier.weight(1f)) { familySectionCard() }
                }
            }
        } else {
            item { accountCard() }
            item { familySectionCard() }
        }

        item {
            VaultSectionHeader(
                title = "Security Audit Log",
                subtitle = "Immutable activity history (${state.auditLogs.size} events)"
            )
        }
        if (isWide) {
            items(recentLogs.chunked(2), key = { it.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { log ->
                        Box(modifier = Modifier.weight(1f)) {
                            VaultCard {
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(log.entitySummary, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${log.action} • ${log.entityType}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(recentLogs, key = { it.id }) { log ->
                VaultCard {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(log.entitySummary, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${log.action} • ${log.entityType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReminderFormDialog(
    existing: ReminderRecord? = null,
    onSave: (ReminderRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "CUSTOM") }
    var dueDate by remember { mutableStateOf(existing?.dueDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var advanceDays by remember { mutableStateOf((existing?.advanceDays ?: 7L).toString()) }
    var freq by remember { mutableStateOf(existing?.recurringFreq ?: "NONE") }
    var amount by remember { mutableStateOf(existing?.amount?.takeIf { it > 0.0 }?.toLong()?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "New Reminder" else "Edit Reminder") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth())
                DropdownSelector("Category", WealthConstants.reminderCategories, category, { category = it })
                DatePickerField("Due Date", dueDate, { dueDate = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = advanceDays, onValueChange = { advanceDays = it },
                        label = { Text("Notify Days Before") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector("Repeat", WealthConstants.recurringFreqs, freq, { freq = it }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("Amount ₹ (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) error = "Title is required."
                else onSave(
                    ReminderRecord(
                        id = existing?.id.orEmpty(),
                        title = title.trim(),
                        category = category,
                        dueDate = dueDate,
                        advanceDays = (advanceDays.trim().toLongOrNull() ?: 7L).coerceIn(0L, 365L),
                        recurringFreq = freq,
                        amount = amount.trim().toDoubleOrNull(),
                        completed = existing?.completed ?: false,
                        sourceKey = existing?.sourceKey.orEmpty(),
                        notes = notes.trim()
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun ReminderSnoozeDialog(
    reminder: ReminderRecord,
    onSnooze: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val base = remember(reminder.dueDate) {
        val today = IndianFormatters.todayIso()
        if (reminder.dueDate >= today) reminder.dueDate else today
    }
    var customDate by remember { mutableStateOf(FinancialCalculators.addDaysToIso(base, 1)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Snooze Reminder") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Snoozing \"${reminder.title}\" changes only the reminder due date. It does not mark any payment as paid.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onSnooze(FinancialCalculators.addDaysToIso(base, 1)) }, modifier = Modifier.weight(1f)) {
                        Text("+1 Day")
                    }
                    OutlinedButton(onClick = { onSnooze(FinancialCalculators.addDaysToIso(base, 7)) }, modifier = Modifier.weight(1f)) {
                        Text("+7 Days")
                    }
                }
                DatePickerField("Or Pick Custom Date", customDate, { customDate = it })
            }
        },
        confirmButton = {
            TextButton(onClick = { onSnooze(customDate) }) { Text("Set Date") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun DocumentMetaDialog(
    fileName: String,
    mimeType: String,
    fileSize: Long,
    localUri: String,
    onSave: (DocumentRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(fileName.substringBeforeLast('.').take(100)) }
    var category by remember { mutableStateOf("OTHER") }
    var linkedType by remember { mutableStateOf("NONE") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Catalog Document") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "File: $fileName (${IndianFormatters.formatFileSize(fileSize)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Document Title *") }, modifier = Modifier.fillMaxWidth())
                DropdownSelector("Category", WealthConstants.docCategories, category, { category = it })
                DropdownSelector("Link To", WealthConstants.docLinkedTypes, linkedType, { linkedType = it })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) error = "Document title is required."
                else onSave(
                    DocumentRecord(
                        title = title.trim(),
                        category = category,
                        linkedType = linkedType,
                        fileName = fileName,
                        mimeType = mimeType,
                        fileSizeBytes = fileSize,
                        localUri = localUri,
                        uploadDate = IndianFormatters.todayIso(),
                        description = description.trim()
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun FamilyMemberDialog(
    onSave: (FamilyMember) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var relationship by remember { mutableStateOf("Spouse") }
    var email by remember { mutableStateOf("") }
    var canAssets by remember { mutableStateOf(false) }
    var canLoans by remember { mutableStateOf(false) }
    var canDocs by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Family Profile") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = relationship, onValueChange = { relationship = it }, label = { Text("Relationship *") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email (Optional)") }, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canAssets, { canAssets = it }); Text("Can view assets") }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canLoans, { canLoans = it }); Text("Can view liabilities") }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(canDocs, { canDocs = it }); Text("Can view documents") }
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isBlank() || relationship.isBlank()) error = "Name and relationship required."
                else onSave(
                    FamilyMember(
                        name = name.trim(),
                        relationship = relationship.trim(),
                        email = email.trim(),
                        canViewAssets = canAssets,
                        canViewLiabilities = canLoans,
                        canViewDocuments = canDocs,
                        status = "PENDING"
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

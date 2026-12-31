package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.FinancialCalculators
import com.example.core.IndianFormatters
import com.example.data.CashTransaction
import com.example.data.FixedDeposit
import com.example.data.OtherAssetRecord
import com.example.data.PropertyRecord
import com.example.data.SipAmountChange
import com.example.data.SipInstallment
import com.example.data.SipPlan
import com.example.data.SipStatusChange
import com.example.data.WealthConstants
import com.example.ui.components.DatePickerField
import com.example.ui.components.DropdownSelector
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.Navy900
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.NegativeRedContainer
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
fun PortfolioTxnFormDialog(
    txnType: String,
    existing: CashTransaction?,
    onSave: (CashTransaction) -> Unit,
    onDismiss: () -> Unit
) {
    val isIncome = txnType == "INCOME"
    val categories = if (isIncome) WealthConstants.incomeCategories else WealthConstants.expenseCategories
    var category by remember { mutableStateOf(existing?.category?.takeIf { it in categories } ?: categories.first()) }
    var amount by remember { mutableStateOf(existing?.amount?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var txnDate by remember { mutableStateOf(existing?.txnDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var paymentMethod by remember { mutableStateOf(existing?.paymentMethod?.ifBlank { "UPI" } ?: "UPI") }
    var status by remember { mutableStateOf(existing?.status?.ifBlank { "ACTUAL" } ?: "ACTUAL") }
    var recurring by remember { mutableStateOf(existing?.recurring ?: false) }
    var recurringFreq by remember { mutableStateOf(existing?.recurringFreq?.takeIf { it != "NONE" } ?: "MONTHLY") }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                when {
                    existing != null && isIncome -> "Edit Income"
                    existing != null -> "Edit Expense"
                    isIncome -> "Add Income"
                    else -> "Add Expense"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DropdownSelector("Category", categories, category, { category = it }, formatOption = { it })
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("portfolio_txn_amount_input")
                )
                DatePickerField("Date", txnDate, { txnDate = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Status",
                        options = WealthConstants.txnStatuses,
                        selected = status,
                        onSelected = { status = it },
                        formatOption = { if (it == "ACTUAL") "Actual (Confirmed)" else "Expected (Planned)" },
                        modifier = Modifier.weight(1f)
                    )
                    DropdownSelector(
                        label = "Method",
                        options = WealthConstants.paymentMethods,
                        selected = paymentMethod,
                        onSelected = { paymentMethod = it },
                        formatOption = { it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Recurring", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Syncs reminders automatically when enabled",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = recurring, onCheckedChange = { recurring = it })
                }
                if (recurring) {
                    DropdownSelector(
                        label = "Frequency",
                        options = listOf("MONTHLY", "QUARTERLY", "HALF_YEARLY", "YEARLY"),
                        selected = recurringFreq,
                        onSelected = { recurringFreq = it }
                    )
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description / Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amt = amount.trim().toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        error = "Enter a valid positive amount."
                    } else {
                        onSave(
                            CashTransaction(
                                id = existing?.id.orEmpty(),
                                txnType = txnType,
                                category = category,
                                amount = amt,
                                txnDate = txnDate,
                                paymentMethod = paymentMethod,
                                description = description.trim(),
                                recurring = recurring,
                                recurringFreq = if (recurring) recurringFreq else "NONE",
                                status = status,
                                linkedType = existing?.linkedType ?: "NONE",
                                linkedId = existing?.linkedId.orEmpty()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("portfolio_txn_save_btn")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SipPlanFormDialog(
    existing: SipPlan?,
    onSave: (SipPlan) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var fundName by remember { mutableStateOf(existing?.fundName.orEmpty()) }
    var provider by remember { mutableStateOf(existing?.provider.orEmpty()) }
    var schemeCategory by remember { mutableStateOf(existing?.schemeCategory.orEmpty()) }
    var folioNumber by remember { mutableStateOf(existing?.folioNumber.orEmpty()) }
    var monthlyAmount by remember { mutableStateOf(existing?.monthlyAmount?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var startDate by remember { mutableStateOf(existing?.startDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var installmentDay by remember { mutableStateOf((existing?.installmentDay ?: 10L).toString()) }
    var frequency by remember { mutableStateOf(existing?.frequency ?: "MONTHLY") }
    var endDate by remember { mutableStateOf(existing?.endDate.orEmpty()) }
    var totalInstallments by remember { mutableStateOf(existing?.totalInstallments?.takeIf { it > 0L }?.toString().orEmpty()) }
    var currentValue by remember { mutableStateOf(existing?.currentValue?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var valuationDate by remember { mutableStateOf(existing?.valuationDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var status by remember { mutableStateOf(existing?.status ?: "ACTIVE") }
    var nominee by remember { mutableStateOf(existing?.nominee.orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Create SIP Plan" else "Edit SIP Plan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Installments are auto-scheduled from Start Date and never auto-marked Paid without your confirmation.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("SIP Name *") },
                    placeholder = { Text("e.g., Nifty 50 Index SIP") },
                    modifier = Modifier.fillMaxWidth().testTag("sip_name_input")
                )
                OutlinedTextField(
                    value = fundName,
                    onValueChange = { fundName = it },
                    label = { Text("Mutual Fund / Scheme Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = provider,
                        onValueChange = { provider = it },
                        label = { Text("AMC / Fund House") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = schemeCategory,
                        onValueChange = { schemeCategory = it },
                        label = { Text("Scheme Category") },
                        placeholder = { Text("e.g., Flexi Cap") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = folioNumber,
                        onValueChange = { folioNumber = it },
                        label = { Text("Folio No. (Opt.)") },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = nominee,
                        onValueChange = { nominee = it },
                        label = { Text("Nominee (Opt.)") },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = monthlyAmount,
                        onValueChange = { monthlyAmount = it },
                        label = { Text("SIP Amount ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f).testTag("sip_amount_input")
                    )
                    OutlinedTextField(
                        value = installmentDay,
                        onValueChange = { installmentDay = it },
                        label = { Text("Due Day (1–31)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DropdownSelector(
                        label = "Frequency",
                        options = WealthConstants.sipFrequencies,
                        selected = frequency,
                        onSelected = { frequency = it },
                        modifier = Modifier.weight(1f)
                    )
                    val statusOptions = remember(existing?.status) {
                        val base = WealthConstants.sipPlanStatuses
                        if (existing != null && existing.status.isNotBlank() && existing.status !in base) {
                            base + existing.status
                        } else base
                    }
                    DropdownSelector(
                        label = "Plan Status",
                        options = statusOptions,
                        selected = status,
                        onSelected = { status = it },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DatePickerField("Start Date", startDate, { startDate = it }, modifier = Modifier.weight(1f))
                    DatePickerField("End Date (Opt.)", endDate, { endDate = it }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = totalInstallments,
                    onValueChange = { totalInstallments = it },
                    label = { Text("Total Installments (0 = Ongoing)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = currentValue,
                        onValueChange = { currentValue = it },
                        label = { Text("Market Value ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    DatePickerField("Valuation Date", valuationDate, { valuationDate = it }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amt = monthlyAmount.trim().toDoubleOrNull()
                    val day = installmentDay.trim().toLongOrNull() ?: 10L
                    val totalInst = totalInstallments.trim().toLongOrNull() ?: 0L
                    if (name.isBlank() || amt == null || amt <= 0.0) {
                        error = "Enter SIP name and a positive installment amount."
                    } else if (day !in 1L..31L) {
                        error = "Installment day must be between 1 and 31."
                    } else if (totalInst < 0L || totalInst > 1200L) {
                        error = "Total installments must be between 0 and 1200."
                    } else {
                        onSave(
                            SipPlan(
                                id = existing?.id.orEmpty(),
                                name = name.trim(),
                                fundName = fundName.trim(),
                                provider = provider.trim(),
                                monthlyAmount = amt,
                                startMonth = startDate.take(7),
                                startDate = startDate,
                                installmentDay = day,
                                frequency = frequency,
                                endDate = endDate,
                                currentValue = currentValue.trim().toDoubleOrNull() ?: existing?.currentValue ?: 0.0,
                                valuationDate = valuationDate,
                                status = status,
                                schemeCategory = schemeCategory.trim(),
                                folioNumber = folioNumber.trim(),
                                totalInstallments = totalInst,
                                nominee = nominee.trim(),
                                cancelDate = existing?.cancelDate.orEmpty(),
                                cancelReason = existing?.cancelReason.orEmpty(),
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("sip_save_btn")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SipAmountChangeDialog(
    plan: SipPlan,
    onSubmit: (Double, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val upcomingMonths = remember {
        val start = IndianFormatters.currentMonthKey()
        (0..18).map { FinancialCalculators.addMonthsToKey(start, it) }
    }
    var newAmount by remember { mutableStateOf(plan.monthlyAmount.toLong().toString()) }
    var effectiveMonth by remember { mutableStateOf(upcomingMonths.getOrElse(1) { upcomingMonths.first() }) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Change SIP Amount") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${plan.name} currently invests ${IndianFormatters.formatInr(plan.monthlyAmount)} per cycle. All paid and historical installments remain unchanged; only unpaid installments from the effective month onward will update.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = newAmount,
                    onValueChange = { newAmount = it },
                    label = { Text("New Installment Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("sip_new_amount_input")
                )
                DropdownSelector(
                    label = "Effective Month",
                    options = upcomingMonths,
                    selected = effectiveMonth,
                    onSelected = { effectiveMonth = it },
                    formatOption = { "${IndianFormatters.monthKeyToLabel(it)} ($it)" }
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reason / Note") },
                    placeholder = { Text("e.g., Annual step-up") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val amt = newAmount.trim().toDoubleOrNull()
                    if (amt == null || amt <= 0.0) error = "Enter a positive amount."
                    else onSubmit(amt, effectiveMonth, note.trim())
                },
                modifier = Modifier.testTag("sip_amount_change_confirm")
            ) { Text("Apply Change") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SipDetailAndScheduleDialog(
    plan: SipPlan,
    summary: FinancialCalculators.SipSummary,
    installments: List<SipInstallment>,
    changes: List<SipAmountChange>,
    statusHistory: List<SipStatusChange>,
    hideBalances: Boolean,
    onChangeAmount: () -> Unit,
    onEditValuation: () -> Unit,
    onEditPlan: () -> Unit,
    onDeletePlan: () -> Unit,
    onRequestStatusChange: (String) -> Unit,
    onConfirmPaidInstallment: (SipInstallment) -> Unit,
    onUpdateInstallment: (SipInstallment, String) -> Unit,
    onDismiss: () -> Unit
) {
    val myRows = remember(installments, plan.id) {
        installments.filter { it.sipId == plan.id }.sortedBy { it.dueDate }
    }
    val myChanges = remember(changes, plan.id) {
        changes.filter { it.sipId == plan.id }.sortedByDescending { it.effectiveMonth }
    }
    val myStatusHistory = remember(statusHistory, plan.id) {
        statusHistory.filter { it.sipId == plan.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(plan.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    listOf(plan.frequency, "Day ${plan.installmentDay}", plan.status, plan.schemeCategory)
                        .filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    VaultCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Actual Invested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(IndianFormatters.formatInr(summary.actualInvested, hideBalances), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Current Value (Est.)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(IndianFormatters.formatInr(summary.currentValue, hideBalances), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Profit / Loss", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${IndianFormatters.formatInr(summary.profitLoss, hideBalances)} (${IndianFormatters.formatPercent(summary.returnPct, true)})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    color = if (summary.profitLoss >= 0) PositiveGreen else NegativeRed
                                )
                            }
                            summary.xirrPct?.let { x ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("XIRR (Est.)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(IndianFormatters.formatPercent(x, true), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                                }
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Installments", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    "${summary.paidCount} paid • ${summary.pendingCount} pending • ${summary.missedCount} missed",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Next Due", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    summary.nextInstallmentDate?.let { IndianFormatters.isoToDisplay(it) } ?: "—",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (plan.folioNumber.isNotBlank() || plan.nominee.isNotBlank()) {
                                HorizontalDivider()
                                if (plan.folioNumber.isNotBlank()) {
                                    Text("Folio: ${IndianFormatters.maskReference(plan.folioNumber)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (plan.nominee.isNotBlank()) {
                                    Text("Nominee: ${plan.nominee}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (plan.status == "CANCELLED" && (plan.cancelDate.isNotBlank() || plan.cancelReason.isNotBlank())) {
                                Text(
                                    "Cancelled ${IndianFormatters.isoToDisplay(plan.cancelDate)}" +
                                        if (plan.cancelReason.isNotBlank()) " — ${plan.cancelReason}" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NegativeRed
                                )
                            }
                        }
                    }
                }

                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onEditPlan, modifier = Modifier.weight(1f)) {
                            Text("Edit", maxLines = 1)
                        }
                        OutlinedButton(onClick = onChangeAmount, modifier = Modifier.weight(1f)) {
                            Text("Change ₹", maxLines = 1)
                        }
                        OutlinedButton(onClick = onEditValuation, modifier = Modifier.weight(1f)) {
                            Text("Valuate", maxLines = 1)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (plan.status == "ACTIVE" || plan.status == "DUE" || plan.status == "UPCOMING") {
                            OutlinedButton(onClick = { onRequestStatusChange("PAUSED") }, modifier = Modifier.weight(1f)) {
                                Text("Pause")
                            }
                        } else if (plan.status == "PAUSED") {
                            Button(onClick = { onRequestStatusChange("ACTIVE") }, modifier = Modifier.weight(1f)) {
                                Text("Resume")
                            }
                        }
                        if (plan.status != "CANCELLED") {
                            OutlinedButton(
                                onClick = { onRequestStatusChange("CANCELLED") },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningAmber),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Cancel Plan", maxLines = 1)
                            }
                        }
                        OutlinedButton(
                            onClick = onDeletePlan,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NegativeRed),
                            modifier = Modifier.weight(1f).testTag("sip_detail_delete_btn")
                        ) {
                            Text("Delete", maxLines = 1)
                        }
                    }
                }

                if (myStatusHistory.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Text("Status History (Immutable)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(myStatusHistory, key = { "st_${it.id}" }) { sh ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${sh.previousStatus.ifBlank { "NEW" }} → ${sh.newStatus}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                if (sh.reason.isNotBlank()) {
                                    Text(sh.reason, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                IndianFormatters.isoToDisplay(sh.effectiveDate),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (myChanges.isNotEmpty()) {
                    item {
                        HorizontalDivider()
                        Text("Amount Change History", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                    }
                    items(myChanges, key = { "chg_${it.id}" }) { chg ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "${IndianFormatters.formatInr(chg.previousAmount, hideBalances)} → ${IndianFormatters.formatInr(chg.newAmount, hideBalances)}",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                                )
                                if (chg.note.isNotBlank()) {
                                    Text(chg.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text("Eff. ${chg.effectiveMonth}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                item {
                    HorizontalDivider()
                    Text(
                        "Installment Schedule (${myRows.size})",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Text(
                        "Confirm Paid only after the debit succeeds.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (myRows.isEmpty()) {
                    item {
                        Text(
                            "No scheduled installments yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(myRows, key = { it.id }) { row ->
                        val (bg, fg) = sipStatusColors(row.status)
                        val displayAmt = row.actualAmountPaid ?: row.amount
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            (if (row.installmentNumber > 0) "#${row.installmentNumber} • " else "") +
                                                IndianFormatters.isoToDisplay(row.dueDate),
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            IndianFormatters.formatInr(displayAmt, hideBalances) +
                                                (if (row.paidDate.isNotBlank()) " • Paid ${IndianFormatters.isoToDisplay(row.paidDate)}" else "") +
                                                (if (row.txnRef.isNotBlank()) " • Ref: ${IndianFormatters.maskReference(row.txnRef)}" else ""),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (row.note.isNotBlank()) {
                                            Text(row.note, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    StatusPill(row.status, bg, fg)
                                }
                                if (row.status == "SCHEDULED" || row.status == "UPCOMING" || row.status == "DUE" || row.status == "MISSED") {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        TextButton(onClick = { onConfirmPaidInstallment(row) }) {
                                            Text("Confirm Paid", color = PositiveGreen)
                                        }
                                        TextButton(onClick = { onUpdateInstallment(row, "SKIPPED") }) {
                                            Text("Skip")
                                        }
                                        if (row.status != "MISSED") {
                                            TextButton(onClick = { onUpdateInstallment(row, "MISSED") }) {
                                                Text("Missed", color = NegativeRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun MarketValuationDialog(
    title: String,
    currentValue: Double,
    existingDate: String,
    onSave: (Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    var valueText by remember { mutableStateOf(if (currentValue > 0) currentValue.toLong().toString() else "") }
    var valDate by remember { mutableStateOf(existingDate.ifBlank { IndianFormatters.todayIso() }) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Enter the latest manually checked market value and valuation date.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it },
                    label = { Text("Current Estimated Value (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField("Valuation Date", valDate, { valDate = it })
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val v = valueText.trim().toDoubleOrNull()
                if (v == null || v < 0.0) error = "Enter a valid non-negative value."
                else onSave(v, valDate)
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun FdClosureDialog(
    fd: FixedDeposit,
    onClose: (String, String, Double, String) -> Unit,
    onDismiss: () -> Unit
) {
    val est = remember(fd) {
        FinancialCalculators.calculateFdEstimate(
            fd.principal, fd.interestRate, fd.startDate, fd.maturityDate,
            fd.fdType, fd.compoundingFreq, fd.payoutFreq, fd.confirmedMaturity
        ).maturityAmount
    }
    var closureType by remember { mutableStateOf("MATURED") }
    var closureDate by remember { mutableStateOf(IndianFormatters.todayIso()) }
    var actualAmount by remember { mutableStateOf(est.toLong().toString()) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Close FD • ${fd.bankName}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelector(
                    label = "Closure Type",
                    options = listOf("MATURED", "PREMATURE"),
                    selected = closureType,
                    onSelected = { closureType = it },
                    formatOption = { if (it == "PREMATURE") "Premature Closure" else "Matured Payout" }
                )
                DatePickerField("Closure Date", closureDate, { closureDate = it })
                OutlinedTextField(
                    value = actualAmount,
                    onValueChange = { actualAmount = it },
                    label = { Text("Actual Received Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (e.g., penalty / TDS)") },
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = actualAmount.trim().toDoubleOrNull()
                if (amt == null || amt < 0.0) error = "Enter a valid non-negative amount."
                else onClose(closureType, closureDate, amt, note)
            }) { Text("Confirm Close") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun PropertyExpenseDialog(
    property: PropertyRecord,
    onSave: (String, Double, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val cats = listOf("Property Maintenance", "Taxes", "Insurance", "Electricity & Water", "Bills", "Other Expenses")
    var category by remember { mutableStateOf(cats.first()) }
    var amount by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(IndianFormatters.todayIso()) }
    var paymentMethod by remember { mutableStateOf("Bank Transfer") }
    var description by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Expense • ${property.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DropdownSelector("Expense Category", cats, category, { category = it }, formatOption = { it })
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it },
                    label = { Text("Amount (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                DatePickerField("Expense Date", dateIso, { dateIso = it })
                DropdownSelector("Payment Method", WealthConstants.paymentMethods, paymentMethod, { paymentMethod = it }, formatOption = { it })
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val amt = amount.trim().toDoubleOrNull()
                if (amt == null || amt <= 0.0) error = "Enter a valid positive amount."
                else onSave(category, amt, dateIso, paymentMethod, description)
            }) { Text("Save Expense") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun OtherAssetFormDialog(
    existing: OtherAssetRecord?,
    onSave: (OtherAssetRecord) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember { mutableStateOf(existing?.category ?: "VEHICLE") }
    var purchaseDate by remember { mutableStateOf(existing?.purchaseDate?.ifBlank { IndianFormatters.todayIso() } ?: IndianFormatters.todayIso()) }
    var purchaseValue by remember { mutableStateOf(existing?.purchaseValue?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var currentValue by remember { mutableStateOf(existing?.currentValue?.takeIf { it > 0 }?.toLong()?.toString().orEmpty()) }
    var notes by remember { mutableStateOf(existing?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Other Asset" else "Edit Asset") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Asset Name *") },
                    modifier = Modifier.fillMaxWidth().testTag("other_asset_name_input")
                )
                DropdownSelector("Category", WealthConstants.otherAssetCategories, category, { category = it })
                DatePickerField("Purchase / Acquired Date", purchaseDate, { purchaseDate = it })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = purchaseValue,
                        onValueChange = { purchaseValue = it },
                        label = { Text("Cost ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = currentValue,
                        onValueChange = { currentValue = it },
                        label = { Text("Current ₹ *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, modifier = Modifier.fillMaxWidth())
                if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val cur = currentValue.trim().toDoubleOrNull()
                    if (name.isBlank() || cur == null || cur < 0.0) {
                        error = "Enter asset name and a valid current value."
                    } else {
                        onSave(
                            OtherAssetRecord(
                                id = existing?.id.orEmpty(),
                                name = name.trim(),
                                category = category,
                                purchaseDate = purchaseDate,
                                purchaseValue = purchaseValue.trim().toDoubleOrNull() ?: 0.0,
                                currentValue = cur,
                                notes = notes.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("other_asset_save_btn")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

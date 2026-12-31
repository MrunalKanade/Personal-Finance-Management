package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.IndianFormatters
import com.example.data.SipInstallment
import com.example.data.SipPlan
import com.example.ui.components.AllocationDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.DatePickerField
import com.example.ui.components.MetricTile
import com.example.ui.components.VaultCard
import com.example.ui.components.VaultSectionHeader
import com.example.ui.components.defaultChartPalette
import com.example.ui.theme.ChartBlue
import com.example.ui.theme.ChartGold
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.IceBlue
import com.example.ui.theme.Navy900
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.NegativeRedContainer
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.WealthUiState

@Composable
fun sipStatusColors(status: String): Pair<Color, Color> = when (status) {
    "ACTIVE", "PAID", "COMPLETED" -> PositiveGreenContainer to PositiveGreen
    "DUE", "PAUSED" -> WarningAmberContainer to WarningAmber
    "MISSED", "CANCELLED" -> NegativeRedContainer to NegativeRed
    "UPCOMING", "SCHEDULED" -> IceBlue to Navy900
    else -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun SipDashboardHeader(
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean
) {
    val activeCount = state.sipPlans.count { it.status == "ACTIVE" || it.status == "DUE" }
    val upcomingCount = state.sipPlans.count { it.status == "UPCOMING" }
    val pausedCount = state.sipPlans.count { it.status == "PAUSED" }
    val cancelledCount = state.sipPlans.count { it.status == "CANCELLED" }

    val statusSlices = remember(
        state.totalSipPaidCount,
        state.totalSipPendingCount,
        state.totalSipMissedCount,
        state.totalSipSkippedCount
    ) {
        buildList {
            if (state.totalSipPaidCount > 0) add(ChartSlice("Paid", state.totalSipPaidCount.toDouble(), PositiveGreen))
            if (state.totalSipPendingCount > 0) add(ChartSlice("Upcoming/Due", state.totalSipPendingCount.toDouble(), ChartBlue))
            if (state.totalSipMissedCount > 0) add(ChartSlice("Missed", state.totalSipMissedCount.toDouble(), NegativeRed))
            if (state.totalSipSkippedCount > 0) add(ChartSlice("Skipped", state.totalSipSkippedCount.toDouble(), ChartGold))
        }
    }

    val amcSlices = remember(state.activeSipPlans) {
        state.activeSipPlans
            .groupBy { it.provider.trim().ifBlank { it.name.take(18) } }
            .mapValues { entry -> entry.value.sumOf { it.currentValue } }
            .entries
            .filter { it.value > 0.0 }
            .sortedByDescending { it.value }
            .mapIndexed { idx, e ->
                ChartSlice(e.key, e.value, defaultChartPalette[idx % defaultChartPalette.size])
            }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isWide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    label = "Current SIP Value",
                    value = IndianFormatters.formatCompactInr(state.totalSipCurrentValue, hide),
                    sublabel = "Actual invested: ${IndianFormatters.formatCompactInr(state.totalSipInvested, hide)}",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "SIP Profit / Loss",
                    value = IndianFormatters.formatCompactInr(state.totalSipProfitLoss, hide),
                    sublabel = IndianFormatters.formatPercent(state.totalSipReturnPct, true),
                    valueColor = if (state.totalSipProfitLoss >= 0) PositiveGreen else NegativeRed,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Monthly Commitment",
                    value = IndianFormatters.formatCompactInr(state.monthlySipCommitment, hide),
                    sublabel = "$activeCount active • $upcomingCount upcoming",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Next Due Date",
                    value = state.nextSipDueDate?.let { IndianFormatters.isoToDisplay(it) } ?: "—",
                    sublabel = "${state.totalSipPaidCount} paid • ${state.totalSipMissedCount} missed",
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Current SIP Value",
                    value = IndianFormatters.formatCompactInr(state.totalSipCurrentValue, hide),
                    sublabel = "Invested: ${IndianFormatters.formatCompactInr(state.totalSipInvested, hide)}",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "SIP Profit / Loss",
                    value = IndianFormatters.formatCompactInr(state.totalSipProfitLoss, hide),
                    sublabel = IndianFormatters.formatPercent(state.totalSipReturnPct, true),
                    valueColor = if (state.totalSipProfitLoss >= 0) PositiveGreen else NegativeRed,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile(
                    label = "Monthly Commitment",
                    value = IndianFormatters.formatCompactInr(state.monthlySipCommitment, hide),
                    sublabel = "This mo. paid: ${IndianFormatters.formatCompactInr(state.actualSipThisMonth, hide)}",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Next Installment",
                    value = state.nextSipDueDate?.let { IndianFormatters.isoToDisplay(it) } ?: "—",
                    sublabel = "$activeCount act • $pausedCount psd • $cancelledCount cxl",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.sipPlans.isNotEmpty()) {
            VaultCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultSectionHeader(
                        title = "Installment Status Summary",
                        subtitle = "Paid installments count toward Actual Invested; upcoming installments are never auto-marked Paid"
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MetricTile(
                            label = "Paid",
                            value = "${state.totalSipPaidCount}",
                            valueColor = PositiveGreen,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Pending",
                            value = "${state.totalSipPendingCount}",
                            valueColor = ChartBlue,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Missed",
                            value = "${state.totalSipMissedCount}",
                            valueColor = if (state.totalSipMissedCount > 0) NegativeRed else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            label = "Skipped",
                            value = "${state.totalSipSkippedCount}",
                            valueColor = ChartTeal,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (statusSlices.isNotEmpty() || amcSlices.isNotEmpty()) {
            if (isWide) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (statusSlices.isNotEmpty()) {
                        VaultCard(modifier = Modifier.weight(1f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Installment Breakdown", style = MaterialTheme.typography.titleSmall)
                                AllocationDonutChart(slices = statusSlices, hideBalances = false, centerTitle = "Cycles")
                            }
                        }
                    }
                    if (amcSlices.isNotEmpty()) {
                        VaultCard(modifier = Modifier.weight(1f)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("SIP Value by AMC / Platform", style = MaterialTheme.typography.titleSmall)
                                AllocationDonutChart(slices = amcSlices, hideBalances = hide, centerTitle = "SIP Value")
                            }
                        }
                    }
                }
            } else if (amcSlices.isNotEmpty()) {
                VaultCard {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("SIP Value by AMC / Platform", style = MaterialTheme.typography.titleSmall)
                        AllocationDonutChart(slices = amcSlices, hideBalances = hide, centerTitle = "SIP Value")
                    }
                }
            }
        }
    }
}

@Composable
fun SipInstallmentConfirmDialog(
    installment: SipInstallment,
    onConfirm: (paidDate: String, actualAmountPaid: Double?, txnRef: String, note: String) -> Unit,
    onDismiss: () -> Unit
) {
    var paidDate by remember { mutableStateOf(installment.paidDate.ifBlank { IndianFormatters.todayIso() }) }
    var actualAmt by remember {
        mutableStateOf(
            (installment.actualAmountPaid ?: installment.amount)
                .takeIf { it > 0.0 }
                ?.toString()
                .orEmpty()
        )
    }
    var txnRef by remember { mutableStateOf(installment.txnRef) }
    var note by remember { mutableStateOf(installment.note) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm SIP Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${installment.sipName} • Due ${IndianFormatters.isoToDisplay(installment.dueDate)}" +
                        if (installment.installmentNumber > 0) " (#${installment.installmentNumber})" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DatePickerField("Actual Paid Date", paidDate, { paidDate = it })
                OutlinedTextField(
                    value = actualAmt,
                    onValueChange = { actualAmt = it; error = null },
                    label = { Text("Actual Amount Paid (₹) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth().testTag("sip_confirm_paid_amount")
                )
                OutlinedTextField(
                    value = txnRef,
                    onValueChange = { txnRef = it },
                    label = { Text("Transaction / UTR Ref. (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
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
                    val amt = actualAmt.trim().toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        error = "Enter a valid positive amount."
                    } else {
                        onConfirm(paidDate, amt, txnRef.trim(), note.trim())
                    }
                },
                modifier = Modifier.testTag("sip_confirm_paid_submit")
            ) {
                Text("Confirm Paid", color = PositiveGreen)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SipCancelOrPauseDialog(
    plan: SipPlan,
    targetStatus: String, // "CANCELLED" or "PAUSED"
    onConfirm: (effectiveDate: String, reason: String) -> Unit,
    onDismiss: () -> Unit
) {
    val isCancel = targetStatus == "CANCELLED"
    var effectiveDate by remember { mutableStateOf(IndianFormatters.todayIso()) }
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isCancel) "Cancel SIP Plan?" else "Pause SIP Plan?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    if (isCancel) {
                        "Cancelling \"${plan.name}\" preserves all previously paid installments and logs an immutable status history entry."
                    } else {
                        "Pausing \"${plan.name}\" holds upcoming debits while keeping all paid installment history intact."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DatePickerField("Effective Date", effectiveDate, { effectiveDate = it })
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(if (isCancel) "Cancellation Reason" else "Reason (Optional)") },
                    modifier = Modifier.fillMaxWidth().testTag("sip_status_reason_input")
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(effectiveDate, reason.trim()) },
                colors = if (isCancel) ButtonDefaults.textButtonColors(contentColor = NegativeRed) else ButtonDefaults.textButtonColors(),
                modifier = Modifier.testTag("sip_status_confirm_btn")
            ) {
                Text(if (isCancel) "Confirm Cancel" else "Confirm Pause")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Keep Running") }
        }
    )
}

@Composable
fun SipDeleteDialog(
    plan: SipPlan,
    paidCount: Int,
    actualInvested: Double,
    totalInstallmentsCount: Int,
    hideBalances: Boolean,
    onConfirm: (deleteHistory: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var deleteHistory by remember { mutableStateOf(false) }
    var confirmedPurge by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Delete SIP Plan?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                VaultCard {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(plan.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            listOf(plan.provider, plan.frequency, "${IndianFormatters.formatInr(plan.monthlyAmount, hideBalances)} / cycle")
                                .filter { it.isNotBlank() }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Status: ${plan.status} • $paidCount paid (${IndianFormatters.formatInr(actualInvested, hideBalances)}) • $totalInstallmentsCount total schedule rows",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    "Choose what to do with associated installment & history records:",
                    style = MaterialTheme.typography.bodySmall
                )
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sip_delete_keep_history_row"),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = !deleteHistory,
                        onClick = { deleteHistory = false; confirmedPurge = false }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Move plan to Recycle Bin & keep history", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Recommended. Plan can be restored from Recycle Bin; paid installments remain intact.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                androidx.compose.foundation.layout.Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sip_delete_purge_history_row"),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    androidx.compose.material3.RadioButton(
                        selected = deleteHistory,
                        onClick = { deleteHistory = true }
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Delete plan AND all associated records", style = MaterialTheme.typography.bodyMedium, color = NegativeRed)
                        Text(
                            "Plan goes to Recycle Bin, while all $totalInstallmentsCount installments, amount changes & status logs are permanently deleted.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (deleteHistory) {
                    androidx.compose.foundation.layout.Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sip_delete_purge_checkbox_row"),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = confirmedPurge,
                            onCheckedChange = { confirmedPurge = it },
                            modifier = Modifier.testTag("sip_delete_purge_checkbox")
                        )
                        Text(
                            "I understand all installment and change history for this SIP will be permanently deleted.",
                            style = MaterialTheme.typography.labelSmall,
                            color = NegativeRed
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(deleteHistory) },
                enabled = !deleteHistory || confirmedPurge,
                colors = ButtonDefaults.textButtonColors(contentColor = NegativeRed),
                modifier = Modifier.testTag("sip_delete_confirm_btn")
            ) {
                Text(if (deleteHistory) "Delete Plan & History" else "Delete SIP Plan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

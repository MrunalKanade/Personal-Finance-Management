package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialCalculators
import com.example.core.IndianFormatters
import com.example.data.CashTransaction
import com.example.data.SipInstallment
import com.example.ui.components.AllocationDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.VaultSectionHeader
import com.example.ui.components.WealthEmptyState
import com.example.ui.components.defaultChartPalette
import com.example.ui.theme.IceBlue
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.Navy900
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.NegativeRedContainer
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.WealthUiState
import com.example.ui.viewmodel.WealthViewModel

private data class LedgerEntry(
    val key: String,
    val sourceType: String, // INCOME, EXPENSE, TRANSFER, SIP, INVESTMENT, LOAN
    val status: String,     // ACTUAL, EXPECTED, SCHEDULED, DUE, PAID, MISSED, SKIPPED, CANCELLED
    val title: String,
    val category: String,
    val subtitle: String,
    val isoDate: String,
    val amount: Double,
    val isInflow: Boolean,
    val isNeutral: Boolean,
    val recurring: Boolean = false,
    val cashTxn: CashTransaction? = null,
    val sipInstallment: SipInstallment? = null,
    val subRecordId: String? = null
)

@Composable
fun CashFlowScreen(
    state: WealthUiState,
    viewModel: WealthViewModel,
    modifier: Modifier = Modifier
) {
    val hide = state.hideBalances
    var typeFilter by remember { mutableStateOf("ALL") }
    var statusFilter by remember { mutableStateOf("ALL") }
    var dateFilter by remember { mutableStateOf("ALL") }
    var sortMode by remember { mutableStateOf("DATE_DESC") }
    var search by remember { mutableStateOf("") }
    var showForm by remember { mutableStateOf(false) }
    var editingTxn by remember { mutableStateOf<CashTransaction?>(null) }
    var deleteConfirm by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }
    var confirmPaidSip by remember { mutableStateOf<SipInstallment?>(null) }

    val investmentNames = remember(state.investments) {
        state.investments.associate { it.id to it.name }
    }
    val loanNames = remember(state.liabilities) {
        state.liabilities.associate { it.id to it.name }
    }

    val unifiedEntries = remember(
        state.transactions,
        state.sipInstallments,
        state.investmentTxns,
        state.loanRepayments,
        investmentNames,
        loanNames
    ) {
        buildList {
            state.transactions.forEach { t ->
                val effStatus = t.status.ifBlank { "ACTUAL" }
                add(
                    LedgerEntry(
                        key = "txn_${t.id}",
                        sourceType = t.txnType,
                        status = effStatus,
                        title = t.description.ifBlank { t.category },
                        category = t.category,
                        subtitle = "${t.category} • ${t.paymentMethod} • ${IndianFormatters.isoToDisplay(t.txnDate)}",
                        isoDate = t.txnDate,
                        amount = t.amount,
                        isInflow = t.txnType == "INCOME",
                        isNeutral = t.txnType == "TRANSFER",
                        recurring = t.recurring,
                        cashTxn = t
                    )
                )
            }
            state.sipInstallments.forEach { inst ->
                val displayDate = inst.paidDate.ifBlank { inst.dueDate }
                add(
                    LedgerEntry(
                        key = "sip_${inst.id}",
                        sourceType = "SIP",
                        status = inst.status,
                        title = "SIP • ${inst.sipName}",
                        category = "SIP Installment",
                        subtitle = "Cycle ${inst.monthKey} • Due ${IndianFormatters.isoToDisplay(inst.dueDate)}",
                        isoDate = displayDate,
                        amount = inst.amount,
                        isInflow = false,
                        isNeutral = inst.status != "PAID",
                        recurring = true,
                        sipInstallment = inst
                    )
                )
            }
            state.investmentTxns.forEach { itx ->
                val name = investmentNames[itx.investmentId] ?: "Investment"
                val isIn = itx.txnType == "DIVIDEND" || itx.txnType == "WITHDRAWAL"
                add(
                    LedgerEntry(
                        key = "inv_${itx.id}",
                        sourceType = "INVESTMENT",
                        status = "ACTUAL",
                        title = "${itx.txnType} • $name",
                        category = "Investment",
                        subtitle = "${itx.note.ifBlank { "Investment cash flow" }} • ${IndianFormatters.isoToDisplay(itx.txnDate)}",
                        isoDate = itx.txnDate,
                        amount = itx.amount,
                        isInflow = isIn,
                        isNeutral = false,
                        subRecordId = itx.id
                    )
                )
            }
            state.loanRepayments.forEach { rep ->
                val name = loanNames[rep.liabilityId] ?: "Loan"
                add(
                    LedgerEntry(
                        key = "loan_${rep.id}",
                        sourceType = "LOAN",
                        status = "PAID",
                        title = "EMI / Repayment • $name",
                        category = "Loan Repayment",
                        subtitle = "Princ. ${IndianFormatters.formatCompactInr(rep.principalComponent, hide)} • Int. ${IndianFormatters.formatCompactInr(rep.interestComponent, hide)} • ${IndianFormatters.isoToDisplay(rep.paymentDate)}",
                        isoDate = rep.paymentDate,
                        amount = rep.amount,
                        isInflow = false,
                        isNeutral = false,
                        subRecordId = rep.id
                    )
                )
            }
        }
    }

    val currentMk = IndianFormatters.currentMonthKey()
    val threeMonthsAgoMk = remember(currentMk) { FinancialCalculators.addMonthsToKey(currentMk, -2) }
    val currentYearPrefix = remember { IndianFormatters.todayIso().take(4) }

    val filtered = remember(unifiedEntries, typeFilter, statusFilter, dateFilter, sortMode, search, state.selectedMonthKey) {
        val base = unifiedEntries.filter { e ->
            val matchesType = typeFilter == "ALL" || e.sourceType == typeFilter
            val matchesStatus = when (statusFilter) {
                "ACTUAL" -> e.status == "ACTUAL" || e.status == "PAID"
                "PLANNED" -> e.status == "EXPECTED" || e.status == "SCHEDULED" || e.status == "UPCOMING" || e.status == "DUE"
                "OTHER" -> e.status == "MISSED" || e.status == "SKIPPED" || e.status == "CANCELLED"
                else -> true
            }
            val matchesDate = when (dateFilter) {
                "THIS_MONTH" -> e.isoDate.startsWith(state.selectedMonthKey)
                "LAST_3M" -> e.isoDate.take(7) >= threeMonthsAgoMk
                "THIS_YEAR" -> e.isoDate.startsWith(currentYearPrefix)
                else -> true
            }
            val matchesSearch = search.isBlank() ||
                e.title.contains(search, ignoreCase = true) ||
                e.category.contains(search, ignoreCase = true) ||
                e.subtitle.contains(search, ignoreCase = true)
            matchesType && matchesStatus && matchesDate && matchesSearch
        }
        when (sortMode) {
            "AMOUNT_DESC" -> base.sortedByDescending { it.amount }
            "DATE_ASC" -> base.sortedBy { it.isoDate }
            else -> base.sortedByDescending { it.isoDate }
        }
    }

    val expenseSlices = remember(state.expenseByCategory) {
        state.expenseByCategory.entries.mapIndexed { idx, entry ->
            ChartSlice(entry.key, entry.value, defaultChartPalette[idx % defaultChartPalette.size])
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingTxn = null; showForm = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("cashflow_add_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add transaction")
            }
        }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            val isWide = maxWidth >= 820.dp
            val filtersBlock: @Composable () -> Unit = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search unified history") },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("ALL" to "All Dates", "THIS_MONTH" to "Selected Mo.", "LAST_3M" to "Last 3 Mo.", "THIS_YEAR" to "This Year").forEach { (k, label) ->
                            FilterChip(selected = dateFilter == k, onClick = { dateFilter = k }, label = { Text(label) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to "All Types",
                            "INCOME" to "Income",
                            "EXPENSE" to "Expenses",
                            "SIP" to "SIPs",
                            "INVESTMENT" to "Investments",
                            "LOAN" to "Loans",
                            "TRANSFER" to "Transfers"
                        ).forEach { (k, label) ->
                            FilterChip(selected = typeFilter == k, onClick = { typeFilter = k }, label = { Text(label) })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "ALL" to "All Status",
                            "ACTUAL" to "Actual / Paid",
                            "PLANNED" to "Scheduled / Expected",
                            "OTHER" to "Skipped / Missed"
                        ).forEach { (k, label) ->
                            FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(label) })
                        }
                        listOf("DATE_DESC" to "Newest", "AMOUNT_DESC" to "Highest ₹", "DATE_ASC" to "Oldest").forEach { (k, label) ->
                            FilterChip(selected = sortMode == k, onClick = { sortMode = k }, label = { Text(label) })
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(0.42f)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 16.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile(
                                label = "Actual Income",
                                value = IndianFormatters.formatCompactInr(state.monthlyIncome, hide),
                                valueColor = PositiveGreen,
                                sublabel = if (state.expectedMonthlyIncome > 0) "Exp: ${IndianFormatters.formatCompactInr(state.expectedMonthlyIncome, hide)}" else IndianFormatters.monthKeyToLabel(state.selectedMonthKey),
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Actual Expenses",
                                value = IndianFormatters.formatCompactInr(state.monthlyExpenses, hide),
                                valueColor = NegativeRed,
                                sublabel = if (state.expectedMonthlyExpenses > 0) "Exp: ${IndianFormatters.formatCompactInr(state.expectedMonthlyExpenses, hide)}" else IndianFormatters.monthKeyToLabel(state.selectedMonthKey),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        MetricTile(
                            label = "Net Saved (Actual)",
                            value = IndianFormatters.formatCompactInr(state.monthlySavings, hide),
                            valueColor = if (state.monthlySavings >= 0) PositiveGreen else NegativeRed,
                            sublabel = "SIPs paid this mo.: ${IndianFormatters.formatCompactInr(state.actualSipThisMonth, hide)} / ${IndianFormatters.formatCompactInr(state.scheduledSipThisMonth, hide)}",
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (expenseSlices.isNotEmpty()) {
                            VaultCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader(
                                        title = "Actual Expenses by Category",
                                        subtitle = IndianFormatters.monthKeyToLabel(state.selectedMonthKey)
                                    )
                                    AllocationDonutChart(slices = expenseSlices, hideBalances = hide, centerTitle = "Spent")
                                }
                            }
                        }
                        filtersBlock()
                    }

                    LazyColumn(
                        modifier = Modifier.weight(0.58f).fillMaxHeight(),
                        contentPadding = PaddingValues(top = 16.dp, bottom = 92.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            VaultSectionHeader(
                                title = "Connected Transaction History (${filtered.size})",
                                subtitle = "Income, expenses, transfers, SIP schedules, investments & loan EMIs"
                            )
                        }
                        if (filtered.isEmpty()) {
                            item {
                                WealthEmptyState(
                                    title = "No matching entries",
                                    description = "Try widening your filters or record a new transaction.",
                                    actionLabel = "Add Transaction",
                                    onAction = { editingTxn = null; showForm = true }
                                )
                            }
                        } else {
                            items(filtered, key = { it.key }) { entry ->
                                LedgerEntryCard(
                                    entry = entry,
                                    hide = hide,
                                    onEditTxn = { t -> editingTxn = t; showForm = true },
                                    onDeleteTxn = { t ->
                                        deleteConfirm = Triple("Delete Transaction?", "Move ${t.category} (${IndianFormatters.formatInr(t.amount)}) to Recycle Bin?") {
                                            viewModel.deleteTransaction(t.id)
                                        }
                                    },
                                    onDeleteSubRecord = { e ->
                                        val id = e.subRecordId ?: return@LedgerEntryCard
                                        deleteConfirm = Triple("Delete Entry?", "Move \"${e.title}\" to Recycle Bin?") {
                                            if (e.sourceType == "INVESTMENT") viewModel.deleteInvestmentTxn(id)
                                            else if (e.sourceType == "LOAN") viewModel.deleteLoanRepayment(id)
                                        }
                                    },
                                    onConfirmSipPaid = { inst -> confirmPaidSip = inst },
                                    onUpdateSip = { inst, st ->
                                        viewModel.updateSipInstallmentStatus(inst, st, paidDate = IndianFormatters.todayIso())
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricTile(
                                label = "Income",
                                value = IndianFormatters.formatCompactInr(state.monthlyIncome, hide),
                                valueColor = PositiveGreen,
                                sublabel = if (state.expectedMonthlyIncome > 0) "Exp: ${IndianFormatters.formatCompactInr(state.expectedMonthlyIncome, hide)}" else IndianFormatters.monthKeyToLabel(state.selectedMonthKey),
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Expenses",
                                value = IndianFormatters.formatCompactInr(state.monthlyExpenses, hide),
                                valueColor = NegativeRed,
                                sublabel = if (state.expectedMonthlyExpenses > 0) "Exp: ${IndianFormatters.formatCompactInr(state.expectedMonthlyExpenses, hide)}" else IndianFormatters.monthKeyToLabel(state.selectedMonthKey),
                                modifier = Modifier.weight(1f)
                            )
                            MetricTile(
                                label = "Saved",
                                value = IndianFormatters.formatCompactInr(state.monthlySavings, hide),
                                valueColor = if (state.monthlySavings >= 0) PositiveGreen else NegativeRed,
                                sublabel = "Actual",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (expenseSlices.isNotEmpty()) {
                        item {
                            VaultCard {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader(
                                        title = "Actual Expenses by Category",
                                        subtitle = IndianFormatters.monthKeyToLabel(state.selectedMonthKey)
                                    )
                                    AllocationDonutChart(slices = expenseSlices, hideBalances = hide, centerTitle = "Spent")
                                }
                            }
                        }
                    }
                    item { filtersBlock() }
                    if (filtered.isEmpty()) {
                        item {
                            WealthEmptyState(
                                title = "No matching entries",
                                description = "Try widening your filters or record a new transaction.",
                                actionLabel = "Add Transaction",
                                onAction = { editingTxn = null; showForm = true }
                            )
                        }
                    } else {
                        items(filtered, key = { it.key }) { entry ->
                            LedgerEntryCard(
                                entry = entry,
                                hide = hide,
                                onEditTxn = { t -> editingTxn = t; showForm = true },
                                onDeleteTxn = { t ->
                                    deleteConfirm = Triple("Delete Transaction?", "Move ${t.category} (${IndianFormatters.formatInr(t.amount)}) to Recycle Bin?") {
                                        viewModel.deleteTransaction(t.id)
                                    }
                                },
                                onDeleteSubRecord = { e ->
                                    val id = e.subRecordId ?: return@LedgerEntryCard
                                    deleteConfirm = Triple("Delete Entry?", "Move \"${e.title}\" to Recycle Bin?") {
                                        if (e.sourceType == "INVESTMENT") viewModel.deleteInvestmentTxn(id)
                                        else if (e.sourceType == "LOAN") viewModel.deleteLoanRepayment(id)
                                    }
                                },
                                onConfirmSipPaid = { inst -> confirmPaidSip = inst },
                                onUpdateSip = { inst, st ->
                                    viewModel.updateSipInstallmentStatus(inst, st, paidDate = IndianFormatters.todayIso())
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        PortfolioTxnFormDialog(
            txnType = editingTxn?.txnType?.takeIf { it != "TRANSFER" } ?: "EXPENSE",
            existing = editingTxn,
            onSave = {
                viewModel.saveTransaction(it)
                showForm = false
            },
            onDismiss = { showForm = false }
        )
    }

    confirmPaidSip?.let { inst ->
        SipInstallmentConfirmDialog(
            installment = inst,
            onConfirm = { paidDate, actualAmt, txnRef, note ->
                viewModel.updateSipInstallmentStatus(
                    installment = inst,
                    newStatus = "PAID",
                    paidDate = paidDate,
                    actualAmountPaid = actualAmt,
                    txnRef = txnRef,
                    note = note
                )
                confirmPaidSip = null
            },
            onDismiss = { confirmPaidSip = null }
        )
    }

    deleteConfirm?.let { (title, message, action) ->
        ConfirmDeleteDialog(
            title = title,
            message = message,
            onConfirm = {
                action()
                deleteConfirm = null
            },
            onDismiss = { deleteConfirm = null }
        )
    }
}

@Composable
private fun LedgerEntryCard(
    entry: LedgerEntry,
    hide: Boolean,
    onEditTxn: (CashTransaction) -> Unit,
    onDeleteTxn: (CashTransaction) -> Unit,
    onDeleteSubRecord: (LedgerEntry) -> Unit,
    onConfirmSipPaid: (SipInstallment) -> Unit,
    onUpdateSip: (SipInstallment, String) -> Unit
) {
    val (pillBg, pillFg) = sipStatusColors(entry.status).let { (sBg, sFg) ->
        when (entry.status) {
            "ACTUAL" -> PositiveGreenContainer to PositiveGreen
            "EXPECTED" -> WarningAmberContainer to WarningAmber
            else -> sBg to sFg
        }
    }

    VaultCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.recurring) {
                            Icon(Icons.Outlined.Repeat, contentDescription = "Recurring", tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(14.dp))
                        }
                    }
                    Text(
                        text = entry.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = (when {
                        entry.isNeutral -> ""
                        entry.isInflow -> "+"
                        else -> "-"
                    }) + IndianFormatters.formatInr(entry.amount, hide),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                    color = when {
                        entry.isNeutral -> MaterialTheme.colorScheme.onSurfaceVariant
                        entry.isInflow -> PositiveGreen
                        else -> NegativeRed
                    }
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(entry.status, pillBg, pillFg)
                    StatusPill(entry.sourceType, MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
                }
                when {
                    entry.cashTxn != null -> {
                        Row {
                            IconButton(onClick = { onEditTxn(entry.cashTxn) }) {
                                Icon(Icons.Outlined.Edit, contentDescription = "Edit transaction", modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteTxn(entry.cashTxn) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete transaction", tint = NegativeRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    entry.sipInstallment != null && (entry.status == "SCHEDULED" || entry.status == "UPCOMING" || entry.status == "DUE" || entry.status == "MISSED") -> {
                        Row {
                            TextButton(onClick = { onConfirmSipPaid(entry.sipInstallment) }) {
                                Text("Confirm Paid", color = PositiveGreen)
                            }
                            TextButton(onClick = { onUpdateSip(entry.sipInstallment, "SKIPPED") }) {
                                Text("Skip")
                            }
                        }
                    }
                    entry.subRecordId != null && (entry.sourceType == "INVESTMENT" || entry.sourceType == "LOAN") -> {
                        IconButton(onClick = { onDeleteSubRecord(entry) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete entry", tint = NegativeRed, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.FilterChip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialCalculators
import com.example.core.IndianFormatters
import com.example.data.CashTransaction
import com.example.data.FixedDeposit
import com.example.data.InvestmentRecord
import com.example.data.LiabilityRecord
import com.example.data.OtherAssetRecord
import com.example.data.PropertyRecord
import com.example.data.SipInstallment
import com.example.data.SipPlan
import com.example.data.WealthConstants
import com.example.ui.components.AllocationDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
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

@Composable
fun PortfolioScreen(
    state: WealthUiState,
    viewModel: WealthViewModel,
    initialTab: Int = 0,
    onTabChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val tabs = listOf(
        "Income",
        "Expenses",
        "Properties",
        "Fixed Deposits",
        "Investments",
        "SIPs",
        "Savings",
        "Loans",
        "Other Assets"
    )
    var selectedTab by remember { mutableIntStateOf(initialTab.coerceIn(0, tabs.lastIndex)) }
    LaunchedEffect(initialTab) {
        selectedTab = initialTab.coerceIn(0, tabs.lastIndex)
    }

    val hide = state.hideBalances

    // Income / Expense form state
    var editingTxn by remember { mutableStateOf<CashTransaction?>(null) }
    var activeTxnType by remember { mutableStateOf("INCOME") }
    var showTxnForm by remember { mutableStateOf(false) }

    // Property dialogs
    var editingProperty by remember { mutableStateOf<PropertyRecord?>(null) }
    var showPropertyForm by remember { mutableStateOf(false) }
    var valuationProperty by remember { mutableStateOf<PropertyRecord?>(null) }
    var expenseProperty by remember { mutableStateOf<PropertyRecord?>(null) }

    // FD dialogs
    var editingFd by remember { mutableStateOf<FixedDeposit?>(null) }
    var showFdForm by remember { mutableStateOf(false) }
    var renewingFd by remember { mutableStateOf<FixedDeposit?>(null) }
    var closingFd by remember { mutableStateOf<FixedDeposit?>(null) }

    // Investment dialogs
    var editingInv by remember { mutableStateOf<InvestmentRecord?>(null) }
    var showInvForm by remember { mutableStateOf(false) }
    var txnInv by remember { mutableStateOf<InvestmentRecord?>(null) }
    var valuatingInv by remember { mutableStateOf<InvestmentRecord?>(null) }

    // SIP dialogs
    var editingSip by remember { mutableStateOf<SipPlan?>(null) }
    var showSipForm by remember { mutableStateOf(false) }
    var detailSipId by remember { mutableStateOf<String?>(null) }
    var amountChangeSip by remember { mutableStateOf<SipPlan?>(null) }
    var valuatingSip by remember { mutableStateOf<SipPlan?>(null) }
    var statusChangeReq by remember { mutableStateOf<Pair<SipPlan, String>?>(null) }
    var deletingSip by remember { mutableStateOf<SipPlan?>(null) }
    var confirmPaidInstallment by remember { mutableStateOf<SipInstallment?>(null) }

    // Savings dialog
    var showSavingsEdit by remember { mutableStateOf(false) }

    // Loan dialogs
    var editingLoan by remember { mutableStateOf<LiabilityRecord?>(null) }
    var showLoanForm by remember { mutableStateOf(false) }
    var repayingLoan by remember { mutableStateOf<LiabilityRecord?>(null) }

    // Other Asset dialogs
    var editingOtherAsset by remember { mutableStateOf<OtherAssetRecord?>(null) }
    var showOtherAssetForm by remember { mutableStateOf(false) }

    var pendingDelete by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (selectedTab) {
                        0 -> { activeTxnType = "INCOME"; editingTxn = null; showTxnForm = true }
                        1 -> { activeTxnType = "EXPENSE"; editingTxn = null; showTxnForm = true }
                        2 -> { editingProperty = null; showPropertyForm = true }
                        3 -> { editingFd = null; showFdForm = true }
                        4 -> { editingInv = null; showInvForm = true }
                        5 -> { editingSip = null; showSipForm = true }
                        6 -> showSavingsEdit = true
                        7 -> { editingLoan = null; showLoanForm = true }
                        8 -> { editingOtherAsset = null; showOtherAssetForm = true }
                    }
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("portfolio_add_fab")
            ) {
                Icon(Icons.Outlined.Add, contentDescription = "Add ${tabs[selectedTab]}")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            PrimaryScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                edgePadding = 12.dp
            ) {
                tabs.forEachIndexed { idx, label ->
                    Tab(
                        selected = selectedTab == idx,
                        onClick = {
                            selectedTab = idx
                            onTabChanged(idx)
                        },
                        text = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("portfolio_tab_$idx")
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isWide = maxWidth >= 820.dp
                when (selectedTab) {
                    0 -> CashTxnPortfolioList(
                        txnType = "INCOME",
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onAdd = { activeTxnType = "INCOME"; editingTxn = null; showTxnForm = true },
                        onEdit = { activeTxnType = "INCOME"; editingTxn = it; showTxnForm = true },
                        onDelete = { t ->
                            pendingDelete = Triple("Delete Income?", "Remove this income record?") {
                                viewModel.deleteTransaction(t.id)
                            }
                        }
                    )

                    1 -> CashTxnPortfolioList(
                        txnType = "EXPENSE",
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onAdd = { activeTxnType = "EXPENSE"; editingTxn = null; showTxnForm = true },
                        onEdit = { activeTxnType = "EXPENSE"; editingTxn = it; showTxnForm = true },
                        onDelete = { t ->
                            pendingDelete = Triple("Delete Expense?", "Remove this expense record?") {
                                viewModel.deleteTransaction(t.id)
                            }
                        }
                    )

                    2 -> PropertiesList(
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onAdd = { editingProperty = null; showPropertyForm = true },
                        onEdit = { editingProperty = it; showPropertyForm = true },
                        onValuation = { valuationProperty = it },
                        onLogExpense = { expenseProperty = it },
                        onDelete = { p ->
                            pendingDelete = Triple("Delete Property?", "Remove \"${p.name}\" from your portfolio?") {
                                viewModel.deleteProperty(p.id, p.name)
                            }
                        }
                    )

                    3 -> FixedDepositsList(
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onAdd = { editingFd = null; showFdForm = true },
                        onEdit = { editingFd = it; showFdForm = true },
                        onRenew = { renewingFd = it },
                        onCloseFd = { closingFd = it },
                        onDelete = { fd ->
                            pendingDelete = Triple("Delete Fixed Deposit?", "Remove FD at ${fd.bankName}?") {
                                viewModel.deleteFixedDeposit(fd.id, fd.bankName)
                            }
                        }
                    )

                    4 -> InvestmentsList(
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onAdd = { editingInv = null; showInvForm = true },
                        onEdit = { editingInv = it; showInvForm = true },
                        onValuate = { valuatingInv = it },
                        onAddTxn = { txnInv = it },
                        onDelete = { inv ->
                            pendingDelete = Triple("Delete Investment?", "Remove \"${inv.name}\"?") {
                                viewModel.deleteInvestment(inv.id, inv.name)
                            }
                        }
                    )

                    5 -> SipPlansList(
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onAdd = { editingSip = null; showSipForm = true },
                        onViewDetails = { detailSipId = it.id },
                        onChangeAmount = { amountChangeSip = it },
                        onValuate = { valuatingSip = it },
                        onRequestStatusChange = { sip, target ->
                            if (target == "PAUSED" || target == "CANCELLED") {
                                statusChangeReq = sip to target
                            } else {
                                viewModel.setSipPlanStatus(sip, target)
                            }
                        },
                        onEdit = { editingSip = it; showSipForm = true },
                        onDelete = { sip -> deletingSip = sip }
                    )

                    6 -> SavingsPortfolioTab(
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onEditSavings = { showSavingsEdit = true }
                    )

                    7 -> LiabilitiesList(
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onAdd = { editingLoan = null; showLoanForm = true },
                        onEdit = { editingLoan = it; showLoanForm = true },
                        onRepay = { repayingLoan = it },
                        onDelete = { loan ->
                            pendingDelete = Triple("Delete Loan?", "Remove \"${loan.name}\"?") {
                                viewModel.deleteLiability(loan.id, loan.name)
                            }
                        }
                    )

                    8 -> OtherAssetsList(
                        state = state,
                        hide = hide,
                        isWide = isWide,
                        onAdd = { editingOtherAsset = null; showOtherAssetForm = true },
                        onEdit = { editingOtherAsset = it; showOtherAssetForm = true },
                        onDelete = { asset ->
                            pendingDelete = Triple("Delete Asset?", "Remove \"${asset.name}\"?") {
                                viewModel.deleteOtherAsset(asset.id, asset.name)
                            }
                        }
                    )
                }
            }
        }
    }

    if (showTxnForm) {
        PortfolioTxnFormDialog(
            txnType = activeTxnType,
            existing = editingTxn,
            onSave = {
                viewModel.saveTransaction(it)
                showTxnForm = false
            },
            onDismiss = { showTxnForm = false }
        )
    }

    if (showPropertyForm) {
        PropertyFormDialog(
            existing = editingProperty,
            onSave = {
                viewModel.saveProperty(it)
                showPropertyForm = false
            },
            onDismiss = { showPropertyForm = false }
        )
    }

    valuationProperty?.let { prop ->
        val history = state.valuationHistory
            .filter { it.propertyId == prop.id }
            .sortedBy { it.valuationDate }
        PropertyValuationDialog(
            property = prop,
            history = history,
            hideBalances = hide,
            onRecord = { newVal, date, note ->
                viewModel.recordValuation(prop.id, newVal, date, note)
                valuationProperty = null
            },
            onDeleteValuation = { entry ->
                pendingDelete = Triple(
                    "Delete Valuation?",
                    "Move valuation (${IndianFormatters.formatInr(entry.estimatedValue)}) to Recycle Bin?"
                ) {
                    viewModel.deleteValuationHistory(entry.id)
                }
            },
            onDismiss = { valuationProperty = null }
        )
    }

    expenseProperty?.let { prop ->
        PropertyExpenseDialog(
            property = prop,
            onSave = { cat, amt, date, method, desc ->
                viewModel.recordPropertyExpense(prop, cat, amt, date, method, desc)
                expenseProperty = null
            },
            onDismiss = { expenseProperty = null }
        )
    }

    if (showFdForm) {
        FixedDepositFormDialog(
            existing = editingFd,
            onSave = {
                viewModel.saveFixedDeposit(it)
                showFdForm = false
            },
            onDismiss = { showFdForm = false }
        )
    }

    renewingFd?.let { fd ->
        FdRenewalDialog(
            fd = fd,
            onRenew = { newMat, newPrincipal, newRate, note ->
                viewModel.renewFixedDeposit(fd, newMat, newPrincipal, newRate, note)
                renewingFd = null
            },
            onDismiss = { renewingFd = null }
        )
    }

    closingFd?.let { fd ->
        FdClosureDialog(
            fd = fd,
            onClose = { closureType, closureDate, actualAmt, note ->
                viewModel.closeFixedDeposit(fd, closureType, closureDate, actualAmt, note)
                closingFd = null
            },
            onDismiss = { closingFd = null }
        )
    }

    if (showInvForm) {
        InvestmentFormDialog(
            existing = editingInv,
            onSave = {
                viewModel.saveInvestment(it)
                showInvForm = false
            },
            onDismiss = { showInvForm = false }
        )
    }

    txnInv?.let { inv ->
        InvestmentTxnDialog(
            inv = inv,
            onSave = { type, amt, units, date, note ->
                viewModel.addInvestmentTxn(inv, type, amt, units, date, note)
                txnInv = null
            },
            onDismiss = { txnInv = null }
        )
    }

    valuatingInv?.let { inv ->
        MarketValuationDialog(
            title = "Valuate • ${inv.name}",
            currentValue = inv.currentValue,
            existingDate = inv.valuationDate,
            onSave = { newVal, date ->
                viewModel.updateInvestmentValuation(inv.id, newVal, date)
                valuatingInv = null
            },
            onDismiss = { valuatingInv = null }
        )
    }

    if (showSipForm) {
        SipPlanFormDialog(
            existing = editingSip,
            onSave = {
                viewModel.saveSipPlan(it)
                showSipForm = false
            },
            onDismiss = { showSipForm = false }
        )
    }

    detailSipId?.let { id ->
        state.sipPlans.firstOrNull { it.id == id }?.let { sip ->
            val summary = state.sipSummaries[sip.id] ?: FinancialCalculators.calculateSipSummary(
                plan = sip,
                installments = state.sipInstallments,
                selectedMonthKey = state.selectedMonthKey
            )
            SipDetailAndScheduleDialog(
                plan = sip,
                summary = summary,
                installments = state.sipInstallments,
                changes = state.sipAmountChanges,
                statusHistory = state.sipStatusHistory,
                hideBalances = hide,
                onChangeAmount = { amountChangeSip = sip },
                onEditValuation = { valuatingSip = sip },
                onEditPlan = {
                    editingSip = sip
                    showSipForm = true
                },
                onDeletePlan = {
                    deletingSip = sip
                },
                onRequestStatusChange = { target ->
                    if (target == "PAUSED" || target == "CANCELLED") {
                        statusChangeReq = sip to target
                    } else {
                        viewModel.setSipPlanStatus(sip, target)
                    }
                },
                onConfirmPaidInstallment = { row -> confirmPaidInstallment = row },
                onUpdateInstallment = { row, newStatus ->
                    viewModel.updateSipInstallmentStatus(row, newStatus, paidDate = IndianFormatters.todayIso())
                },
                onDismiss = { detailSipId = null }
            )
        }
    }

    deletingSip?.let { sip ->
        val summary = state.sipSummaries[sip.id]
        val totalRows = state.sipInstallments.count { it.sipId == sip.id }
        SipDeleteDialog(
            plan = sip,
            paidCount = summary?.paidCount ?: 0,
            actualInvested = summary?.actualInvested ?: 0.0,
            totalInstallmentsCount = totalRows,
            hideBalances = hide,
            onConfirm = { deleteHistory ->
                viewModel.deleteSipPlan(sip.id, sip.name, deleteHistory = deleteHistory)
                if (detailSipId == sip.id) detailSipId = null
                deletingSip = null
            },
            onDismiss = { deletingSip = null }
        )
    }

    statusChangeReq?.let { (sip, target) ->
        SipCancelOrPauseDialog(
            plan = sip,
            targetStatus = target,
            onConfirm = { effDate, reason ->
                viewModel.setSipPlanStatus(sip, target, reason = reason, effectiveDate = effDate)
                statusChangeReq = null
            },
            onDismiss = { statusChangeReq = null }
        )
    }

    confirmPaidInstallment?.let { inst ->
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
                confirmPaidInstallment = null
            },
            onDismiss = { confirmPaidInstallment = null }
        )
    }

    amountChangeSip?.let { sip ->
        SipAmountChangeDialog(
            plan = sip,
            onSubmit = { newAmt, effMonth, note ->
                viewModel.changeSipAmount(sip, newAmt, effMonth, note)
                amountChangeSip = null
            },
            onDismiss = { amountChangeSip = null }
        )
    }

    valuatingSip?.let { sip ->
        MarketValuationDialog(
            title = "Valuate SIP • ${sip.name}",
            currentValue = sip.currentValue,
            existingDate = sip.valuationDate,
            onSave = { newVal, date ->
                viewModel.updateSipValuation(sip.id, newVal, date)
                valuatingSip = null
            },
            onDismiss = { valuatingSip = null }
        )
    }

    if (showSavingsEdit) {
        var text by remember(state.savingsBalance) {
            mutableStateOf(if (state.savingsBalance > 0.0) state.savingsBalance.toLong().toString() else "")
        }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showSavingsEdit = false },
            title = { Text("Update Savings Balance") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Liquid Savings (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (err != null) Text(err!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = text.trim().toDoubleOrNull()
                    if (v == null || v < 0.0) err = "Enter a non-negative amount."
                    else {
                        viewModel.updateSavingsBalance(v)
                        showSavingsEdit = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSavingsEdit = false }) { Text("Cancel") } }
        )
    }

    if (showLoanForm) {
        LiabilityFormDialog(
            existing = editingLoan,
            onSave = {
                viewModel.saveLiability(it)
                showLoanForm = false
            },
            onDismiss = { showLoanForm = false }
        )
    }

    repayingLoan?.let { loan ->
        LoanRepaymentDialog(
            loan = loan,
            onSave = { amt, princ, intr, date, note ->
                viewModel.recordLoanRepayment(loan, amt, princ, intr, date, note)
                repayingLoan = null
            },
            onDismiss = { repayingLoan = null }
        )
    }

    if (showOtherAssetForm) {
        OtherAssetFormDialog(
            existing = editingOtherAsset,
            onSave = {
                viewModel.saveOtherAsset(it)
                showOtherAssetForm = false
            },
            onDismiss = { showOtherAssetForm = false }
        )
    }

    pendingDelete?.let { (title, msg, action) ->
        ConfirmDeleteDialog(
            title = title,
            message = msg,
            onConfirm = {
                action()
                pendingDelete = null
            },
            onDismiss = { pendingDelete = null }
        )
    }
}

@Composable
private fun PropertiesList(
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean,
    onAdd: () -> Unit,
    onEdit: (PropertyRecord) -> Unit,
    onValuation: (PropertyRecord) -> Unit,
    onLogExpense: (PropertyRecord) -> Unit,
    onDelete: (PropertyRecord) -> Unit
) {
    val totalOwned = state.totalPropertyValue
    val (appDiff, appPct) = FinancialCalculators.propertyAppreciation(state.totalPropertyPurchase, totalOwned)
    val hPad = if (isWide) 24.dp else 16.dp

    val renderPropertyCard: @Composable (PropertyRecord) -> Unit = { p ->
        val equity = FinancialCalculators.calculatePropertyEquity(p)
        val linkedExpTotal = state.transactions
            .filter { it.linkedType == "PROPERTY" && it.linkedId == p.id && it.txnType == "EXPENSE" }
            .sumOf { it.amount }
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${p.city} • ${p.propertyType.lowercase().replaceFirstChar { it.uppercase() }} • ${p.ownershipPct.toInt()}% ${p.ownershipType.lowercase()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = IndianFormatters.formatPercent(equity.appreciationPct, true),
                        backgroundColor = if (equity.appreciation >= 0) PositiveGreenContainer else NegativeRedContainer,
                        contentColor = if (equity.appreciation >= 0) PositiveGreen else NegativeRed
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Your Share (Est.)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            IndianFormatters.formatInr(equity.ownedCurrentValue, hide),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Net Equity", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            IndianFormatters.formatInr(equity.netEquity, hide),
                            style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                            color = if (equity.netEquity >= 0) PositiveGreen else NegativeRed
                        )
                    }
                }
                Text(
                    buildList {
                        add("Acq. Cost ${IndianFormatters.formatCompactInr(equity.totalAcquisitionCost, hide)}")
                        if (equity.outstandingLoan > 0.0) add("Loan ${IndianFormatters.formatCompactInr(equity.outstandingLoan, hide)}")
                        if (equity.annualRentalIncome > 0.0) add("Yield ${IndianFormatters.formatPercent(equity.netAnnualYield)}/yr")
                        if (linkedExpTotal > 0.0) add("Log Exp ${IndianFormatters.formatCompactInr(linkedExpTotal, hide)}")
                    }.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onLogExpense(p) }) {
                        Icon(Icons.AutoMirrored.Outlined.ReceiptLong, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Expense")
                    }
                    TextButton(onClick = { onValuation(p) }) {
                        Icon(Icons.Outlined.History, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Valuate")
                    }
                    IconButton(onClick = { onEdit(p) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit property", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onDelete(p) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete property", tint = NegativeRed, modifier = Modifier.size(20.dp))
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    label = "Owned Value (Est.)",
                    value = IndianFormatters.formatCompactInr(totalOwned, hide),
                    sublabel = "Net Equity: ${IndianFormatters.formatCompactInr(state.totalPropertyNetEquity, hide)}",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Appreciation",
                    value = IndianFormatters.formatCompactInr(appDiff, hide),
                    sublabel = IndianFormatters.formatPercent(appPct, true),
                    valueColor = if (appDiff >= 0) PositiveGreen else NegativeRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.properties.isEmpty()) {
            item {
                WealthEmptyState(
                    title = "No properties added",
                    description = "Track homes, apartments, land, or commercial real estate with ownership shares, expenses, and valuation history.",
                    actionLabel = "Add Property",
                    onAction = onAdd
                )
            }
        } else if (isWide) {
            items(state.properties.chunked(2), key = { it.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { p -> Box(modifier = Modifier.weight(1f)) { renderPropertyCard(p) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(state.properties, key = { it.id }) { p -> renderPropertyCard(p) }
        }
    }
}

@Composable
private fun FixedDepositsList(
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean,
    onAdd: () -> Unit,
    onEdit: (FixedDeposit) -> Unit,
    onRenew: (FixedDeposit) -> Unit,
    onCloseFd: (FixedDeposit) -> Unit,
    onDelete: (FixedDeposit) -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    val sortedFds = state.fixedDeposits.sortedBy { it.maturityDate }

    val renderFdCard: @Composable (FixedDeposit) -> Unit = { fd ->
        val est = FinancialCalculators.calculateFdEstimate(
            fd.principal, fd.interestRate, fd.startDate, fd.maturityDate,
            fd.fdType, fd.compoundingFreq, fd.payoutFreq, fd.confirmedMaturity
        )
        val renewalsCount = state.fdRenewals.count { it.fdId == fd.id }
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fd.bankName, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${IndianFormatters.maskReference(fd.referenceNo)} • ${fd.interestRate}% p.a. • ${fd.compoundingFreq.lowercase().replace('_', ' ')}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (fd.closureType == "PREMATURE") {
                            StatusPill("PREMATURE", NegativeRedContainer, NegativeRed)
                        }
                        StatusPill(
                            text = fd.status,
                            backgroundColor = when (fd.status) {
                                "ACTIVE" -> PositiveGreenContainer
                                "MATURED" -> WarningAmberContainer
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
                            contentColor = when (fd.status) {
                                "ACTIVE" -> PositiveGreen
                                "MATURED" -> WarningAmber
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Principal", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(IndianFormatters.formatInr(fd.principal, hide), style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            when {
                                fd.actualMaturityAmount != null -> "Actual Closed"
                                est.isConfirmed -> "Confirmed Maturity"
                                else -> "Estimated Maturity"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            IndianFormatters.formatInr(fd.actualMaturityAmount ?: est.maturityAmount, hide),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                            color = PositiveGreen
                        )
                    }
                }
                Text(
                    "Matures ${IndianFormatters.isoToDisplay(fd.maturityDate)}" +
                        (if (fd.status == "ACTIVE") est.daysRemaining?.let { d -> if (d >= 0) " ($d days left)" else " (Matured)" }.orEmpty() else "") +
                        (if (renewalsCount > 0) " • $renewalsCount renewal${if (renewalsCount > 1) "s" else ""}" else "") +
                        (if (fd.fdType == "NON_CUMULATIVE") " • Est. payout ${IndianFormatters.formatInr(est.periodicPayout, hide)}/${fd.payoutFreq.lowercase()}" else ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    if (fd.status == "ACTIVE") {
                        TextButton(onClick = { onCloseFd(fd) }) { Text("Close") }
                        TextButton(onClick = { onRenew(fd) }) {
                            Icon(Icons.Outlined.Autorenew, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Renew")
                        }
                    }
                    IconButton(onClick = { onEdit(fd) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit FD", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onDelete(fd) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete FD", tint = NegativeRed, modifier = Modifier.size(20.dp))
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    label = "Active Principal",
                    value = IndianFormatters.formatCompactInr(state.totalFdPrincipal, hide),
                    sublabel = "${state.confirmedFdCount} confirmed • ${state.estimatedFdCount} est.",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Maturity (Est./Conf.)",
                    value = IndianFormatters.formatCompactInr(state.totalFdMaturityEst, hide),
                    sublabel = "Interest: ${IndianFormatters.formatCompactInr((state.totalFdMaturityEst - state.totalFdPrincipal).coerceAtLeast(0.0), hide)}",
                    valueColor = PositiveGreen,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (sortedFds.isEmpty()) {
            item {
                WealthEmptyState(
                    title = "No fixed deposits yet",
                    description = "Track cumulative & non-cumulative FDs with compounding rules, premature closures, and renewal history.",
                    actionLabel = "Add FD",
                    onAction = onAdd
                )
            }
        } else if (isWide) {
            items(sortedFds.chunked(2), key = { it.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { fd -> Box(modifier = Modifier.weight(1f)) { renderFdCard(fd) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(sortedFds, key = { it.id }) { fd -> renderFdCard(fd) }
        }
    }
}

@Composable
private fun InvestmentsList(
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean,
    onAdd: () -> Unit,
    onEdit: (InvestmentRecord) -> Unit,
    onValuate: (InvestmentRecord) -> Unit,
    onAddTxn: (InvestmentRecord) -> Unit,
    onDelete: (InvestmentRecord) -> Unit
) {
    var categoryFilter by remember { mutableStateOf("ALL") }
    val allNonSipList = remember(state.investments, state.legacySipInvestments) {
        state.investments.filter { it.category != "SIP" } + state.legacySipInvestments
    }
    val nonSipList = remember(allNonSipList, categoryFilter) {
        if (categoryFilter == "ALL") allNonSipList else allNonSipList.filter { it.category == categoryFilter }
    }
    val (pnl, pct) = FinancialCalculators.investmentReturns(state.totalNonSipInvestmentCost, state.totalNonSipInvestmentValue)
    val hPad = if (isWide) 24.dp else 16.dp

    val categorySlices = remember(state.investmentByCategory) {
        state.investmentByCategory.entries.mapIndexed { idx, e ->
            ChartSlice(e.key.replace('_', ' '), e.value, defaultChartPalette[idx % defaultChartPalette.size])
        }
    }
    val institutionSlices = remember(state.investmentByInstitution) {
        state.investmentByInstitution.entries.take(6).mapIndexed { idx, e ->
            ChartSlice(e.key, e.value, defaultChartPalette[idx % defaultChartPalette.size])
        }
    }

    val renderInvCard: @Composable (InvestmentRecord) -> Unit = { inv ->
        val (invPnl, invPct) = FinancialCalculators.investmentReturns(inv.investedAmount, inv.currentValue)
        val flows = state.investmentTxns
            .filter { it.investmentId == inv.id }
            .map { t ->
                val signed = if (t.txnType == "WITHDRAWAL" || t.txnType == "DIVIDEND") t.amount else -t.amount
                t.txnDate to signed
            } + listOf(IndianFormatters.todayIso() to inv.currentValue)
        val xirr = FinancialCalculators.calculateXirrPercent(flows)

        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(inv.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            buildList {
                                add(if (inv.category == "OTHER" && inv.customCategory.isNotBlank()) inv.customCategory else inv.category.replace('_', ' '))
                                add(inv.provider)
                                if (inv.tickerSymbol.isNotBlank()) add(inv.tickerSymbol)
                                if (inv.folioNumber.isNotBlank()) add("Folio ${IndianFormatters.maskReference(inv.folioNumber)}")
                            }.joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(
                        text = IndianFormatters.formatPercent(invPct, true),
                        backgroundColor = if (invPnl >= 0) PositiveGreenContainer else NegativeRedContainer,
                        contentColor = if (invPnl >= 0) PositiveGreen else NegativeRed
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Current Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(IndianFormatters.formatInr(inv.currentValue, hide), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("Invested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(IndianFormatters.formatInr(inv.investedAmount, hide), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Text(
                    "P/L: ${IndianFormatters.formatInr(invPnl, hide)}" +
                        (xirr?.let { " • XIRR: ${IndianFormatters.formatPercent(it, true)}" } ?: "") +
                        (if (inv.units > 0) " • Units: ${inv.units}" else "") +
                        (if (inv.interestRate > 0) " • ${inv.interestRate}% p.a." else "") +
                        (inv.valuationDate.takeIf { it.isNotBlank() }?.let { " • Valued ${IndianFormatters.isoToDisplay(it)}" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onValuate(inv) }) { Text("Valuate") }
                    TextButton(onClick = { onAddTxn(inv) }) {
                        Icon(Icons.Outlined.Payments, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Cash Flow")
                    }
                    IconButton(onClick = { onEdit(inv) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit investment", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onDelete(inv) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete investment", tint = NegativeRed, modifier = Modifier.size(20.dp))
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    label = "Holdings (Excl. SIPs)",
                    value = IndianFormatters.formatCompactInr(state.totalNonSipInvestmentValue, hide),
                    sublabel = "Invested: ${IndianFormatters.formatCompactInr(state.totalNonSipInvestmentCost, hide)}",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Holdings P/L",
                    value = IndianFormatters.formatCompactInr(pnl, hide),
                    sublabel = IndianFormatters.formatPercent(pct, true),
                    valueColor = if (pnl >= 0) PositiveGreen else NegativeRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (categorySlices.isNotEmpty() || institutionSlices.isNotEmpty()) {
            item {
                if (isWide) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (categorySlices.isNotEmpty()) {
                            VaultCard(modifier = Modifier.weight(1f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("By Category (incl. SIPs)", style = MaterialTheme.typography.titleSmall)
                                    AllocationDonutChart(slices = categorySlices, hideBalances = hide, centerTitle = "Category")
                                }
                            }
                        }
                        if (institutionSlices.isNotEmpty()) {
                            VaultCard(modifier = Modifier.weight(1f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("By Institution / AMC", style = MaterialTheme.typography.titleSmall)
                                    AllocationDonutChart(slices = institutionSlices, hideBalances = hide, centerTitle = "Provider")
                                }
                            }
                        }
                    }
                } else if (institutionSlices.isNotEmpty()) {
                    VaultCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Portfolio by Institution / AMC", style = MaterialTheme.typography.titleSmall)
                            AllocationDonutChart(slices = institutionSlices, hideBalances = hide, centerTitle = "Provider")
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(selected = categoryFilter == "ALL", onClick = { categoryFilter = "ALL" }, label = { Text("All") })
                WealthConstants.investmentCategories.forEach { cat ->
                    FilterChip(
                        selected = categoryFilter == cat,
                        onClick = { categoryFilter = cat },
                        label = { Text(cat.replace('_', ' ')) }
                    )
                }
            }
        }
        item {
            Text(
                "SIP plans are managed separately under the SIPs tab to prevent double-counting. Combined investments (incl. SIPs): ${IndianFormatters.formatCompactInr(state.totalCombinedInvestments, hide)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (nonSipList.isEmpty()) {
            item {
                WealthEmptyState(
                    title = if (categoryFilter == "ALL") "No lump-sum investments tracked" else "No ${categoryFilter.replace('_', ' ')} holdings",
                    description = "Record mutual funds, stocks, PPF, EPF, bonds, gold, or silver. Use the SIPs tab for recurring SIP plans.",
                    actionLabel = "Add Investment",
                    onAction = onAdd
                )
            }
        } else if (isWide) {
            items(nonSipList.chunked(2), key = { it.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { inv -> Box(modifier = Modifier.weight(1f)) { renderInvCard(inv) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(nonSipList, key = { it.id }) { inv -> renderInvCard(inv) }
        }
    }
}

@Composable
private fun LiabilitiesList(
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean,
    onAdd: () -> Unit,
    onEdit: (LiabilityRecord) -> Unit,
    onRepay: (LiabilityRecord) -> Unit,
    onDelete: (LiabilityRecord) -> Unit
) {
    val activeEmi = state.liabilities.filter { it.status == "ACTIVE" && it.paymentFreq == "MONTHLY" }.sumOf { it.emiAmount }
    val hPad = if (isWide) 24.dp else 16.dp

    val renderLoanCard: @Composable (LiabilityRecord) -> Unit = { loan ->
        val paidPct = if (loan.originalAmount > 0) {
            ((loan.originalAmount - loan.outstandingAmount) / loan.originalAmount).toFloat().coerceIn(0f, 1f)
        } else 0f
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(loan.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${loan.lender} • ${loan.interestRate}% p.a.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(
                        text = loan.status,
                        backgroundColor = if (loan.status == "ACTIVE") IceBlue else PositiveGreenContainer,
                        contentColor = if (loan.status == "ACTIVE") Navy900 else PositiveGreen
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Outstanding", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            IndianFormatters.formatInr(loan.outstandingAmount, hide),
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                            color = NegativeRed
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("EMI", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            IndianFormatters.formatInr(loan.emiAmount, hide),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { paidPct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                )
                Text(
                    "${(paidPct * 100).toInt()}% repaid of ${IndianFormatters.formatCompactInr(loan.originalAmount, hide)}" +
                        if (loan.nextEmiDate.isNotBlank()) " • Next EMI ${IndianFormatters.isoToDisplay(loan.nextEmiDate)}" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { onRepay(loan) }) {
                        Icon(Icons.Outlined.Payments, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Log Payment")
                    }
                    IconButton(onClick = { onEdit(loan) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit loan", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onDelete(loan) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete loan", tint = NegativeRed, modifier = Modifier.size(20.dp))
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
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    label = "Total Outstanding",
                    value = IndianFormatters.formatCompactInr(state.totalLiabilities, hide),
                    sublabel = "${state.liabilities.count { it.status == "ACTIVE" }} active loans",
                    valueColor = NegativeRed,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Monthly EMI Load",
                    value = IndianFormatters.formatCompactInr(activeEmi, hide),
                    sublabel = "Active monthly EMIs",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.liabilities.isEmpty()) {
            item {
                WealthEmptyState(
                    title = "No loans or liabilities",
                    description = "Track home, personal, vehicle, or education loans along with EMI dates and repayments.",
                    actionLabel = "Add Loan",
                    onAction = onAdd
                )
            }
        } else if (isWide) {
            items(state.liabilities.chunked(2), key = { it.first().id }) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { loan -> Box(modifier = Modifier.weight(1f)) { renderLoanCard(loan) } }
                    if (pair.size == 1) Spacer(modifier = Modifier.weight(1f))
                }
            }
        } else {
            items(state.liabilities, key = { it.id }) { loan -> renderLoanCard(loan) }
        }
    }
}

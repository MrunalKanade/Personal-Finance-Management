package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.FinancialCalculators
import com.example.core.IndianFormatters
import com.example.data.CashTransaction
import com.example.data.OtherAssetRecord
import com.example.data.SipPlan
import com.example.ui.components.MetricTile
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.WealthEmptyState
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

@Composable
fun CashTxnPortfolioList(
    txnType: String,
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean,
    onAdd: () -> Unit,
    onEdit: (CashTransaction) -> Unit,
    onDelete: (CashTransaction) -> Unit
) {
    val isIncome = txnType == "INCOME"
    val hPad = if (isWide) 24.dp else 16.dp
    var filter by remember { mutableStateOf("ALL") }
    var categoryFilter by remember { mutableStateOf("ALL") }
    var sortMode by remember { mutableStateOf("DATE_DESC") }

    val allOfType = remember(state.transactions, txnType) {
        state.transactions.filter { it.txnType == txnType }
    }
    val availableCategories = remember(allOfType) {
        allOfType.map { it.category }.distinct().sorted()
    }
    val filtered = remember(allOfType, filter, categoryFilter, sortMode) {
        val base = allOfType.filter { t ->
            val okStatus = when (filter) {
                "ACTUAL" -> t.status.ifBlank { "ACTUAL" } == "ACTUAL"
                "EXPECTED" -> t.status == "EXPECTED"
                "RECURRING" -> t.recurring
                else -> true
            }
            val okCat = categoryFilter == "ALL" || t.category == categoryFilter
            okStatus && okCat
        }
        when (sortMode) {
            "AMOUNT_DESC" -> base.sortedByDescending { it.amount }
            "DATE_ASC" -> base.sortedBy { it.txnDate }
            else -> base.sortedByDescending { it.txnDate }
        }
    }

    val actualMonthTotal = if (isIncome) state.monthlyIncome else state.monthlyExpenses
    val expectedMonthTotal = if (isIncome) state.expectedMonthlyIncome else state.expectedMonthlyExpenses

    val renderCard: @Composable (CashTransaction) -> Unit = { t ->
        val effectiveStatus = t.status.ifBlank { "ACTUAL" }
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            t.description.ifBlank { t.category },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${t.category} • ${IndianFormatters.isoToDisplay(t.txnDate)} • ${t.paymentMethod}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        "${if (isIncome) "+" else "-"}${IndianFormatters.formatInr(t.amount, hide)}",
                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                        color = if (isIncome) PositiveGreen else NegativeRed
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(
                            text = if (effectiveStatus == "EXPECTED") "EXPECTED" else "ACTUAL",
                            backgroundColor = if (effectiveStatus == "EXPECTED") WarningAmberContainer else PositiveGreenContainer,
                            contentColor = if (effectiveStatus == "EXPECTED") WarningAmber else PositiveGreen
                        )
                        if (t.recurring) {
                            StatusPill(
                                text = t.recurringFreq.ifBlank { "MONTHLY" },
                                backgroundColor = IceBlue,
                                contentColor = Navy900
                            )
                        }
                    }
                    Row {
                        IconButton(onClick = { onEdit(t) }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit transaction", modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDelete(t) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete transaction", tint = NegativeRed, modifier = Modifier.size(20.dp))
                        }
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
                    label = if (isIncome) "Actual Income" else "Actual Expenses",
                    value = IndianFormatters.formatCompactInr(actualMonthTotal, hide),
                    sublabel = IndianFormatters.monthKeyToLabel(state.selectedMonthKey),
                    valueColor = if (isIncome) PositiveGreen else NegativeRed,
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Expected / Planned",
                    value = IndianFormatters.formatCompactInr(expectedMonthTotal, hide),
                    sublabel = "${allOfType.count { it.recurring }} recurring items",
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("ALL" to "All", "ACTUAL" to "Actual", "EXPECTED" to "Expected", "RECURRING" to "Recurring").forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
                listOf("DATE_DESC" to "Newest", "AMOUNT_DESC" to "Highest ₹", "DATE_ASC" to "Oldest").forEach { (key, label) ->
                    FilterChip(
                        selected = sortMode == key,
                        onClick = { sortMode = key },
                        label = { Text(label) }
                    )
                }
            }
        }
        if (availableCategories.size > 1) {
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(selected = categoryFilter == "ALL", onClick = { categoryFilter = "ALL" }, label = { Text("All Categories") })
                    availableCategories.forEach { cat ->
                        FilterChip(selected = categoryFilter == cat, onClick = { categoryFilter = cat }, label = { Text(cat) })
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                WealthEmptyState(
                    title = if (isIncome) "No income records" else "No expense records",
                    description = if (isIncome) "Add salary, rental, business, FD interest, or investment income with Actual vs Expected status."
                    else "Add household, bills, electricity & water, insurance, property maintenance, taxes, or EMIs.",
                    actionLabel = if (isIncome) "Add Income" else "Add Expense",
                    onAction = onAdd
                )
            }
        } else if (isWide) {
            items(filtered.chunked(2), key = { it.first().id }) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { Box(Modifier.weight(1f)) { renderCard(it) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(filtered, key = { it.id }) { renderCard(it) }
        }
    }
}

@Composable
fun SipPlansList(
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean,
    onAdd: () -> Unit,
    onViewDetails: (SipPlan) -> Unit,
    onChangeAmount: (SipPlan) -> Unit,
    onValuate: (SipPlan) -> Unit,
    onRequestStatusChange: (SipPlan, String) -> Unit,
    onEdit: (SipPlan) -> Unit,
    onDelete: (SipPlan) -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    var statusFilter by remember { mutableStateOf("ALL") }
    var searchQuery by remember { mutableStateOf("") }

    val filteredPlans = remember(state.sipPlans, statusFilter, searchQuery) {
        state.sipPlans.filter { sip ->
            val okStatus = statusFilter == "ALL" || sip.status == statusFilter
            val q = searchQuery.trim()
            val okQuery = q.isBlank() ||
                sip.name.contains(q, true) ||
                sip.fundName.contains(q, true) ||
                sip.provider.contains(q, true) ||
                sip.folioNumber.contains(q, true) ||
                sip.schemeCategory.contains(q, true)
            okStatus && okQuery
        }
    }

    val renderCard: @Composable (SipPlan) -> Unit = { sip ->
        val summary = state.sipSummaries[sip.id] ?: FinancialCalculators.calculateSipSummary(
            plan = sip,
            installments = state.sipInstallments,
            selectedMonthKey = state.selectedMonthKey
        )
        val (bg, fg) = sipStatusColors(sip.status)
        VaultCard(onClick = { onViewDetails(sip) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(sip.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            listOf(sip.fundName, sip.provider, sip.schemeCategory, "${sip.frequency} • Day ${sip.installmentDay}")
                                .filter { it.isNotBlank() }
                                .joinToString(" • "),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(sip.status, bg, fg)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Actual Invested", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(IndianFormatters.formatInr(summary.actualInvested, hide), style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Market Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(IndianFormatters.formatInr(summary.currentValue, hide), style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("P/L", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            IndianFormatters.formatPercent(summary.returnPct, true),
                            style = MaterialTheme.typography.bodyLarge.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold),
                            color = if (summary.profitLoss >= 0) PositiveGreen else NegativeRed
                        )
                    }
                }
                Text(
                    "Cycle: ${IndianFormatters.formatInr(sip.monthlyAmount, hide)}" +
                        " • ${summary.paidCount} paid / ${summary.pendingCount} pending" +
                        (if (summary.missedCount > 0) " / ${summary.missedCount} missed" else "") +
                        (summary.nextInstallmentDate?.let { " • Next ${IndianFormatters.isoToDisplay(it)}" } ?: "") +
                        (sip.folioNumber.takeIf { it.isNotBlank() }?.let { " • Folio ${IndianFormatters.maskReference(it)}" } ?: ""),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { onViewDetails(sip) }) {
                        Icon(Icons.Outlined.CalendarMonth, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("History")
                    }
                    TextButton(onClick = { onChangeAmount(sip) }) {
                        Icon(Icons.AutoMirrored.Outlined.TrendingUp, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(4.dp))
                        Text("Amount")
                    }
                    TextButton(onClick = { onValuate(sip) }) { Text("Valuate") }
                    if (sip.status == "ACTIVE" || sip.status == "UPCOMING" || sip.status == "DUE") {
                        TextButton(onClick = { onRequestStatusChange(sip, "PAUSED") }) { Text("Pause") }
                    } else if (sip.status == "PAUSED") {
                        TextButton(onClick = { onRequestStatusChange(sip, "ACTIVE") }) {
                            Text("Resume", color = PositiveGreen)
                        }
                    }
                    if (sip.status != "CANCELLED" && sip.status != "COMPLETED") {
                        TextButton(onClick = { onRequestStatusChange(sip, "CANCELLED") }) {
                            Text("Cancel", color = WarningAmber)
                        }
                    }
                    IconButton(onClick = { onEdit(sip) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit SIP", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onDelete(sip) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete SIP", tint = NegativeRed, modifier = Modifier.size(20.dp))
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
            SipDashboardHeader(state = state, hide = hide, isWide = isWide)
        }
        if (state.sipPlans.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search SIPs by name, AMC, category or folio") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "ACTIVE" to "Active", "UPCOMING" to "Upcoming", "DUE" to "Due", "PAUSED" to "Paused", "COMPLETED" to "Completed", "CANCELLED" to "Cancelled").forEach { (k, label) ->
                        FilterChip(selected = statusFilter == k, onClick = { statusFilter = k }, label = { Text(label) })
                    }
                }
            }
        }
        if (state.sipPlans.isEmpty()) {
            item {
                WealthEmptyState(
                    title = "No automated SIP plans",
                    description = "Create a weekly, monthly, or quarterly SIP plan to auto-generate schedules, step up future amounts safely, and track actual vs scheduled investments.",
                    actionLabel = "Add SIP Plan",
                    onAction = onAdd
                )
            }
        } else if (filteredPlans.isEmpty()) {
            item {
                VaultCard {
                    Text(
                        "No SIP plans match your current filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (isWide) {
            items(filteredPlans.chunked(2), key = { it.first().id }) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { Box(Modifier.weight(1f)) { renderCard(it) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(filteredPlans, key = { it.id }) { renderCard(it) }
        }
    }
}

@Composable
fun SavingsPortfolioTab(
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean,
    onEditSavings: () -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    val savingsTransfers = remember(state.transactions) {
        state.transactions
            .filter { it.txnType == "TRANSFER" }
            .sortedByDescending { it.txnDate }
            .take(15)
    }

    LazyColumn(
        contentPadding = PaddingValues(start = hPad, end = hPad, top = 16.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MetricTile(
                    label = "Liquid Savings Balance",
                    value = IndianFormatters.formatCompactInr(state.savingsBalance, hide),
                    sublabel = "Bank / cash reserve",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Monthly Net Saved",
                    value = IndianFormatters.formatCompactInr(state.monthlySavings, hide),
                    sublabel = "Actual income − expenses",
                    valueColor = if (state.monthlySavings >= 0) PositiveGreen else NegativeRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            VaultCard {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Update Current Savings Balance", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Included directly in Total Assets and Net Worth.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(onClick = onEditSavings) {
                        Text("Edit Balance")
                    }
                }
            }
        }
        item {
            Text("Recent Transfers & Savings Deposits", style = MaterialTheme.typography.titleSmall)
        }
        if (savingsTransfers.isEmpty()) {
            item {
                VaultCard {
                    Text(
                        "No internal bank transfers or savings deposits logged yet. Record them under Cash Flow → Transfers.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(savingsTransfers, key = { it.id }) { t ->
                VaultCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(t.description.ifBlank { t.category }, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${IndianFormatters.isoToDisplay(t.txnDate)} • ${t.paymentMethod}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            IndianFormatters.formatInr(t.amount, hide),
                            style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OtherAssetsList(
    state: WealthUiState,
    hide: Boolean,
    isWide: Boolean,
    onAdd: () -> Unit,
    onEdit: (OtherAssetRecord) -> Unit,
    onDelete: (OtherAssetRecord) -> Unit
) {
    val hPad = if (isWide) 24.dp else 16.dp
    val totalCost = state.otherAssets.sumOf { it.purchaseValue }
    val diff = state.totalOtherAssets - totalCost

    val renderCard: @Composable (OtherAssetRecord) -> Unit = { asset ->
        VaultCard {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(asset.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            asset.category.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() } +
                                if (asset.purchaseDate.isNotBlank()) " • Acquired ${IndianFormatters.isoToDisplay(asset.purchaseDate)}" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    StatusPill(asset.category.replace('_', ' '), IceBlue, Navy900)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("Current Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(IndianFormatters.formatInr(asset.currentValue, hide), style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold))
                    }
                    if (asset.purchaseValue > 0.0) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Purchase Cost", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(IndianFormatters.formatInr(asset.purchaseValue, hide), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (asset.notes.isNotBlank()) {
                    Text(asset.notes, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    IconButton(onClick = { onEdit(asset) }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit asset", modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = { onDelete(asset) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete asset", tint = NegativeRed, modifier = Modifier.size(20.dp))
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
                    label = "Total Other Assets",
                    value = IndianFormatters.formatCompactInr(state.totalOtherAssets, hide),
                    sublabel = "${state.otherAssets.size} items",
                    modifier = Modifier.weight(1f)
                )
                MetricTile(
                    label = "Value vs Cost",
                    value = IndianFormatters.formatCompactInr(diff, hide),
                    sublabel = "Cost: ${IndianFormatters.formatCompactInr(totalCost, hide)}",
                    valueColor = if (diff >= 0) PositiveGreen else NegativeRed,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (state.otherAssets.isEmpty()) {
            item {
                WealthEmptyState(
                    title = "No other assets tracked",
                    description = "Add vehicles, jewelry, collectibles, receivables, or business equity so your net worth is complete.",
                    actionLabel = "Add Asset",
                    onAction = onAdd
                )
            }
        } else if (isWide) {
            items(state.otherAssets.chunked(2), key = { it.first().id }) { pair ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    pair.forEach { Box(Modifier.weight(1f)) { renderCard(it) } }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        } else {
            items(state.otherAssets, key = { it.id }) { renderCard(it) }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.IndianFormatters
import com.example.ui.components.AllocationDonutChart
import com.example.ui.components.ChartSlice
import com.example.ui.components.MetricTile
import com.example.ui.components.PairedBarChart
import com.example.ui.components.TrendLineChart
import com.example.ui.components.VaultCard
import com.example.ui.components.VaultSectionHeader
import com.example.ui.components.defaultChartPalette
import com.example.ui.theme.ChartBlue
import com.example.ui.theme.ChartGold
import com.example.ui.theme.ChartNavy
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.Gold400
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.Navy800
import com.example.ui.theme.Navy900
import com.example.ui.theme.Navy950
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.PositiveGreen
import com.example.ui.viewmodel.WealthUiState
import com.example.ui.viewmodel.WealthViewModel

/**
 * Portfolio sub-tab indices (kept in sync with PortfolioScreen):
 * 0=Income, 1=Expenses, 2=Properties, 3=Fixed Deposits, 4=Investments,
 * 5=SIPs, 6=Savings, 7=Loans, 8=Other Assets.
 */
@Composable
fun DashboardScreen(
    state: WealthUiState,
    viewModel: WealthViewModel,
    onSelectPeriod: (String, String, String) -> Unit,
    onToggleHideBalances: () -> Unit,
    onCaptureSnapshot: () -> Unit,
    onNavigateTab: (Int) -> Unit,
    onNavigatePortfolioSection: (Int) -> Unit,
    onEditSavings: (Double) -> Unit,
    onOpenSettingsProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hide = state.hideBalances
    val showQuickActions = state.profile?.dashShowQuickActions ?: true
    val showCharts = state.profile?.dashShowCharts ?: true
    val showRecentActivity = state.profile?.dashShowRecentActivity ?: true

    var showSavingsDialog by remember { mutableStateOf(false) }
    var showNetWorthBreakdown by remember { mutableStateOf(false) }
    var showCustomPeriod by remember { mutableStateOf(false) }

    // Quick-action real creation dialogs directly on Dashboard
    var qaTxnType by remember { mutableStateOf<String?>(null) }
    var showQaSip by remember { mutableStateOf(false) }
    var showQaInvestment by remember { mutableStateOf(false) }
    var showQaFd by remember { mutableStateOf(false) }
    var showQaProperty by remember { mutableStateOf(false) }
    var showQaLoan by remember { mutableStateOf(false) }

    val assetSlices = remember(
        state.totalPropertyValue,
        state.totalFdPrincipal,
        state.totalNonSipInvestmentValue,
        state.totalSipCurrentValue,
        state.savingsBalance,
        state.totalOtherAssets
    ) {
        buildList {
            add(ChartSlice("Properties", state.totalPropertyValue, ChartNavy))
            add(ChartSlice("Investments", state.totalNonSipInvestmentValue, ChartBlue))
            if (state.totalSipCurrentValue > 0.0) {
                add(ChartSlice("SIPs", state.totalSipCurrentValue, Color(0xFF4F46E5)))
            }
            add(ChartSlice("Fixed Deposits", state.totalFdPrincipal, ChartGold))
            add(ChartSlice("Savings", state.savingsBalance, ChartTeal))
            if (state.totalOtherAssets > 0.0) {
                add(ChartSlice("Other Assets", state.totalOtherAssets, Color(0xFF64748B)))
            }
        }
    }

    val investmentSlices = remember(state.investmentByCategory) {
        state.investmentByCategory.entries.mapIndexed { idx, entry ->
            ChartSlice(
                label = entry.key.replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() },
                value = entry.value,
                color = defaultChartPalette[idx % defaultChartPalette.size]
            )
        }
    }

    val netWorthPoints = remember(state.snapshots) {
        state.snapshots.sortedBy { it.monthKey }.map {
            IndianFormatters.monthKeyToLabel(it.monthKey).take(3) to it.netWorth
        }
    }

    val savingsTrendPoints = remember(state.monthlySavingsTrendPoints) {
        state.monthlySavingsTrendPoints.map { it.label to it.savings }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isWide = maxWidth >= 820.dp

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isWide) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Greeting Header + Avatar Shortcut + Notification Bell
            item {
                DashboardGreetingHeader(
                    displayName = state.profile?.displayName.orEmpty(),
                    photoLocalUri = state.profile?.photoLocalUri.orEmpty(),
                    overdueCount = state.overdueReminderCount,
                    onAvatarClick = onOpenSettingsProfile,
                    onBellClick = { onNavigateTab(3) }
                )
            }

            // Executive Net Worth Hero Card (tap for full Net Worth Breakdown modal)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Navy900,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showNetWorthBreakdown = true }
                        .testTag("dash_net_worth_hero")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(Navy950, Navy900, Navy800)))
                            .padding(if (isWide) 24.dp else 20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("CURRENT NET WORTH • TAP FOR BREAKDOWN", style = MaterialTheme.typography.labelSmall, color = Gold400)
                                    Text(
                                        text = IndianFormatters.formatInr(state.netWorth, hide),
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontFamily = MonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = Color.White,
                                        maxLines = 1
                                    )
                                    if (!hide) {
                                        Text(
                                            text = "${IndianFormatters.formatCompactInr(state.netWorth)} • Current Value (excludes period filter)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(0xFFCBD5E1)
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = Gold400.copy(alpha = 0.2f),
                                        modifier = Modifier
                                            .clickable(onClick = onCaptureSnapshot)
                                            .testTag("save_snapshot_button")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Outlined.BookmarkAdd, contentDescription = null, tint = Gold400, modifier = Modifier.size(16.dp))
                                            Text("Snapshot", style = MaterialTheme.typography.labelSmall, color = Gold400)
                                        }
                                    }
                                    IconButton(
                                        onClick = onToggleHideBalances,
                                        modifier = Modifier.testTag("hero_privacy_toggle")
                                    ) {
                                        Icon(
                                            imageVector = if (hide) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                            contentDescription = "Toggle balance visibility",
                                            tint = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Period Filter Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Period Flow Filter • ${state.periodLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    DashboardPeriodFilterRow(
                        selectedPeriod = state.dashboardPeriod,
                        customLabel = state.periodLabel,
                        onSelectPeriod = { p -> onSelectPeriod(p, "", "") },
                        onRequestCustom = { showCustomPeriod = true }
                    )
                }
            }

            // 8 Clickable KPI Cards (4 Current Values + 4 Period Flow / Performance)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    VaultSectionHeader(
                        title = "Key Metrics",
                        subtitle = "Current asset values vs ${state.periodLabel} cash flow",
                        actionLabel = "Portfolio",
                        onAction = { onNavigatePortfolioSection(2) }
                    )
                    if (isWide) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricTile(
                                label = "Net Worth",
                                value = IndianFormatters.formatCompactInr(state.netWorth, hide),
                                sublabel = "Tap for breakdown",
                                icon = Icons.Outlined.AccountBalanceWallet,
                                accentColor = ChartNavy,
                                modifier = Modifier.weight(1f).testTag("kpi_net_worth"),
                                onClick = { showNetWorthBreakdown = true }
                            )
                            MetricTile(
                                label = "Total Assets",
                                value = IndianFormatters.formatCompactInr(state.totalAssets, hide),
                                sublabel = "Current value",
                                icon = Icons.Outlined.AccountBalance,
                                accentColor = ChartGold,
                                modifier = Modifier.weight(1f).testTag("kpi_total_assets"),
                                onClick = { onNavigatePortfolioSection(2) }
                            )
                            MetricTile(
                                label = "Total Liabilities",
                                value = IndianFormatters.formatCompactInr(state.totalLiabilities, hide),
                                sublabel = "${state.liabilities.count { it.status == "ACTIVE" }} active loans",
                                valueColor = if (state.totalLiabilities > 0) NegativeRed else MaterialTheme.colorScheme.onSurface,
                                icon = Icons.Outlined.CreditCard,
                                accentColor = NegativeRed,
                                modifier = Modifier.weight(1f).testTag("kpi_liabilities"),
                                onClick = { onNavigatePortfolioSection(7) }
                            )
                            MetricTile(
                                label = "Investments Cost",
                                value = IndianFormatters.formatCompactInr(state.totalCombinedInvested, hide),
                                sublabel = "Holdings + SIP paid",
                                icon = Icons.AutoMirrored.Outlined.ShowChart,
                                accentColor = ChartBlue,
                                modifier = Modifier.weight(1f).testTag("kpi_invested_cost"),
                                onClick = { onNavigatePortfolioSection(4) }
                            )
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricTile(
                                label = "Current Investment Value",
                                value = IndianFormatters.formatCompactInr(state.totalCombinedInvestments, hide),
                                sublabel = "P/L ${IndianFormatters.formatPercent(state.investmentReturnPct, true)}",
                                valueColor = if (state.investmentProfitLoss >= 0) PositiveGreen else NegativeRed,
                                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                                accentColor = if (state.investmentProfitLoss >= 0) PositiveGreen else NegativeRed,
                                modifier = Modifier.weight(1f).testTag("kpi_investment_value"),
                                onClick = { onNavigatePortfolioSection(4) }
                            )
                            MetricTile(
                                label = "Income (${state.periodLabel})",
                                value = IndianFormatters.formatCompactInr(state.periodIncome, hide),
                                sublabel = if (state.expectedPeriodIncome > 0) "Exp: ${IndianFormatters.formatCompactInr(state.expectedPeriodIncome, hide)}" else "Actual confirmed",
                                valueColor = PositiveGreen,
                                modifier = Modifier.weight(1f).testTag("kpi_period_income"),
                                onClick = { onNavigatePortfolioSection(0) }
                            )
                            MetricTile(
                                label = "Expenses (${state.periodLabel})",
                                value = IndianFormatters.formatCompactInr(state.periodExpenses, hide),
                                sublabel = if (state.expectedPeriodExpenses > 0) "Exp: ${IndianFormatters.formatCompactInr(state.expectedPeriodExpenses, hide)}" else "Actual confirmed",
                                valueColor = NegativeRed,
                                modifier = Modifier.weight(1f).testTag("kpi_period_expenses"),
                                onClick = { onNavigatePortfolioSection(1) }
                            )
                            MetricTile(
                                label = "Savings (${state.periodLabel})",
                                value = IndianFormatters.formatCompactInr(state.periodSavings, hide),
                                sublabel = if (state.periodIncome > 0) {
                                    "Rate: ${IndianFormatters.formatPercent((state.periodSavings / state.periodIncome) * 100.0)}"
                                } else "Liquid: ${IndianFormatters.formatCompactInr(state.savingsBalance, hide)}",
                                valueColor = if (state.periodSavings >= 0) PositiveGreen else NegativeRed,
                                icon = Icons.Outlined.Savings,
                                accentColor = ChartTeal,
                                modifier = Modifier.weight(1f).testTag("kpi_period_savings"),
                                onClick = { showSavingsDialog = true }
                            )
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Net Worth", IndianFormatters.formatCompactInr(state.netWorth, hide), "Tap for breakdown", Icons.Outlined.AccountBalanceWallet, accentColor = ChartNavy, modifier = Modifier.weight(1f).testTag("kpi_net_worth"), onClick = { showNetWorthBreakdown = true })
                            MetricTile("Total Assets", IndianFormatters.formatCompactInr(state.totalAssets, hide), "Current value", Icons.Outlined.AccountBalance, accentColor = ChartGold, modifier = Modifier.weight(1f).testTag("kpi_total_assets"), onClick = { onNavigatePortfolioSection(2) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Total Liabilities", IndianFormatters.formatCompactInr(state.totalLiabilities, hide), "${state.liabilities.count { it.status == "ACTIVE" }} active loans", valueColor = if (state.totalLiabilities > 0) NegativeRed else MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f).testTag("kpi_liabilities"), onClick = { onNavigatePortfolioSection(7) })
                            MetricTile("Investments Cost", IndianFormatters.formatCompactInr(state.totalCombinedInvested, hide), "Holdings + SIP paid", modifier = Modifier.weight(1f).testTag("kpi_invested_cost"), onClick = { onNavigatePortfolioSection(4) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Investment Value", IndianFormatters.formatCompactInr(state.totalCombinedInvestments, hide), "P/L ${IndianFormatters.formatPercent(state.investmentReturnPct, true)}", valueColor = if (state.investmentProfitLoss >= 0) PositiveGreen else NegativeRed, modifier = Modifier.weight(1f).testTag("kpi_investment_value"), onClick = { onNavigatePortfolioSection(4) })
                            MetricTile("Period Income", IndianFormatters.formatCompactInr(state.periodIncome, hide), state.periodLabel, valueColor = PositiveGreen, modifier = Modifier.weight(1f).testTag("kpi_period_income"), onClick = { onNavigatePortfolioSection(0) })
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile("Period Expenses", IndianFormatters.formatCompactInr(state.periodExpenses, hide), state.periodLabel, valueColor = NegativeRed, modifier = Modifier.weight(1f).testTag("kpi_period_expenses"), onClick = { onNavigatePortfolioSection(1) })
                            MetricTile("Period Savings", IndianFormatters.formatCompactInr(state.periodSavings, hide), if (state.periodIncome > 0) "Rate ${IndianFormatters.formatPercent((state.periodSavings / state.periodIncome) * 100.0)}" else "Tap to edit liquid", valueColor = if (state.periodSavings >= 0) PositiveGreen else NegativeRed, modifier = Modifier.weight(1f).testTag("kpi_period_savings"), onClick = { showSavingsDialog = true })
                        }
                    }
                }
            }

            // Quick Actions (respects Appearance toggle)
            if (showQuickActions) {
                item {
                    DashboardQuickActionsRow(
                        onAddIncome = { qaTxnType = "INCOME" },
                        onAddExpense = { qaTxnType = "EXPENSE" },
                        onAddSip = { showQaSip = true },
                        onAddInvestment = { showQaInvestment = true },
                        onAddFd = { showQaFd = true },
                        onAddProperty = { showQaProperty = true },
                        onAddLoan = { showQaLoan = true }
                    )
                }
            }

            // Charts & Visualizations (respects Appearance toggle)
            if (showCharts) {
                if (isWide) {
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            VaultCard(modifier = Modifier.weight(1f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader("Net Worth Trend", "${state.snapshots.size} snapshots", "Save", onCaptureSnapshot)
                                    TrendLineChart(points = netWorthPoints, lineColor = ChartBlue, hideBalances = hide)
                                }
                            }
                            VaultCard(modifier = Modifier.weight(1f), onClick = { onNavigateTab(2) }) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader("Income vs Expenses (6M)", "Actual confirmed cash flow")
                                    PairedBarChart(points = state.lastSixMonthFlows, hideBalances = hide)
                                }
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            VaultCard(modifier = Modifier.weight(1f), onClick = { onNavigatePortfolioSection(2) }) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader("Asset Distribution", "No SIP double-counting")
                                    AllocationDonutChart(slices = assetSlices, hideBalances = hide, centerTitle = "Assets")
                                }
                            }
                            VaultCard(modifier = Modifier.weight(1f), onClick = { onNavigatePortfolioSection(4) }) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader("Investment Allocation", "Holdings + SIPs")
                                    AllocationDonutChart(slices = investmentSlices, hideBalances = hide, centerTitle = "Invested")
                                }
                            }
                        }
                    }
                    item {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            InvestmentPerformanceCard(
                                investedCost = state.totalCombinedInvested,
                                currentValue = state.totalCombinedInvestments,
                                hide = hide,
                                onClick = { onNavigatePortfolioSection(4) },
                                modifier = Modifier.weight(1f)
                            )
                            VaultCard(modifier = Modifier.weight(1f)) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader("Monthly Savings Trend (6M)", "Income minus expenses")
                                    TrendLineChart(points = savingsTrendPoints, lineColor = ChartTeal, hideBalances = hide)
                                }
                            }
                        }
                    }
                    item {
                        VaultCard(onClick = { onNavigatePortfolioSection(5) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                VaultSectionHeader("SIP Contributions (Paid vs Scheduled)", "Last 6 months • tap to manage SIPs")
                                SipContributionBarChart(points = state.sipContributionPoints, hideBalances = hide)
                            }
                        }
                    }
                } else {
                    item {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                VaultSectionHeader("Net Worth Trend", "${state.snapshots.size} snapshots", "Save", onCaptureSnapshot)
                                TrendLineChart(points = netWorthPoints, lineColor = ChartBlue, hideBalances = hide)
                            }
                        }
                    }
                    item {
                        VaultCard(onClick = { onNavigateTab(2) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                VaultSectionHeader("Income vs Expenses (6M)", "Actual confirmed cash flow")
                                PairedBarChart(points = state.lastSixMonthFlows, hideBalances = hide)
                            }
                        }
                    }
                    item {
                        VaultCard(onClick = { onNavigatePortfolioSection(2) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                VaultSectionHeader("Asset Distribution", "No SIP double-counting")
                                AllocationDonutChart(slices = assetSlices, hideBalances = hide, centerTitle = "Assets")
                            }
                        }
                    }
                    if (investmentSlices.isNotEmpty()) {
                        item {
                            VaultCard(onClick = { onNavigatePortfolioSection(4) }) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    VaultSectionHeader("Investment Allocation", "Holdings + SIPs")
                                    AllocationDonutChart(slices = investmentSlices, hideBalances = hide, centerTitle = "Invested")
                                }
                            }
                        }
                    }
                    item {
                        InvestmentPerformanceCard(
                            investedCost = state.totalCombinedInvested,
                            currentValue = state.totalCombinedInvestments,
                            hide = hide,
                            onClick = { onNavigatePortfolioSection(4) }
                        )
                    }
                    item {
                        VaultCard {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                VaultSectionHeader("Monthly Savings Trend (6M)", "Income minus expenses")
                                TrendLineChart(points = savingsTrendPoints, lineColor = ChartTeal, hideBalances = hide)
                            }
                        }
                    }
                    item {
                        VaultCard(onClick = { onNavigatePortfolioSection(5) }) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                VaultSectionHeader("SIP Contributions (Paid vs Scheduled)", "Last 6 months")
                                SipContributionBarChart(points = state.sipContributionPoints, hideBalances = hide)
                            }
                        }
                    }
                }
            }

            // Upcoming Financial Activities & Recent Activity
            if (isWide) {
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        UpcomingFinancialActivitiesCard(
                            state = state,
                            hide = hide,
                            onNavigate = { tab, sub ->
                                if (tab == 1 && sub != null) onNavigatePortfolioSection(sub) else onNavigateTab(tab)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (showRecentActivity) {
                            RecentActivityCard(
                                state = state,
                                hide = hide,
                                onNavigate = onNavigateTab,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                item {
                    UpcomingFinancialActivitiesCard(
                        state = state,
                        hide = hide,
                        onNavigate = { tab, sub ->
                            if (tab == 1 && sub != null) onNavigatePortfolioSection(sub) else onNavigateTab(tab)
                        }
                    )
                }
                if (showRecentActivity) {
                    item {
                        RecentActivityCard(state = state, hide = hide, onNavigate = onNavigateTab)
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showNetWorthBreakdown) {
        NetWorthBreakdownDialog(state = state, hide = hide, onDismiss = { showNetWorthBreakdown = false })
    }

    if (showCustomPeriod) {
        CustomDateRangeDialog(
            initialStart = state.customStartIso,
            initialEnd = state.customEndIso,
            onApply = { s, e ->
                onSelectPeriod("CUSTOM", s, e)
                showCustomPeriod = false
            },
            onDismiss = { showCustomPeriod = false }
        )
    }

    if (showSavingsDialog) {
        SavingsBalanceDialog(
            currentBalance = state.savingsBalance,
            onSave = {
                onEditSavings(it)
                showSavingsDialog = false
            },
            onDismiss = { showSavingsDialog = false }
        )
    }

    // Real Quick-Action Creation Dialogs
    qaTxnType?.let { type ->
        PortfolioTxnFormDialog(
            txnType = type,
            existing = null,
            onSave = {
                viewModel.saveTransaction(it)
                qaTxnType = null
            },
            onDismiss = { qaTxnType = null }
        )
    }
    if (showQaSip) {
        SipPlanFormDialog(
            existing = null,
            onSave = {
                viewModel.saveSipPlan(it)
                showQaSip = false
            },
            onDismiss = { showQaSip = false }
        )
    }
    if (showQaInvestment) {
        InvestmentFormDialog(
            existing = null,
            onSave = {
                viewModel.saveInvestment(it)
                showQaInvestment = false
            },
            onDismiss = { showQaInvestment = false }
        )
    }
    if (showQaFd) {
        FixedDepositFormDialog(
            existing = null,
            onSave = {
                viewModel.saveFixedDeposit(it)
                showQaFd = false
            },
            onDismiss = { showQaFd = false }
        )
    }
    if (showQaProperty) {
        PropertyFormDialog(
            existing = null,
            onSave = {
                viewModel.saveProperty(it)
                showQaProperty = false
            },
            onDismiss = { showQaProperty = false }
        )
    }
    if (showQaLoan) {
        LiabilityFormDialog(
            existing = null,
            onSave = {
                viewModel.saveLiability(it)
                showQaLoan = false
            },
            onDismiss = { showQaLoan = false }
        )
    }
}

@Composable
fun SavingsBalanceDialog(
    currentBalance: Double,
    onSave: (Double) -> Unit,
    onDismiss: () -> Unit
) {
    var text by remember { mutableStateOf(if (currentBalance > 0) currentBalance.toLong().toString() else "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Savings Balance") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Enter combined liquid bank & cash savings balance in INR (₹).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; error = null },
                    label = { Text("Savings Balance (₹)") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = { if (error != null) Text(error!!) },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = text.trim().toDoubleOrNull()
                if (parsed == null || parsed < 0.0) {
                    error = "Enter a valid non-negative amount."
                } else {
                    onSave(parsed)
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

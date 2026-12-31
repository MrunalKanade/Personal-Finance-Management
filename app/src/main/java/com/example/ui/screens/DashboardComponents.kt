package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.Autorenew
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.core.IndianFormatters
import com.example.ui.components.DatePickerField
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultCard
import com.example.ui.components.VaultSectionHeader
import com.example.ui.theme.ChartBlue
import com.example.ui.theme.ChartTeal
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NegativeRed
import com.example.ui.theme.NegativeRedContainer
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenContainer
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer
import com.example.ui.viewmodel.SipContributionPoint
import com.example.ui.viewmodel.WealthUiState
import java.util.Calendar

@Composable
fun DashboardGreetingHeader(
    displayName: String,
    photoLocalUri: String,
    overdueCount: Int,
    onAvatarClick: () -> Unit,
    onBellClick: () -> Unit
) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val greeting = when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
    val firstName = displayName.trim().substringBefore(" ").ifBlank { "Owner" }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onAvatarClick)
                .testTag("dashboard_avatar_btn"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (photoLocalUri.isNotBlank()) {
                AsyncImage(
                    model = Uri.parse(photoLocalUri),
                    contentDescription = "Profile avatar",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Person,
                        contentDescription = "Open Settings Profile",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column {
                Text(
                    "$greeting, $firstName",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    IndianFormatters.isoToDisplay(IndianFormatters.todayIso()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(
            onClick = onBellClick,
            modifier = Modifier.testTag("dashboard_bell_btn")
        ) {
            if (overdueCount > 0) {
                BadgedBox(badge = { Badge { Text("$overdueCount") } }) {
                    Icon(Icons.Outlined.NotificationsActive, contentDescription = "View overdue reminders")
                }
            } else {
                Icon(Icons.Outlined.Notifications, contentDescription = "View reminders")
            }
        }
    }
}

@Composable
fun DashboardPeriodFilterRow(
    selectedPeriod: String,
    customLabel: String,
    onSelectPeriod: (String) -> Unit,
    onRequestCustom: () -> Unit
) {
    val items = listOf(
        "THIS_MONTH" to "This Month",
        "LAST_MONTH" to "Last Month",
        "LAST_3_MONTHS" to "3 Months",
        "THIS_FY" to "This FY",
        "LAST_FY" to "Last FY",
        "CUSTOM" to if (selectedPeriod == "CUSTOM") customLabel else "Custom"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (key, label) ->
            FilterChip(
                selected = selectedPeriod == key,
                onClick = {
                    if (key == "CUSTOM") onRequestCustom() else onSelectPeriod(key)
                },
                label = { Text(label, maxLines = 1) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.testTag("dash_period_$key")
            )
        }
    }
}

@Composable
fun CustomDateRangeDialog(
    initialStart: String,
    initialEnd: String,
    onApply: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var start by remember { mutableStateOf(initialStart.ifBlank { IndianFormatters.todayIso().take(8) + "01" }) }
    var end by remember { mutableStateOf(initialEnd.ifBlank { IndianFormatters.todayIso() }) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Custom Period Range") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DatePickerField("Start Date", start, { start = it; error = null })
                DatePickerField("End Date", end, { end = it; error = null })
                if (error != null) Text(error!!, color = NegativeRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (!IndianFormatters.isValidIsoDate(start) || !IndianFormatters.isValidIsoDate(end)) {
                    error = "Select valid start and end dates."
                } else {
                    onApply(start, end)
                }
            }) { Text("Apply") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DashboardQuickActionsRow(
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onAddSip: () -> Unit,
    onAddInvestment: () -> Unit,
    onAddFd: () -> Unit,
    onAddProperty: () -> Unit,
    onAddLoan: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Quick Actions", style = MaterialTheme.typography.titleSmall)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            QuickActionChip("Income", Icons.AutoMirrored.Outlined.TrendingUp, PositiveGreen, "qa_income", onAddIncome)
            QuickActionChip("Expense", Icons.Outlined.CreditCard, NegativeRed, "qa_expense", onAddExpense)
            QuickActionChip("Add SIP", Icons.Outlined.Autorenew, Color(0xFF4F46E5), "qa_sip", onAddSip)
            QuickActionChip("Invest", Icons.AutoMirrored.Outlined.ShowChart, ChartBlue, "qa_invest", onAddInvestment)
            QuickActionChip("Add FD", Icons.Outlined.AccountBalance, Color(0xFFB45309), "qa_fd", onAddFd)
            QuickActionChip("Property", Icons.Outlined.HomeWork, Color(0xFF0F172A), "qa_property", onAddProperty)
            QuickActionChip("Add Loan", Icons.Outlined.AddCard, Color(0xFF64748B), "qa_loan", onAddLoan)
        }
    }
}

@Composable
private fun QuickActionChip(
    label: String,
    icon: ImageVector,
    tint: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier.testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
        }
    }
}

@Composable
fun NetWorthBreakdownDialog(
    state: WealthUiState,
    hide: Boolean,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Net Worth Breakdown") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BreakdownLine("Properties (Owned Share)", state.totalPropertyValue, hide, PositiveGreen)
                BreakdownLine("Fixed Deposits (Principal)", state.totalFdPrincipal, hide, PositiveGreen)
                BreakdownLine("Investments & SIPs", state.totalCombinedInvestments, hide, PositiveGreen)
                BreakdownLine("Liquid Savings", state.savingsBalance, hide, PositiveGreen)
                BreakdownLine("Other Assets", state.totalOtherAssets, hide, PositiveGreen)
                HorizontalDivider()
                BreakdownLine("Total Assets", state.totalAssets, hide, MaterialTheme.colorScheme.onSurface, bold = true)
                BreakdownLine("Total Liabilities (Loans)", -state.totalLiabilities, hide, NegativeRed)
                HorizontalDivider()
                BreakdownLine("Net Worth", state.netWorth, hide, ChartBlue, bold = true)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
private fun BreakdownLine(label: String, value: Double, hide: Boolean, color: Color, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            label,
            style = if (bold) MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold) else MaterialTheme.typography.bodySmall,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            IndianFormatters.formatInr(value, hide),
            style = (if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall).copy(
                fontFamily = MonoFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            ),
            color = color
        )
    }
}

@Composable
fun InvestmentPerformanceCard(
    investedCost: Double,
    currentValue: Double,
    hide: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val diff = currentValue - investedCost
    val pct = if (investedCost > 0.0) (diff / investedCost) * 100.0 else 0.0
    val ratio = if (maxOf(investedCost, currentValue) > 0.0) {
        (currentValue / maxOf(investedCost, currentValue)).toFloat().coerceIn(0f, 1f)
    } else 0f
    val costRatio = if (maxOf(investedCost, currentValue) > 0.0) {
        (investedCost / maxOf(investedCost, currentValue)).toFloat().coerceIn(0f, 1f)
    } else 0f

    VaultCard(modifier = modifier, onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VaultSectionHeader(
                title = "Investment Performance",
                subtitle = "Cost basis vs current market value",
                actionLabel = "Details",
                onAction = onClick
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Invested Cost", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(IndianFormatters.formatInr(investedCost, hide), style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
                }
                LinearProgressIndicator(
                    progress = { costRatio },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = ChartBlue.copy(alpha = 0.6f),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Current Value", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${IndianFormatters.formatInr(currentValue, hide)} (${IndianFormatters.formatPercent(pct, true)})",
                        style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                        color = if (diff >= 0) PositiveGreen else NegativeRed
                    )
                }
                LinearProgressIndicator(
                    progress = { ratio },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                    color = if (diff >= 0) PositiveGreen else NegativeRed,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
fun SipContributionBarChart(
    points: List<SipContributionPoint>,
    hideBalances: Boolean,
    modifier: Modifier = Modifier
) {
    val maxVal = points.maxOfOrNull { maxOf(it.paid, it.scheduled) } ?: 0.0
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    if (maxVal <= 0.0) {
        Box(
            modifier = modifier.fillMaxWidth().height(100.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Add a SIP plan to track Paid vs Scheduled contributions",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            MiniLegend("Scheduled", ChartBlue.copy(alpha = 0.45f))
            MiniLegend("Paid", ChartTeal)
        }
        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
            val baseY = size.height - 6.dp.toPx()
            val topY = 8.dp.toPx()
            val maxH = baseY - topY
            drawLine(gridColor, Offset(0f, baseY), Offset(size.width, baseY), strokeWidth = 1.dp.toPx())
            val slotW = size.width / points.size.coerceAtLeast(1)
            val barW = (slotW * 0.28f).coerceAtMost(18.dp.toPx())
            val gap = 4.dp.toPx()
            points.forEachIndexed { idx, pt ->
                val cx = slotW * idx + slotW / 2f
                val schH = ((pt.scheduled / maxVal) * maxH).toFloat().coerceAtLeast(if (pt.scheduled > 0) 3.dp.toPx() else 0f)
                val paidH = ((pt.paid / maxVal) * maxH).toFloat().coerceAtLeast(if (pt.paid > 0) 3.dp.toPx() else 0f)
                if (schH > 0f) {
                    drawRoundRect(
                        color = ChartBlue.copy(alpha = 0.45f),
                        topLeft = Offset(cx - barW - gap / 2f, baseY - schH),
                        size = Size(barW, schH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
                if (paidH > 0f) {
                    drawRoundRect(
                        color = ChartTeal,
                        topLeft = Offset(cx + gap / 2f, baseY - paidH),
                        size = Size(barW, paidH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
            points.forEach { pt ->
                Text(pt.label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (!hideBalances) {
            val latest = points.lastOrNull()
            if (latest != null) {
                Text(
                    "${latest.label}: Paid ${IndianFormatters.formatCompactInr(latest.paid)} / Scheduled ${IndianFormatters.formatCompactInr(latest.scheduled)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MiniLegend(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(modifier = Modifier.size(10.dp).clip(RoundedCornerShape(3.dp)).background(color))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun UpcomingFinancialActivitiesCard(
    state: WealthUiState,
    hide: Boolean,
    onNavigate: (tab: Int, portfolioSubTab: Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    VaultCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VaultSectionHeader(
                title = "Upcoming Financial Activities",
                subtitle = "SIPs, FD maturities (90d), EMIs & reminders",
                actionLabel = "Vault",
                onAction = { onNavigate(3, null) }
            )
            val items = state.upcomingFinancialActivities
            if (items.isEmpty()) {
                Text(
                    "Nothing urgent scheduled. Add SIPs, FDs, EMIs or reminders to track them here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                when (item.category) {
                                    "SIP" -> onNavigate(1, 5)
                                    "FD" -> onNavigate(1, 3)
                                    "EMI" -> onNavigate(1, 7)
                                    else -> onNavigate(3, null)
                                }
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${item.category} • Due ${IndianFormatters.isoToDisplay(item.dueDateIso)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item.amount?.let { amt ->
                                Text(
                                    IndianFormatters.formatCompactInr(amt, hide),
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold)
                                )
                            }
                            StatusPill(
                                text = if (item.isOverdue) "Overdue" else item.category,
                                backgroundColor = if (item.isOverdue) NegativeRedContainer else WarningAmberContainer,
                                contentColor = if (item.isOverdue) NegativeRed else WarningAmber
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecentActivityCard(
    state: WealthUiState,
    hide: Boolean,
    onNavigate: (tab: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    VaultCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            VaultSectionHeader(
                title = "Recent Activity",
                subtitle = "Latest transactions & account events",
                actionLabel = "Ledger",
                onAction = { onNavigate(2) }
            )
            val feed = state.recentActivityItems
            if (feed.isEmpty()) {
                Text(
                    "No recent activity recorded yet.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                feed.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val target = if (item.amount != null) 2 else item.targetTab
                                onNavigate(target)
                            }
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${item.subtitle} • ${IndianFormatters.isoToDisplay(item.dateIso)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        if (item.amount != null) {
                            Text(
                                (when (item.isPositive) {
                                    true -> "+"
                                    false -> "-"
                                    else -> ""
                                }) + IndianFormatters.formatCompactInr(item.amount, hide),
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = when (item.isPositive) {
                                    true -> PositiveGreen
                                    false -> NegativeRed
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        } else {
                            StatusPill(item.badge.take(10), PositiveGreenContainer, PositiveGreen)
                        }
                    }
                }
            }
        }
    }
}

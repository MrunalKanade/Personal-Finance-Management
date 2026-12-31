package com.example.ui.viewmodel

import com.example.core.FinancialCalculators
import com.example.core.IndianFormatters
import com.example.data.AuditLog
import com.example.data.CashTransaction
import com.example.data.ChatMessage
import com.example.data.DocumentRecord
import com.example.data.FamilyMember
import com.example.data.FdRenewal
import com.example.data.FixedDeposit
import com.example.data.InvestmentRecord
import com.example.data.InvestmentTxn
import com.example.data.LiabilityRecord
import com.example.data.LoanRepayment
import com.example.data.LoginSessionRecord
import com.example.data.NetWorthSnapshot
import com.example.data.OtherAssetRecord
import com.example.data.PropertyRecord
import com.example.data.RecycleBinItem
import com.example.data.ReminderRecord
import com.example.data.SipAmountChange
import com.example.data.SipInstallment
import com.example.data.SipPlan
import com.example.data.SipStatusChange
import com.example.data.UserProfile
import com.example.data.ValuationHistory
import java.util.Calendar
import java.util.Locale

sealed interface DataLoadState {
    data object Loading : DataLoadState
    data object Ready : DataLoadState
    data class Error(val message: String) : DataLoadState
}

data class MonthlyFlowPoint(
    val monthKey: String,
    val label: String,
    val income: Double,
    val expense: Double
)

data class SavingsTrendPoint(
    val monthKey: String,
    val label: String,
    val savings: Double
)

data class SipContributionPoint(
    val monthKey: String,
    val label: String,
    val paid: Double,
    val scheduled: Double
)

data class ActivityFeedItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val dateIso: String,
    val badge: String,
    val amount: Double? = null,
    val isPositive: Boolean? = null,
    val targetTab: Int = 0
)

data class UpcomingActivityItem(
    val id: String,
    val title: String,
    val category: String,
    val dueDateIso: String,
    val amount: Double? = null,
    val isOverdue: Boolean = false,
    val targetTab: Int = 2,
    val targetPortfolioSubTab: Int? = null
)

data class WealthUiState(
    val loadState: DataLoadState = DataLoadState.Loading,
    val selectedMonthKey: String = IndianFormatters.currentMonthKey(),
    val dashboardPeriod: String = "THIS_MONTH",
    val customStartIso: String = "",
    val customEndIso: String = "",
    val profile: UserProfile? = null,
    val properties: List<PropertyRecord> = emptyList(),
    val valuationHistory: List<ValuationHistory> = emptyList(),
    val fixedDeposits: List<FixedDeposit> = emptyList(),
    val fdRenewals: List<FdRenewal> = emptyList(),
    val investments: List<InvestmentRecord> = emptyList(),
    val investmentTxns: List<InvestmentTxn> = emptyList(),
    val sipPlans: List<SipPlan> = emptyList(),
    val sipInstallments: List<SipInstallment> = emptyList(),
    val sipAmountChanges: List<SipAmountChange> = emptyList(),
    val sipStatusHistory: List<SipStatusChange> = emptyList(),
    val recycleBin: List<RecycleBinItem> = emptyList(),
    val otherAssets: List<OtherAssetRecord> = emptyList(),
    val transactions: List<CashTransaction> = emptyList(),
    val liabilities: List<LiabilityRecord> = emptyList(),
    val loanRepayments: List<LoanRepayment> = emptyList(),
    val documents: List<DocumentRecord> = emptyList(),
    val reminders: List<ReminderRecord> = emptyList(),
    val snapshots: List<NetWorthSnapshot> = emptyList(),
    val auditLogs: List<AuditLog> = emptyList(),
    val familyMembers: List<FamilyMember> = emptyList(),
    val loginSessions: List<LoginSessionRecord> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val aiBusy: Boolean = false,
    val aiError: String? = null
) {
    val hideBalances: Boolean get() = profile?.hideBalances ?: false
    val aiConsentAccepted: Boolean get() = profile?.aiConsentAccepted ?: false
    val savingsBalance: Double get() = profile?.savingsBalance ?: 0.0

    val totalPropertyValue: Double
        get() = FinancialCalculators.exactSum(properties.map { FinancialCalculators.propertyOwnedValue(it.currentValue, it.ownershipPct) })

    val totalPropertyPurchase: Double
        get() = FinancialCalculators.exactSum(properties.map { FinancialCalculators.propertyOwnedValue(it.purchasePrice, it.ownershipPct) })

    val totalPropertyAcquisitionCost: Double
        get() = FinancialCalculators.exactSum(properties.map { FinancialCalculators.calculatePropertyEquity(it).totalAcquisitionCost })

    val totalPropertyLoan: Double
        get() = FinancialCalculators.exactSum(properties.map { it.outstandingLoanAmount })

    val totalPropertyNetEquity: Double
        get() = FinancialCalculators.exactSum(properties.map { FinancialCalculators.calculatePropertyEquity(it).netEquity })

    val activeFixedDeposits: List<FixedDeposit>
        get() = fixedDeposits.filter { it.status == "ACTIVE" }

    val upcomingFdMaturities: List<FixedDeposit>
        get() = activeFixedDeposits
            .filter {
                val days = IndianFormatters.daysFromToday(it.maturityDate)
                days != null && days in 0L..90L
            }
            .sortedBy { it.maturityDate }

    val totalFdPrincipal: Double
        get() = FinancialCalculators.exactSum(activeFixedDeposits.map { it.principal })

    val totalFdValue: Double
        get() = totalFdPrincipal

    val confirmedFdCount: Int
        get() = activeFixedDeposits.count { it.confirmedMaturity != null }

    val estimatedFdCount: Int
        get() = activeFixedDeposits.count { it.confirmedMaturity == null }

    val totalFdMaturityEst: Double
        get() = FinancialCalculators.exactSum(
            activeFixedDeposits.map { fd ->
                FinancialCalculators.calculateFdEstimate(
                    fd.principal, fd.interestRate, fd.startDate, fd.maturityDate,
                    fd.fdType, fd.compoundingFreq, fd.payoutFreq, fd.confirmedMaturity
                ).maturityAmount
            }
        )

    // Active investments excluding legacy SIP rows that already exist as dedicated SipPlans (no double-counting).
    private val activeNonSipInvestments: List<InvestmentRecord>
        get() = investments.filter { inv ->
            inv.status == "ACTIVE" && inv.category != "SIP"
        }

    val legacySipInvestments: List<InvestmentRecord>
        get() = investments.filter { inv ->
            inv.status == "ACTIVE" &&
                inv.category == "SIP" &&
                sipPlans.none { it.status != "CANCELLED" && it.name.equals(inv.name, ignoreCase = true) }
        }

    val totalNonSipInvestmentValue: Double
        get() = FinancialCalculators.exactSum((activeNonSipInvestments + legacySipInvestments).map { it.currentValue })

    val totalNonSipInvestmentCost: Double
        get() = FinancialCalculators.exactSum((activeNonSipInvestments + legacySipInvestments).map { it.investedAmount })

    val sipSummaries: Map<String, FinancialCalculators.SipSummary>
        get() = sipPlans.associate { plan ->
            plan.id to FinancialCalculators.calculateSipSummary(
                plan = plan,
                installments = sipInstallments,
                selectedMonthKey = selectedMonthKey
            )
        }

    val activeSipPlans: List<SipPlan>
        get() = sipPlans.filter { it.status != "CANCELLED" }

    val runningSipPlans: List<SipPlan>
        get() = sipPlans.filter { it.status == "ACTIVE" || it.status == "DUE" || it.status == "UPCOMING" }

    val monthlySipCommitment: Double
        get() = FinancialCalculators.exactSum(
            runningSipPlans.map { plan ->
                when (plan.frequency) {
                    "WEEKLY" -> plan.monthlyAmount * 4.3333
                    "QUARTERLY" -> plan.monthlyAmount / 3.0
                    else -> plan.monthlyAmount
                }
            }
        )

    val totalSipInvested: Double
        get() = FinancialCalculators.exactSum(activeSipPlans.map { sipSummaries[it.id]?.actualInvested ?: 0.0 })

    val totalSipCurrentValue: Double
        get() = FinancialCalculators.exactSum(activeSipPlans.map { it.currentValue })

    val totalSipProfitLoss: Double
        get() = FinancialCalculators.exactDiff(totalSipCurrentValue, totalSipInvested)

    val totalSipReturnPct: Double
        get() = if (totalSipInvested > 0.0) (totalSipProfitLoss / totalSipInvested) * 100.0 else 0.0

    val totalSipPaidCount: Int
        get() = activeSipPlans.sumOf { sipSummaries[it.id]?.paidCount ?: 0 }

    val totalSipPendingCount: Int
        get() = activeSipPlans.sumOf { sipSummaries[it.id]?.pendingCount ?: 0 }

    val totalSipMissedCount: Int
        get() = activeSipPlans.sumOf { sipSummaries[it.id]?.missedCount ?: 0 }

    val totalSipSkippedCount: Int
        get() = activeSipPlans.sumOf { sipSummaries[it.id]?.skippedCount ?: 0 }

    val scheduledSipThisMonth: Double
        get() = FinancialCalculators.exactSum(activeSipPlans.map { sipSummaries[it.id]?.scheduledThisMonth ?: 0.0 })

    val actualSipThisMonth: Double
        get() = FinancialCalculators.exactSum(activeSipPlans.map { sipSummaries[it.id]?.actualThisMonth ?: 0.0 })

    val nextSipDueDate: String?
        get() = runningSipPlans
            .mapNotNull { sipSummaries[it.id]?.nextInstallmentDate }
            .minOrNull()

    val totalCombinedInvestments: Double
        get() = FinancialCalculators.exactSum(listOf(totalNonSipInvestmentValue, totalSipCurrentValue))

    val totalCombinedInvested: Double
        get() = FinancialCalculators.exactSum(listOf(totalNonSipInvestmentCost, totalSipInvested))

    val investmentProfitLoss: Double
        get() = FinancialCalculators.exactDiff(totalCombinedInvestments, totalCombinedInvested)

    val investmentReturnPct: Double
        get() = if (totalCombinedInvested > 0.0) (investmentProfitLoss / totalCombinedInvested) * 100.0 else 0.0

    // Keep alias for any existing callers expecting totalInvestmentValue / Cost
    val totalInvestmentValue: Double
        get() = totalCombinedInvestments

    val totalInvestmentCost: Double
        get() = totalCombinedInvested

    val totalOtherAssets: Double
        get() = FinancialCalculators.exactSum(otherAssets.map { it.currentValue })

    val totalAssets: Double
        get() = FinancialCalculators.exactSum(listOf(totalPropertyValue, totalFdPrincipal, totalCombinedInvestments, savingsBalance, totalOtherAssets))

    val totalLiabilities: Double
        get() = FinancialCalculators.exactSum(liabilities.filter { it.status == "ACTIVE" }.map { it.outstandingAmount })

    val netWorth: Double
        get() = FinancialCalculators.exactDiff(totalAssets, totalLiabilities)

    private val filteredMonthTxns: List<CashTransaction>
        get() = transactions.filter { it.txnDate.startsWith(selectedMonthKey) }

    // Internal transfers are excluded from income & expenses per WealthVault accounting rule.
    // ACTUAL vs EXPECTED are separated so forecasts never distort confirmed cash flow totals.
    val monthlyIncome: Double
        get() = FinancialCalculators.exactSum(
            filteredMonthTxns.filter { it.txnType == "INCOME" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" }.map { it.amount }
        )

    val monthlyExpenses: Double
        get() = FinancialCalculators.exactSum(
            filteredMonthTxns.filter { it.txnType == "EXPENSE" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" }.map { it.amount }
        )

    val expectedMonthlyIncome: Double
        get() = FinancialCalculators.exactSum(
            filteredMonthTxns.filter { it.txnType == "INCOME" && it.status == "EXPECTED" }.map { it.amount }
        )

    val expectedMonthlyExpenses: Double
        get() = FinancialCalculators.exactSum(
            filteredMonthTxns.filter { it.txnType == "EXPENSE" && it.status == "EXPECTED" }.map { it.amount }
        )

    val monthlySavings: Double
        get() = FinancialCalculators.exactDiff(monthlyIncome, monthlyExpenses)

    val yearlyIncome: Double
        get() {
            val yearPrefix = selectedMonthKey.take(4)
            return FinancialCalculators.exactSum(
                transactions.filter { it.txnType == "INCOME" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" && it.txnDate.startsWith(yearPrefix) }.map { it.amount }
            )
        }

    val yearlyExpenses: Double
        get() {
            val yearPrefix = selectedMonthKey.take(4)
            return FinancialCalculators.exactSum(
                transactions.filter { it.txnType == "EXPENSE" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" && it.txnDate.startsWith(yearPrefix) }.map { it.amount }
            )
        }

    val expenseByCategory: Map<String, Double>
        get() = filteredMonthTxns
            .filter { it.txnType == "EXPENSE" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" }
            .groupBy { it.category }
            .mapValues { entry -> FinancialCalculators.exactSum(entry.value.map { it.amount }) }
            .toList()
            .sortedByDescending { it.second }
            .toMap()

    val investmentByCategory: Map<String, Double>
        get() {
            val map = linkedMapOf<String, Double>()
            (activeNonSipInvestments + legacySipInvestments)
                .groupBy { if (it.category == "OTHER" && it.customCategory.isNotBlank()) it.customCategory else it.category }
                .forEach { (cat, list) ->
                    map[cat] = FinancialCalculators.exactSum(listOf(map[cat] ?: 0.0) + list.map { it.currentValue })
                }
            if (totalSipCurrentValue > 0.0) {
                map["SIPs"] = FinancialCalculators.exactSum(listOf(map["SIPs"] ?: 0.0, totalSipCurrentValue))
            }
            return map.toList().sortedByDescending { it.second }.toMap()
        }

    val investmentByInstitution: Map<String, Double>
        get() {
            val map = linkedMapOf<String, Double>()
            (activeNonSipInvestments + legacySipInvestments).forEach { inv ->
                val inst = inv.provider.trim().ifBlank { "Unspecified" }
                map[inst] = FinancialCalculators.exactSum(listOf(map[inst] ?: 0.0, inv.currentValue))
            }
            activeSipPlans.forEach { plan ->
                val inst = plan.provider.trim().ifBlank { "Unspecified AMC" }
                map[inst] = FinancialCalculators.exactSum(listOf(map[inst] ?: 0.0, plan.currentValue))
            }
            return map.toList().sortedByDescending { it.second }.toMap()
        }

    val lastSixMonthFlows: List<MonthlyFlowPoint>
        get() = IndianFormatters.recentMonthKeys(6).map { key ->
            val monthTxns = transactions.filter {
                it.txnDate.startsWith(key) && it.status.ifBlank { "ACTUAL" } == "ACTUAL"
            }
            MonthlyFlowPoint(
                monthKey = key,
                label = IndianFormatters.monthKeyToLabel(key).take(3),
                income = monthTxns.filter { it.txnType == "INCOME" }.sumOf { it.amount },
                expense = monthTxns.filter { it.txnType == "EXPENSE" }.sumOf { it.amount }
            )
        }

    val upcomingReminders: List<ReminderRecord>
        get() = reminders.filter { !it.completed }.sortedBy { it.dueDate }

    val overdueReminderCount: Int
        get() = reminders.count { !it.completed && (IndianFormatters.daysFromToday(it.dueDate) ?: 1L) < 0L }

    // --- DASHBOARD PERIOD FILTERING (separates Period Flow from Current Asset Values) ---
    private fun monthRange(cal: Calendar): Pair<String, String> {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val lastDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val mm = m.toString().padStart(2, '0')
        return "$y-$mm-01" to "$y-$mm-${lastDay.toString().padStart(2, '0')}"
    }

    val periodDateRange: Pair<String, String>
        get() {
            val cal = Calendar.getInstance()
            val fyStartMonth = if (profile?.financialYearStart == "JANUARY") Calendar.JANUARY else Calendar.APRIL
            return when (dashboardPeriod) {
                "LAST_MONTH" -> {
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.add(Calendar.MONTH, -1)
                    monthRange(cal)
                }
                "LAST_3_MONTHS" -> {
                    val end = monthRange(cal).second
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.add(Calendar.MONTH, -2)
                    val start = monthRange(cal).first
                    start to end
                }
                "THIS_FY" -> {
                    val currentYear = cal.get(Calendar.YEAR)
                    val currentMonth = cal.get(Calendar.MONTH)
                    if (fyStartMonth == Calendar.JANUARY) {
                        "$currentYear-01-01" to "$currentYear-12-31"
                    } else {
                        val startYear = if (currentMonth >= Calendar.APRIL) currentYear else currentYear - 1
                        "$startYear-04-01" to "${startYear + 1}-03-31"
                    }
                }
                "LAST_FY" -> {
                    val currentYear = cal.get(Calendar.YEAR)
                    val currentMonth = cal.get(Calendar.MONTH)
                    if (fyStartMonth == Calendar.JANUARY) {
                        "${currentYear - 1}-01-01" to "${currentYear - 1}-12-31"
                    } else {
                        val startYear = (if (currentMonth >= Calendar.APRIL) currentYear else currentYear - 1) - 1
                        "$startYear-04-01" to "${startYear + 1}-03-31"
                    }
                }
                "CUSTOM" -> {
                    if (IndianFormatters.isValidIsoDate(customStartIso) && IndianFormatters.isValidIsoDate(customEndIso)) {
                        if (customStartIso <= customEndIso) customStartIso to customEndIso else customEndIso to customStartIso
                    } else {
                        monthRange(cal)
                    }
                }
                else -> monthRange(cal)
            }
        }

    val periodLabel: String
        get() = when (dashboardPeriod) {
            "LAST_MONTH" -> "Last Month"
            "LAST_3_MONTHS" -> "Last 3 Months"
            "THIS_FY" -> if (profile?.financialYearStart == "JANUARY") "This Year" else "This FY"
            "LAST_FY" -> if (profile?.financialYearStart == "JANUARY") "Last Year" else "Last FY"
            "CUSTOM" -> {
                val (s, e) = periodDateRange
                "${IndianFormatters.isoToDisplay(s)} – ${IndianFormatters.isoToDisplay(e)}"
            }
            else -> "This Month"
        }

    val periodTransactions: List<CashTransaction>
        get() {
            val (start, end) = periodDateRange
            return transactions.filter { it.txnDate in start..end }
        }

    val periodIncome: Double
        get() = FinancialCalculators.exactSum(
            periodTransactions.filter { it.txnType == "INCOME" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" }.map { it.amount }
        )

    val periodExpenses: Double
        get() = FinancialCalculators.exactSum(
            periodTransactions.filter { it.txnType == "EXPENSE" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" }.map { it.amount }
        )

    val periodSavings: Double
        get() = FinancialCalculators.exactDiff(periodIncome, periodExpenses)

    val expectedPeriodIncome: Double
        get() = FinancialCalculators.exactSum(
            periodTransactions.filter { it.txnType == "INCOME" && it.status == "EXPECTED" }.map { it.amount }
        )

    val expectedPeriodExpenses: Double
        get() = FinancialCalculators.exactSum(
            periodTransactions.filter { it.txnType == "EXPENSE" && it.status == "EXPECTED" }.map { it.amount }
        )

    val monthlySavingsTrendPoints: List<SavingsTrendPoint>
        get() = lastSixMonthFlows.map { flow ->
            SavingsTrendPoint(
                monthKey = flow.monthKey,
                label = flow.label,
                savings = FinancialCalculators.exactDiff(flow.income, flow.expense)
            )
        }

    val sipContributionPoints: List<SipContributionPoint>
        get() = IndianFormatters.recentMonthKeys(6).map { key ->
            val rows = sipInstallments.filter { it.monthKey == key && it.status != "CANCELLED" }
            val paid = FinancialCalculators.exactSum(rows.filter { it.status == "PAID" }.map { it.actualAmountPaid ?: it.amount })
            val scheduled = FinancialCalculators.exactSum(rows.map { it.amount })
            SipContributionPoint(
                monthKey = key,
                label = IndianFormatters.monthKeyToLabel(key).take(3),
                paid = paid,
                scheduled = scheduled
            )
        }

    val recentActivityItems: List<ActivityFeedItem>
        get() {
            val txnItems = transactions.sortedByDescending { it.txnDate }.take(6).map { t ->
                ActivityFeedItem(
                    id = "txn_${t.id}",
                    title = t.description.ifBlank { t.category },
                    subtitle = "${t.paymentMethod} • ${t.txnType.lowercase(Locale.US).replaceFirstChar { it.uppercase() }}",
                    dateIso = t.txnDate,
                    badge = t.txnType,
                    amount = t.amount,
                    isPositive = when (t.txnType) {
                        "INCOME" -> true
                        "EXPENSE" -> false
                        else -> null
                    },
                    targetTab = 1
                )
            }
            val auditItems = auditLogs.sortedByDescending { it.createdAt?.seconds ?: 0L }.take(4).map { log ->
                ActivityFeedItem(
                    id = "log_${log.id}",
                    title = log.entitySummary,
                    subtitle = "${log.action} • ${log.entityType}",
                    dateIso = log.createdAt?.let { IndianFormatters.millisToIso(it.toDate().time) } ?: IndianFormatters.todayIso(),
                    badge = log.action,
                    targetTab = if (log.entityType == "SECURITY" || log.entityType == "SETTINGS") 5 else 4
                )
            }
            return (txnItems + auditItems).sortedByDescending { it.dateIso }.take(8)
        }

    val upcomingFinancialActivities: List<UpcomingActivityItem>
        get() {
            val items = mutableListOf<UpcomingActivityItem>()
            // 1. Upcoming SIP installments
            sipInstallments
                .filter { (it.status == "SCHEDULED" || it.status == "DUE" || it.status == "UPCOMING") && it.dueDate.isNotBlank() }
                .filter {
                    val d = IndianFormatters.daysFromToday(it.dueDate)
                    d != null && d in -30L..60L
                }
                .sortedBy { it.dueDate }
                .take(4)
                .forEach { inst ->
                    items.add(
                        UpcomingActivityItem(
                            id = "sip_${inst.id}",
                            title = inst.sipName.ifBlank { "SIP Installment" },
                            category = "SIP",
                            dueDateIso = inst.dueDate,
                            amount = inst.amount,
                            isOverdue = (IndianFormatters.daysFromToday(inst.dueDate) ?: 1L) < 0L,
                            targetTab = 1,
                            targetPortfolioSubTab = 5
                        )
                    )
                }
            // 2. Upcoming FD maturities (90 days)
            upcomingFdMaturities.take(3).forEach { fd ->
                items.add(
                    UpcomingActivityItem(
                        id = "fd_${fd.id}",
                        title = "FD Maturity • ${fd.bankName}",
                        category = "FD",
                        dueDateIso = fd.maturityDate,
                        amount = fd.confirmedMaturity ?: fd.principal,
                        isOverdue = false,
                        targetTab = 1,
                        targetPortfolioSubTab = 3
                    )
                )
            }
            // 3. Active Loan EMIs
            liabilities
                .filter { it.status == "ACTIVE" && it.nextEmiDate.isNotBlank() }
                .sortedBy { it.nextEmiDate }
                .take(3)
                .forEach { loan ->
                    items.add(
                        UpcomingActivityItem(
                            id = "emi_${loan.id}",
                            title = "EMI • ${loan.name}",
                            category = "EMI",
                            dueDateIso = loan.nextEmiDate,
                            amount = loan.emiAmount.takeIf { it > 0.0 },
                            isOverdue = (IndianFormatters.daysFromToday(loan.nextEmiDate) ?: 1L) < 0L,
                            targetTab = 1,
                            targetPortfolioSubTab = 7
                        )
                    )
                }
            // 4. Incomplete manual reminders
            upcomingReminders.filter { it.sourceKey.isBlank() }.take(4).forEach { rem ->
                items.add(
                    UpcomingActivityItem(
                        id = "rem_${rem.id}",
                        title = rem.title,
                        category = rem.category,
                        dueDateIso = rem.dueDate,
                        amount = rem.amount,
                        isOverdue = (IndianFormatters.daysFromToday(rem.dueDate) ?: 1L) < 0L,
                        targetTab = 2
                    )
                )
            }
            return items.sortedWith(compareByDescending<UpcomingActivityItem> { it.isOverdue }.thenBy { it.dueDateIso }).take(8)
        }

    fun buildSanitizedAiContext(): String {
        val sb = StringBuilder()
        sb.appendLine("Snapshot Date: ${IndianFormatters.isoToDisplay(IndianFormatters.todayIso())}")
        sb.appendLine("Selected Month: ${IndianFormatters.monthKeyToLabel(selectedMonthKey)}")
        sb.appendLine("Currency: INR (₹)")
        sb.appendLine("Total Assets: ${IndianFormatters.formatInr(totalAssets)}")
        sb.appendLine("Total Liabilities: ${IndianFormatters.formatInr(totalLiabilities)}")
        sb.appendLine("Net Worth: ${IndianFormatters.formatInr(netWorth)}")
        sb.appendLine("Savings Balance: ${IndianFormatters.formatInr(savingsBalance)}")
        sb.appendLine("Actual Income (${IndianFormatters.monthKeyToLabel(selectedMonthKey)}): ${IndianFormatters.formatInr(monthlyIncome)} (Expected: ${IndianFormatters.formatInr(expectedMonthlyIncome)})")
        sb.appendLine("Actual Expenses (${IndianFormatters.monthKeyToLabel(selectedMonthKey)}): ${IndianFormatters.formatInr(monthlyExpenses)} (Expected: ${IndianFormatters.formatInr(expectedMonthlyExpenses)})")
        sb.appendLine("Monthly Savings (Actual): ${IndianFormatters.formatInr(monthlySavings)}")
        val currentYear = IndianFormatters.todayIso().take(4)
        val yearIncome = transactions.filter { it.txnType == "INCOME" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" && it.txnDate.startsWith(currentYear) }.sumOf { it.amount }
        val yearExpense = transactions.filter { it.txnType == "EXPENSE" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" && it.txnDate.startsWith(currentYear) }.sumOf { it.amount }
        sb.appendLine("Year $currentYear Actual Income: ${IndianFormatters.formatInr(yearIncome)} | Expenses: ${IndianFormatters.formatInr(yearExpense)} | Net Saved: ${IndianFormatters.formatInr(yearIncome - yearExpense)}")

        if (properties.isNotEmpty()) {
            sb.appendLine("\nProperties (${properties.size}):")
            properties.forEach { p ->
                val (diff, pct) = FinancialCalculators.propertyAppreciation(p.purchasePrice, p.currentValue)
                sb.appendLine("- ${p.name} (${p.city}, ${p.ownershipPct.toInt()}% owned): Purchase ${IndianFormatters.formatInr(p.purchasePrice)}, Current ${IndianFormatters.formatInr(p.currentValue)}, Appreciation ${IndianFormatters.formatInr(diff)} (${IndianFormatters.formatPercent(pct, true)})")
            }
        }
        if (fixedDeposits.isNotEmpty()) {
            sb.appendLine("\nFixed Deposits (${fixedDeposits.size}):")
            fixedDeposits.forEach { fd ->
                val est = FinancialCalculators.calculateFdEstimate(
                    fd.principal, fd.interestRate, fd.startDate, fd.maturityDate,
                    fd.fdType, fd.compoundingFreq, fd.payoutFreq, fd.confirmedMaturity
                )
                sb.appendLine("- ${fd.bankName} (${fd.status}, ${fd.fdType}): Principal ${IndianFormatters.formatInr(fd.principal)}, Rate ${fd.interestRate}%, Maturity ${IndianFormatters.isoToDisplay(fd.maturityDate)}, Est./Confirmed ${IndianFormatters.formatInr(est.maturityAmount)} (${if (est.isConfirmed) "Confirmed" else "Estimated"})")
            }
        }
        if (investments.isNotEmpty()) {
            sb.appendLine("\nInvestments (${investments.size}):")
            investments.forEach { inv ->
                val (pnl, pct) = FinancialCalculators.investmentReturns(inv.investedAmount, inv.currentValue)
                sb.appendLine("- ${inv.name} (${inv.category}): Invested ${IndianFormatters.formatInr(inv.investedAmount)}, Current ${IndianFormatters.formatInr(inv.currentValue)}, P/L ${IndianFormatters.formatInr(pnl)} (${IndianFormatters.formatPercent(pct, true)})")
            }
        }
        if (sipPlans.isNotEmpty()) {
            sb.appendLine("\nSIP Plans (${sipPlans.size}):")
            sipPlans.forEach { sip ->
                val sum = sipSummaries[sip.id]
                val inv = sum?.actualInvested ?: 0.0
                val pnl = sum?.profitLoss ?: 0.0
                val next = sum?.nextInstallmentDate?.let { IndianFormatters.isoToDisplay(it) } ?: "None"
                sb.appendLine("- ${sip.name} (${sip.status}, ${sip.frequency}): Amount ${IndianFormatters.formatInr(sip.monthlyAmount)}, Actual Invested ${IndianFormatters.formatInr(inv)}, Current ${IndianFormatters.formatInr(sip.currentValue)}, P/L ${IndianFormatters.formatInr(pnl)}, Next Due $next")
            }
        }
        if (otherAssets.isNotEmpty()) {
            sb.appendLine("\nOther Assets (${otherAssets.size}):")
            otherAssets.forEach { a ->
                sb.appendLine("- ${a.name} (${a.category}): Purchase ${IndianFormatters.formatInr(a.purchaseValue)}, Current ${IndianFormatters.formatInr(a.currentValue)}")
            }
        }
        if (liabilities.isNotEmpty()) {
            sb.appendLine("\nLiabilities (${liabilities.size}):")
            liabilities.forEach { l ->
                sb.appendLine("- ${l.name} (${l.lender}, ${l.status}): Outstanding ${IndianFormatters.formatInr(l.outstandingAmount)}, EMI ${IndianFormatters.formatInr(l.emiAmount)}, Rate ${l.interestRate}%, Next EMI ${IndianFormatters.isoToDisplay(l.nextEmiDate)}")
            }
        }
        val activeRem = upcomingReminders.take(10)
        if (activeRem.isNotEmpty()) {
            sb.appendLine("\nUpcoming/Overdue Reminders (${activeRem.size}):")
            activeRem.forEach { r ->
                sb.appendLine("- ${r.title} (${r.category}) due ${IndianFormatters.isoToDisplay(r.dueDate)}${r.amount?.let { " • ${IndianFormatters.formatInr(it)}" } ?: ""}")
            }
        }
        return sb.toString()
    }
}

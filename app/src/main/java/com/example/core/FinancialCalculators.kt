package com.example.core

import com.example.data.PropertyRecord
import com.example.data.SipAmountChange
import com.example.data.SipInstallment
import com.example.data.SipPlan
import java.math.BigDecimal
import java.math.RoundingMode
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.pow

object FinancialCalculators {

    data class FdEstimate(
        val maturityAmount: Double,
        val totalInterest: Double,
        val periodicPayout: Double,
        val daysRemaining: Long?,
        val isConfirmed: Boolean
    )

    data class PropertyEquitySummary(
        val totalAcquisitionCost: Double,
        val ownedCurrentValue: Double,
        val appreciation: Double,
        val appreciationPct: Double,
        val outstandingLoan: Double,
        val netEquity: Double,
        val annualRentalIncome: Double,
        val netAnnualYield: Double
    )

    data class SipSummary(
        val actualInvested: Double,
        val totalScheduled: Double,
        val currentValue: Double,
        val profitLoss: Double,
        val returnPct: Double,
        val scheduledThisMonth: Double,
        val actualThisMonth: Double,
        val paidCount: Int,
        val pendingCount: Int,
        val missedCount: Int,
        val skippedCount: Int,
        val nextInstallmentDate: String?,
        val xirrPct: Double?
    )

    data class ScheduledInstallmentSpec(
        val docId: String,
        val installmentNumber: Long,
        val monthKey: String,
        val dueDate: String,
        val amount: Double,
        val status: String
    )

    /** Exact BigDecimal addition rounded to 2 decimal places (paise) to avoid binary float drift. */
    fun exactSum(values: Iterable<Double>): Double {
        var total = BigDecimal.ZERO
        for (v in values) {
            if (v.isFinite()) {
                total = total.add(BigDecimal.valueOf(v))
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP).toDouble()
    }

    /** Exact BigDecimal subtraction rounded to 2 decimal places. */
    fun exactDiff(a: Double, b: Double): Double =
        BigDecimal.valueOf(if (a.isFinite()) a else 0.0)
            .subtract(BigDecimal.valueOf(if (b.isFinite()) b else 0.0))
            .setScale(2, RoundingMode.HALF_UP)
            .toDouble()

    fun roundMoney(v: Double): Double =
        if (!v.isFinite()) 0.0 else BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).toDouble()

    fun compoundingPerYear(freq: String): Int = when (freq) {
        "MONTHLY" -> 12
        "QUARTERLY" -> 4
        "HALF_YEARLY" -> 2
        "YEARLY" -> 1
        else -> 4
    }

    fun calculateFdEstimate(
        principal: Double,
        annualRatePct: Double,
        startDateIso: String,
        maturityDateIso: String,
        fdType: String,
        compoundingFreq: String,
        payoutFreq: String,
        confirmedMaturity: Double?
    ): FdEstimate {
        val startMs = IndianFormatters.parseIsoToMillis(startDateIso)
        val endMs = IndianFormatters.parseIsoToMillis(maturityDateIso)
        val years = if (startMs != null && endMs != null && endMs > startMs) {
            TimeUnit.MILLISECONDS.toDays(endMs - startMs) / 365.0
        } else {
            0.0
        }

        val r = annualRatePct / 100.0
        val daysRem = IndianFormatters.daysFromToday(maturityDateIso)

        if (fdType == "NON_CUMULATIVE") {
            val totalInterest = roundMoney(principal * r * years)
            val payoutsPerYear = compoundingPerYear(if (payoutFreq == "ON_MATURITY") "QUARTERLY" else payoutFreq)
            val periodicPayout = roundMoney(principal * (r / payoutsPerYear))
            val estMaturity = confirmedMaturity ?: principal
            return FdEstimate(
                maturityAmount = roundMoney(estMaturity),
                totalInterest = totalInterest,
                periodicPayout = periodicPayout,
                daysRemaining = daysRem,
                isConfirmed = confirmedMaturity != null
            )
        }

        val n = compoundingPerYear(compoundingFreq).toDouble()
        val computedMaturity = if (years > 0.0 && r > 0.0) {
            principal * (1.0 + r / n).pow(n * years)
        } else {
            principal
        }
        val finalMaturity = roundMoney(confirmedMaturity ?: computedMaturity)
        return FdEstimate(
            maturityAmount = finalMaturity,
            totalInterest = exactDiff(finalMaturity, principal).coerceAtLeast(0.0),
            periodicPayout = 0.0,
            daysRemaining = daysRem,
            isConfirmed = confirmedMaturity != null
        )
    }

    fun propertyOwnedValue(value: Double, ownershipPct: Double): Double =
        roundMoney(value * (ownershipPct.coerceIn(0.0, 100.0) / 100.0))

    fun propertyAppreciation(purchasePrice: Double, currentValue: Double): Pair<Double, Double> {
        val diff = exactDiff(currentValue, purchasePrice)
        val pct = if (purchasePrice > 0) (diff / purchasePrice) * 100.0 else 0.0
        return diff to pct
    }

    fun calculatePropertyEquity(property: PropertyRecord): PropertyEquitySummary {
        val share = property.ownershipPct.coerceIn(0.0, 100.0) / 100.0
        val totalAcq = exactSum(listOf(property.purchasePrice, property.registrationCharges, property.additionalCosts))
        val ownedCurrent = propertyOwnedValue(property.currentValue, property.ownershipPct)
        val ownedAcq = roundMoney(totalAcq * share)
        val (diff, pct) = propertyAppreciation(totalAcq, property.currentValue)
        val ownedLoan = roundMoney(property.outstandingLoanAmount * share)
        val equity = exactDiff(ownedCurrent, ownedLoan)
        val annualRent = roundMoney(property.monthlyRentalIncome * 12.0)
        val netIncome = exactDiff(annualRent, property.annualMaintenance)
        val yieldPct = if (ownedAcq > 0.0) (netIncome * share / ownedAcq) * 100.0 else 0.0
        return PropertyEquitySummary(
            totalAcquisitionCost = totalAcq,
            ownedCurrentValue = ownedCurrent,
            appreciation = diff,
            appreciationPct = pct,
            outstandingLoan = ownedLoan,
            netEquity = equity,
            annualRentalIncome = annualRent,
            netAnnualYield = yieldPct
        )
    }

    fun investmentReturns(investedAmount: Double, currentValue: Double): Pair<Double, Double> {
        val pnl = exactDiff(currentValue, investedAmount)
        val pct = if (investedAmount > 0) (pnl / investedAmount) * 100.0 else 0.0
        return pnl to pct
    }

    /**
     * Resolves the effective installment amount for a given monthKey using sorted amount changes.
     */
    fun effectiveSipAmountForMonth(
        baseAmount: Double,
        monthKey: String,
        changes: List<SipAmountChange>
    ): Double {
        var resolved = baseAmount
        changes.sortedBy { it.effectiveMonth }.forEach { change ->
            if (change.effectiveMonth <= monthKey && change.newAmount > 0.0) {
                resolved = change.newAmount
            }
        }
        return roundMoney(resolved)
    }

    /**
     * Advances a monthKey ("yyyy-MM") by a given number of months.
     */
    fun addMonthsToKey(monthKey: String, months: Int): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val year = parts[0].toIntOrNull() ?: return monthKey
        val month = (parts[1].toIntOrNull() ?: return monthKey) - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, months)
        }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    /**
     * Adds [days] to an ISO date ("yyyy-MM-dd").
     */
    fun addDaysToIso(isoDate: String, days: Int): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val year = parts[0].toIntOrNull() ?: return isoDate
        val month = (parts[1].toIntOrNull() ?: return isoDate) - 1
        val day = parts[2].toIntOrNull() ?: return isoDate
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            add(Calendar.DAY_OF_MONTH, days)
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /**
     * Builds an ISO due date ("yyyy-MM-dd") clamping the requested day to the month's actual max days.
     */
    fun dueDateForMonth(monthKey: String, dayOfMonth: Int): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return "$monthKey-01"
        val year = parts[0].toIntOrNull() ?: return "$monthKey-01"
        val month = (parts[1].toIntOrNull() ?: return "$monthKey-01") - 1
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val safeDay = dayOfMonth.coerceIn(1, maxDay)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, safeDay)
    }

    /**
     * Deterministic SIP installment generator supporting WEEKLY, MONTHLY, and QUARTERLY plans.
     * Respects optional [plan.totalInstallments] and [plan.endDate].
     * Never auto-marks anything PAID — defaults to UPCOMING (before start/future), DUE (<= todayIso), or SCHEDULED.
     */
    fun generateSipSchedule(
        plan: SipPlan,
        sipId: String,
        amountChanges: List<SipAmountChange> = emptyList(),
        todayIso: String = IndianFormatters.todayIso(),
        horizonMonthsAhead: Int = 12,
        maxEntries: Int = 52
    ): List<ScheduledInstallmentSpec> {
        if (plan.status == "CANCELLED" || plan.status == "COMPLETED") return emptyList()
        val startIso = plan.startDate.takeIf { it.length == 10 } ?: "${plan.startMonth}-01"
        val startMk = plan.startMonth.ifBlank { startIso.take(7) }
        if (!Regex("^\\d{4}-\\d{2}$").matches(startMk)) return emptyList()

        val cap = if (plan.totalInstallments > 0L) {
            minOf(maxEntries, plan.totalInstallments.toInt())
        } else maxEntries
        val endIsoLimit = plan.endDate.takeIf { it.length == 10 }
        val results = mutableListOf<ScheduledInstallmentSpec>()

        if (plan.frequency == "WEEKLY") {
            val horizonEndIso = dueDateForMonth(addMonthsToKey(todayIso.take(7), horizonMonthsAhead), 28)
            val effectiveEnd = when {
                endIsoLimit != null && endIsoLimit < horizonEndIso -> endIsoLimit
                startIso > horizonEndIso -> addDaysToIso(startIso, 7 * 11)
                else -> horizonEndIso
            }
            var cursorIso = startIso
            var number = 1L
            while (cursorIso <= effectiveEnd && results.size < cap) {
                val mk = cursorIso.take(7)
                val amt = effectiveSipAmountForMonth(plan.monthlyAmount, mk, amountChanges)
                val status = when {
                    cursorIso <= todayIso -> "DUE"
                    plan.status == "UPCOMING" || startIso > todayIso -> "UPCOMING"
                    else -> "SCHEDULED"
                }
                results.add(
                    ScheduledInstallmentSpec(
                        docId = "${sipId}_$cursorIso",
                        installmentNumber = number,
                        monthKey = mk,
                        dueDate = cursorIso,
                        amount = amt,
                        status = status
                    )
                )
                cursorIso = addDaysToIso(cursorIso, 7)
                number++
            }
            return results
        }

        val step = if (plan.frequency == "QUARTERLY") 3 else 1
        val endMonthFromHorizon = addMonthsToKey(todayIso.take(7), horizonMonthsAhead)
        val lastMk = if (endIsoLimit != null) {
            val endMk = endIsoLimit.take(7)
            if (endMk < endMonthFromHorizon) endMk else endMonthFromHorizon
        } else {
            endMonthFromHorizon
        }
        val effectiveLastMk = if (startMk > lastMk) addMonthsToKey(startMk, 11) else lastMk

        var cursor = startMk
        var number = 1L
        while (cursor <= effectiveLastMk && results.size < cap) {
            val dueDate = dueDateForMonth(cursor, plan.installmentDay.toInt())
            val withinEnd = endIsoLimit == null || dueDate <= endIsoLimit
            if (withinEnd) {
                val amt = effectiveSipAmountForMonth(plan.monthlyAmount, cursor, amountChanges)
                val status = when {
                    dueDate <= todayIso -> "DUE"
                    plan.status == "UPCOMING" || startIso > todayIso -> "UPCOMING"
                    else -> "SCHEDULED"
                }
                results.add(
                    ScheduledInstallmentSpec(
                        docId = "${sipId}_$cursor",
                        installmentNumber = number,
                        monthKey = cursor,
                        dueDate = dueDate,
                        amount = amt,
                        status = status
                    )
                )
                number++
            }
            cursor = addMonthsToKey(cursor, step)
        }
        return results
    }

    /**
     * Centralized SIP KPI summary computed exclusively from confirmed database records.
     * Uses actualAmountPaid when present on PAID installments so partial/revised debits stay exact.
     */
    fun calculateSipSummary(
        plan: SipPlan,
        installments: List<SipInstallment>,
        selectedMonthKey: String,
        todayIso: String = IndianFormatters.todayIso()
    ): SipSummary {
        val myInstallments = installments.filter { it.sipId == plan.id }
        val paidRows = myInstallments.filter { it.status == "PAID" }
        val pendingRows = myInstallments.filter { it.status == "SCHEDULED" || it.status == "UPCOMING" || it.status == "DUE" }
        val missedCount = myInstallments.count { it.status == "MISSED" }
        val skippedCount = myInstallments.count { it.status == "SKIPPED" }

        val actualInvested = exactSum(paidRows.map { it.actualAmountPaid ?: it.amount })
        val totalScheduled = exactSum(
            myInstallments
                .filter { it.status != "CANCELLED" && it.status != "SKIPPED" }
                .map { it.amount }
        )
        val (pnl, retPct) = investmentReturns(actualInvested, plan.currentValue)

        val monthRows = myInstallments.filter { it.monthKey == selectedMonthKey }
        val scheduledThisMonth = exactSum(
            monthRows
                .filter { it.status != "CANCELLED" && it.status != "SKIPPED" }
                .map { it.amount }
        )
        val actualThisMonth = exactSum(
            monthRows
                .filter { it.status == "PAID" }
                .map { it.actualAmountPaid ?: it.amount }
        )

        val nextDue = pendingRows.minByOrNull { it.dueDate }?.dueDate

        val xirr = if (paidRows.isNotEmpty() && plan.currentValue > 0.0) {
            val flows = paidRows.map { row ->
                row.paidDate.ifBlank { row.dueDate } to -(row.actualAmountPaid ?: row.amount)
            } + listOf(todayIso to plan.currentValue)
            calculateXirrPercent(flows)
        } else null

        return SipSummary(
            actualInvested = actualInvested,
            totalScheduled = totalScheduled,
            currentValue = plan.currentValue,
            profitLoss = pnl,
            returnPct = retPct,
            scheduledThisMonth = scheduledThisMonth,
            actualThisMonth = actualThisMonth,
            paidCount = paidRows.size,
            pendingCount = pendingRows.size,
            missedCount = missedCount,
            skippedCount = skippedCount,
            nextInstallmentDate = nextDue,
            xirrPct = xirr
        )
    }

    /**
     * Newton-Raphson XIRR calculation for dated cash flows.
     * Negative amounts represent outflows (investments), positive amounts represent inflows (withdrawals / current value).
     * Returns annualized percentage (e.g., 12.45 for 12.45%) or null if insufficient data.
     */
    fun calculateXirrPercent(cashFlows: List<Pair<String, Double>>): Double? {
        if (cashFlows.size < 2) return null
        val parsed = cashFlows.mapNotNull { (iso, amt) ->
            IndianFormatters.parseIsoToMillis(iso)?.let { it to amt }
        }.sortedBy { it.first }
        if (parsed.size < 2) return null
        val hasPositive = parsed.any { it.second > 0 }
        val hasNegative = parsed.any { it.second < 0 }
        if (!hasPositive || !hasNegative) return null

        val t0 = parsed.first().first
        val yearsList = parsed.map { TimeUnit.MILLISECONDS.toDays(it.first - t0) / 365.0 }
        val amounts = parsed.map { it.second }
        if (yearsList.last() <= 0.0) return null

        var rate = 0.12
        repeat(60) {
            var npv = 0.0
            var dNpv = 0.0
            for (i in amounts.indices) {
                val base = (1.0 + rate).coerceAtLeast(1e-6)
                val t = yearsList[i]
                npv += amounts[i] / base.pow(t)
                if (t != 0.0) {
                    dNpv -= t * amounts[i] / base.pow(t + 1.0)
                }
            }
            if (abs(dNpv) < 1e-10) return null
            val next = rate - npv / dNpv
            if (next.isNaN() || next.isInfinite() || next <= -0.99 || next > 10.0) {
                return null
            }
            if (abs(next - rate) < 1e-6) return roundMoney(next * 100.0)
            rate = next
        }
        return if (rate in -0.95..5.0) roundMoney(rate * 100.0) else null
    }
}

package com.example

import com.example.core.FinancialCalculators
import com.example.core.IndianFormatters
import com.example.core.SecurityValidators
import com.example.data.PropertyRecord
import com.example.data.RecycleBinSerializer
import com.example.data.SipAmountChange
import com.example.data.SipInstallment
import com.example.data.SipPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinancialCalculationsTest {

    @Test
    fun formatInr_usesIndianNumberingSystem() {
        assertEquals("₹0", IndianFormatters.formatInr(0.0))
        assertEquals("₹950", IndianFormatters.formatInr(950.0))
        assertEquals("₹12,345", IndianFormatters.formatInr(12345.0))
        assertEquals("₹1,23,456", IndianFormatters.formatInr(123456.0))
        assertEquals("₹1,23,45,678", IndianFormatters.formatInr(12345678.0))
        assertEquals("-₹45,000", IndianFormatters.formatInr(-45000.0))
        assertEquals(IndianFormatters.MASKED_AMOUNT, IndianFormatters.formatInr(100000.0, hideBalances = true))
    }

    @Test
    fun formatCompactInr_supportsLakhAndCrore() {
        assertEquals("₹1.5 Cr", IndianFormatters.formatCompactInr(15_000_000.0))
        assertEquals("₹12.5 L", IndianFormatters.formatCompactInr(1_250_000.0))
        assertEquals("₹25 K", IndianFormatters.formatCompactInr(25_000.0))
    }

    @Test
    fun isoDate_formatsToIndianDisplayFormat() {
        assertEquals("29/12/2026", IndianFormatters.isoToDisplay("2026-12-29"))
        assertEquals("2026-12-29", IndianFormatters.displayToIso("29/12/2026"))
    }

    @Test
    fun propertyAppreciation_andOwnershipShareAreAccurate() {
        val owned = FinancialCalculators.propertyOwnedValue(10_000_000.0, 50.0)
        assertEquals(5_000_000.0, owned, 0.01)

        val (diff, pct) = FinancialCalculators.propertyAppreciation(8_000_000.0, 10_000_000.0)
        assertEquals(2_000_000.0, diff, 0.01)
        assertEquals(25.0, pct, 0.01)
    }

    @Test
    fun fdEstimate_cumulativeQuarterlyCompounding() {
        val est = FinancialCalculators.calculateFdEstimate(
            principal = 100_000.0,
            annualRatePct = 8.0,
            startDateIso = "2025-01-01",
            maturityDateIso = "2026-01-01",
            fdType = "CUMULATIVE",
            compoundingFreq = "QUARTERLY",
            payoutFreq = "ON_MATURITY",
            confirmedMaturity = null
        )
        // Expected ≈ 100000 * (1 + 0.08/4)^4 = 108243.22
        assertEquals(108_243.22, est.maturityAmount, 5.0)
        assertTrue(!est.isConfirmed)
    }

    @Test
    fun xirr_calculatesReasonableAnnualizedReturn() {
        val xirr = FinancialCalculators.calculateXirrPercent(
            listOf(
                "2025-01-01" to -100_000.0,
                "2026-01-01" to 112_000.0
            )
        )
        assertNotNull(xirr)
        assertEquals(12.0, xirr!!, 0.3)
    }

    @Test
    fun dueDateForMonth_clampsDay31ForShortMonths() {
        assertEquals("2027-02-28", FinancialCalculators.dueDateForMonth("2027-02", 31))
        assertEquals("2028-02-29", FinancialCalculators.dueDateForMonth("2028-02", 31))
        assertEquals("2027-04-30", FinancialCalculators.dueDateForMonth("2027-04", 31))
    }

    @Test
    fun sipSchedule_generatesJan2027MonthlyOn10th_andNeverAutoMarksPaid() {
        val plan = SipPlan(
            id = "sip1",
            name = "Nifty 50 SIP",
            monthlyAmount = 5000.0,
            startMonth = "2027-01",
            startDate = "2027-01-10",
            installmentDay = 10L,
            frequency = "MONTHLY",
            status = "ACTIVE"
        )
        val specs = FinancialCalculators.generateSipSchedule(
            plan = plan,
            sipId = "sip1",
            todayIso = "2026-12-30",
            horizonMonthsAhead = 12
        )
        assertTrue(specs.isNotEmpty())
        assertEquals("sip1_2027-01", specs.first().docId)
        assertEquals("2027-01-10", specs.first().dueDate)
        assertEquals(5000.0, specs.first().amount, 0.01)
        assertTrue(specs.none { it.status == "PAID" })
    }

    @Test
    fun sipAmountChange_preservesPastMonthsAndUpdatesFutureEffectiveJune2027() {
        val plan = SipPlan(
            id = "sip1",
            name = "Index SIP",
            monthlyAmount = 5000.0,
            startMonth = "2027-01",
            startDate = "2027-01-10",
            installmentDay = 10L,
            frequency = "MONTHLY",
            status = "ACTIVE"
        )
        val changes = listOf(
            SipAmountChange(sipId = "sip1", previousAmount = 5000.0, newAmount = 7000.0, effectiveMonth = "2027-06"),
            SipAmountChange(sipId = "sip1", previousAmount = 7000.0, newAmount = 10000.0, effectiveMonth = "2027-10")
        )
        val specs = FinancialCalculators.generateSipSchedule(
            plan = plan,
            sipId = "sip1",
            amountChanges = changes,
            todayIso = "2026-12-30",
            horizonMonthsAhead = 12
        ).associateBy { it.monthKey }

        assertEquals(5000.0, specs.getValue("2027-01").amount, 0.01)
        assertEquals(5000.0, specs.getValue("2027-05").amount, 0.01)
        assertEquals(7000.0, specs.getValue("2027-06").amount, 0.01)
        assertEquals(7000.0, specs.getValue("2027-09").amount, 0.01)
        assertEquals(10000.0, specs.getValue("2027-10").amount, 0.01)
    }

    @Test
    fun sipSchedule_cancelledPlanGeneratesNoInstallments() {
        val plan = SipPlan(
            id = "sip_cancel",
            name = "Stopped SIP",
            monthlyAmount = 3000.0,
            startMonth = "2027-01",
            startDate = "2027-01-05",
            status = "CANCELLED"
        )
        val specs = FinancialCalculators.generateSipSchedule(plan, "sip_cancel", todayIso = "2026-12-30")
        assertTrue(specs.isEmpty())
    }

    @Test
    fun sipSummary_countsOnlyPaidRowsAsActualInvested() {
        val plan = SipPlan(
            id = "sip1",
            name = "ELSS SIP",
            monthlyAmount = 5000.0,
            startMonth = "2026-01",
            startDate = "2026-01-10",
            currentValue = 12000.0,
            status = "ACTIVE"
        )
        val installments = listOf(
            SipInstallment(id = "sip1_2026-01", sipId = "sip1", monthKey = "2026-01", dueDate = "2026-01-10", paidDate = "2026-01-10", amount = 5000.0, status = "PAID"),
            SipInstallment(id = "sip1_2026-02", sipId = "sip1", monthKey = "2026-02", dueDate = "2026-02-10", paidDate = "2026-02-10", amount = 5000.0, status = "PAID"),
            SipInstallment(id = "sip1_2026-03", sipId = "sip1", monthKey = "2026-03", dueDate = "2026-03-10", amount = 5000.0, status = "SCHEDULED"),
            SipInstallment(id = "sip1_2026-04", sipId = "sip1", monthKey = "2026-04", dueDate = "2026-04-10", amount = 5000.0, status = "SKIPPED")
        )
        val summary = FinancialCalculators.calculateSipSummary(
            plan = plan,
            installments = installments,
            selectedMonthKey = "2026-03",
            todayIso = "2026-12-30"
        )
        assertEquals(10_000.0, summary.actualInvested, 0.01)
        assertEquals(2_000.0, summary.profitLoss, 0.01)
        assertEquals(20.0, summary.returnPct, 0.01)
        assertEquals(5_000.0, summary.scheduledThisMonth, 0.01)
        assertEquals(0.0, summary.actualThisMonth, 0.01)
        assertEquals("2026-03-10", summary.nextInstallmentDate)
        assertNotNull(summary.xirrPct)
    }

    @Test
    fun exactMath_avoidsBinaryFloatDrift() {
        assertEquals(0.3, FinancialCalculators.exactSum(listOf(0.1, 0.2)), 0.0)
        assertEquals(0.1, FinancialCalculators.exactDiff(0.3, 0.2), 0.0)
        assertEquals(1234.57, FinancialCalculators.exactSum(listOf(1000.005, 234.56)), 0.0)
    }

    @Test
    fun propertyEquity_computesAcquisitionEquityAndNetYield() {
        val prop = PropertyRecord(
            id = "p1",
            name = "Wakad Flat",
            purchasePrice = 5_000_000.0,
            registrationCharges = 300_000.0,
            additionalCosts = 200_000.0,
            currentValue = 7_000_000.0,
            ownershipPct = 100.0,
            outstandingLoanAmount = 2_000_000.0,
            monthlyRentalIncome = 25_000.0,
            annualMaintenance = 25_000.0
        )
        val eq = FinancialCalculators.calculatePropertyEquity(prop)
        assertEquals(5_500_000.0, eq.totalAcquisitionCost, 0.01)
        assertEquals(7_000_000.0, eq.ownedCurrentValue, 0.01)
        assertEquals(1_500_000.0, eq.appreciation, 0.01)
        assertEquals(5_000_000.0, eq.netEquity, 0.01)
        assertEquals(300_000.0, eq.annualRentalIncome, 0.01)
        assertEquals(5.0, eq.netAnnualYield, 0.01)
    }

    @Test
    fun sipSchedule_weeklyRespectsTotalInstallmentsAndUpcomingStatus() {
        val plan = SipPlan(
            id = "sip_w",
            name = "Weekly ETF",
            monthlyAmount = 1500.0,
            startMonth = "2027-01",
            startDate = "2027-01-04",
            installmentDay = 4L,
            frequency = "WEEKLY",
            totalInstallments = 4L,
            status = "UPCOMING"
        )
        val specs = FinancialCalculators.generateSipSchedule(
            plan = plan,
            sipId = "sip_w",
            todayIso = "2026-12-30",
            horizonMonthsAhead = 6
        )
        assertEquals(4, specs.size)
        assertEquals("2027-01-04", specs[0].dueDate)
        assertEquals("2027-01-11", specs[1].dueDate)
        assertEquals("2027-01-25", specs[3].dueDate)
        assertEquals(1L, specs[0].installmentNumber)
        assertEquals(4L, specs[3].installmentNumber)
        assertTrue(specs.all { it.status == "UPCOMING" })
        assertTrue(specs.none { it.status == "PAID" })
    }

    @Test
    fun sipSummary_usesActualAmountPaidAndTracksCounts() {
        val plan = SipPlan(id = "s2", name = "Flexi Cap", monthlyAmount = 5000.0, currentValue = 11000.0, status = "ACTIVE")
        val rows = listOf(
            SipInstallment(id = "1", sipId = "s2", monthKey = "2026-11", dueDate = "2026-11-10", paidDate = "2026-11-10", amount = 5000.0, actualAmountPaid = 4990.5, status = "PAID"),
            SipInstallment(id = "2", sipId = "s2", monthKey = "2026-12", dueDate = "2026-12-10", paidDate = "2026-12-10", amount = 5000.0, actualAmountPaid = 5000.0, status = "PAID"),
            SipInstallment(id = "3", sipId = "s2", monthKey = "2027-01", dueDate = "2027-01-10", amount = 5000.0, status = "DUE"),
            SipInstallment(id = "4", sipId = "s2", monthKey = "2026-10", dueDate = "2026-10-10", amount = 5000.0, status = "MISSED"),
            SipInstallment(id = "5", sipId = "s2", monthKey = "2026-09", dueDate = "2026-09-10", amount = 5000.0, status = "SKIPPED")
        )
        val summary = FinancialCalculators.calculateSipSummary(plan, rows, "2026-12", "2026-12-30")
        assertEquals(9990.5, summary.actualInvested, 0.01)
        assertEquals(2, summary.paidCount)
        assertEquals(1, summary.pendingCount)
        assertEquals(1, summary.missedCount)
        assertEquals(1, summary.skippedCount)
    }

    @Test
    fun securityValidators_blocksUnsafeUrisTraversalBadMimeAndOversizedFiles() {
        assertTrue(SecurityValidators.isSafeContentUri("content://com.example.provider/doc/1"))
        assertTrue(SecurityValidators.isSafeContentUri(""))
        assertFalse(SecurityValidators.isSafeContentUri("file:///etc/passwd"))
        assertFalse(SecurityValidators.isSafeContentUri("javascript:alert(1)"))
        assertFalse(SecurityValidators.isSafeContentUri("content://provider/../secret"))

        assertEquals("secret.pdf", SecurityValidators.sanitizeFileName("../../dir\\secret.pdf"))
        assertTrue(SecurityValidators.isAllowedMimeType("application/pdf"))
        assertTrue(SecurityValidators.isAllowedMimeType("image/png"))
        assertFalse(SecurityValidators.isAllowedMimeType("application/x-dex"))

        assertNull(
            SecurityValidators.validateDocumentMetadata(
                "statement.pdf",
                "application/pdf",
                1024L,
                "content://docs/1"
            )
        )
        assertNotNull(
            SecurityValidators.validateDocumentMetadata(
                "huge.pdf",
                "application/pdf",
                SecurityValidators.MAX_DOC_FILE_BYTES + 1L,
                "content://docs/1"
            )
        )
    }

    @Test
    fun recycleBinSerializer_allowlistsOnlyRecoverableCollections() {
        assertTrue(RecycleBinSerializer.isAllowedCollection("properties"))
        assertTrue(RecycleBinSerializer.isAllowedCollection("sipPlans"))
        assertTrue(RecycleBinSerializer.isAllowedCollection("documents"))
        assertFalse(RecycleBinSerializer.isAllowedCollection("auditLogs"))
        assertFalse(RecycleBinSerializer.isAllowedCollection("recycleBin"))
        assertFalse(RecycleBinSerializer.isAllowedCollection("../users"))
    }
}

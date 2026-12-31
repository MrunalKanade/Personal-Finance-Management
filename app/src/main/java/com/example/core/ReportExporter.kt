package com.example.core

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import com.example.data.CashTransaction
import com.example.data.FixedDeposit
import com.example.data.InvestmentRecord
import com.example.data.LiabilityRecord
import com.example.data.OtherAssetRecord
import com.example.data.PropertyRecord
import com.example.data.SipInstallment
import com.example.data.SipPlan
import java.io.OutputStream

enum class ReportType(val title: String, val fileSlug: String) {
    NET_WORTH("Annual Financial Summary", "wealthvault_networth"),
    PROPERTIES("Property Report", "wealthvault_properties"),
    FIXED_DEPOSITS("Fixed Deposit Report", "wealthvault_fixed_deposits"),
    INVESTMENTS("Investment & SIP Report", "wealthvault_investments"),
    TRANSACTIONS("Income & Expense Report", "wealthvault_transactions"),
    LIABILITIES("Liability & Loan Report", "wealthvault_liabilities")
}

object ReportExporter {

    private fun csvCell(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun writeCsvReport(
        context: Context,
        uri: Uri,
        type: ReportType,
        ownerName: String,
        properties: List<PropertyRecord>,
        fds: List<FixedDeposit>,
        investments: List<InvestmentRecord>,
        transactions: List<CashTransaction>,
        liabilities: List<LiabilityRecord>,
        savingsBalance: Double,
        sipPlans: List<SipPlan> = emptyList(),
        otherAssets: List<OtherAssetRecord> = emptyList(),
        sipInstallments: List<SipInstallment> = emptyList()
    ): Result<Unit> = runCatching {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel reads ₹ and Unicode correctly
        sb.append('\uFEFF')
        sb.appendLine("WealthVault - ${type.title}")
        sb.appendLine("Generated On,${csvCell(IndianFormatters.isoToDisplay(IndianFormatters.todayIso()))}")
        sb.appendLine("Account,${csvCell(ownerName)}")
        sb.appendLine()

        when (type) {
            ReportType.NET_WORTH -> {
                val propTotal = FinancialCalculators.exactSum(properties.map { FinancialCalculators.propertyOwnedValue(it.currentValue, it.ownershipPct) })
                val propLoan = FinancialCalculators.exactSum(properties.map { it.outstandingLoanAmount })
                val fdTotal = FinancialCalculators.exactSum(fds.filter { it.status == "ACTIVE" }.map { it.principal })
                val nonSipInvTotal = FinancialCalculators.exactSum(investments.filter { inv ->
                    inv.status == "ACTIVE" && (inv.category != "SIP" || sipPlans.none { it.status != "CANCELLED" && it.name.equals(inv.name, true) })
                }.map { it.currentValue })
                val sipTotal = FinancialCalculators.exactSum(sipPlans.filter { it.status != "CANCELLED" }.map { it.currentValue })
                val otherTotal = FinancialCalculators.exactSum(otherAssets.map { it.currentValue })
                val liabTotal = FinancialCalculators.exactSum(liabilities.filter { it.status == "ACTIVE" }.map { it.outstandingAmount })
                val totalAssets = FinancialCalculators.exactSum(listOf(propTotal, fdTotal, nonSipInvTotal, sipTotal, savingsBalance, otherTotal))
                val netWorth = FinancialCalculators.exactDiff(totalAssets, liabTotal)
                val yearPrefix = IndianFormatters.todayIso().take(4)
                val yearInc = FinancialCalculators.exactSum(transactions.filter { it.txnType == "INCOME" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" && it.txnDate.startsWith(yearPrefix) }.map { it.amount })
                val yearExp = FinancialCalculators.exactSum(transactions.filter { it.txnType == "EXPENSE" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" && it.txnDate.startsWith(yearPrefix) }.map { it.amount })
                sb.appendLine("Category,Amount (INR),Notes")
                sb.appendLine("Properties (Ownership Adjusted),$propTotal,Estimated market values (linked loan: $propLoan)")
                sb.appendLine("Active Fixed Deposits (Principal),$fdTotal,Active FD accounts")
                sb.appendLine("Active Investments (Excl. SIPs),$nonSipInvTotal,Current estimated values")
                sb.appendLine("Active SIP Plans,$sipTotal,Current estimated values")
                sb.appendLine("Savings Balance,$savingsBalance,Liquid cash & bank")
                sb.appendLine("Other Assets,$otherTotal,Vehicles/jewelry/other assets")
                sb.appendLine("Total Assets,$totalAssets,")
                sb.appendLine("Total Liabilities,$liabTotal,Outstanding balances")
                sb.appendLine("Net Worth,$netWorth,Total Assets - Liabilities")
                sb.appendLine()
                sb.appendLine("Cash Flow Summary ($yearPrefix Actual),Amount (INR),Notes")
                sb.appendLine("Income,$yearInc,Transfers excluded")
                sb.appendLine("Expenses,$yearExp,Transfers excluded")
                sb.appendLine("Net Saved,${FinancialCalculators.exactDiff(yearInc, yearExp)},Income - Expenses")
                if (otherAssets.isNotEmpty()) {
                    sb.appendLine()
                    sb.appendLine("Other Assets,Category,Purchase Value,Current Value")
                    otherAssets.forEach { a ->
                        sb.appendLine(listOf(csvCell(a.name), csvCell(a.category), a.purchaseValue.toString(), a.currentValue.toString()).joinToString(","))
                    }
                }
            }

            ReportType.PROPERTIES -> {
                sb.appendLine("Name,Type,City,Purchase Date,Acquisition Cost,Current Value,Ownership %,Owned Value,Outstanding Loan,Net Equity,Annual Rent,Net Yield %,Appreciation,Appreciation %")
                properties.forEach { p ->
                    val eq = FinancialCalculators.calculatePropertyEquity(p)
                    sb.appendLine(
                        listOf(
                            csvCell(p.name), csvCell(p.propertyType), csvCell(p.city),
                            csvCell(IndianFormatters.isoToDisplay(p.purchaseDate)),
                            eq.totalAcquisitionCost.toString(), p.currentValue.toString(),
                            p.ownershipPct.toString(), eq.ownedCurrentValue.toString(),
                            eq.outstandingLoan.toString(), eq.netEquity.toString(),
                            eq.annualRentalIncome.toString(), String.format(java.util.Locale.US, "%.2f", eq.netAnnualYield),
                            eq.appreciation.toString(), String.format(java.util.Locale.US, "%.2f", eq.appreciationPct)
                        ).joinToString(",")
                    )
                }
            }

            ReportType.FIXED_DEPOSITS -> {
                sb.appendLine("Bank,Reference (Masked),Type,Principal,Rate %,Start Date,Maturity Date,Compounding,Est./Confirmed Maturity,Status,Value Type")
                fds.forEach { fd ->
                    val est = FinancialCalculators.calculateFdEstimate(
                        fd.principal, fd.interestRate, fd.startDate, fd.maturityDate,
                        fd.fdType, fd.compoundingFreq, fd.payoutFreq, fd.confirmedMaturity
                    )
                    sb.appendLine(
                        listOf(
                            csvCell(fd.bankName), csvCell(IndianFormatters.maskReference(fd.referenceNo)),
                            csvCell(fd.fdType), fd.principal.toString(), fd.interestRate.toString(),
                            csvCell(IndianFormatters.isoToDisplay(fd.startDate)),
                            csvCell(IndianFormatters.isoToDisplay(fd.maturityDate)),
                            csvCell(fd.compoundingFreq), String.format(java.util.Locale.US, "%.2f", est.maturityAmount),
                            csvCell(fd.status), if (est.isConfirmed) "Confirmed" else "Estimated"
                        ).joinToString(",")
                    )
                }
            }

            ReportType.INVESTMENTS -> {
                sb.appendLine("Name,Category,Provider,Investment Date,Invested Amount,Units,Current Value,P/L,Return %,Status")
                investments.forEach { inv ->
                    val (pnl, pct) = FinancialCalculators.investmentReturns(inv.investedAmount, inv.currentValue)
                    sb.appendLine(
                        listOf(
                            csvCell(inv.name), csvCell(inv.category), csvCell(inv.provider),
                            csvCell(IndianFormatters.isoToDisplay(inv.investmentDate)),
                            inv.investedAmount.toString(), inv.units.toString(),
                            inv.currentValue.toString(), pnl.toString(),
                            String.format(java.util.Locale.US, "%.2f", pct), csvCell(inv.status)
                        ).joinToString(",")
                    )
                }
                if (sipPlans.isNotEmpty()) {
                    val mk = IndianFormatters.currentMonthKey()
                    sb.appendLine()
                    sb.appendLine("SIP Plans")
                    sb.appendLine("Name,Fund,AMC,Scheme Category,Folio (Masked),Cycle Amount,Frequency,Due Day,Actual Invested,Current Value,P/L,Paid,Pending,Missed,Status")
                    sipPlans.forEach { s ->
                        val sum = FinancialCalculators.calculateSipSummary(s, sipInstallments, mk)
                        sb.appendLine(
                            listOf(
                                csvCell(s.name), csvCell(s.fundName), csvCell(s.provider),
                                csvCell(s.schemeCategory), csvCell(IndianFormatters.maskReference(s.folioNumber)),
                                s.monthlyAmount.toString(), csvCell(s.frequency), s.installmentDay.toString(),
                                sum.actualInvested.toString(), s.currentValue.toString(), sum.profitLoss.toString(),
                                sum.paidCount.toString(), sum.pendingCount.toString(), sum.missedCount.toString(),
                                csvCell(s.status)
                            ).joinToString(",")
                        )
                    }
                }
            }

            ReportType.TRANSACTIONS -> {
                sb.appendLine("Date,Type,Category,Amount,Status,Payment Method,Recurring,Description")
                transactions.sortedByDescending { it.txnDate }.forEach { t ->
                    sb.appendLine(
                        listOf(
                            csvCell(IndianFormatters.isoToDisplay(t.txnDate)),
                            csvCell(t.txnType), csvCell(t.category), t.amount.toString(),
                            csvCell(t.status.ifBlank { "ACTUAL" }),
                            csvCell(t.paymentMethod), if (t.recurring) "Yes" else "No",
                            csvCell(t.description)
                        ).joinToString(",")
                    )
                }
            }

            ReportType.LIABILITIES -> {
                sb.appendLine("Name,Category,Lender,Original Amount,Outstanding,Rate %,EMI,Frequency,Next EMI Date,Status")
                liabilities.forEach { l ->
                    sb.appendLine(
                        listOf(
                            csvCell(l.name), csvCell(l.category), csvCell(l.lender),
                            l.originalAmount.toString(), l.outstandingAmount.toString(),
                            l.interestRate.toString(), l.emiAmount.toString(),
                            csvCell(l.paymentFreq),
                            csvCell(IndianFormatters.isoToDisplay(l.nextEmiDate)),
                            csvCell(l.status)
                        ).joinToString(",")
                    )
                }
            }
        }

        val os: OutputStream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open destination file.")
        os.use { it.write(sb.toString().toByteArray(Charsets.UTF_8)) }
    }

    fun writePdfReport(
        context: Context,
        uri: Uri,
        type: ReportType,
        ownerName: String,
        properties: List<PropertyRecord>,
        fds: List<FixedDeposit>,
        investments: List<InvestmentRecord>,
        transactions: List<CashTransaction>,
        liabilities: List<LiabilityRecord>,
        savingsBalance: Double,
        sipPlans: List<SipPlan> = emptyList(),
        otherAssets: List<OtherAssetRecord> = emptyList(),
        sipInstallments: List<SipInstallment> = emptyList()
    ): Result<Unit> = runCatching {
        val doc = PdfDocument()
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val margin = 40f

        val titlePaint = Paint().apply {
            color = Color.parseColor("#0B1F3A")
            textSize = 20f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#475569")
            textSize = 11f
            isAntiAlias = true
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#0B1F3A") }
        val sectionPaint = Paint().apply {
            color = Color.parseColor("#0B1F3A")
            textSize = 13f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#0F172A")
            textSize = 10.5f
            isAntiAlias = true
        }
        val linePaint = Paint().apply {
            color = Color.parseColor("#DCE3EE")
            strokeWidth = 1f
        }
        val goldPaint = Paint().apply {
            color = Color.parseColor("#C9A227")
            strokeWidth = 2.5f
        }

        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas: Canvas = page.canvas
        var y = 0f

        fun drawHeader() {
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), 84f, headerBgPaint)
            canvas.drawLine(0f, 84f, pageWidth.toFloat(), 84f, goldPaint)
            val whiteTitle = Paint(titlePaint).apply { color = Color.WHITE }
            val whiteSub = Paint(subtitlePaint).apply { color = Color.parseColor("#CBD5E1") }
            canvas.drawText("WealthVault • ${type.title}", margin, 42f, whiteTitle)
            canvas.drawText(
                "Account: $ownerName   |   Date: ${IndianFormatters.isoToDisplay(IndianFormatters.todayIso())}   |   Currency: INR (₹)",
                margin,
                64f,
                whiteSub
            )
            y = 112f
        }

        fun ensureSpace(needed: Float) {
            if (y + needed > pageHeight - 48f) {
                doc.finishPage(page)
                pageNum++
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
                canvas = page.canvas
                drawHeader()
            }
        }

        fun writeRow(label: String, value: String, bold: Boolean = false) {
            ensureSpace(22f)
            val p = if (bold) Paint(bodyPaint).apply { isFakeBoldText = true } else bodyPaint
            canvas.drawText(label.take(56), margin, y, p)
            val valWidth = p.measureText(value)
            canvas.drawText(value, pageWidth - margin - valWidth, y, p)
            y += 6f
            canvas.drawLine(margin, y, pageWidth - margin, y, linePaint)
            y += 16f
        }

        drawHeader()

        when (type) {
            ReportType.NET_WORTH -> {
                val propTotal = properties.sumOf { FinancialCalculators.propertyOwnedValue(it.currentValue, it.ownershipPct) }
                val fdTotal = fds.filter { it.status == "ACTIVE" }.sumOf { it.principal }
                val nonSipInvTotal = investments.filter { inv ->
                    inv.status == "ACTIVE" && (inv.category != "SIP" || sipPlans.none { it.status != "CANCELLED" && it.name.equals(inv.name, true) })
                }.sumOf { it.currentValue }
                val sipTotal = sipPlans.filter { it.status != "CANCELLED" }.sumOf { it.currentValue }
                val otherTotal = otherAssets.sumOf { it.currentValue }
                val liabTotal = liabilities.filter { it.status == "ACTIVE" }.sumOf { it.outstandingAmount }
                val totalAssets = propTotal + fdTotal + nonSipInvTotal + sipTotal + savingsBalance + otherTotal
                val netWorth = totalAssets - liabTotal

                canvas.drawText("Balance Sheet Summary", margin, y, sectionPaint)
                y += 22f
                writeRow("Properties (Ownership Adjusted • Estimated)", IndianFormatters.formatInr(propTotal))
                writeRow("Active Fixed Deposits (Principal)", IndianFormatters.formatInr(fdTotal))
                writeRow("Active Investments (Excl. SIPs)", IndianFormatters.formatInr(nonSipInvTotal))
                writeRow("Active SIP Plans (Current Estimated)", IndianFormatters.formatInr(sipTotal))
                writeRow("Savings & Cash Balance", IndianFormatters.formatInr(savingsBalance))
                writeRow("Other Assets", IndianFormatters.formatInr(otherTotal))
                writeRow("Total Assets", IndianFormatters.formatInr(totalAssets), bold = true)
                writeRow("Total Outstanding Liabilities", IndianFormatters.formatInr(liabTotal))
                writeRow("Net Worth", IndianFormatters.formatInr(netWorth), bold = true)

                val yearPrefix = IndianFormatters.todayIso().take(4)
                val yearInc = FinancialCalculators.exactSum(transactions.filter { it.txnType == "INCOME" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" && it.txnDate.startsWith(yearPrefix) }.map { it.amount })
                val yearExp = FinancialCalculators.exactSum(transactions.filter { it.txnType == "EXPENSE" && it.status.ifBlank { "ACTUAL" } == "ACTUAL" && it.txnDate.startsWith(yearPrefix) }.map { it.amount })

                y += 14f
                canvas.drawText("Yearly Cash Flow ($yearPrefix Actual)", margin, y, sectionPaint)
                y += 22f
                writeRow("Total Income", IndianFormatters.formatInr(yearInc))
                writeRow("Total Expenses", IndianFormatters.formatInr(yearExp))
                writeRow("Net Saved", IndianFormatters.formatInr(FinancialCalculators.exactDiff(yearInc, yearExp)), bold = true)

                y += 14f
                canvas.drawText("Portfolio Counts", margin, y, sectionPaint)
                y += 22f
                writeRow("Properties Tracked", "${properties.size}")
                writeRow("Fixed Deposits (Active / Total)", "${fds.count { it.status == "ACTIVE" }} / ${fds.size}")
                writeRow("Investments Tracked", "${investments.size}")
                writeRow("SIP Plans (Active / Total)", "${sipPlans.count { it.status == "ACTIVE" }} / ${sipPlans.size}")
                writeRow("Other Assets Tracked", "${otherAssets.size}")
                writeRow("Loans & Liabilities (Active / Total)", "${liabilities.count { it.status == "ACTIVE" }} / ${liabilities.size}")
                writeRow("Recorded Transactions", "${transactions.size}")
            }

            ReportType.PROPERTIES -> {
                canvas.drawText("Property Holdings (${properties.size})", margin, y, sectionPaint)
                y += 22f
                properties.forEach { p ->
                    val eq = FinancialCalculators.calculatePropertyEquity(p)
                    writeRow(
                        "${p.name} (${p.city}, ${p.ownershipPct.toInt()}%)",
                        "Val: ${IndianFormatters.formatInr(eq.ownedCurrentValue)} | Eq: ${IndianFormatters.formatInr(eq.netEquity)}"
                    )
                }
            }

            ReportType.FIXED_DEPOSITS -> {
                canvas.drawText("Fixed Deposits (${fds.size})", margin, y, sectionPaint)
                y += 22f
                fds.forEach { fd ->
                    val est = FinancialCalculators.calculateFdEstimate(
                        fd.principal, fd.interestRate, fd.startDate, fd.maturityDate,
                        fd.fdType, fd.compoundingFreq, fd.payoutFreq, fd.confirmedMaturity
                    )
                    val tag = if (est.isConfirmed) "Conf." else "Est."
                    writeRow(
                        "${fd.bankName} • ${IndianFormatters.maskReference(fd.referenceNo)} • Mat: ${IndianFormatters.isoToDisplay(fd.maturityDate)}",
                        "${IndianFormatters.formatInr(fd.principal)} → ${IndianFormatters.formatInr(est.maturityAmount)} ($tag)"
                    )
                }
            }

            ReportType.INVESTMENTS -> {
                canvas.drawText("Investment Holdings (${investments.size})", margin, y, sectionPaint)
                y += 22f
                investments.forEach { inv ->
                    val (_, pct) = FinancialCalculators.investmentReturns(inv.investedAmount, inv.currentValue)
                    writeRow(
                        "${inv.name} (${inv.category.replace('_', ' ')})",
                        "${IndianFormatters.formatInr(inv.currentValue)} (${IndianFormatters.formatPercent(pct, true)})"
                    )
                }
                if (sipPlans.isNotEmpty()) {
                    val mk = IndianFormatters.currentMonthKey()
                    y += 10f
                    ensureSpace(30f)
                    canvas.drawText("SIP Plans (${sipPlans.size})", margin, y, sectionPaint)
                    y += 22f
                    sipPlans.forEach { s ->
                        val sum = FinancialCalculators.calculateSipSummary(s, sipInstallments, mk)
                        writeRow(
                            "${s.name} (${s.frequency} • ${s.status} • ${sum.paidCount}P/${sum.pendingCount}U/${sum.missedCount}M)",
                            "Inv: ${IndianFormatters.formatInr(sum.actualInvested)} | Val: ${IndianFormatters.formatInr(s.currentValue)}"
                        )
                    }
                }
            }

            ReportType.TRANSACTIONS -> {
                canvas.drawText("Recent Transactions (${transactions.size})", margin, y, sectionPaint)
                y += 22f
                transactions.sortedByDescending { it.txnDate }.take(120).forEach { t ->
                    val sign = when (t.txnType) {
                        "INCOME" -> "+"
                        "EXPENSE" -> "-"
                        else -> "⇄ "
                    }
                    writeRow(
                        "${IndianFormatters.isoToDisplay(t.txnDate)} • ${t.category}${if (t.description.isNotBlank()) " - ${t.description}" else ""}",
                        "$sign${IndianFormatters.formatInr(t.amount)}"
                    )
                }
            }

            ReportType.LIABILITIES -> {
                canvas.drawText("Loans & Liabilities (${liabilities.size})", margin, y, sectionPaint)
                y += 22f
                liabilities.forEach { l ->
                    writeRow(
                        "${l.name} (${l.lender} • ${l.interestRate}%)",
                        "Bal: ${IndianFormatters.formatInr(l.outstandingAmount)} | EMI: ${IndianFormatters.formatInr(l.emiAmount)}"
                    )
                }
            }
        }

        ensureSpace(32f)
        y += 12f
        val footerPaint = Paint(subtitlePaint).apply { textSize = 9.5f }
        canvas.drawText(
            "Note: Estimated valuations and projected FD maturity figures are informational. Verify final balances with respective institutions.",
            margin,
            y,
            footerPaint
        )

        doc.finishPage(page)
        val os: OutputStream = context.contentResolver.openOutputStream(uri)
            ?: throw IllegalStateException("Could not open destination file.")
        os.use { doc.writeTo(it) }
        doc.close()
    }
}

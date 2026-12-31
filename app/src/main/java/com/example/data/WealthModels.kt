package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phoneNumber: String = "",
    val dateOfBirth: String = "",
    val address: String = "",
    val country: String = "India",
    val photoLocalUri: String = "",
    val baseCurrency: String = "INR",
    val numberFormat: String = "INDIAN",
    val dateFormat: String = "DD/MM/YYYY",
    val financialYearStart: String = "APRIL",
    val defaultDashboardPeriod: String = "THIS_MONTH",
    val themeMode: String = "SYSTEM",
    val sidebarCompact: Boolean = false,
    val dashShowCharts: Boolean = true,
    val dashShowQuickActions: Boolean = true,
    val dashShowRecentActivity: Boolean = true,
    val notifSip: Boolean = true,
    val notifFd: Boolean = true,
    val notifEmi: Boolean = true,
    val notifBills: Boolean = true,
    val notifTax: Boolean = true,
    val notifInvestments: Boolean = true,
    val notifSecurity: Boolean = true,
    val totpEnabled: Boolean = false,
    val totpRecoveryHashes: List<String> = emptyList(),
    val totpLastUsedStep: Long = 0L,
    val totpFailedAttempts: Long = 0L,
    val totpLockoutUntilMs: Long = 0L,
    val totpEnrolledAt: String = "",
    val savingsBalance: Double = 0.0,
    val hideBalances: Boolean = false,
    val aiConsentAccepted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoginSessionRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val deviceId: String = "",
    val deviceName: String = "",
    val platform: String = "Android",
    val appVersion: String = "1.0",
    val lastActiveIso: String = "",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PropertyRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val propertyType: String = "APARTMENT",
    val address: String = "",
    val city: String = "",
    val purchaseDate: String = "",
    val purchasePrice: Double = 0.0,
    val currentValue: Double = 0.0,
    val ownershipType: String = "SOLE",
    val ownershipPct: Double = 100.0,
    val area: Double = 0.0,
    val areaUnit: String = "SQFT",
    val registrationRef: String = "",
    val loanRef: String = "",
    val registrationCharges: Double = 0.0,
    val additionalCosts: Double = 0.0,
    val outstandingLoanAmount: Double = 0.0,
    val monthlyRentalIncome: Double = 0.0,
    val annualMaintenance: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ValuationHistory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val propertyId: String = "",
    val estimatedValue: Double = 0.0,
    val valuationDate: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FixedDeposit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bankName: String = "",
    val referenceNo: String = "",
    val principal: Double = 0.0,
    val interestRate: Double = 0.0,
    val startDate: String = "",
    val maturityDate: String = "",
    val durationMonths: Long = 12L,
    val fdType: String = "CUMULATIVE",
    val compoundingFreq: String = "QUARTERLY",
    val payoutFreq: String = "ON_MATURITY",
    val confirmedMaturity: Double? = null,
    val nominee: String = "",
    val status: String = "ACTIVE",
    val closureType: String = "NONE",
    val closureDate: String = "",
    val actualMaturityAmount: Double? = null,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FdRenewal(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fdId: String = "",
    val previousMaturityDate: String = "",
    val newMaturityDate: String = "",
    val previousPrincipal: Double = 0.0,
    val newPrincipal: Double = 0.0,
    val newInterestRate: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvestmentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "MUTUAL_FUND",
    val provider: String = "",
    val investmentDate: String = "",
    val investedAmount: Double = 0.0,
    val units: Double = 0.0,
    val currentValue: Double = 0.0,
    val valuationDate: String = "",
    val maturityDate: String = "",
    val status: String = "ACTIVE",
    val schemeType: String = "",
    val folioNumber: String = "",
    val investmentMode: String = "",
    val purchaseNav: Double = 0.0,
    val currentNav: Double = 0.0,
    val tickerSymbol: String = "",
    val exchange: String = "",
    val purchasePrice: Double = 0.0,
    val currentPrice: Double = 0.0,
    val brokerageCharges: Double = 0.0,
    val accountNumber: String = "",
    val openingDate: String = "",
    val interestRate: Double = 0.0,
    val withdrawalEligibilityDate: String = "",
    val nominee: String = "",
    val customCategory: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class InvestmentTxn(
    @DocumentId val id: String = "",
    val userId: String = "",
    val investmentId: String = "",
    val txnType: String = "BUY",
    val amount: Double = 0.0,
    val units: Double = 0.0,
    val txnDate: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SipPlan(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val fundName: String = "",
    val provider: String = "",
    val monthlyAmount: Double = 0.0,
    val startMonth: String = "",
    val startDate: String = "",
    val installmentDay: Long = 10L,
    val frequency: String = "MONTHLY",
    val endDate: String = "",
    val currentValue: Double = 0.0,
    val valuationDate: String = "",
    val status: String = "ACTIVE",
    val schemeCategory: String = "",
    val folioNumber: String = "",
    val totalInstallments: Long = 0L,
    val nominee: String = "",
    val cancelDate: String = "",
    val cancelReason: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SipInstallment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sipId: String = "",
    val sipName: String = "",
    val monthKey: String = "",
    val dueDate: String = "",
    val amount: Double = 0.0,
    val status: String = "SCHEDULED",
    val paidDate: String = "",
    val installmentNumber: Long = 0L,
    val actualAmountPaid: Double? = null,
    val txnRef: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SipAmountChange(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sipId: String = "",
    val previousAmount: Double = 0.0,
    val newAmount: Double = 0.0,
    val effectiveMonth: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SipStatusChange(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sipId: String = "",
    val previousStatus: String = "",
    val newStatus: String = "",
    val effectiveDate: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecycleBinItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val entityType: String = "",
    val originalCollection: String = "",
    val originalId: String = "",
    val title: String = "",
    val summary: String = "",
    val payloadJson: String = "",
    val deletedAt: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OtherAssetRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "OTHER",
    val purchaseDate: String = "",
    val purchaseValue: Double = 0.0,
    val currentValue: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CashTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txnType: String = "EXPENSE",
    val category: String = "Household",
    val amount: Double = 0.0,
    val txnDate: String = "",
    val paymentMethod: String = "UPI",
    val description: String = "",
    val recurring: Boolean = false,
    val recurringFreq: String = "NONE",
    val status: String = "ACTUAL",
    val linkedType: String = "NONE",
    val linkedId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LiabilityRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = "HOME_LOAN",
    val lender: String = "",
    val originalAmount: Double = 0.0,
    val outstandingAmount: Double = 0.0,
    val interestRate: Double = 0.0,
    val startDate: String = "",
    val endDate: String = "",
    val emiAmount: Double = 0.0,
    val paymentFreq: String = "MONTHLY",
    val nextEmiDate: String = "",
    val status: String = "ACTIVE",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoanRepayment(
    @DocumentId val id: String = "",
    val userId: String = "",
    val liabilityId: String = "",
    val amount: Double = 0.0,
    val principalComponent: Double = 0.0,
    val interestComponent: Double = 0.0,
    val paymentDate: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DocumentRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "OTHER",
    val linkedType: String = "NONE",
    val linkedId: String = "",
    val linkedName: String = "",
    val fileName: String = "",
    val mimeType: String = "application/pdf",
    val fileSizeBytes: Long = 0L,
    val localUri: String = "",
    val uploadDate: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReminderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val category: String = "CUSTOM",
    val dueDate: String = "",
    val advanceDays: Long = 7L,
    val recurringFreq: String = "NONE",
    val amount: Double? = null,
    val completed: Boolean = false,
    val sourceKey: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NetWorthSnapshot(
    @DocumentId val id: String = "",
    val userId: String = "",
    val monthKey: String = "",
    val totalAssets: Double = 0.0,
    val totalLiabilities: Double = 0.0,
    val netWorth: Double = 0.0,
    val propertyTotal: Double = 0.0,
    val fdTotal: Double = 0.0,
    val investmentTotal: Double = 0.0,
    val savingsTotal: Double = 0.0,
    val otherAssetsTotal: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val action: String = "",
    val entityType: String = "",
    val entitySummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FamilyMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val relationship: String = "",
    val email: String = "",
    val canViewAssets: Boolean = false,
    val canViewLiabilities: Boolean = false,
    val canViewDocuments: Boolean = false,
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object WealthConstants {
    val propertyTypes = listOf("HOUSE", "APARTMENT", "LAND", "COMMERCIAL", "OTHER")
    val ownershipTypes = listOf("SOLE", "JOINT", "FAMILY")
    val areaUnits = listOf("SQFT", "SQM", "ACRE", "GUNTHA")
    val fdTypes = listOf("CUMULATIVE", "NON_CUMULATIVE")
    val compoundingFreqs = listOf("MONTHLY", "QUARTERLY", "HALF_YEARLY", "YEARLY")
    val payoutFreqs = listOf("ON_MATURITY", "MONTHLY", "QUARTERLY", "HALF_YEARLY", "YEARLY")
    val fdStatuses = listOf("ACTIVE", "MATURED", "CLOSED")
    val fdClosureTypes = listOf("NONE", "MATURED", "PREMATURE")
    val investmentCategories = listOf("MUTUAL_FUND", "STOCK", "PPF", "EPF", "BOND", "GOLD", "SILVER", "OTHER")
    val investmentModes = listOf("LUMP_SUM", "SIP")
    val investmentStatuses = listOf("ACTIVE", "REDEEMED", "MATURED")
    val investmentTxnTypes = listOf("BUY", "SIP", "WITHDRAWAL", "DIVIDEND")
    val sipFrequencies = listOf("WEEKLY", "MONTHLY", "QUARTERLY")
    val sipPlanStatuses = listOf("ACTIVE", "UPCOMING", "PAUSED", "COMPLETED", "CANCELLED")
    val sipInstallmentEditStatuses = listOf("SCHEDULED", "DUE", "PAID", "MISSED", "SKIPPED")
    val sipStatuses = listOf("ACTIVE", "UPCOMING", "DUE", "PAID", "MISSED", "SKIPPED", "PAUSED", "COMPLETED", "CANCELLED")
    val sipInstallmentStatuses = listOf("SCHEDULED", "UPCOMING", "DUE", "PAID", "MISSED", "SKIPPED", "CANCELLED")
    val themeModes = listOf("SYSTEM", "LIGHT", "DARK")
    val currencies = listOf("INR", "USD", "EUR")
    val numberFormats = listOf("INDIAN", "INTL")
    val dateFormats = listOf("DD/MM/YYYY", "MM/DD/YYYY", "YYYY-MM-DD")
    val financialYears = listOf("APRIL", "JANUARY")
    val dashboardPeriods = listOf("THIS_MONTH", "LAST_MONTH", "LAST_3_MONTHS", "THIS_FY", "LAST_FY", "CUSTOM")
    val otherAssetCategories = listOf("VEHICLE", "JEWELRY", "ART_COLLECTIBLE", "RECEIVABLE", "BUSINESS_EQUITY", "CASH_RESERVE", "OTHER")
    val incomeCategories = listOf(
        "Salary",
        "Business Income",
        "Rental Income",
        "Interest",
        "Dividends",
        "Freelance Income",
        "FD Interest",
        "Investment Income",
        "Other Income"
    )
    val expenseCategories = listOf(
        "Household",
        "Groceries",
        "Education",
        "Healthcare",
        "Transportation",
        "Shopping",
        "Bills",
        "Insurance",
        "Taxes",
        "EMI",
        "Travel",
        "Electricity & Water",
        "Property Maintenance",
        "Other Expenses"
    )
    val transferCategories = listOf("Bank Transfer", "Savings Deposit", "FD Funding", "Wallet Top-up")
    val txnStatuses = listOf("ACTUAL", "EXPECTED")
    val paymentMethods = listOf("Bank Transfer", "UPI", "Debit Card", "Credit Card", "Cheque", "Cash")
    val loanCategories = listOf("HOME_LOAN", "PERSONAL_LOAN", "VEHICLE_LOAN", "EDUCATION_LOAN", "OTHER")
    val paymentFreqs = listOf("MONTHLY", "QUARTERLY", "YEARLY")
    val docCategories = listOf("SALE_DEED", "REGISTRATION", "FD_RECEIPT", "BANK_STATEMENT", "INVESTMENT_STATEMENT", "TAX_RECEIPT", "INSURANCE", "LOAN_DOC", "OTHER")
    val docLinkedTypes = listOf("NONE", "PROPERTY", "FD", "INVESTMENT", "SIP", "LIABILITY", "OTHER_ASSET")
    val reminderCategories = listOf("FD_MATURITY", "PROPERTY_TAX", "INSURANCE", "EMI", "CREDIT_CARD", "UTILITY", "ELECTRICITY", "WATER", "PPF", "SIP", "INCOME_TAX", "ADVANCE_TAX", "CUSTOM")
    val recurringFreqs = listOf("NONE", "MONTHLY", "QUARTERLY", "HALF_YEARLY", "YEARLY")
    val familyStatuses = listOf("PENDING", "ACTIVE", "REVOKED")
}

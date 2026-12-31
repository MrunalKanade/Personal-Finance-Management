package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.IndianFormatters
import com.example.data.AiAssistantService
import com.example.data.CashTransaction
import com.example.data.ChatMessage
import com.example.data.DocumentRecord
import com.example.data.FamilyMember
import com.example.data.FixedDeposit
import com.example.data.InvestmentRecord
import com.example.data.LiabilityRecord
import com.example.data.LoginSessionRecord
import com.example.data.NetWorthSnapshot
import com.example.data.OtherAssetRecord
import com.example.data.PropertyRecord
import com.example.data.RecycleBinItem
import com.example.data.ReminderRecord
import com.example.data.SipInstallment
import com.example.data.SipPlan
import com.example.data.WealthRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "WealthViewModel"

class WealthViewModel(
    private val repository: WealthRepository,
    private val aiService: AiAssistantService,
    private val userDisplayName: String,
    private val userEmail: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(WealthUiState())
    val uiState: StateFlow<WealthUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(userDisplayName, userEmail)
                .onFailure { emitMessage("Could not initialize profile: ${it.localizedMessage}") }
        }
        startListeners()
    }

    private fun startListeners() {
        fun <T> collectStream(
            flow: kotlinx.coroutines.flow.Flow<T>,
            label: String,
            onData: (WealthUiState, T) -> WealthUiState
        ) {
            viewModelScope.launch {
                flow.catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val msg = fsError?.localizedMessage ?: error.localizedMessage ?: "Failed to sync $label"
                    Log.e(TAG, "Stream error on $label: $msg", error)
                    _uiState.update { state ->
                        if (state.loadState is DataLoadState.Loading) {
                            state.copy(loadState = DataLoadState.Error(msg))
                        } else state
                    }
                }.collect { value ->
                    _uiState.update { current ->
                        onData(current, value).copy(loadState = DataLoadState.Ready)
                    }
                }
            }
        }

        collectStream(repository.observeProfile(), "profile") { s, v -> s.copy(profile = v) }
        collectStream(repository.observeProperties(), "properties") { s, v -> s.copy(properties = v) }
        collectStream(repository.observeValuationHistory(), "valuations") { s, v -> s.copy(valuationHistory = v) }
        collectStream(repository.observeFixedDeposits(), "fixed deposits") { s, v -> s.copy(fixedDeposits = v) }
        collectStream(repository.observeFdRenewals(), "FD renewals") { s, v -> s.copy(fdRenewals = v) }
        collectStream(repository.observeInvestments(), "investments") { s, v -> s.copy(investments = v) }
        collectStream(repository.observeInvestmentTxns(), "investment transactions") { s, v -> s.copy(investmentTxns = v) }
        collectStream(repository.observeSipPlans(), "SIP plans") { s, v -> s.copy(sipPlans = v) }
        collectStream(repository.observeSipInstallments(), "SIP installments") { s, v -> s.copy(sipInstallments = v) }
        collectStream(repository.observeSipAmountChanges(), "SIP amount changes") { s, v -> s.copy(sipAmountChanges = v) }
        collectStream(repository.observeSipStatusHistory(), "SIP status history") { s, v -> s.copy(sipStatusHistory = v) }
        collectStream(repository.observeRecycleBin(), "recycle bin") { s, v -> s.copy(recycleBin = v) }
        collectStream(repository.observeOtherAssets(), "other assets") { s, v -> s.copy(otherAssets = v) }
        collectStream(repository.observeTransactions(), "transactions") { s, v -> s.copy(transactions = v) }
        collectStream(repository.observeLiabilities(), "liabilities") { s, v -> s.copy(liabilities = v) }
        collectStream(repository.observeLoanRepayments(), "repayments") { s, v -> s.copy(loanRepayments = v) }
        collectStream(repository.observeDocuments(), "documents") { s, v -> s.copy(documents = v) }
        collectStream(repository.observeReminders(), "reminders") { s, v -> s.copy(reminders = v) }
        collectStream(repository.observeSnapshots(), "snapshots") { s, v -> s.copy(snapshots = v) }
        collectStream(repository.observeAuditLogs(), "audit logs") { s, v -> s.copy(auditLogs = v) }
        collectStream(repository.observeFamilyMembers(), "family members") { s, v -> s.copy(familyMembers = v) }
        collectStream(repository.observeLoginSessions(), "login sessions") { s, v -> s.copy(loginSessions = v) }
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    private fun runAction(
        successMsg: String,
        syncRemindersAfter: Boolean = false,
        block: suspend () -> Result<Unit>
    ) {
        viewModelScope.launch {
            block()
                .onSuccess {
                    if (successMsg.isNotBlank()) emitMessage(successMsg)
                    if (syncRemindersAfter) {
                        delay(450)
                        syncScheduleReminders(silent = true)
                    }
                }
                .onFailure { emitMessage(it.localizedMessage ?: "Operation failed. Please try again.") }
        }
    }

    fun selectMonth(monthKey: String) {
        _uiState.update { it.copy(selectedMonthKey = monthKey) }
    }

    fun setDashboardPeriod(period: String, customStart: String = "", customEnd: String = "") {
        _uiState.update { state ->
            state.copy(
                dashboardPeriod = period,
                customStartIso = if (customStart.isNotBlank()) customStart else state.customStartIso,
                customEndIso = if (customEnd.isNotBlank()) customEnd else state.customEndIso
            )
        }
    }

    fun toggleHideBalances() {
        val next = !_uiState.value.hideBalances
        runAction("") { repository.updateProfileSettings(hideBalances = next) }
    }

    fun updateSavingsBalance(amount: Double) =
        runAction("Savings balance updated") { repository.updateProfileSettings(savingsBalance = amount) }

    fun setAiConsent(accepted: Boolean) =
        runAction(if (accepted) "AI Assistant enabled" else "AI consent revoked") {
            repository.updateProfileSettings(aiConsentAccepted = accepted)
        }

    fun updateFullProfile(updates: Map<String, Any>, successMsg: String = "Settings saved") =
        runAction(successMsg) { repository.updateFullUserProfile(updates) }

    fun recordCurrentSession(deviceId: String, deviceName: String, appVersion: String = "1.0") {
        viewModelScope.launch {
            repository.recordLoginSession(deviceId, deviceName, appVersion)
        }
    }

    fun revokeLoginSession(sessionId: String) =
        runAction("Session marked revoked") { repository.revokeLoginSession(sessionId) }

    fun revokeOtherSessions(currentDeviceId: String) =
        runAction("Other active sessions revoked") {
            repository.revokeOtherSessions(currentDeviceId, _uiState.value.loginSessions)
        }

    fun enableTotp(recoveryHashes: List<String>, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.enableTotp(recoveryHashes)
                .onSuccess {
                    emitMessage("Two-factor authentication enabled")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "Failed to enable 2FA")
                    onDone(false)
                }
        }
    }

    fun recordTotpFailure(failedAttempts: Long, lockoutUntilMs: Long) {
        viewModelScope.launch {
            repository.recordTotpFailure(failedAttempts, lockoutUntilMs)
        }
    }

    fun recordTotpSuccess(usedStep: Long) {
        viewModelScope.launch {
            repository.recordTotpSuccess(usedStep)
        }
    }

    fun consumeRecoveryCode(remainingHashes: List<String>, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.consumeRecoveryCode(remainingHashes)
                .onSuccess {
                    emitMessage("Recovery code accepted (${remainingHashes.size} left)")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "Could not verify recovery code")
                    onDone(false)
                }
        }
    }

    fun regenerateRecoveryCodes(newHashes: List<String>, onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.regenerateRecoveryCodes(newHashes)
                .onSuccess {
                    emitMessage("New recovery codes saved")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "Failed to regenerate recovery codes")
                    onDone(false)
                }
        }
    }

    fun disableTotp(onDone: (Boolean) -> Unit = {}) {
        viewModelScope.launch {
            repository.disableTotp()
                .onSuccess {
                    emitMessage("Two-factor authentication disabled")
                    onDone(true)
                }
                .onFailure {
                    emitMessage(it.localizedMessage ?: "Failed to disable 2FA")
                    onDone(false)
                }
        }
    }

    fun exportAllDataJson(onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val res = repository.exportAllUserDataJson()
            res.onSuccess { emitMessage("Backup exported securely") }
                .onFailure { emitMessage(it.localizedMessage ?: "Export failed") }
            onResult(res)
        }
    }

    fun deleteAllUserData(onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = repository.deleteAllUserDataAndProfile()
            res.onFailure { emitMessage(it.localizedMessage ?: "Account deletion failed") }
            onResult(res)
        }
    }

    // --- PROPERTIES ---
    fun saveProperty(record: PropertyRecord) =
        runAction(if (record.id.isBlank()) "Property added" else "Property updated") {
            repository.saveProperty(record)
        }

    fun recordValuation(propertyId: String, newValue: Double, date: String, note: String) =
        runAction("Valuation recorded") {
            repository.recordPropertyValuation(propertyId, newValue, date, note)
        }

    fun recordPropertyExpense(
        property: PropertyRecord,
        category: String,
        amount: Double,
        date: String,
        paymentMethod: String,
        description: String
    ) = runAction("Property expense recorded") {
        val desc = if (description.isBlank()) "${property.name} — $category" else "${property.name}: $description"
        repository.saveTransaction(
            CashTransaction(
                txnType = "EXPENSE",
                category = category,
                amount = amount,
                txnDate = date,
                paymentMethod = paymentMethod,
                description = desc,
                status = "ACTUAL",
                linkedType = "PROPERTY",
                linkedId = property.id
            )
        )
    }

    fun deleteProperty(id: String, name: String) =
        runAction("Property moved to Recycle Bin") { repository.deleteProperty(id, name) }

    fun deleteValuationHistory(id: String) =
        runAction("Valuation entry moved to Recycle Bin") { repository.deleteValuationHistory(id) }

    // --- FIXED DEPOSITS ---
    fun saveFixedDeposit(fd: FixedDeposit) =
        runAction(if (fd.id.isBlank()) "Fixed Deposit added" else "Fixed Deposit updated", syncRemindersAfter = true) {
            repository.saveFixedDeposit(fd)
        }

    fun closeFixedDeposit(fd: FixedDeposit, closureType: String, closureDate: String, actualAmount: Double, note: String) =
        runAction(if (closureType == "PREMATURE") "FD marked prematurely closed" else "FD marked matured") {
            repository.closeFixedDeposit(fd, closureType, closureDate, actualAmount, note)
        }

    fun renewFixedDeposit(fd: FixedDeposit, newMaturity: String, newPrincipal: Double, newRate: Double, note: String) =
        runAction("Fixed Deposit renewed", syncRemindersAfter = true) {
            repository.renewFixedDeposit(fd, newMaturity, newPrincipal, newRate, note)
        }

    fun deleteFixedDeposit(id: String, bankName: String) =
        runAction("Fixed Deposit moved to Recycle Bin") { repository.deleteFixedDeposit(id, bankName) }

    fun deleteFdRenewal(id: String) =
        runAction("FD renewal entry moved to Recycle Bin") { repository.deleteFdRenewal(id) }

    // --- INVESTMENTS ---
    fun saveInvestment(inv: InvestmentRecord) =
        runAction(if (inv.id.isBlank()) "Investment added" else "Investment updated") {
            repository.saveInvestment(inv)
        }

    fun addInvestmentTxn(inv: InvestmentRecord, txnType: String, amount: Double, units: Double, date: String, note: String) =
        runAction("Investment transaction recorded") {
            repository.addInvestmentTxn(inv, txnType, amount, units, date, note)
        }

    fun updateInvestmentValuation(investmentId: String, newCurrentValue: Double, valuationDate: String) =
        runAction("Investment valuation updated") {
            repository.updateInvestmentValuation(investmentId, newCurrentValue, valuationDate)
        }

    fun deleteInvestment(id: String, name: String) =
        runAction("Investment moved to Recycle Bin") { repository.deleteInvestment(id, name) }

    fun deleteInvestmentTxn(id: String) =
        runAction("Investment transaction moved to Recycle Bin") { repository.deleteInvestmentTxn(id) }

    // --- SIP AUTOMATION ---
    fun saveSipPlan(plan: SipPlan) =
        runAction(if (plan.id.isBlank()) "SIP plan created & scheduled" else "SIP plan updated", syncRemindersAfter = true) {
            val s = _uiState.value
            repository.saveSipPlan(
                plan = plan,
                existingInstallments = s.sipInstallments,
                existingChanges = s.sipAmountChanges
            )
        }

    fun changeSipAmount(plan: SipPlan, newAmount: Double, effectiveMonth: String, note: String) =
        runAction("SIP amount updated from $effectiveMonth", syncRemindersAfter = true) {
            val s = _uiState.value
            repository.changeSipAmount(
                plan = plan,
                newAmount = newAmount,
                effectiveMonth = effectiveMonth,
                note = note,
                existingInstallments = s.sipInstallments,
                existingChanges = s.sipAmountChanges
            )
        }

    fun setSipPlanStatus(
        plan: SipPlan,
        newStatus: String,
        reason: String = "",
        effectiveDate: String = IndianFormatters.todayIso()
    ) = runAction("SIP marked $newStatus", syncRemindersAfter = true) {
        val s = _uiState.value
        repository.setSipPlanStatus(
            plan = plan,
            newStatus = newStatus,
            existingInstallments = s.sipInstallments,
            existingChanges = s.sipAmountChanges,
            reason = reason,
            effectiveDate = effectiveDate
        )
    }

    fun updateSipValuation(sipId: String, newCurrentValue: Double, valuationDate: String) =
        runAction("SIP valuation updated") {
            repository.updateSipValuation(sipId, newCurrentValue, valuationDate)
        }

    fun updateSipInstallmentStatus(
        installment: SipInstallment,
        newStatus: String,
        paidDate: String = "",
        actualAmountPaid: Double? = null,
        txnRef: String = "",
        note: String = ""
    ) = runAction("Installment marked $newStatus", syncRemindersAfter = true) {
        repository.updateSipInstallmentStatus(
            installment = installment,
            newStatus = newStatus,
            paidDate = paidDate,
            actualAmountPaid = actualAmountPaid,
            txnRef = txnRef,
            note = note
        )
    }

    fun deleteSipPlan(id: String, name: String, deleteHistory: Boolean = false) =
        runAction(
            if (deleteHistory) "SIP & all associated history deleted" else "SIP moved to Recycle Bin (history preserved)",
            syncRemindersAfter = true
        ) {
            repository.deleteSipPlan(id, name, deleteHistory)
        }

    // --- OTHER ASSETS ---
    fun saveOtherAsset(asset: OtherAssetRecord) =
        runAction(if (asset.id.isBlank()) "Asset added" else "Asset updated") {
            repository.saveOtherAsset(asset)
        }

    fun deleteOtherAsset(id: String, name: String) =
        runAction("Asset moved to Recycle Bin") { repository.deleteOtherAsset(id, name) }

    // --- TRANSACTIONS ---
    fun saveTransaction(txn: CashTransaction) =
        runAction(if (txn.id.isBlank()) "Transaction recorded" else "Transaction updated", syncRemindersAfter = txn.recurring) {
            repository.saveTransaction(txn)
        }

    fun deleteTransaction(id: String) =
        runAction("Transaction moved to Recycle Bin") { repository.deleteTransaction(id) }

    // --- LIABILITIES ---
    fun saveLiability(loan: LiabilityRecord) =
        runAction(if (loan.id.isBlank()) "Loan added" else "Loan updated", syncRemindersAfter = true) {
            repository.saveLiability(loan)
        }

    fun recordLoanRepayment(
        loan: LiabilityRecord,
        amount: Double,
        principal: Double,
        interest: Double,
        date: String,
        note: String
    ) = runAction("Repayment recorded") {
        repository.recordLoanRepayment(loan, amount, principal, interest, date, note)
    }

    fun deleteLiability(id: String, name: String) =
        runAction("Loan moved to Recycle Bin") { repository.deleteLiability(id, name) }

    fun deleteLoanRepayment(id: String) =
        runAction("Repayment entry moved to Recycle Bin") { repository.deleteLoanRepayment(id) }

    // --- DOCUMENT VAULT ---
    fun saveDocument(doc: DocumentRecord) =
        runAction(if (doc.id.isBlank()) "Document cataloged securely" else "Document updated") {
            repository.saveDocument(doc)
        }

    fun deleteDocument(id: String, title: String) =
        runAction("Document record moved to Recycle Bin") { repository.deleteDocument(id, title) }

    // --- REMINDERS ---
    fun saveReminder(rem: ReminderRecord) =
        runAction(if (rem.id.isBlank()) "Reminder created" else "Reminder updated") {
            repository.saveReminder(rem)
        }

    fun syncScheduleReminders(silent: Boolean = false) {
        viewModelScope.launch {
            val s = _uiState.value
            repository.syncScheduleReminders(
                sips = s.sipPlans,
                sipInstallments = s.sipInstallments,
                fds = s.fixedDeposits,
                loans = s.liabilities,
                recurringTxns = s.transactions.filter { it.recurring }
            ).onSuccess { count ->
                if (!silent) {
                    emitMessage(
                        if (count > 0) "Synced $count schedule reminders" else "All schedules already up to date"
                    )
                }
            }.onFailure {
                if (!silent) emitMessage(it.localizedMessage ?: "Failed to sync reminders")
            }
        }
    }

    fun toggleReminder(id: String, completed: Boolean) =
        runAction(if (completed) "Reminder marked completed" else "Reminder reopened") {
            repository.toggleReminderComplete(id, completed)
        }

    fun snoozeReminder(id: String, newDueDate: String) =
        runAction("Reminder snoozed to ${IndianFormatters.isoToDisplay(newDueDate)}") {
            repository.snoozeReminder(id, newDueDate)
        }

    fun deleteReminder(id: String) =
        runAction("Reminder moved to Recycle Bin") { repository.deleteReminder(id) }

    // --- RECYCLE BIN ---
    fun restoreFromRecycleBin(item: RecycleBinItem) =
        runAction("Restored \"${item.title.take(40)}\"") {
            repository.restoreFromRecycleBin(item)
        }

    fun permanentlyDeleteFromRecycleBin(item: RecycleBinItem) =
        runAction("Permanently deleted \"${item.title.take(40)}\"") {
            repository.permanentlyDeleteFromRecycleBin(item)
        }

    fun emptyRecycleBin() {
        val items = _uiState.value.recycleBin
        if (items.isEmpty()) return
        runAction("Recycle Bin emptied (${items.size} items)") {
            repository.emptyRecycleBin(items)
        }
    }

    fun captureMonthlySnapshot() {
        val s = _uiState.value
        val monthKey = IndianFormatters.currentMonthKey()
        val snap = NetWorthSnapshot(
            monthKey = monthKey,
            totalAssets = s.totalAssets,
            totalLiabilities = s.totalLiabilities,
            netWorth = s.netWorth,
            propertyTotal = s.totalPropertyValue,
            fdTotal = s.totalFdPrincipal,
            investmentTotal = s.totalCombinedInvestments,
            savingsTotal = s.savingsBalance,
            otherAssetsTotal = s.totalOtherAssets
        )
        runAction("Saved ${IndianFormatters.monthKeyToLabel(monthKey)} net worth snapshot") {
            repository.saveMonthlySnapshot(snap)
        }
    }

    fun saveFamilyMember(member: FamilyMember) =
        runAction(if (member.id.isBlank()) "Family member profile added" else "Permissions updated") {
            repository.saveFamilyMember(member)
        }

    fun deleteFamilyMember(id: String, name: String) =
        runAction("Family member moved to Recycle Bin") { repository.deleteFamilyMember(id, name) }

    fun clearAiChat() {
        _uiState.update { it.copy(chatMessages = emptyList(), aiError = null) }
    }

    fun askAiAssistant(question: String) {
        val trimmed = question.trim()
        if (trimmed.isBlank()) return
        val current = _uiState.value
        if (!current.aiConsentAccepted) {
            emitMessage("Please review and accept the AI privacy notice first.")
            return
        }
        val userMsg = ChatMessage(id = UUID.randomUUID().toString(), fromUser = true, text = trimmed)
        val assistantMsgId = UUID.randomUUID().toString()
        val priorHistory = current.chatMessages.filter { !it.streaming }
        val contextSummary = current.buildSanitizedAiContext()

        _uiState.update {
            it.copy(
                chatMessages = it.chatMessages + userMsg + ChatMessage(
                    id = assistantMsgId,
                    fromUser = false,
                    text = "",
                    streaming = true
                ),
                aiBusy = true,
                aiError = null
            )
        }

        viewModelScope.launch {
            try {
                val reply = aiService.sendFinancialQueryStream(
                    portfolioContext = contextSummary,
                    priorHistory = priorHistory,
                    userQuestion = trimmed
                ) { partial ->
                    _uiState.update { state ->
                        state.copy(
                            chatMessages = state.chatMessages.map { msg ->
                                if (msg.id == assistantMsgId) msg.copy(text = partial, streaming = true) else msg
                            }
                        )
                    }
                }
                val finalText = reply.ifBlank { "No response received. Please try rephrasing your question." }
                _uiState.update { state ->
                    state.copy(
                        chatMessages = state.chatMessages.map { msg ->
                            if (msg.id == assistantMsgId) msg.copy(text = finalText, streaming = false) else msg
                        },
                        aiBusy = false
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI assistant request timed out", e)
                _uiState.update { state ->
                    state.copy(
                        chatMessages = state.chatMessages.filterNot { it.id == assistantMsgId && it.text.isBlank() },
                        aiBusy = false,
                        aiError = "Assistant timed out. Please try again."
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI assistant request failed", e)
                _uiState.update { state ->
                    state.copy(
                        chatMessages = state.chatMessages.filterNot { it.id == assistantMsgId && it.text.isBlank() },
                        aiBusy = false,
                        aiError = e.localizedMessage ?: "Assistant failed to respond."
                    )
                }
            }
        }
    }
}

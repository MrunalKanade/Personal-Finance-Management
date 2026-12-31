package com.example.data

import android.content.Context
import com.example.R
import com.example.core.FinancialCalculators
import com.example.core.IndianFormatters
import com.example.core.OperationType
import com.example.core.SecurityValidators
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class WealthRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing WealthVault data.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    private fun <T> observeCollection(
        collectionName: String,
        clazz: Class<T>
    ): Flow<List<T>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/$collectionName"
        emitAll(
            userDoc(uid).collection(collectionName)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeProperties(): Flow<List<PropertyRecord>> =
        observeCollection("properties", PropertyRecord::class.java)

    fun observeValuationHistory(): Flow<List<ValuationHistory>> =
        observeCollection("valuationHistory", ValuationHistory::class.java)

    fun observeFixedDeposits(): Flow<List<FixedDeposit>> =
        observeCollection("fixedDeposits", FixedDeposit::class.java)

    fun observeFdRenewals(): Flow<List<FdRenewal>> =
        observeCollection("fdRenewals", FdRenewal::class.java)

    fun observeInvestments(): Flow<List<InvestmentRecord>> =
        observeCollection("investments", InvestmentRecord::class.java)

    fun observeInvestmentTxns(): Flow<List<InvestmentTxn>> =
        observeCollection("investmentTxns", InvestmentTxn::class.java)

    fun observeSipPlans(): Flow<List<SipPlan>> =
        observeCollection("sipPlans", SipPlan::class.java)

    fun observeSipInstallments(): Flow<List<SipInstallment>> =
        observeCollection("sipInstallments", SipInstallment::class.java)

    fun observeSipAmountChanges(): Flow<List<SipAmountChange>> =
        observeCollection("sipAmountChanges", SipAmountChange::class.java)

    fun observeSipStatusHistory(): Flow<List<SipStatusChange>> =
        observeCollection("sipStatusHistory", SipStatusChange::class.java)

    fun observeRecycleBin(): Flow<List<RecycleBinItem>> =
        observeCollection("recycleBin", RecycleBinItem::class.java)

    fun observeOtherAssets(): Flow<List<OtherAssetRecord>> =
        observeCollection("otherAssets", OtherAssetRecord::class.java)

    fun observeTransactions(): Flow<List<CashTransaction>> =
        observeCollection("transactions", CashTransaction::class.java)

    fun observeLiabilities(): Flow<List<LiabilityRecord>> =
        observeCollection("liabilities", LiabilityRecord::class.java)

    fun observeLoanRepayments(): Flow<List<LoanRepayment>> =
        observeCollection("loanRepayments", LoanRepayment::class.java)

    fun observeDocuments(): Flow<List<DocumentRecord>> =
        observeCollection("documents", DocumentRecord::class.java)

    fun observeReminders(): Flow<List<ReminderRecord>> =
        observeCollection("reminders", ReminderRecord::class.java)

    fun observeSnapshots(): Flow<List<NetWorthSnapshot>> =
        observeCollection("netWorthSnapshots", NetWorthSnapshot::class.java)

    fun observeAuditLogs(): Flow<List<AuditLog>> =
        observeCollection("auditLogs", AuditLog::class.java)

    fun observeFamilyMembers(): Flow<List<FamilyMember>> =
        observeCollection("familyMembers", FamilyMember::class.java)

    fun observeLoginSessions(): Flow<List<LoginSessionRecord>> =
        observeCollection("loginSessions", LoginSessionRecord::class.java)

    private suspend fun writeAudit(uid: String, action: String, entityType: String, summary: String) {
        try {
            val payload = mapOf(
                "userId" to uid,
                "action" to action.take(40),
                "entityType" to entityType.take(60),
                "entitySummary" to summary.ifBlank { "Updated $entityType" }.take(200),
                "createdAt" to FieldValue.serverTimestamp()
            )
            userDoc(uid).collection("auditLogs").document().set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "users/$uid/auditLogs")
        }
    }

    private suspend fun runMutation(
        op: OperationType,
        pathBuilder: (String) -> String,
        auditAction: String? = null,
        auditEntity: String? = null,
        auditSummary: String? = null,
        block: suspend (String) -> Unit
    ): Result<Unit> {
        var resolvedPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            resolvedPath = pathBuilder(uid)
            block(uid)
            if (auditAction != null && auditEntity != null && auditSummary != null) {
                writeAudit(uid, auditAction, auditEntity, auditSummary)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, op, resolvedPath)
            Result.failure(e)
        }
    }

    suspend fun ensureProfileExists(displayName: String, email: String): Result<Unit> =
        runMutation(OperationType.WRITE, { "users/$it" }) { uid ->
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName.ifBlank { "WealthVault Owner" }.take(100),
                    "email" to email.take(200),
                    "baseCurrency" to "INR",
                    "savingsBalance" to 0.0,
                    "hideBalances" to false,
                    "aiConsentAccepted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
                writeAudit(uid, "PROFILE_INIT", "USER", "Initialized WealthVault profile")
            }
        }

    suspend fun updateProfileSettings(
        displayName: String? = null,
        savingsBalance: Double? = null,
        hideBalances: Boolean? = null,
        aiConsentAccepted: Boolean? = null
    ): Result<Unit> = runMutation(OperationType.UPDATE, { "users/$it" }) { uid ->
        val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
        if (displayName != null) updates["displayName"] = displayName.trim().ifBlank { "WealthVault Owner" }.take(100)
        if (savingsBalance != null) {
            require(savingsBalance in 0.0..100_000_000_000.0) { "Savings balance must be non-negative." }
            updates["savingsBalance"] = savingsBalance
        }
        if (hideBalances != null) updates["hideBalances"] = hideBalances
        if (aiConsentAccepted != null) updates["aiConsentAccepted"] = aiConsentAccepted
        userDoc(uid).update(updates).await()
        if (savingsBalance != null) {
            writeAudit(uid, "UPDATE", "SAVINGS", "Updated savings balance")
        }
        if (aiConsentAccepted != null) {
            writeAudit(uid, "PRIVACY", "AI_CONSENT", if (aiConsentAccepted) "Enabled AI summary assistant" else "Revoked AI assistant consent")
        }
    }

    private val allowedProfileKeys = setOf(
        "displayName", "email", "phoneNumber", "dateOfBirth", "address", "country", "photoLocalUri",
        "baseCurrency", "numberFormat", "dateFormat", "financialYearStart", "defaultDashboardPeriod",
        "themeMode", "sidebarCompact", "dashShowCharts", "dashShowQuickActions", "dashShowRecentActivity",
        "notifSip", "notifFd", "notifEmi", "notifBills", "notifTax", "notifInvestments", "notifSecurity",
        "savingsBalance", "hideBalances", "aiConsentAccepted"
    )

    suspend fun updateFullUserProfile(updates: Map<String, Any>): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it" }, "UPDATE", "SETTINGS", "Updated user settings & preferences") { uid ->
            val sanitized = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            updates.forEach { (key, value) ->
                if (key !in allowedProfileKeys) return@forEach
                when (key) {
                    "displayName" -> sanitized[key] = (value as? String).orEmpty().trim().ifBlank { "WealthVault Owner" }.take(100)
                    "email" -> sanitized[key] = (value as? String).orEmpty().trim().take(200)
                    "phoneNumber" -> sanitized[key] = (value as? String).orEmpty().trim().take(32)
                    "dateOfBirth" -> {
                        val dob = (value as? String).orEmpty().trim()
                        require(dob.isBlank() || IndianFormatters.isValidIsoDate(dob)) { "Date of birth must be a valid date." }
                        sanitized[key] = dob
                    }
                    "address" -> sanitized[key] = (value as? String).orEmpty().trim().take(300)
                    "country" -> sanitized[key] = (value as? String).orEmpty().trim().take(80)
                    "photoLocalUri" -> {
                        val uri = (value as? String).orEmpty().trim()
                        require(SecurityValidators.isSafeContentUri(uri)) { "Only Android content:// photo URIs are allowed." }
                        sanitized[key] = uri.take(500)
                    }
                    "baseCurrency" -> if (value is String && value in WealthConstants.currencies) sanitized[key] = value
                    "numberFormat" -> if (value is String && value in WealthConstants.numberFormats) sanitized[key] = value
                    "dateFormat" -> if (value is String && value in WealthConstants.dateFormats) sanitized[key] = value
                    "financialYearStart" -> if (value is String && value in WealthConstants.financialYears) sanitized[key] = value
                    "defaultDashboardPeriod" -> if (value is String && value in WealthConstants.dashboardPeriods) sanitized[key] = value
                    "themeMode" -> if (value is String && value in WealthConstants.themeModes) sanitized[key] = value
                    "savingsBalance" -> {
                        val amt = (value as? Number)?.toDouble() ?: 0.0
                        require(amt in 0.0..100_000_000_000.0) { "Savings balance must be non-negative." }
                        sanitized[key] = amt
                    }
                    else -> if (value is Boolean) sanitized[key] = value
                }
            }
            userDoc(uid).update(sanitized).await()
        }

    // --- LOGIN SESSIONS ---
    suspend fun recordLoginSession(deviceId: String, deviceName: String, appVersion: String = "1.0"): Result<Unit> =
        runMutation(OperationType.WRITE, { "users/$it/loginSessions/$deviceId" }) { uid ->
            val safeDeviceId = deviceId.replace(Regex("[^a-zA-Z0-9_-]"), "").take(80).ifBlank { "dev_unknown" }
            val ref = userDoc(uid).collection("loginSessions").document(safeDeviceId)
            val snap = ref.get().await()
            val today = IndianFormatters.todayIso()
            val safeName = deviceName.trim().ifBlank { "Android Device" }.take(120)
            val safeVersion = appVersion.trim().ifBlank { "1.0" }.take(40)
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "deviceName" to safeName,
                        "platform" to "Android",
                        "appVersion" to safeVersion,
                        "lastActiveIso" to today,
                        "status" to "ACTIVE",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "deviceId" to safeDeviceId,
                        "deviceName" to safeName,
                        "platform" to "Android",
                        "appVersion" to safeVersion,
                        "lastActiveIso" to today,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun revokeLoginSession(sessionId: String): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it/loginSessions/$sessionId" }, "SESSION_REVOKE", "SECURITY", "Revoked app session record") { uid ->
            userDoc(uid).collection("loginSessions").document(sessionId)
                .update(mapOf("status" to "REVOKED", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
        }

    suspend fun revokeOtherSessions(currentDeviceId: String, sessions: List<LoginSessionRecord>): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it/loginSessions" }, "SESSION_REVOKE_ALL", "SECURITY", "Revoked other active app sessions") { uid ->
            val others = sessions.filter { it.id != currentDeviceId && it.deviceId != currentDeviceId && it.status == "ACTIVE" }
            if (others.isEmpty()) return@runMutation
            others.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { s ->
                    batch.update(
                        userDoc(uid).collection("loginSessions").document(s.id),
                        mapOf("status" to "REVOKED", "updatedAt" to FieldValue.serverTimestamp())
                    )
                }
                batch.commit().await()
            }
        }

    // --- TOTP 2FA METADATA (Raw secret is stored ONLY in Android Keystore AES-256-GCM) ---
    suspend fun enableTotp(recoveryHashes: List<String>, enrolledAtIso: String = IndianFormatters.todayIso()): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it" }, "2FA_ENABLE", "SECURITY", "Enabled authenticator 2FA lock") { uid ->
            require(recoveryHashes.size <= 12) { "Too many recovery codes." }
            userDoc(uid).update(
                mapOf(
                    "totpEnabled" to true,
                    "totpRecoveryHashes" to recoveryHashes,
                    "totpLastUsedStep" to 0L,
                    "totpFailedAttempts" to 0L,
                    "totpLockoutUntilMs" to 0L,
                    "totpEnrolledAt" to enrolledAtIso,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun recordTotpFailure(failedAttempts: Long, lockoutUntilMs: Long): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it" }) { uid ->
            userDoc(uid).update(
                mapOf(
                    "totpFailedAttempts" to failedAttempts.coerceIn(0L, 1000L),
                    "totpLockoutUntilMs" to lockoutUntilMs.coerceAtLeast(0L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun recordTotpSuccess(usedStep: Long): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it" }) { uid ->
            userDoc(uid).update(
                mapOf(
                    "totpLastUsedStep" to usedStep.coerceAtLeast(0L),
                    "totpFailedAttempts" to 0L,
                    "totpLockoutUntilMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun consumeRecoveryCode(remainingHashes: List<String>): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it" }, "2FA_RECOVERY", "SECURITY", "Used single-use 2FA recovery code") { uid ->
            userDoc(uid).update(
                mapOf(
                    "totpRecoveryHashes" to remainingHashes.take(12),
                    "totpFailedAttempts" to 0L,
                    "totpLockoutUntilMs" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun regenerateRecoveryCodes(newHashes: List<String>): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it" }, "2FA_REGEN", "SECURITY", "Regenerated 2FA recovery codes") { uid ->
            require(newHashes.size <= 12) { "Too many recovery codes." }
            userDoc(uid).update(
                mapOf(
                    "totpRecoveryHashes" to newHashes,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun disableTotp(): Result<Unit> =
        runMutation(OperationType.UPDATE, { "users/$it" }, "2FA_DISABLE", "SECURITY", "Disabled authenticator 2FA lock") { uid ->
            userDoc(uid).update(
                mapOf(
                    "totpEnabled" to false,
                    "totpRecoveryHashes" to emptyList<String>(),
                    "totpLastUsedStep" to 0L,
                    "totpFailedAttempts" to 0L,
                    "totpLockoutUntilMs" to 0L,
                    "totpEnrolledAt" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // --- BACKUP EXPORT & FULL ACCOUNT DATA DELETION ---
    private val allUserSubcollections = listOf(
        "properties", "valuationHistory", "fixedDeposits", "fdRenewals",
        "investments", "investmentTxns", "sipPlans", "sipInstallments",
        "sipAmountChanges", "sipStatusHistory", "recycleBin", "otherAssets",
        "transactions", "liabilities", "loanRepayments", "documents",
        "reminders", "netWorthSnapshots", "auditLogs", "familyMembers", "loginSessions"
    )

    suspend fun exportAllUserDataJson(): Result<String> {
        return try {
            val uid = requireUserId()
            val root = JSONObject()
            root.put("app", "WealthVault")
            root.put("exportedAt", IndianFormatters.todayIso())
            root.put("schemaVersion", 2)

            val profileSnap = userDoc(uid).get().await()
            val profileData = (profileSnap.data ?: emptyMap()).toMutableMap()
            profileData.remove("totpRecoveryHashes")
            root.put("profile", mapToJsonObject(profileData))

            val collectionsJson = JSONObject()
            allUserSubcollections.forEach { colName ->
                val snap = userDoc(uid).collection(colName).get().await()
                val arr = JSONArray()
                snap.documents.forEach { doc ->
                    val entry = mapToJsonObject(doc.data ?: emptyMap())
                    entry.put("_id", doc.id)
                    arr.put(entry)
                }
                collectionsJson.put(colName, arr)
            }
            root.put("collections", collectionsJson)
            writeAudit(uid, "EXPORT", "BACKUP", "Exported JSON data backup")
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapToJsonObject(map: Map<String, Any?>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) -> obj.put(k, toJsonValue(v)) }
        return obj
    }

    private fun toJsonValue(value: Any?): Any? = when (value) {
        null -> JSONObject.NULL
        is com.google.firebase.Timestamp -> value.toDate().time
        is Map<*, *> -> {
            val nested = JSONObject()
            value.forEach { (k, v) -> if (k != null) nested.put(k.toString(), toJsonValue(v)) }
            nested
        }
        is List<*> -> {
            val arr = JSONArray()
            value.forEach { arr.put(toJsonValue(it)) }
            arr
        }
        is Number, is Boolean, is String -> value
        else -> value.toString()
    }

    suspend fun deleteAllUserDataAndProfile(): Result<Unit> =
        runMutation(OperationType.DELETE, { "users/$it" }) { uid ->
            val userRef = userDoc(uid)
            allUserSubcollections.forEach { colName ->
                val snap = userRef.collection(colName).get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
            userRef.delete().await()
        }

    // --- PROPERTIES ---
    suspend fun saveProperty(record: PropertyRecord): Result<Unit> {
        val isNew = record.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/properties/${record.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "CREATE" else "UPDATE",
            auditEntity = "PROPERTY",
            auditSummary = "${if (isNew) "Added" else "Updated"} property: ${record.name.take(80)}"
        ) { uid ->
            val col = userDoc(uid).collection("properties")
            val payload = mutableMapOf<String, Any?>(
                "name" to record.name.trim().take(120),
                "propertyType" to record.propertyType,
                "address" to record.address.trim().take(300),
                "city" to record.city.trim().take(80),
                "purchaseDate" to record.purchaseDate,
                "purchasePrice" to record.purchasePrice.coerceIn(0.0, 100_000_000_000.0),
                "currentValue" to record.currentValue.coerceIn(0.0, 100_000_000_000.0),
                "ownershipType" to record.ownershipType,
                "ownershipPct" to record.ownershipPct.coerceIn(1.0, 100.0),
                "area" to record.area.coerceIn(0.0, 10_000_000.0),
                "areaUnit" to record.areaUnit,
                "registrationRef" to record.registrationRef.trim().take(120),
                "loanRef" to record.loanRef.trim().take(120),
                "registrationCharges" to record.registrationCharges.coerceIn(0.0, 100_000_000_000.0),
                "additionalCosts" to record.additionalCosts.coerceIn(0.0, 100_000_000_000.0),
                "outstandingLoanAmount" to record.outstandingLoanAmount.coerceIn(0.0, 100_000_000_000.0),
                "monthlyRentalIncome" to record.monthlyRentalIncome.coerceIn(0.0, 100_000_000_000.0),
                "annualMaintenance" to record.annualMaintenance.coerceIn(0.0, 100_000_000_000.0),
                "notes" to record.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                val docRef = col.document()
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
                // Seed initial valuation history entry
                userDoc(uid).collection("valuationHistory").document().set(
                    mapOf(
                        "userId" to uid,
                        "propertyId" to docRef.id,
                        "estimatedValue" to record.currentValue.coerceIn(0.0, 100_000_000_000.0),
                        "valuationDate" to IndianFormatters.todayIso(),
                        "note" to "Initial valuation",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                col.document(record.id).update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun recordPropertyValuation(
        propertyId: String,
        newValue: Double,
        valuationDate: String,
        note: String
    ): Result<Unit> = runMutation(
        op = OperationType.WRITE,
        pathBuilder = { uid -> "users/$uid/properties/$propertyId" },
        auditAction = "VALUATION",
        auditEntity = "PROPERTY",
        auditSummary = "Updated property valuation"
    ) { uid ->
        require(propertyId.isNotBlank())
        val safeVal = newValue.coerceIn(0.0, 100_000_000_000.0)
        val batch = db.batch()
        val propRef = userDoc(uid).collection("properties").document(propertyId)
        val histRef = userDoc(uid).collection("valuationHistory").document()
        batch.update(
            propRef,
            mapOf("currentValue" to safeVal, "updatedAt" to FieldValue.serverTimestamp())
        )
        batch.set(
            histRef,
            mapOf(
                "userId" to uid,
                "propertyId" to propertyId,
                "estimatedValue" to safeVal,
                "valuationDate" to valuationDate,
                "note" to note.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    private suspend fun softDeleteToRecycleBin(
        uid: String,
        collection: String,
        docId: String,
        entityType: String,
        title: String,
        summary: String = ""
    ) {
        require(RecycleBinSerializer.isAllowedCollection(collection)) { "Unsupported collection." }
        val ref = userDoc(uid).collection(collection).document(docId)
        val snap = ref.get().await()
        if (!snap.exists()) return
        val data = snap.data ?: emptyMap()
        val encoded = RecycleBinSerializer.encodeMap(data)
        val binRef = userDoc(uid).collection("recycleBin").document()
        val batch = db.batch()
        if (encoded.length <= 50_000) {
            batch.set(
                binRef,
                mapOf(
                    "userId" to uid,
                    "entityType" to entityType.take(40),
                    "originalCollection" to collection,
                    "originalId" to docId.take(128),
                    "title" to title.ifBlank { entityType }.take(160),
                    "summary" to summary.take(300),
                    "payloadJson" to encoded,
                    "deletedAt" to IndianFormatters.todayIso(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.delete(ref)
        batch.commit().await()
    }

    suspend fun restoreFromRecycleBin(item: RecycleBinItem): Result<Unit> = runMutation(
        OperationType.WRITE,
        { "users/$it/${item.originalCollection}/${item.originalId}" },
        "RESTORE", item.entityType, "Restored ${item.title.take(80)} from Recycle Bin"
    ) { uid ->
        require(RecycleBinSerializer.isAllowedCollection(item.originalCollection)) { "Cannot restore unknown item type." }
        val restoredPayload = RecycleBinSerializer.decodeToRestoreMap(
            json = item.payloadJson,
            ownerUid = uid,
            collection = item.originalCollection
        )
        val batch = db.batch()
        batch.set(userDoc(uid).collection(item.originalCollection).document(item.originalId), restoredPayload)
        batch.delete(userDoc(uid).collection("recycleBin").document(item.id))
        batch.commit().await()
    }

    suspend fun permanentlyDeleteFromRecycleBin(item: RecycleBinItem): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/recycleBin/${item.id}" },
        "PERM_DELETE", item.entityType, "Permanently deleted ${item.title.take(80)}"
    ) { uid ->
        userDoc(uid).collection("recycleBin").document(item.id).delete().await()
    }

    suspend fun emptyRecycleBin(items: List<RecycleBinItem>): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/recycleBin" },
        "EMPTY_BIN", "RECYCLE_BIN", "Emptied Recycle Bin (${items.size} items)"
    ) { uid ->
        items.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { item ->
                batch.delete(userDoc(uid).collection("recycleBin").document(item.id))
            }
            batch.commit().await()
        }
    }

    suspend fun deleteProperty(id: String, name: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/properties/$id" },
        "SOFT_DELETE", "PROPERTY", "Moved property to Recycle Bin: ${name.take(80)}"
    ) { uid -> softDeleteToRecycleBin(uid, "properties", id, "PROPERTY", name, "Real estate record") }

    suspend fun deleteValuationHistory(id: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/valuationHistory/$id" },
        "SOFT_DELETE", "VALUATION", "Moved valuation history entry to Recycle Bin"
    ) { uid -> softDeleteToRecycleBin(uid, "valuationHistory", id, "VALUATION", "Property Valuation", "Historical valuation entry") }

    // --- FIXED DEPOSITS ---
    suspend fun saveFixedDeposit(fd: FixedDeposit): Result<Unit> {
        val isNew = fd.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/fixedDeposits/${fd.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "CREATE" else "UPDATE",
            auditEntity = "FIXED_DEPOSIT",
            auditSummary = "${if (isNew) "Added" else "Updated"} FD at ${fd.bankName.take(60)}"
        ) { uid ->
            val col = userDoc(uid).collection("fixedDeposits")
            val payload = mutableMapOf<String, Any?>(
                "bankName" to fd.bankName.trim().take(120),
                "referenceNo" to fd.referenceNo.trim().ifBlank { "FD-REF" }.take(80),
                "principal" to fd.principal.coerceIn(0.0, 100_000_000_000.0),
                "interestRate" to fd.interestRate.coerceIn(0.0, 50.0),
                "startDate" to fd.startDate,
                "maturityDate" to fd.maturityDate,
                "durationMonths" to fd.durationMonths.coerceIn(0L, 600L),
                "fdType" to fd.fdType,
                "compoundingFreq" to fd.compoundingFreq,
                "payoutFreq" to fd.payoutFreq,
                "confirmedMaturity" to fd.confirmedMaturity?.coerceIn(0.0, 100_000_000_000.0),
                "nominee" to fd.nominee.trim().take(120),
                "status" to fd.status,
                "closureType" to fd.closureType,
                "closureDate" to fd.closureDate.takeIf { it.isNotBlank() },
                "actualMaturityAmount" to fd.actualMaturityAmount?.coerceIn(0.0, 100_000_000_000.0),
                "notes" to fd.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                col.document().set(payload.filterValues { it != null }).await()
            } else {
                col.document(fd.id).update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun closeFixedDeposit(
        fd: FixedDeposit,
        closureType: String,
        closureDate: String,
        actualAmount: Double,
        note: String
    ): Result<Unit> = runMutation(
        OperationType.UPDATE,
        { "users/$it/fixedDeposits/${fd.id}" },
        "CLOSE", "FIXED_DEPOSIT", "${if (closureType == "PREMATURE") "Prematurely closed" else "Matured"} FD at ${fd.bankName.take(60)}"
    ) { uid ->
        val safeAmt = actualAmount.coerceIn(0.0, 100_000_000_000.0)
        val mergedNotes = listOf(fd.notes, note.trim()).filter { it.isNotBlank() }.joinToString(" • ").take(1000)
        userDoc(uid).collection("fixedDeposits").document(fd.id).update(
            mapOf(
                "status" to "CLOSED",
                "closureType" to closureType,
                "closureDate" to closureDate,
                "actualMaturityAmount" to safeAmt,
                "confirmedMaturity" to safeAmt,
                "notes" to mergedNotes,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun renewFixedDeposit(
        fd: FixedDeposit,
        newMaturityDate: String,
        newPrincipal: Double,
        newRate: Double,
        note: String
    ): Result<Unit> = runMutation(
        OperationType.WRITE,
        { "users/$it/fixedDeposits/${fd.id}" },
        "RENEW", "FIXED_DEPOSIT", "Renewed FD at ${fd.bankName.take(60)}"
    ) { uid ->
        val batch = db.batch()
        val fdRef = userDoc(uid).collection("fixedDeposits").document(fd.id)
        val renewalRef = userDoc(uid).collection("fdRenewals").document()
        val duration = IndianFormatters.monthsBetween(IndianFormatters.todayIso(), newMaturityDate).toLong().coerceIn(0L, 600L)
        batch.update(
            fdRef,
            mapOf(
                "principal" to newPrincipal.coerceIn(0.0, 100_000_000_000.0),
                "interestRate" to newRate.coerceIn(0.0, 50.0),
                "startDate" to IndianFormatters.todayIso(),
                "maturityDate" to newMaturityDate,
                "durationMonths" to duration,
                "status" to "ACTIVE",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            renewalRef,
            mapOf(
                "userId" to uid,
                "fdId" to fd.id,
                "previousMaturityDate" to fd.maturityDate,
                "newMaturityDate" to newMaturityDate,
                "previousPrincipal" to fd.principal,
                "newPrincipal" to newPrincipal.coerceIn(0.0, 100_000_000_000.0),
                "newInterestRate" to newRate.coerceIn(0.0, 50.0),
                "note" to note.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun deleteFixedDeposit(id: String, bankName: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/fixedDeposits/$id" },
        "SOFT_DELETE", "FIXED_DEPOSIT", "Moved FD at ${bankName.take(60)} to Recycle Bin"
    ) { uid -> softDeleteToRecycleBin(uid, "fixedDeposits", id, "FIXED_DEPOSIT", "FD • $bankName", "Fixed deposit record") }

    suspend fun deleteFdRenewal(id: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/fdRenewals/$id" },
        "SOFT_DELETE", "FD_RENEWAL", "Moved FD renewal log to Recycle Bin"
    ) { uid -> softDeleteToRecycleBin(uid, "fdRenewals", id, "FD_RENEWAL", "FD Renewal Log", "Renewal entry") }

    // --- INVESTMENTS ---
    suspend fun saveInvestment(inv: InvestmentRecord): Result<Unit> {
        val isNew = inv.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/investments/${inv.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "CREATE" else "UPDATE",
            auditEntity = "INVESTMENT",
            auditSummary = "${if (isNew) "Added" else "Updated"} investment: ${inv.name.take(80)}"
        ) { uid ->
            val col = userDoc(uid).collection("investments")
            val payload = mutableMapOf<String, Any?>(
                "name" to inv.name.trim().take(140),
                "category" to inv.category,
                "provider" to inv.provider.trim().take(120),
                "investmentDate" to inv.investmentDate,
                "investedAmount" to inv.investedAmount.coerceIn(0.0, 100_000_000_000.0),
                "units" to inv.units.coerceIn(0.0, 1_000_000_000.0),
                "currentValue" to inv.currentValue.coerceIn(0.0, 100_000_000_000.0),
                "valuationDate" to inv.valuationDate.takeIf { it.isNotBlank() },
                "maturityDate" to inv.maturityDate.takeIf { it.isNotBlank() },
                "status" to inv.status,
                "schemeType" to inv.schemeType.trim().take(80),
                "folioNumber" to inv.folioNumber.trim().take(80),
                "investmentMode" to inv.investmentMode.takeIf { it == "LUMP_SUM" || it == "SIP" },
                "purchaseNav" to inv.purchaseNav.coerceIn(0.0, 100_000_000.0).takeIf { it > 0.0 },
                "currentNav" to inv.currentNav.coerceIn(0.0, 100_000_000.0).takeIf { it > 0.0 },
                "tickerSymbol" to inv.tickerSymbol.trim().take(32),
                "exchange" to inv.exchange.trim().take(32),
                "purchasePrice" to inv.purchasePrice.coerceIn(0.0, 100_000_000_000.0).takeIf { it > 0.0 },
                "currentPrice" to inv.currentPrice.coerceIn(0.0, 100_000_000_000.0).takeIf { it > 0.0 },
                "brokerageCharges" to inv.brokerageCharges.coerceIn(0.0, 100_000_000_000.0).takeIf { it > 0.0 },
                "accountNumber" to inv.accountNumber.trim().take(80),
                "openingDate" to inv.openingDate.takeIf { it.isNotBlank() },
                "interestRate" to inv.interestRate.coerceIn(0.0, 50.0).takeIf { it > 0.0 },
                "withdrawalEligibilityDate" to inv.withdrawalEligibilityDate.takeIf { it.isNotBlank() },
                "nominee" to inv.nominee.trim().take(120),
                "customCategory" to inv.customCategory.trim().take(80),
                "notes" to inv.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                val docRef = col.document()
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(payload.filterValues { it != null }).await()
                if (inv.investedAmount > 0) {
                    userDoc(uid).collection("investmentTxns").document().set(
                        mapOf(
                            "userId" to uid,
                            "investmentId" to docRef.id,
                            "txnType" to "BUY",
                            "amount" to inv.investedAmount.coerceIn(0.0, 100_000_000_000.0),
                            "units" to inv.units.coerceIn(0.0, 1_000_000_000.0),
                            "txnDate" to inv.investmentDate,
                            "note" to "Initial investment",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            } else {
                col.document(inv.id).update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun addInvestmentTxn(
        inv: InvestmentRecord,
        txnType: String,
        amount: Double,
        units: Double,
        txnDate: String,
        note: String
    ): Result<Unit> = runMutation(
        OperationType.WRITE,
        { "users/$it/investments/${inv.id}" },
        "TXN", "INVESTMENT", "$txnType on ${inv.name.take(60)}"
    ) { uid ->
        val safeAmt = amount.coerceIn(0.0, 100_000_000_000.0)
        val safeUnits = units.coerceIn(0.0, 1_000_000_000.0)
        val updatedInvested = when (txnType) {
            "BUY", "SIP" -> inv.investedAmount + safeAmt
            "WITHDRAWAL" -> (inv.investedAmount - safeAmt).coerceAtLeast(0.0)
            else -> inv.investedAmount
        }
        val updatedUnits = when (txnType) {
            "BUY", "SIP" -> inv.units + safeUnits
            "WITHDRAWAL" -> (inv.units - safeUnits).coerceAtLeast(0.0)
            else -> inv.units
        }
        val updatedValue = when (txnType) {
            "BUY", "SIP" -> inv.currentValue + safeAmt
            "WITHDRAWAL" -> (inv.currentValue - safeAmt).coerceAtLeast(0.0)
            else -> inv.currentValue
        }
        val batch = db.batch()
        val invRef = userDoc(uid).collection("investments").document(inv.id)
        val txnRef = userDoc(uid).collection("investmentTxns").document()
        batch.update(
            invRef,
            mapOf(
                "investedAmount" to updatedInvested,
                "units" to updatedUnits,
                "currentValue" to updatedValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            txnRef,
            mapOf(
                "userId" to uid,
                "investmentId" to inv.id,
                "txnType" to txnType,
                "amount" to safeAmt,
                "units" to safeUnits,
                "txnDate" to txnDate,
                "note" to note.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun updateInvestmentValuation(
        investmentId: String,
        newCurrentValue: Double,
        valuationDate: String
    ): Result<Unit> = runMutation(
        OperationType.UPDATE,
        { "users/$it/investments/$investmentId" },
        "VALUATION", "INVESTMENT", "Updated investment market value"
    ) { uid ->
        userDoc(uid).collection("investments").document(investmentId).update(
            mapOf(
                "currentValue" to newCurrentValue.coerceIn(0.0, 100_000_000_000.0),
                "valuationDate" to valuationDate,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun deleteInvestment(id: String, name: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/investments/$id" },
        "SOFT_DELETE", "INVESTMENT", "Moved investment to Recycle Bin: ${name.take(80)}"
    ) { uid -> softDeleteToRecycleBin(uid, "investments", id, "INVESTMENT", name, "Investment holding") }

    suspend fun deleteInvestmentTxn(id: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/investmentTxns/$id" },
        "SOFT_DELETE", "INVESTMENT_TXN", "Moved investment transaction to Recycle Bin"
    ) { uid -> softDeleteToRecycleBin(uid, "investmentTxns", id, "INVESTMENT_TXN", "Investment Transaction", "Cash flow entry") }

    // --- SIP AUTOMATION ---
    suspend fun saveSipPlan(
        plan: SipPlan,
        existingInstallments: List<SipInstallment> = emptyList(),
        existingChanges: List<SipAmountChange> = emptyList()
    ): Result<Unit> {
        val isNew = plan.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/sipPlans/${plan.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "CREATE" else "UPDATE",
            auditEntity = "SIP",
            auditSummary = "${if (isNew) "Created" else "Updated"} SIP: ${plan.name.take(80)}"
        ) { uid ->
            require(plan.monthlyAmount > 0.0) { "SIP amount must be greater than zero." }
            val startMk = plan.startMonth.ifBlank { plan.startDate.take(7) }
            val col = userDoc(uid).collection("sipPlans")
            val docRef = if (isNew) col.document() else col.document(plan.id)
            val sipId = docRef.id

            val payload = mutableMapOf<String, Any?>(
                "name" to plan.name.trim().take(140),
                "fundName" to plan.fundName.trim().take(160),
                "provider" to plan.provider.trim().take(120),
                "monthlyAmount" to plan.monthlyAmount.coerceIn(1.0, 100_000_000_000.0),
                "startMonth" to startMk,
                "startDate" to plan.startDate,
                "installmentDay" to plan.installmentDay.coerceIn(1L, 31L),
                "frequency" to plan.frequency,
                "endDate" to plan.endDate.takeIf { it.isNotBlank() },
                "currentValue" to plan.currentValue.coerceIn(0.0, 100_000_000_000.0),
                "valuationDate" to plan.valuationDate.takeIf { it.isNotBlank() },
                "status" to plan.status,
                "schemeCategory" to plan.schemeCategory.trim().take(80),
                "folioNumber" to plan.folioNumber.trim().take(80),
                "totalInstallments" to plan.totalInstallments.coerceIn(0L, 1200L),
                "nominee" to plan.nominee.trim().take(120),
                "cancelDate" to plan.cancelDate.takeIf { it.isNotBlank() },
                "cancelReason" to plan.cancelReason.trim().take(400),
                "notes" to plan.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )

            val batch = db.batch()
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                batch.set(docRef, payload.filterValues { it != null })
                batch.set(
                    userDoc(uid).collection("sipStatusHistory").document(),
                    mapOf(
                        "userId" to uid,
                        "sipId" to sipId,
                        "previousStatus" to plan.status,
                        "newStatus" to plan.status,
                        "effectiveDate" to IndianFormatters.todayIso(),
                        "reason" to "SIP created",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(docRef, payload.filterValues { it != null })
            }

            // Deterministically generate upcoming schedule without duplicates or overwriting Paid/Skipped/Missed history
            if (plan.status == "ACTIVE" || plan.status == "UPCOMING" || plan.status == "DUE") {
                val existingById = existingInstallments.filter { it.sipId == sipId }.associateBy { it.id }
                val specs = FinancialCalculators.generateSipSchedule(
                    plan = plan.copy(id = sipId, startMonth = startMk),
                    sipId = sipId,
                    amountChanges = existingChanges.filter { it.sipId == sipId }
                )
                val instCol = userDoc(uid).collection("sipInstallments")
                specs.forEach { spec ->
                    val existing = existingById[spec.docId]
                    if (existing == null) {
                        batch.set(
                            instCol.document(spec.docId),
                            mapOf(
                                "userId" to uid,
                                "sipId" to sipId,
                                "sipName" to plan.name.trim().take(140),
                                "monthKey" to spec.monthKey,
                                "dueDate" to spec.dueDate,
                                "amount" to spec.amount,
                                "status" to spec.status,
                                "installmentNumber" to spec.installmentNumber,
                                "note" to "",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (existing.status == "SCHEDULED" || existing.status == "UPCOMING" || existing.status == "DUE") {
                        batch.update(
                            instCol.document(spec.docId),
                            mapOf(
                                "sipName" to plan.name.trim().take(140),
                                "dueDate" to spec.dueDate,
                                "amount" to spec.amount,
                                "installmentNumber" to spec.installmentNumber,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
            batch.commit().await()
        }
    }

    suspend fun changeSipAmount(
        plan: SipPlan,
        newAmount: Double,
        effectiveMonth: String,
        note: String,
        existingInstallments: List<SipInstallment>,
        existingChanges: List<SipAmountChange>
    ): Result<Unit> = runMutation(
        OperationType.WRITE,
        { "users/$it/sipPlans/${plan.id}" },
        "SIP_AMOUNT_CHANGE", "SIP", "Changed ${plan.name.take(40)} from ₹${plan.monthlyAmount.toLong()} to ₹${newAmount.toLong()} eff. $effectiveMonth"
    ) { uid ->
        require(newAmount > 0.0) { "New SIP amount must be greater than zero." }
        require(Regex("^\\d{4}-\\d{2}$").matches(effectiveMonth)) { "Select a valid effective month (YYYY-MM)." }

        val batch = db.batch()
        val changeRef = userDoc(uid).collection("sipAmountChanges").document()
        batch.set(
            changeRef,
            mapOf(
                "userId" to uid,
                "sipId" to plan.id,
                "previousAmount" to plan.monthlyAmount,
                "newAmount" to newAmount.coerceIn(1.0, 100_000_000_000.0),
                "effectiveMonth" to effectiveMonth,
                "note" to note.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val currentMk = IndianFormatters.currentMonthKey()
        if (effectiveMonth <= currentMk) {
            batch.update(
                userDoc(uid).collection("sipPlans").document(plan.id),
                mapOf(
                    "monthlyAmount" to newAmount.coerceIn(1.0, 100_000_000_000.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.update(
                userDoc(uid).collection("sipPlans").document(plan.id),
                mapOf("updatedAt" to FieldValue.serverTimestamp())
            )
        }

        // Preserve all historical and PAID/MISSED/SKIPPED rows; update ONLY future un-paid rows >= effectiveMonth
        val instCol = userDoc(uid).collection("sipInstallments")
        val allChanges = existingChanges.filter { it.sipId == plan.id } + SipAmountChange(
            sipId = plan.id,
            previousAmount = plan.monthlyAmount,
            newAmount = newAmount,
            effectiveMonth = effectiveMonth
        )
        val myInstallments = existingInstallments.filter { it.sipId == plan.id }
        val existingById = myInstallments.associateBy { it.id }

        myInstallments.forEach { row ->
            if (row.monthKey >= effectiveMonth && (row.status == "SCHEDULED" || row.status == "DUE")) {
                val resolvedAmt = FinancialCalculators.effectiveSipAmountForMonth(
                    baseAmount = plan.monthlyAmount,
                    monthKey = row.monthKey,
                    changes = allChanges
                )
                batch.update(
                    instCol.document(row.id),
                    mapOf("amount" to resolvedAmt, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
        }

        // Ensure future horizon installments exist starting from effectiveMonth if plan is active
        if (plan.status == "ACTIVE") {
            val specs = FinancialCalculators.generateSipSchedule(
                plan = plan,
                sipId = plan.id,
                amountChanges = allChanges
            )
            specs.filter { it.monthKey >= effectiveMonth && !existingById.containsKey(it.docId) }.forEach { spec ->
                batch.set(
                    instCol.document(spec.docId),
                    mapOf(
                        "userId" to uid,
                        "sipId" to plan.id,
                        "sipName" to plan.name.trim().take(140),
                        "monthKey" to spec.monthKey,
                        "dueDate" to spec.dueDate,
                        "amount" to spec.amount,
                        "status" to spec.status,
                        "note" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
        batch.commit().await()
    }

    suspend fun setSipPlanStatus(
        plan: SipPlan,
        newStatus: String,
        existingInstallments: List<SipInstallment>,
        existingChanges: List<SipAmountChange>,
        reason: String = "",
        effectiveDate: String = IndianFormatters.todayIso()
    ): Result<Unit> = runMutation(
        OperationType.UPDATE,
        { "users/$it/sipPlans/${plan.id}" },
        "SIP_STATUS", "SIP", "Set ${plan.name.take(60)} status to $newStatus"
    ) { uid ->
        val batch = db.batch()
        val planUpdates = mutableMapOf<String, Any>(
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == "CANCELLED") {
            planUpdates["cancelDate"] = effectiveDate
            if (reason.isNotBlank()) planUpdates["cancelReason"] = reason.trim().take(400)
        }
        batch.update(userDoc(uid).collection("sipPlans").document(plan.id), planUpdates)
        batch.set(
            userDoc(uid).collection("sipStatusHistory").document(),
            mapOf(
                "userId" to uid,
                "sipId" to plan.id,
                "previousStatus" to plan.status,
                "newStatus" to newStatus,
                "effectiveDate" to effectiveDate,
                "reason" to reason.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val today = IndianFormatters.todayIso()
        val instCol = userDoc(uid).collection("sipInstallments")
        val myInstallments = existingInstallments.filter { it.sipId == plan.id }

        when (newStatus) {
            "PAUSED" -> {
                myInstallments.filter { (it.status == "SCHEDULED" || it.status == "UPCOMING" || it.status == "DUE") && it.dueDate >= today }
                    .forEach { row ->
                        batch.update(
                            instCol.document(row.id),
                            mapOf("status" to "SKIPPED", "note" to (reason.ifBlank { "SIP paused" }).take(400), "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
            }
            "CANCELLED" -> {
                myInstallments.filter { it.status == "SCHEDULED" || it.status == "UPCOMING" || it.status == "DUE" }
                    .forEach { row ->
                        batch.update(
                            instCol.document(row.id),
                            mapOf("status" to "CANCELLED", "note" to (reason.ifBlank { "SIP cancelled" }).take(400), "updatedAt" to FieldValue.serverTimestamp())
                        )
                    }
            }
            "ACTIVE" -> {
                val existingById = myInstallments.associateBy { it.id }
                val specs = FinancialCalculators.generateSipSchedule(
                    plan = plan.copy(status = "ACTIVE"),
                    sipId = plan.id,
                    amountChanges = existingChanges.filter { it.sipId == plan.id }
                )
                specs.filter { it.dueDate >= today }.forEach { spec ->
                    val existing = existingById[spec.docId]
                    if (existing == null) {
                        batch.set(
                            instCol.document(spec.docId),
                            mapOf(
                                "userId" to uid,
                                "sipId" to plan.id,
                                "sipName" to plan.name.trim().take(140),
                                "monthKey" to spec.monthKey,
                                "dueDate" to spec.dueDate,
                                "amount" to spec.amount,
                                "status" to spec.status,
                                "installmentNumber" to spec.installmentNumber,
                                "note" to "",
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else if (existing.status == "SKIPPED" && existing.note == "SIP paused") {
                        batch.update(
                            instCol.document(spec.docId),
                            mapOf(
                                "status" to spec.status,
                                "amount" to spec.amount,
                                "note" to "Resumed",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }
        }
        batch.commit().await()
    }

    suspend fun updateSipValuation(
        sipId: String,
        newCurrentValue: Double,
        valuationDate: String
    ): Result<Unit> = runMutation(
        OperationType.UPDATE,
        { "users/$it/sipPlans/$sipId" },
        "VALUATION", "SIP", "Updated SIP current estimated value"
    ) { uid ->
        userDoc(uid).collection("sipPlans").document(sipId).update(
            mapOf(
                "currentValue" to newCurrentValue.coerceIn(0.0, 100_000_000_000.0),
                "valuationDate" to valuationDate,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun updateSipInstallmentStatus(
        installment: SipInstallment,
        newStatus: String,
        paidDate: String = "",
        actualAmountPaid: Double? = null,
        txnRef: String = "",
        note: String = ""
    ): Result<Unit> = runMutation(
        OperationType.UPDATE,
        { "users/$it/sipInstallments/${installment.id}" },
        "SIP_INSTALLMENT", "SIP", "Marked ${installment.sipName.take(40)} (${installment.monthKey}) as $newStatus"
    ) { uid ->
        val updates = mutableMapOf<String, Any>(
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (newStatus == "PAID") {
            updates["paidDate"] = paidDate.ifBlank { IndianFormatters.todayIso() }
            if (actualAmountPaid != null && actualAmountPaid > 0.0) {
                updates["actualAmountPaid"] = actualAmountPaid.coerceIn(0.0, 100_000_000_000.0)
            }
            if (txnRef.isNotBlank()) updates["txnRef"] = txnRef.trim().take(120)
        }
        if (note.isNotBlank()) updates["note"] = note.trim().take(400)
        userDoc(uid).collection("sipInstallments").document(installment.id).update(updates).await()
    }

    suspend fun deleteSipPlan(
        id: String,
        name: String,
        deleteHistory: Boolean = false
    ): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/sipPlans/$id" },
        if (deleteHistory) "PURGE_SIP" else "SOFT_DELETE",
        "SIP",
        if (deleteHistory) "Deleted SIP & all history: ${name.take(60)}" else "Moved SIP plan to Recycle Bin: ${name.take(60)}"
    ) { uid ->
        val summary = if (deleteHistory) {
            "SIP plan deleted with all associated installment & change records"
        } else {
            "SIP plan (paid installments stay in history)"
        }
        softDeleteToRecycleBin(uid, "sipPlans", id, "SIP", name, summary)
        if (deleteHistory) {
            val relatedCollections = listOf("sipInstallments", "sipAmountChanges", "sipStatusHistory")
            relatedCollections.forEach { colName ->
                val snap = userDoc(uid).collection(colName).whereEqualTo("sipId", id).get().await()
                snap.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { doc -> batch.delete(doc.reference) }
                    batch.commit().await()
                }
            }
        }
    }

    // --- OTHER ASSETS ---
    suspend fun saveOtherAsset(asset: OtherAssetRecord): Result<Unit> {
        val isNew = asset.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/otherAssets/${asset.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "CREATE" else "UPDATE",
            auditEntity = "OTHER_ASSET",
            auditSummary = "${if (isNew) "Added" else "Updated"} asset: ${asset.name.take(80)}"
        ) { uid ->
            val col = userDoc(uid).collection("otherAssets")
            val payload = mutableMapOf<String, Any?>(
                "name" to asset.name.trim().take(140),
                "category" to asset.category,
                "purchaseDate" to asset.purchaseDate.takeIf { it.isNotBlank() },
                "purchaseValue" to asset.purchaseValue.coerceIn(0.0, 100_000_000_000.0),
                "currentValue" to asset.currentValue.coerceIn(0.0, 100_000_000_000.0),
                "notes" to asset.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                col.document().set(payload.filterValues { it != null }).await()
            } else {
                col.document(asset.id).update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun deleteOtherAsset(id: String, name: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/otherAssets/$id" },
        "SOFT_DELETE", "OTHER_ASSET", "Moved asset to Recycle Bin: ${name.take(80)}"
    ) { uid -> softDeleteToRecycleBin(uid, "otherAssets", id, "OTHER_ASSET", name, "Other asset record") }

    // --- TRANSACTIONS ---
    suspend fun saveTransaction(txn: CashTransaction): Result<Unit> {
        val isNew = txn.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/transactions/${txn.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "CREATE" else "UPDATE",
            auditEntity = txn.txnType,
            auditSummary = "${if (isNew) "Recorded" else "Updated"} ${txn.txnType.lowercase()}: ${txn.category} (₹${txn.amount.toLong()})"
        ) { uid ->
            require(txn.amount > 0.0) { "Amount must be greater than zero." }
            val col = userDoc(uid).collection("transactions")
            val payload = mutableMapOf<String, Any?>(
                "txnType" to txn.txnType,
                "category" to txn.category.trim().take(80),
                "amount" to txn.amount.coerceIn(0.01, 100_000_000_000.0),
                "txnDate" to txn.txnDate,
                "paymentMethod" to txn.paymentMethod.trim().take(60),
                "description" to txn.description.trim().take(400),
                "recurring" to txn.recurring,
                "recurringFreq" to txn.recurringFreq.ifBlank { if (txn.recurring) "MONTHLY" else "NONE" },
                "status" to txn.status.ifBlank { "ACTUAL" },
                "linkedType" to txn.linkedType.ifBlank { "NONE" },
                "linkedId" to txn.linkedId.takeIf { it.isNotBlank() },
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                col.document().set(payload.filterValues { it != null }).await()
            } else {
                col.document(txn.id).update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun deleteTransaction(id: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/transactions/$id" },
        "SOFT_DELETE", "TRANSACTION", "Moved cash flow transaction to Recycle Bin"
    ) { uid -> softDeleteToRecycleBin(uid, "transactions", id, "TRANSACTION", "Transaction", "Cash flow record") }

    // --- LIABILITIES ---
    suspend fun saveLiability(loan: LiabilityRecord): Result<Unit> {
        val isNew = loan.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/liabilities/${loan.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "CREATE" else "UPDATE",
            auditEntity = "LIABILITY",
            auditSummary = "${if (isNew) "Added" else "Updated"} loan: ${loan.name.take(80)}"
        ) { uid ->
            val col = userDoc(uid).collection("liabilities")
            val payload = mutableMapOf<String, Any?>(
                "name" to loan.name.trim().take(120),
                "category" to loan.category,
                "lender" to loan.lender.trim().take(120),
                "originalAmount" to loan.originalAmount.coerceIn(0.0, 100_000_000_000.0),
                "outstandingAmount" to loan.outstandingAmount.coerceIn(0.0, 100_000_000_000.0),
                "interestRate" to loan.interestRate.coerceIn(0.0, 60.0),
                "startDate" to loan.startDate,
                "endDate" to loan.endDate.takeIf { it.isNotBlank() },
                "emiAmount" to loan.emiAmount.coerceIn(0.0, 100_000_000_000.0),
                "paymentFreq" to loan.paymentFreq,
                "nextEmiDate" to loan.nextEmiDate.takeIf { it.isNotBlank() },
                "status" to loan.status,
                "notes" to loan.notes.trim().take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                col.document().set(payload.filterValues { it != null }).await()
            } else {
                col.document(loan.id).update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun recordLoanRepayment(
        loan: LiabilityRecord,
        amount: Double,
        principalComponent: Double,
        interestComponent: Double,
        paymentDate: String,
        note: String
    ): Result<Unit> = runMutation(
        OperationType.WRITE,
        { "users/$it/liabilities/${loan.id}" },
        "REPAYMENT", "LIABILITY", "Recorded repayment for ${loan.name.take(60)}"
    ) { uid ->
        require(amount > 0.0) { "Repayment must be greater than zero." }
        val newOutstanding = (loan.outstandingAmount - principalComponent).coerceAtLeast(0.0)
        val newStatus = if (newOutstanding <= 0.01) "CLOSED" else loan.status
        val batch = db.batch()
        val loanRef = userDoc(uid).collection("liabilities").document(loan.id)
        val repRef = userDoc(uid).collection("loanRepayments").document()
        batch.update(
            loanRef,
            mapOf(
                "outstandingAmount" to newOutstanding,
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            repRef,
            mapOf(
                "userId" to uid,
                "liabilityId" to loan.id,
                "amount" to amount.coerceIn(0.01, 100_000_000_000.0),
                "principalComponent" to principalComponent.coerceIn(0.0, 100_000_000_000.0),
                "interestComponent" to interestComponent.coerceIn(0.0, 100_000_000_000.0),
                "paymentDate" to paymentDate,
                "note" to note.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun deleteLiability(id: String, name: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/liabilities/$id" },
        "SOFT_DELETE", "LIABILITY", "Moved loan to Recycle Bin: ${name.take(80)}"
    ) { uid -> softDeleteToRecycleBin(uid, "liabilities", id, "LIABILITY", name, "Loan / liability record") }

    suspend fun deleteLoanRepayment(id: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/loanRepayments/$id" },
        "SOFT_DELETE", "REPAYMENT", "Moved loan repayment to Recycle Bin"
    ) { uid -> softDeleteToRecycleBin(uid, "loanRepayments", id, "REPAYMENT", "Loan Repayment", "Repayment entry (adjust loan balance manually if needed)") }

    // --- DOCUMENT VAULT ---
    suspend fun saveDocument(doc: DocumentRecord): Result<Unit> {
        val isNew = doc.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/documents/${doc.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "UPLOAD_META" else "UPDATE",
            auditEntity = "DOCUMENT",
            auditSummary = "${if (isNew) "Cataloged" else "Updated"} document: ${doc.title.take(80)}"
        ) { uid ->
            val validationErr = SecurityValidators.validateDocumentMetadata(
                fileName = doc.fileName,
                mimeType = doc.mimeType,
                sizeBytes = doc.fileSizeBytes,
                localUri = doc.localUri
            )
            require(validationErr == null) { validationErr ?: "Invalid document metadata." }
            val col = userDoc(uid).collection("documents")
            if (isNew) {
                val safeName = SecurityValidators.sanitizeFileName(doc.fileName)
                val payload = mapOf(
                    "userId" to uid,
                    "title" to doc.title.trim().take(140),
                    "category" to doc.category,
                    "linkedType" to doc.linkedType,
                    "linkedId" to doc.linkedId.take(128),
                    "linkedName" to doc.linkedName.take(140),
                    "fileName" to safeName,
                    "mimeType" to doc.mimeType.trim().lowercase().take(100),
                    "fileSizeBytes" to doc.fileSizeBytes.coerceIn(0L, SecurityValidators.MAX_DOC_FILE_BYTES),
                    "localUri" to doc.localUri.trim().take(500),
                    "uploadDate" to doc.uploadDate.ifBlank { IndianFormatters.todayIso() },
                    "description" to doc.description.trim().take(600),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                col.document().set(payload).await()
            } else {
                val updates = mapOf(
                    "title" to doc.title.trim().take(140),
                    "category" to doc.category,
                    "linkedType" to doc.linkedType,
                    "linkedId" to doc.linkedId.take(128),
                    "linkedName" to doc.linkedName.take(140),
                    "description" to doc.description.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                col.document(doc.id).update(updates).await()
            }
        }
    }

    suspend fun deleteDocument(id: String, title: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/documents/$id" },
        "SOFT_DELETE", "DOCUMENT", "Moved document metadata to Recycle Bin: ${title.take(80)}"
    ) { uid -> softDeleteToRecycleBin(uid, "documents", id, "DOCUMENT", title, "Document metadata (device file untouched)") }

    // --- REMINDERS ---
    suspend fun saveReminder(rem: ReminderRecord): Result<Unit> {
        val isNew = rem.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/reminders/${rem.id.ifBlank { "new" }}" }
        ) { uid ->
            val col = userDoc(uid).collection("reminders")
            val payload = mutableMapOf<String, Any?>(
                "title" to rem.title.trim().take(140),
                "category" to rem.category,
                "dueDate" to rem.dueDate,
                "advanceDays" to rem.advanceDays.coerceIn(0L, 365L),
                "recurringFreq" to rem.recurringFreq,
                "amount" to rem.amount?.coerceIn(0.0, 100_000_000_000.0),
                "completed" to rem.completed,
                "sourceKey" to rem.sourceKey.takeIf { it.isNotBlank() },
                "notes" to rem.notes.trim().take(600),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                col.document().set(payload.filterValues { it != null }).await()
            } else {
                col.document(rem.id).update(payload.filterValues { it != null }).await()
            }
        }
    }

    /**
     * Upserts reminders linked to SIPs, FDs, Loans, and Recurring Bills using deterministic IDs
     * to prevent duplicate reminders whenever schedules are synced or updated.
     */
    suspend fun syncScheduleReminders(
        sips: List<SipPlan>,
        sipInstallments: List<SipInstallment>,
        fds: List<FixedDeposit>,
        loans: List<LiabilityRecord>,
        recurringTxns: List<CashTransaction>
    ): Result<Int> {
        var syncedCount = 0
        val res = runMutation(
            OperationType.WRITE,
            { "users/$it/reminders" },
            "SYNC", "REMINDER", "Synced schedule reminders"
        ) { uid ->
            val col = userDoc(uid).collection("reminders")
            val batch = db.batch()
            val today = IndianFormatters.todayIso()

            suspend fun upsert(docId: String, title: String, category: String, dueDate: String, freq: String, amount: Double?, note: String) {
                if (!IndianFormatters.isValidIsoDate(dueDate)) return
                val ref = col.document(docId)
                val snap = ref.get().await()
                val base = mutableMapOf<String, Any?>(
                    "title" to title.take(140),
                    "category" to category,
                    "dueDate" to dueDate,
                    "advanceDays" to 5L,
                    "recurringFreq" to freq,
                    "amount" to amount?.coerceIn(0.0, 100_000_000_000.0),
                    "completed" to false,
                    "sourceKey" to docId,
                    "notes" to note.take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                if (snap.exists()) {
                    batch.update(ref, base)
                } else {
                    val created = base.toMutableMap()
                    created["userId"] = uid
                    created["createdAt"] = FieldValue.serverTimestamp()
                    batch.set(ref, created)
                }
                syncedCount++
            }

            sips.filter { it.status == "ACTIVE" }.forEach { sip ->
                val next = sipInstallments
                    .filter { it.sipId == sip.id && (it.status == "SCHEDULED" || it.status == "DUE") }
                    .minByOrNull { it.dueDate }
                if (next != null) {
                    upsert(
                        docId = "sync_sip_${sip.id}",
                        title = "SIP: ${sip.name}",
                        category = "SIP",
                        dueDate = next.dueDate,
                        freq = sip.frequency,
                        amount = next.amount,
                        note = "Auto-synced from SIP schedule (${next.monthKey})"
                    )
                }
            }

            fds.filter { it.status == "ACTIVE" && it.maturityDate >= today }.forEach { fd ->
                upsert(
                    docId = "sync_fd_${fd.id}",
                    title = "FD Maturity: ${fd.bankName}",
                    category = "FD_MATURITY",
                    dueDate = fd.maturityDate,
                    freq = "NONE",
                    amount = fd.confirmedMaturity ?: fd.principal,
                    note = "Auto-synced FD (${IndianFormatters.maskReference(fd.referenceNo)})"
                )
            }

            loans.filter { it.status == "ACTIVE" && it.nextEmiDate.isNotBlank() }.forEach { loan ->
                upsert(
                    docId = "sync_loan_${loan.id}",
                    title = "EMI: ${loan.name}",
                    category = "EMI",
                    dueDate = loan.nextEmiDate,
                    freq = loan.paymentFreq,
                    amount = loan.emiAmount.takeIf { it > 0.0 },
                    note = "Auto-synced loan EMI (${loan.lender})"
                )
            }

            recurringTxns.filter { it.recurring && it.txnType == "EXPENSE" && it.txnDate.isNotBlank() }.take(15).forEach { t ->
                val remCat = when (t.category) {
                    "Insurance" -> "INSURANCE"
                    "Taxes", "Property Tax" -> "PROPERTY_TAX"
                    "Electricity & Water" -> "ELECTRICITY"
                    "EMIs" -> "EMI"
                    else -> "CUSTOM"
                }
                upsert(
                    docId = "sync_txn_${t.id}",
                    title = "Recurring: ${t.description.ifBlank { t.category }}",
                    category = remCat,
                    dueDate = t.txnDate,
                    freq = t.recurringFreq.ifBlank { "MONTHLY" },
                    amount = t.amount,
                    note = "Auto-synced recurring ${t.category.lowercase()}"
                )
            }

            if (syncedCount > 0) {
                batch.commit().await()
            }
        }
        return if (res.isSuccess) Result.success(syncedCount) else Result.failure(res.exceptionOrNull() ?: Exception("Sync failed"))
    }

    suspend fun toggleReminderComplete(id: String, completed: Boolean): Result<Unit> = runMutation(
        OperationType.UPDATE,
        { "users/$it/reminders/$id" }
    ) { uid ->
        userDoc(uid).collection("reminders").document(id)
            .update(mapOf("completed" to completed, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
    }

    suspend fun snoozeReminder(id: String, newDueDate: String): Result<Unit> = runMutation(
        OperationType.UPDATE,
        { "users/$it/reminders/$id" },
        "SNOOZE", "REMINDER", "Snoozed reminder to $newDueDate"
    ) { uid ->
        require(IndianFormatters.isValidIsoDate(newDueDate)) { "Invalid snooze date." }
        userDoc(uid).collection("reminders").document(id)
            .update(mapOf("dueDate" to newDueDate, "completed" to false, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
    }

    suspend fun deleteReminder(id: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/reminders/$id" },
        "SOFT_DELETE", "REMINDER", "Moved reminder to Recycle Bin"
    ) { uid -> softDeleteToRecycleBin(uid, "reminders", id, "REMINDER", "Reminder", "Scheduled reminder") }

    // --- NET WORTH SNAPSHOTS ---
    suspend fun saveMonthlySnapshot(snapshot: NetWorthSnapshot): Result<Unit> = runMutation(
        OperationType.WRITE,
        { "users/$it/netWorthSnapshots/${snapshot.monthKey}" },
        "SNAPSHOT", "NET_WORTH", "Saved net worth snapshot for ${snapshot.monthKey}"
    ) { uid ->
        val docRef = userDoc(uid).collection("netWorthSnapshots").document(snapshot.monthKey)
        val existing = docRef.get().await()
        if (existing.exists()) {
            docRef.update(
                mapOf(
                    "totalAssets" to snapshot.totalAssets.coerceIn(0.0, 100_000_000_000.0),
                    "totalLiabilities" to snapshot.totalLiabilities.coerceIn(0.0, 100_000_000_000.0),
                    "netWorth" to snapshot.netWorth.coerceIn(-100_000_000_000.0, 100_000_000_000.0),
                    "propertyTotal" to snapshot.propertyTotal.coerceIn(0.0, 100_000_000_000.0),
                    "fdTotal" to snapshot.fdTotal.coerceIn(0.0, 100_000_000_000.0),
                    "investmentTotal" to snapshot.investmentTotal.coerceIn(0.0, 100_000_000_000.0),
                    "savingsTotal" to snapshot.savingsTotal.coerceIn(0.0, 100_000_000_000.0),
                    "otherAssetsTotal" to snapshot.otherAssetsTotal.coerceIn(0.0, 100_000_000_000.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "monthKey" to snapshot.monthKey,
                    "totalAssets" to snapshot.totalAssets.coerceIn(0.0, 100_000_000_000.0),
                    "totalLiabilities" to snapshot.totalLiabilities.coerceIn(0.0, 100_000_000_000.0),
                    "netWorth" to snapshot.netWorth.coerceIn(-100_000_000_000.0, 100_000_000_000.0),
                    "propertyTotal" to snapshot.propertyTotal.coerceIn(0.0, 100_000_000_000.0),
                    "fdTotal" to snapshot.fdTotal.coerceIn(0.0, 100_000_000_000.0),
                    "investmentTotal" to snapshot.investmentTotal.coerceIn(0.0, 100_000_000_000.0),
                    "savingsTotal" to snapshot.savingsTotal.coerceIn(0.0, 100_000_000_000.0),
                    "otherAssetsTotal" to snapshot.otherAssetsTotal.coerceIn(0.0, 100_000_000_000.0),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    // --- FAMILY MEMBERS (Future-Ready Permissions) ---
    suspend fun saveFamilyMember(member: FamilyMember): Result<Unit> {
        val isNew = member.id.isBlank()
        return runMutation(
            op = if (isNew) OperationType.CREATE else OperationType.UPDATE,
            pathBuilder = { uid -> "users/$uid/familyMembers/${member.id.ifBlank { "new" }}" },
            auditAction = if (isNew) "ADD_MEMBER" else "UPDATE_PERMS",
            auditEntity = "FAMILY",
            auditSummary = "${if (isNew) "Added" else "Updated"} family access for ${member.name.take(60)}"
        ) { uid ->
            val col = userDoc(uid).collection("familyMembers")
            val payload = mutableMapOf<String, Any?>(
                "name" to member.name.trim().take(100),
                "relationship" to member.relationship.trim().take(60),
                "email" to member.email.trim().take(200),
                "canViewAssets" to member.canViewAssets,
                "canViewLiabilities" to member.canViewLiabilities,
                "canViewDocuments" to member.canViewDocuments,
                "status" to member.status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isNew) {
                payload["userId"] = uid
                payload["createdAt"] = FieldValue.serverTimestamp()
                col.document().set(payload.filterValues { it != null }).await()
            } else {
                col.document(member.id).update(payload.filterValues { it != null }).await()
            }
        }
    }

    suspend fun deleteFamilyMember(id: String, name: String): Result<Unit> = runMutation(
        OperationType.DELETE,
        { "users/$it/familyMembers/$id" },
        "SOFT_DELETE", "FAMILY", "Moved family profile to Recycle Bin: ${name.take(60)}"
    ) { uid -> softDeleteToRecycleBin(uid, "familyMembers", id, "FAMILY", name, "Family permission profile") }
}

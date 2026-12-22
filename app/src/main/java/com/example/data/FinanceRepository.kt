package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class FinanceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")

    // --- Top-Up Requests ---
    fun observeMyTopUps(userId: String): Flow<List<TopUpRequest>> =
        db.collection("topup_requests").whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(TopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "topup_requests") }

    fun observeAllTopUps(): Flow<List<TopUpRequest>> =
        db.collection("topup_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(TopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "topup_requests") }

    suspend fun createTopUpRequest(
        userName: String,
        method: PaymentMethod,
        senderAccount: String,
        transactionId: String,
        amount: Double,
        minTopUp: Double,
        currencySymbol: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val ref = db.collection("topup_requests").document()
        return try {
            val cleanSender = senderAccount.trim()
            val cleanTxId = transactionId.trim()
            require(amount >= minTopUp && amount > 0.0) {
                "কমপক্ষে ${formatMoney(minTopUp, currencySymbol)} টপ-আপ করতে হবে।"
            }
            require(cleanSender.length in 3..160) { "সঠিক প্রেরক অ্যাকাউন্ট নম্বর দিন।" }
            require(cleanTxId.length in 4..100) { "সঠিক Transaction ID (TxID) দিন।" }

            ref.set(
                mapOf(
                    "userId" to uid,
                    "userName" to userName.trim().ifBlank { "User" }.take(80),
                    "methodId" to method.id,
                    "methodName" to method.name.take(60),
                    "accountInfo" to cleanSender,
                    "transactionId" to cleanTxId,
                    "amount" to ((amount * 100.0).roundToLong() / 100.0),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun reviewTopUpRequest(
        req: TopUpRequest,
        approve: Boolean,
        adminNote: String,
        currencySymbol: String
    ): Result<Unit> {
        val reqRef = db.collection("topup_requests").document(req.id)
        val userRef = db.collection("users").document(req.userId)
        val txRef = userRef.collection("transactions").document()
        return try {
            requireUserId()
            val note = adminNote.trim().take(300)
            db.runTransaction { tx ->
                val snap = tx.get(reqRef)
                check(snap.getString("status") == "PENDING") { "এই টপ-আপ অনুরোধটি ইতিমধ্যে প্রক্রিয়াকৃত।" }
                val updateMap = buildMap<String, Any> {
                    put("status", if (approve) "APPROVED" else "REJECTED")
                    if (note.isNotEmpty()) put("adminNote", note)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.update(reqRef, updateMap)
                if (approve) {
                    val userSnap = tx.get(userRef)
                    val curCash = userSnap.getDouble("cashBalance") ?: 0.0
                    tx.update(
                        userRef,
                        mapOf(
                            "cashBalance" to (((curCash + req.amount) * 100.0).roundToLong() / 100.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "type" to "TOPUP",
                            "title" to "টপ-আপ অনুমোদিত (${req.methodName}): ${formatMoney(req.amount, currencySymbol)}".take(140),
                            "coinDelta" to 0L,
                            "cashDelta" to req.amount,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reqRef.path)
            Result.failure(e)
        }
    }

    // --- Withdraw Requests ---
    fun observeMyWithdraws(userId: String): Flow<List<WithdrawRequest>> =
        db.collection("withdraw_requests").whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "withdraw_requests") }

    fun observeAllWithdraws(): Flow<List<WithdrawRequest>> =
        db.collection("withdraw_requests")
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "withdraw_requests") }

    suspend fun createWithdrawRequest(
        userName: String,
        method: PaymentMethod,
        accountNumber: String,
        grossAmount: Double,
        config: AppConfig
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val ref = db.collection("withdraw_requests").document()
        val userRef = db.collection("users").document(uid)
        val txRef = userRef.collection("transactions").document()
        return try {
            val cleanAccount = accountNumber.trim()
            val roundedGross = (grossAmount * 100.0).roundToLong() / 100.0
            require(roundedGross >= config.minWithdrawAmount && roundedGross > 0.0) {
                "কমপক্ষে ${formatMoney(config.minWithdrawAmount, config.currencySymbol)} উইথড্র করতে হবে।"
            }
            require(cleanAccount.length in 4..160) { "সঠিক অ্যাকাউন্ট নম্বর দিন।" }

            val commPct = config.withdrawCommissionPercent.coerceIn(0.0, 50.0)
            val commAmt = ((roundedGross * commPct / 100.0) * 100.0).roundToLong() / 100.0
            val netAmt = ((roundedGross - commAmt) * 100.0).roundToLong() / 100.0

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val curCash = userSnap.getDouble("cashBalance") ?: 0.0
                val banned = userSnap.getBoolean("banned") ?: false
                check(!banned) { "আপনার অ্যাকাউন্ট স্থগিত।" }
                check(curCash >= roundedGross) { "পর্যাপ্ত ব্যালেন্স নেই।" }

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to (((curCash - roundedGross) * 100.0).roundToLong() / 100.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "userName" to userName.trim().ifBlank { "User" }.take(80),
                        "methodId" to method.id,
                        "methodName" to method.name.take(60),
                        "accountNumber" to cleanAccount,
                        "grossAmount" to roundedGross,
                        "commissionPercent" to commPct,
                        "commissionAmount" to commAmt,
                        "netAmount" to netAmt,
                        "status" to "PENDING",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "type" to "WITHDRAW",
                        "title" to "উইথড্র (${method.name}) কমিশন ${commPct}%".take(140),
                        "coinDelta" to 0L,
                        "cashDelta" to -roundedGross,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun reviewWithdrawRequest(
        req: WithdrawRequest,
        approve: Boolean,
        adminNote: String,
        currencySymbol: String
    ): Result<Unit> {
        val reqRef = db.collection("withdraw_requests").document(req.id)
        val userRef = db.collection("users").document(req.userId)
        val txRef = userRef.collection("transactions").document()
        return try {
            requireUserId()
            val note = adminNote.trim().take(300)
            db.runTransaction { tx ->
                val snap = tx.get(reqRef)
                check(snap.getString("status") == "PENDING") { "এই উইথড্র অনুরোধটি ইতিমধ্যে প্রক্রিয়াকৃত।" }
                val updateMap = buildMap<String, Any> {
                    put("status", if (approve) "APPROVED" else "REJECTED")
                    if (note.isNotEmpty()) put("adminNote", note)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.update(reqRef, updateMap)
                val userSnap = tx.get(userRef)
                if (approve) {
                    val curWithdrawn = userSnap.getDouble("totalWithdrawn") ?: 0.0
                    tx.update(
                        userRef,
                        mapOf(
                            "totalWithdrawn" to (((curWithdrawn + req.netAmount) * 100.0).roundToLong() / 100.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    // Refund gross amount on rejection
                    val curCash = userSnap.getDouble("cashBalance") ?: 0.0
                    tx.update(
                        userRef,
                        mapOf(
                            "cashBalance" to (((curCash + req.grossAmount) * 100.0).roundToLong() / 100.0),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    tx.set(
                        txRef,
                        mapOf(
                            "type" to "REFUND",
                            "title" to "উইথড্র বাতিল রিফান্ড: ${formatMoney(req.grossAmount, currencySymbol)}".take(140),
                            "coinDelta" to 0L,
                            "cashDelta" to req.grossAmount,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, reqRef.path)
            Result.failure(e)
        }
    }

    // --- Admin App Config & Payment Methods ---
    suspend fun saveAppConfig(config: AppConfig): Result<Unit> {
        val path = "app_config/main"
        return try {
            requireUserId()
            val adsterraDirect = config.adsterraDirectUrl.trim()
            val adsterraBanner = config.adsterraBannerUrl.trim()
            val monetagUrl = config.monetagSmartlinkUrl.trim()
            if (adsterraDirect.isNotEmpty()) require(isValidHttpsUrl(adsterraDirect)) { "Adsterra লিংক https:// দিয়ে শুরু হতে হবে।" }
            if (adsterraBanner.isNotEmpty()) require(isValidHttpsUrl(adsterraBanner)) { "Adsterra ব্যানার লিংক https:// দিয়ে শুরু হতে হবে।" }
            if (monetagUrl.isNotEmpty()) require(isValidHttpsUrl(monetagUrl)) { "Monetag লিংক https:// দিয়ে শুরু হতে হবে।" }

            val payload = mapOf(
                "adsterraDirectUrl" to adsterraDirect.take(500),
                "adsterraBannerUrl" to adsterraBanner.take(500),
                "monetagSmartlinkUrl" to monetagUrl.take(500),
                "monetagZoneId" to config.monetagZoneId.trim().take(100),
                "adsterraRewardCoins" to config.adsterraRewardCoins.coerceIn(1L, 1000L),
                "monetagRewardCoins" to config.monetagRewardCoins.coerceIn(1L, 1000L),
                "adDurationSeconds" to config.adDurationSeconds.coerceIn(3L, 180L),
                "dailyAdLimit" to config.dailyAdLimit.coerceIn(1L, 500L),
                "coinsPerUnit" to config.coinsPerUnit.coerceIn(1L, 100000L),
                "currencySymbol" to config.currencySymbol.trim().ifBlank { "৳" }.take(8),
                "minWithdrawAmount" to config.minWithdrawAmount.coerceIn(0.0, 1000000.0),
                "withdrawCommissionPercent" to config.withdrawCommissionPercent.coerceIn(0.0, 50.0),
                "minTopUpAmount" to config.minTopUpAmount.coerceIn(0.0, 1000000.0),
                "costPerAdView" to config.costPerAdView.coerceIn(0.0, 10000.0),
                "jobPlatformFeePercent" to config.jobPlatformFeePercent.coerceIn(0.0, 50.0),
                "noticeText" to config.noticeText.trim().take(500),
                "maintenanceMode" to config.maintenanceMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("app_config").document("main").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun savePaymentMethod(method: PaymentMethod): Result<Unit> {
        val col = db.collection("payment_methods")
        val ref = if (method.id.isBlank()) col.document() else col.document(method.id)
        return try {
            requireUserId()
            val cleanName = method.name.trim()
            val cleanAcc = method.accountNumber.trim()
            require(cleanName.length in 2..60) { "মেথডের নাম ২-৬০ অক্ষরের হতে হবে।" }
            require(cleanAcc.length in 3..160) { "সঠিক অ্যাকাউন্ট নম্বর দিন।" }

            if (method.id.isBlank()) {
                ref.set(
                    mapOf(
                        "name" to cleanName,
                        "accountNumber" to cleanAcc,
                        "accountType" to method.accountType,
                        "instructions" to method.instructions.trim().take(400),
                        "supportsTopUp" to method.supportsTopUp,
                        "supportsWithdraw" to method.supportsWithdraw,
                        "enabled" to method.enabled,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "name" to cleanName,
                        "accountNumber" to cleanAcc,
                        "accountType" to method.accountType,
                        "instructions" to method.instructions.trim().take(400),
                        "supportsTopUp" to method.supportsTopUp,
                        "supportsWithdraw" to method.supportsWithdraw,
                        "enabled" to method.enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deletePaymentMethod(methodId: String): Result<Unit> {
        val path = "payment_methods/$methodId"
        return try {
            requireUserId()
            db.collection("payment_methods").document(methodId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun unwrapFlowError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        if (firestoreError != null && auth.currentUser != null) {
            handleFirestoreError(firestoreError, op, path)
        }
        throw error
    }
}

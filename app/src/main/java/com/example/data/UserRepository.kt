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

class UserRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")

    private fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    suspend fun ensureUserProfile(displayName: String, email: String, photoUrl: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "CoinTask User" }.take(80)
                val safeEmail = email.trim().take(200)
                val role = if (isBootstrappedAdmin()) "ADMIN" else "USER"
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    put("email", safeEmail)
                    if (photoUrl.isNotBlank()) put("photoUrl", photoUrl.take(600))
                    put("coinBalance", 0L)
                    put("cashBalance", 0.0)
                    put("totalEarnedCoins", 0L)
                    put("totalWithdrawn", 0.0)
                    put("adsWatchedToday", 0L)
                    put("lastAdDate", todayDateKey())
                    put("role", role)
                    put("banned", false)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) null
                else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError, OperationType.GET, "users/$userId")
                }
                throw error
            }

    fun observeAdminStatus(userId: String): Flow<Boolean> =
        db.collection("admins").document(userId)
            .snapshots()
            .map { it.exists() || isBootstrappedAdmin() }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(isBootstrappedAdmin())
            }

    fun observeAppConfig(): Flow<AppConfig> =
        db.collection("app_config").document("main")
            .snapshots()
            .map { snapshot ->
                if (!snapshot.exists()) AppConfig()
                else snapshot.toObject(AppConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: AppConfig()
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError != null && auth.currentUser != null) {
                    handleFirestoreError(firestoreError, OperationType.GET, "app_config/main")
                }
                throw error
            }

    fun observePaymentMethods(includeDisabled: Boolean): Flow<List<PaymentMethod>> {
        val base = db.collection("payment_methods")
        val query = if (includeDisabled) base else base.whereEqualTo("enabled", true)
        return query.snapshots()
            .map { snap ->
                snap.toObjects(PaymentMethod::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.name.lowercase() }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError != null && auth.currentUser != null) {
                    handleFirestoreError(firestoreError, OperationType.LIST, "payment_methods")
                }
                throw error
            }
    }

    fun observeTransactions(userId: String): Flow<List<WalletTransaction>> =
        db.collection("users").document(userId).collection("transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(WalletTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError != null && auth.currentUser?.uid == userId) {
                    handleFirestoreError(firestoreError, OperationType.LIST, "users/$userId/transactions")
                }
                throw error
            }

    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (firestoreError != null && auth.currentUser != null) {
                    handleFirestoreError(firestoreError, OperationType.LIST, "users")
                }
                throw error
            }

    suspend fun claimAdReward(
        title: String,
        rewardCoins: Long,
        txType: String,
        dailyLimit: Long
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val path = "users/$uid"
        return try {
            require(rewardCoins in 1L..500L) { "অবৈধ কয়েন পরিমাণ" }
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()
            val today = todayDateKey()

            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentCoins = snap.getLong("coinBalance") ?: 0L
                val totalEarned = snap.getLong("totalEarnedCoins") ?: 0L
                val watched = snap.getLong("adsWatchedToday") ?: 0L
                val lastDate = snap.getString("lastAdDate").orEmpty()
                val banned = snap.getBoolean("banned") ?: false
                check(!banned) { "আপনার অ্যাকাউন্টটি সাময়িকভাবে স্থগিত করা হয়েছে।" }

                val todayCount = if (lastDate == today) watched else 0L
                if (txType == "AD_REWARD") {
                    check(todayCount < dailyLimit) { "আজকের দৈনিক অ্যাড দেখার সীমা শেষ হয়েছে ($dailyLimit টি)।" }
                }

                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentCoins + rewardCoins),
                        "totalEarnedCoins" to (totalEarned + rewardCoins),
                        "adsWatchedToday" to (if (txType == "AD_REWARD") todayCount + 1 else todayCount),
                        "lastAdDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "type" to txType,
                        "title" to title.take(140),
                        "coinDelta" to rewardCoins,
                        "cashDelta" to 0.0,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun exchangeCoinsToCash(coinsToSpend: Long, coinsPerUnit: Long, currencySymbol: String): Result<Double> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val path = "users/$uid"
        return try {
            require(coinsPerUnit > 0L) { "এক্সচেঞ্জ রেট কনফিগার করা নেই।" }
            require(coinsToSpend >= coinsPerUnit) { "কমপক্ষে $coinsPerUnit কয়েন ভাঙাতে হবে।" }
            val cashEarned = ((coinsToSpend.toDouble() / coinsPerUnit.toDouble()) * 100.0).roundToLong() / 100.0
            require(cashEarned > 0.0) { "অবৈধ এক্সচেঞ্জ পরিমাণ।" }

            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val currentCoins = snap.getLong("coinBalance") ?: 0L
                val currentCash = snap.getDouble("cashBalance") ?: 0.0
                check(currentCoins >= coinsToSpend) { "পর্যাপ্ত কয়েন নেই।" }
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (currentCoins - coinsToSpend),
                        "cashBalance" to (((currentCash + cashEarned) * 100.0).roundToLong() / 100.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "type" to "EXCHANGE",
                        "title" to "$coinsToSpend কয়েন -> ${formatMoney(cashEarned, currencySymbol)}",
                        "coinDelta" to -coinsToSpend,
                        "cashDelta" to cashEarned,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(cashEarned)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid"
        return try {
            val clean = newName.trim()
            require(clean.length in 1..80) { "নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।" }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileDetails(newName: String, newPhone: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid"
        return try {
            val cleanName = newName.trim()
            val cleanPhone = newPhone.trim()
            require(cleanName.length in 2..80) { "নাম কমপক্ষে ২ অক্ষরের হতে হবে।" }
            require(PHONE_REGEX.matches(cleanPhone)) { "সঠিক মোবাইল নম্বর দিন (যেমন: 017XXXXXXXX)।" }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "phoneNumber" to cleanPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    companion object {
        val PHONE_REGEX = Regex("^[0-9+\\-()\\s]{6,25}$")
    }

    suspend fun adminToggleBan(targetUserId: String, banned: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "banned" to banned,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAdjustUserBalance(
        targetUserId: String,
        coinDelta: Long,
        cashDelta: Double,
        note: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            val userRef = db.collection("users").document(targetUserId)
            val txRef = userRef.collection("transactions").document()
            db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val coins = snap.getLong("coinBalance") ?: 0L
                val cash = snap.getDouble("cashBalance") ?: 0.0
                val newCoins = (coins + coinDelta).coerceAtLeast(0L)
                val newCash = ((cash + cashDelta) * 100.0).roundToLong() / 100.0
                require(newCash >= 0.0) { "ব্যালেন্স ঋণাত্মক হতে পারবে না।" }
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to newCoins,
                        "cashBalance" to newCash,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "type" to if (coinDelta >= 0 && cashDelta >= 0) "TOPUP" else "REFUND",
                        "title" to note.trim().ifBlank { "অ্যাডমিন ব্যালেন্স সমন্বয়" }.take(140),
                        "coinDelta" to coinDelta,
                        "cashDelta" to cashDelta,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}

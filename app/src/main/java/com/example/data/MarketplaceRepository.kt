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

class MarketplaceRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই।")

    // --- Ad Campaigns ---
    fun observeActiveAds(): Flow<List<AdCampaign>> =
        db.collection("ad_campaigns").whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "ad_campaigns") }

    fun observeMyAds(userId: String): Flow<List<AdCampaign>> =
        db.collection("ad_campaigns").whereEqualTo("ownerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "ad_campaigns") }

    fun observeAllAds(): Flow<List<AdCampaign>> =
        db.collection("ad_campaigns")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdCampaign::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "ad_campaigns") }

    suspend fun createAdCampaign(
        ownerName: String,
        title: String,
        description: String,
        targetUrl: String,
        rewardCoins: Long,
        durationSeconds: Long,
        totalViews: Long,
        costPerView: Double,
        currencySymbol: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val adRef = db.collection("ad_campaigns").document()
        return try {
            val cleanTitle = title.trim()
            val cleanDesc = description.trim()
            val cleanUrl = targetUrl.trim()
            require(cleanTitle.length in 3..100) { "অ্যাডের শিরোনাম ৩-১০০ অক্ষরের হতে হবে।" }
            require(cleanDesc.length in 3..400) { "অ্যাডের বিবরণ ৩-৪০০ অক্ষরের হতে হবে।" }
            require(isValidHttpsUrl(cleanUrl)) { "সঠিক https:// লিংক দিন।" }
            require(rewardCoins in 1L..500L) { "প্রতি ভিউ কয়েন ১-৫০০ হতে হবে।" }
            require(durationSeconds in 5L..120L) { "সময়সীমা ৫-১২০ সেকেন্ড হতে হবে।" }
            require(totalViews in 1L..100000L) { "মোট ভিউ কমপক্ষে ১ হতে হবে।" }

            val totalCost = ((totalViews * costPerView) * 100.0).roundToLong() / 100.0
            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                val banned = userSnap.getBoolean("banned") ?: false
                check(!banned) { "আপনার অ্যাকাউন্ট স্থগিত।" }
                check(cash >= totalCost) { "পর্যাপ্ত ব্যালেন্স নেই। প্রয়োজন ${formatMoney(totalCost, currencySymbol)}।" }

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to (((cash - totalCost) * 100.0).roundToLong() / 100.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    adRef,
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to ownerName.trim().ifBlank { "Advertiser" }.take(80),
                        "title" to cleanTitle,
                        "description" to cleanDesc,
                        "targetUrl" to cleanUrl,
                        "networkTag" to "USER_AD",
                        "rewardCoins" to rewardCoins,
                        "durationSeconds" to durationSeconds,
                        "totalViews" to totalViews,
                        "completedViews" to 0L,
                        "costPerView" to costPerView,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "type" to "AD_SPEND",
                        "title" to "অ্যাড রান: $cleanTitle ($totalViews ভিউ)".take(140),
                        "coinDelta" to 0L,
                        "cashDelta" to -totalCost,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, adRef.path)
            Result.failure(e)
        }
    }

    suspend fun completeUserAdView(campaign: AdCampaign): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val adRef = db.collection("ad_campaigns").document(campaign.id)
        val userRef = db.collection("users").document(uid)
        val txRef = userRef.collection("transactions").document()
        return try {
            require(campaign.id.isNotBlank()) { "অবৈধ অ্যাড আইডি" }
            db.runTransaction { tx ->
                val adSnap = tx.get(adRef)
                val userSnap = tx.get(userRef)
                val status = adSnap.getString("status") ?: "PAUSED"
                val completed = adSnap.getLong("completedViews") ?: 0L
                val total = adSnap.getLong("totalViews") ?: 0L
                val reward = (adSnap.getLong("rewardCoins") ?: campaign.rewardCoins).coerceIn(1L, 500L)
                check(status == "ACTIVE" && completed < total) { "এই অ্যাডটির ভিউ সীমা শেষ হয়েছে।" }

                val newCompleted = completed + 1L
                val newStatus = if (newCompleted >= total) "COMPLETED" else "ACTIVE"
                val curCoins = userSnap.getLong("coinBalance") ?: 0L
                val totalEarned = userSnap.getLong("totalEarnedCoins") ?: 0L

                tx.update(
                    adRef,
                    mapOf(
                        "completedViews" to newCompleted,
                        "status" to newStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.update(
                    userRef,
                    mapOf(
                        "coinBalance" to (curCoins + reward),
                        "totalEarnedCoins" to (totalEarned + reward),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "type" to "USER_AD_REWARD",
                        "title" to "অ্যাড ভিউ: ${campaign.title}".take(140),
                        "coinDelta" to reward,
                        "cashDelta" to 0.0,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, adRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAdStatus(campaignId: String, newStatus: String): Result<Unit> {
        val path = "ad_campaigns/$campaignId"
        return try {
            requireUserId()
            db.collection("ad_campaigns").document(campaignId).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAdCampaign(campaignId: String): Result<Unit> {
        val path = "ad_campaigns/$campaignId"
        return try {
            requireUserId()
            db.collection("ad_campaigns").document(campaignId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Micro Jobs ---
    fun observeActiveJobs(): Flow<List<MicroJob>> =
        db.collection("jobs").whereEqualTo("status", "ACTIVE")
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "jobs") }

    fun observeMyJobs(userId: String): Flow<List<MicroJob>> =
        db.collection("jobs").whereEqualTo("ownerId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "jobs") }

    fun observeAllJobs(): Flow<List<MicroJob>> =
        db.collection("jobs")
            .snapshots()
            .map { snap ->
                snap.toObjects(MicroJob::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "jobs") }

    suspend fun createMicroJob(
        ownerName: String,
        title: String,
        instructions: String,
        proofHint: String,
        targetUrl: String,
        rewardCoins: Long,
        totalSlots: Long,
        coinsPerUnit: Long,
        platformFeePercent: Double,
        currencySymbol: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val jobRef = db.collection("jobs").document()
        return try {
            val cleanTitle = title.trim()
            val cleanInstr = instructions.trim()
            val cleanProof = proofHint.trim()
            val cleanUrl = sanitizeHttpsUrlOrEmpty(targetUrl)
            require(cleanTitle.length in 3..100) { "জবের শিরোনাম ৩-১০০ অক্ষরের হতে হবে।" }
            require(cleanInstr.length in 5..1000) { "নির্দেশনা কমপক্ষে ৫ অক্ষরের হতে হবে।" }
            require(cleanProof.length in 2..200) { "প্রুফ নির্দেশনা দিন।" }
            require(rewardCoins in 1L..5000L) { "রিওয়ার্ড কয়েন ১-৫০০০ হতে হবে।" }
            require(totalSlots in 1L..50000L) { "মোট স্লট কমপক্ষে ১ হতে হবে।" }
            if (targetUrl.isNotBlank()) {
                require(isValidHttpsUrl(targetUrl.trim())) { "লিংক অবশ্যই https:// দিয়ে শুরু হতে হবে।" }
            }

            val baseCostPerSlot = rewardCoins.toDouble() / coinsPerUnit.coerceAtLeast(1L).toDouble()
            val feeMultiplier = 1.0 + (platformFeePercent.coerceIn(0.0, 50.0) / 100.0)
            val costPerSlot = ((baseCostPerSlot * feeMultiplier) * 100.0).roundToLong() / 100.0
            val totalCost = ((costPerSlot * totalSlots) * 100.0).roundToLong() / 100.0

            val userRef = db.collection("users").document(uid)
            val txRef = userRef.collection("transactions").document()

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val cash = userSnap.getDouble("cashBalance") ?: 0.0
                val banned = userSnap.getBoolean("banned") ?: false
                check(!banned) { "আপনার অ্যাকাউন্ট স্থগিত।" }
                check(cash >= totalCost) { "পর্যাপ্ত ব্যালেন্স নেই। প্রয়োজন ${formatMoney(totalCost, currencySymbol)}।" }

                tx.update(
                    userRef,
                    mapOf(
                        "cashBalance" to (((cash - totalCost) * 100.0).roundToLong() / 100.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    jobRef,
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to ownerName.trim().ifBlank { "Employer" }.take(80),
                        "title" to cleanTitle,
                        "instructions" to cleanInstr,
                        "proofHint" to cleanProof,
                        "targetUrl" to cleanUrl,
                        "rewardCoins" to rewardCoins,
                        "totalSlots" to totalSlots,
                        "completedSlots" to 0L,
                        "costPerSlot" to costPerSlot,
                        "status" to "ACTIVE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                tx.set(
                    txRef,
                    mapOf(
                        "type" to "JOB_SPEND",
                        "title" to "জব পোস্ট: $cleanTitle ($totalSlots জন)".take(140),
                        "coinDelta" to 0L,
                        "cashDelta" to -totalCost,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, jobRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateJobStatus(jobId: String, newStatus: String): Result<Unit> {
        val path = "jobs/$jobId"
        return try {
            requireUserId()
            db.collection("jobs").document(jobId).update(
                mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteJob(jobId: String): Result<Unit> {
        val path = "jobs/$jobId"
        return try {
            requireUserId()
            db.collection("jobs").document(jobId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Job Submissions ---
    fun observeMySubmissions(workerId: String): Flow<List<JobSubmission>> =
        db.collection("job_submissions").whereEqualTo("workerId", workerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(JobSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "job_submissions") }

    fun observeOwnerSubmissions(ownerId: String): Flow<List<JobSubmission>> =
        db.collection("job_submissions").whereEqualTo("jobOwnerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(JobSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "job_submissions") }

    fun observeAllSubmissions(): Flow<List<JobSubmission>> =
        db.collection("job_submissions")
            .snapshots()
            .map { snap ->
                snap.toObjects(JobSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .catch { error -> unwrapFlowError(error, OperationType.LIST, "job_submissions") }

    suspend fun submitJobProof(job: MicroJob, workerName: String, proofText: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("লগইন প্রয়োজন"))
        val subRef = db.collection("job_submissions").document()
        return try {
            val cleanProof = proofText.trim()
            require(cleanProof.length in 3..800) { "প্রুফ কমপক্ষে ৩ অক্ষরের হতে হবে।" }
            require(job.ownerId != uid) { "নিজের জবে নিজে সাবমিট করা যাবে না।" }
            require(job.status == "ACTIVE" && job.completedSlots < job.totalSlots) { "এই জবের স্লট শেষ।" }

            subRef.set(
                mapOf(
                    "jobId" to job.id,
                    "jobTitle" to job.title.take(120),
                    "jobOwnerId" to job.ownerId,
                    "workerId" to uid,
                    "workerName" to workerName.trim().ifBlank { "Worker" }.take(80),
                    "proofText" to cleanProof,
                    "rewardCoins" to job.rewardCoins,
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, subRef.path)
            Result.failure(e)
        }
    }

    suspend fun reviewSubmission(
        submission: JobSubmission,
        approve: Boolean,
        reviewNote: String,
        isAdmin: Boolean
    ): Result<Unit> {
        val subRef = db.collection("job_submissions").document(submission.id)
        val jobRef = db.collection("jobs").document(submission.jobId)
        val workerRef = db.collection("users").document(submission.workerId)
        val txRef = workerRef.collection("transactions").document()
        return try {
            requireUserId()
            val cleanNote = reviewNote.trim().take(300)
            val newStatus = if (approve) "APPROVED" else "REJECTED"

            // Update submission status & job slot count first
            db.runTransaction { tx ->
                val subSnap = tx.get(subRef)
                val jobSnap = tx.get(jobRef)
                check(subSnap.getString("status") == "PENDING") { "এই সাবমিশনটি ইতিমধ্যে রিভিউ হয়েছে।" }

                val subUpdate = buildMap<String, Any> {
                    put("status", newStatus)
                    if (cleanNote.isNotEmpty()) put("reviewNote", cleanNote)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.update(subRef, subUpdate)

                if (approve && jobSnap.exists()) {
                    val completed = jobSnap.getLong("completedSlots") ?: 0L
                    val total = jobSnap.getLong("totalSlots") ?: 0L
                    val nextCompleted = (completed + 1L).coerceAtMost(total)
                    val jobStatus = if (nextCompleted >= total) "COMPLETED" else (jobSnap.getString("status") ?: "ACTIVE")
                    tx.update(
                        jobRef,
                        mapOf(
                            "completedSlots" to nextCompleted,
                            "status" to jobStatus,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Only admin can directly credit another user's balance per zero-trust rules
                if (approve && isAdmin) {
                    val workerSnap = tx.get(workerRef)
                    if (workerSnap.exists()) {
                        val coins = workerSnap.getLong("coinBalance") ?: 0L
                        val totalEarned = workerSnap.getLong("totalEarnedCoins") ?: 0L
                        tx.update(
                            workerRef,
                            mapOf(
                                "coinBalance" to (coins + submission.rewardCoins),
                                "totalEarnedCoins" to (totalEarned + submission.rewardCoins),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        tx.set(
                            txRef,
                            mapOf(
                                "type" to "JOB_REWARD",
                                "title" to "জব অনুমোদিত: ${submission.jobTitle}".take(140),
                                "coinDelta" to submission.rewardCoins,
                                "cashDelta" to 0.0,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, subRef.path)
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

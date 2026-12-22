package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val BOOTSTRAPPED_ADMIN_EMAIL = "samimhassan963@gmail.com"

fun todayDateKey(): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date())
}

fun formatTimestamp(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "এখনই"
    val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
    return sdf.format(date)
}

fun formatMoney(amount: Double, symbol: String = "৳"): String {
    return if (amount % 1.0 == 0.0) {
        "$symbol${amount.toLong()}"
    } else {
        "$symbol${String.format(Locale.US, "%.2f", amount)}"
    }
}

fun isValidHttpsUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    return trimmed.startsWith("https://") && trimmed.length in 10..500 && !trimmed.contains(" ")
}

fun sanitizeHttpsUrlOrEmpty(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.startsWith("https://")) trimmed else ""
}

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "main",
    val adsterraDirectUrl: String = "",
    val adsterraBannerUrl: String = "",
    val monetagSmartlinkUrl: String = "",
    val monetagZoneId: String = "",
    val adsterraRewardCoins: Long = 20L,
    val monetagRewardCoins: Long = 25L,
    val adDurationSeconds: Long = 15L,
    val dailyAdLimit: Long = 25L,
    val coinsPerUnit: Long = 100L,
    val currencySymbol: String = "৳",
    val minWithdrawAmount: Double = 50.0,
    val withdrawCommissionPercent: Double = 10.0,
    val minTopUpAmount: Double = 20.0,
    val costPerAdView: Double = 0.5,
    val jobPlatformFeePercent: Double = 10.0,
    val noticeText: String = "স্বাগতম CoinTask-এ! অ্যাড দেখুন, জব করুন এবং কয়েন ভাঙিয়ে নিজের অ্যাড রান করুন বা উইথড্র নিন।",
    val maintenanceMode: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentMethod(
    @DocumentId val id: String = "",
    val name: String = "",
    val accountNumber: String = "",
    val accountType: String = "PERSONAL",
    val instructions: String = "",
    val supportsTopUp: Boolean = true,
    val supportsWithdraw: Boolean = true,
    val enabled: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "User",
    val email: String = "",
    val photoUrl: String = "",
    val phoneNumber: String = "",
    val coinBalance: Long = 0L,
    val cashBalance: Double = 0.0,
    val totalEarnedCoins: Long = 0L,
    val totalWithdrawn: Double = 0.0,
    val adsWatchedToday: Long = 0L,
    val lastAdDate: String = "",
    val role: String = "USER",
    val banned: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveAdsToday(): Long = if (lastAdDate == todayDateKey()) adsWatchedToday else 0L
}

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val type: String = "AD_REWARD",
    val title: String = "",
    val coinDelta: Long = 0L,
    val cashDelta: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdCampaign(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val targetUrl: String = "",
    val networkTag: String = "USER_AD",
    val rewardCoins: Long = 10L,
    val durationSeconds: Long = 15L,
    val totalViews: Long = 100L,
    val completedViews: Long = 0L,
    val costPerView: Double = 0.5,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MicroJob(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val instructions: String = "",
    val proofHint: String = "",
    val targetUrl: String = "",
    val rewardCoins: Long = 25L,
    val totalSlots: Long = 20L,
    val completedSlots: Long = 0L,
    val costPerSlot: Double = 1.0,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JobSubmission(
    @DocumentId val id: String = "",
    val jobId: String = "",
    val jobTitle: String = "",
    val jobOwnerId: String = "",
    val workerId: String = "",
    val workerName: String = "",
    val proofText: String = "",
    val rewardCoins: Long = 0L,
    val status: String = "PENDING",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TopUpRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val methodId: String = "",
    val methodName: String = "",
    val accountInfo: String = "",
    val transactionId: String = "",
    val amount: Double = 0.0,
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val methodId: String = "",
    val methodName: String = "",
    val accountNumber: String = "",
    val grossAmount: Double = 0.0,
    val commissionPercent: Double = 0.0,
    val commissionAmount: Double = 0.0,
    val netAmount: Double = 0.0,
    val status: String = "PENDING",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AdWatchRequest(
    val title: String,
    val networkLabel: String,
    val url: String,
    val rewardCoins: Long,
    val durationSeconds: Long,
    val campaign: AdCampaign? = null
)

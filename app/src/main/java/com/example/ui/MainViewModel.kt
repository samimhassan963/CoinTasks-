package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdCampaign
import com.example.data.AdWatchRequest
import com.example.data.AppConfig
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.FinanceRepository
import com.example.data.JobSubmission
import com.example.data.MarketplaceRepository
import com.example.data.MicroJob
import com.example.data.PaymentMethod
import com.example.data.TopUpRequest
import com.example.data.UserProfile
import com.example.data.UserRepository
import com.example.data.WalletTransaction
import com.example.data.WithdrawRequest
import com.example.data.formatMoney
import com.example.data.userFriendlyFirestoreError
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val userRepo: UserRepository,
    private val marketRepo: MarketplaceRepository,
    private val financeRepo: FinanceRepository,
    private val auth: FirebaseAuth,
    val currentUserId: String
) : ViewModel() {

    private val currentUserEmail = auth.currentUser?.email.orEmpty()
    private val currentUserName = auth.currentUser?.displayName.orEmpty().ifBlank { "CoinTask User" }
    private val currentUserPhoto = auth.currentUser?.photoUrl?.toString().orEmpty()
    private val isBootstrappedAdmin =
        currentUserEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) &&
            (auth.currentUser?.isEmailVerified == true)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _activeAdWatch = MutableStateFlow<AdWatchRequest?>(null)
    val activeAdWatch: StateFlow<AdWatchRequest?> = _activeAdWatch.asStateFlow()

    val isAdmin: StateFlow<Boolean> = userRepo.observeAdminStatus(currentUserId)
        .safeCatch(isBootstrappedAdmin)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), isBootstrappedAdmin)

    val appConfig: StateFlow<AppConfig> = userRepo.observeAppConfig()
        .safeCatch(AppConfig())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), AppConfig())

    val userProfile: StateFlow<UserProfile?> = userRepo.observeUserProfile(currentUserId)
        .safeCatch(null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), null)

    val paymentMethods: StateFlow<List<PaymentMethod>> = isAdmin
        .flatMapLatest { admin -> userRepo.observePaymentMethods(includeDisabled = admin) }
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val transactions: StateFlow<List<WalletTransaction>> = userRepo.observeTransactions(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val activeAds: StateFlow<List<AdCampaign>> = marketRepo.observeActiveAds()
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val myAds: StateFlow<List<AdCampaign>> = marketRepo.observeMyAds(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val activeJobs: StateFlow<List<MicroJob>> = marketRepo.observeActiveJobs()
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val myJobs: StateFlow<List<MicroJob>> = marketRepo.observeMyJobs(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val mySubmissions: StateFlow<List<JobSubmission>> = marketRepo.observeMySubmissions(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val ownerSubmissions: StateFlow<List<JobSubmission>> = marketRepo.observeOwnerSubmissions(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val myTopUps: StateFlow<List<TopUpRequest>> = financeRepo.observeMyTopUps(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val myWithdraws: StateFlow<List<WithdrawRequest>> = financeRepo.observeMyWithdraws(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    // --- Admin Streams (subscribed ONLY when isAdmin is true) ---
    val allUsers: StateFlow<List<UserProfile>> = isAdmin
        .flatMapLatest { admin -> if (admin) userRepo.observeAllUsers() else flowOf(emptyList()) }
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val allAds: StateFlow<List<AdCampaign>> = isAdmin
        .flatMapLatest { admin -> if (admin) marketRepo.observeAllAds() else flowOf(emptyList()) }
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val allJobs: StateFlow<List<MicroJob>> = isAdmin
        .flatMapLatest { admin -> if (admin) marketRepo.observeAllJobs() else flowOf(emptyList()) }
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val allSubmissions: StateFlow<List<JobSubmission>> = isAdmin
        .flatMapLatest { admin -> if (admin) marketRepo.observeAllSubmissions() else flowOf(emptyList()) }
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val allTopUps: StateFlow<List<TopUpRequest>> = isAdmin
        .flatMapLatest { admin -> if (admin) financeRepo.observeAllTopUps() else flowOf(emptyList()) }
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    val allWithdraws: StateFlow<List<WithdrawRequest>> = isAdmin
        .flatMapLatest { admin -> if (admin) financeRepo.observeAllWithdraws() else flowOf(emptyList()) }
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT), emptyList())

    init {
        viewModelScope.launch {
            userRepo.ensureUserProfile(
                displayName = currentUserName,
                email = currentUserEmail,
                photoUrl = currentUserPhoto
            ).onFailure { err ->
                _messages.tryEmit(userFriendlyFirestoreError(err, "প্রোফাইল তৈরি করা যায়নি।"))
            }
        }
    }

    // --- Ad Watch Flow ---
    fun startNetworkAd(networkLabel: String, title: String, url: String, rewardCoins: Long) {
        val cfg = appConfig.value
        val watched = userProfile.value?.effectiveAdsToday() ?: 0L
        if (watched >= cfg.dailyAdLimit) {
            _messages.tryEmit("আজকের দৈনিক অ্যাড দেখার সীমা শেষ হয়েছে (${cfg.dailyAdLimit} টি)।")
            return
        }
        if (url.isBlank() || !url.startsWith("https://")) {
            _messages.tryEmit("$networkLabel অ্যাড লিংক এখনো এডমিন সেটআপ করেননি। অ্যাডমিন প্যানেল থেকে https:// লিংক যোগ করুন।")
            return
        }
        _activeAdWatch.value = AdWatchRequest(
            title = title,
            networkLabel = networkLabel,
            url = url,
            rewardCoins = rewardCoins,
            durationSeconds = cfg.adDurationSeconds,
            campaign = null
        )
    }

    fun startUserAd(campaign: AdCampaign) {
        if (campaign.ownerId == currentUserId) {
            _messages.tryEmit("নিজের অ্যাড দেখে কয়েন নেওয়া যাবে না।")
            return
        }
        if (campaign.completedViews >= campaign.totalViews || campaign.status != "ACTIVE") {
            _messages.tryEmit("এই অ্যাডটির ভিউ সীমা সম্পন্ন হয়েছে।")
            return
        }
        _activeAdWatch.value = AdWatchRequest(
            title = campaign.title,
            networkLabel = "User Ad",
            url = campaign.targetUrl,
            rewardCoins = campaign.rewardCoins,
            durationSeconds = campaign.durationSeconds,
            campaign = campaign
        )
    }

    fun dismissAdWatch() {
        _activeAdWatch.value = null
    }

    fun claimActiveAdReward() {
        val req = _activeAdWatch.value ?: return
        _activeAdWatch.value = null
        viewModelScope.launch {
            _isBusy.value = true
            val result = if (req.campaign != null) {
                marketRepo.completeUserAdView(req.campaign)
            } else {
                userRepo.claimAdReward(
                    title = "${req.networkLabel}: ${req.title}",
                    rewardCoins = req.rewardCoins,
                    txType = "AD_REWARD",
                    dailyLimit = appConfig.value.dailyAdLimit
                )
            }
            _isBusy.value = false
            result.onSuccess {
                _messages.tryEmit("অভিনন্দন! +${req.rewardCoins} কয়েন যোগ হয়েছে।")
            }.onFailure { err ->
                _messages.tryEmit(userFriendlyFirestoreError(err))
            }
        }
    }

    // --- Wallet, Exchange, Top-Up, Withdraw ---
    fun exchangeCoins(coinsToSpend: Long) {
        val cfg = appConfig.value
        runAction(
            action = { userRepo.exchangeCoinsToCash(coinsToSpend, cfg.coinsPerUnit, cfg.currencySymbol) },
            onSuccess = { gained ->
                "সফল! $coinsToSpend কয়েন ভাঙিয়ে ${formatMoney(gained, cfg.currencySymbol)} ব্যালেন্সে যোগ হয়েছে।"
            }
        )
    }

    fun submitTopUp(method: PaymentMethod, senderAccount: String, txId: String, amount: Double) {
        val cfg = appConfig.value
        val name = userProfile.value?.displayName ?: currentUserName
        runAction(
            action = { financeRepo.createTopUpRequest(name, method, senderAccount, txId, amount, cfg.minTopUpAmount, cfg.currencySymbol) },
            onSuccess = { "টপ-আপ অনুরোধ পাঠানো হয়েছে! এডমিন অনুমোদন করলে ব্যালেন্স যোগ হবে।" }
        )
    }

    fun submitWithdraw(method: PaymentMethod, accountNumber: String, grossAmount: Double) {
        val cfg = appConfig.value
        val name = userProfile.value?.displayName ?: currentUserName
        runAction(
            action = { financeRepo.createWithdrawRequest(name, method, accountNumber, grossAmount, cfg) },
            onSuccess = { "উইথড্র অনুরোধ পাঠানো হয়েছে (কমিশন ${cfg.withdrawCommissionPercent}%)।" }
        )
    }

    // --- Ads & Jobs Marketplace ---
    fun createAdCampaign(
        title: String,
        description: String,
        targetUrl: String,
        rewardCoins: Long,
        durationSeconds: Long,
        totalViews: Long
    ) {
        val cfg = appConfig.value
        val name = userProfile.value?.displayName ?: currentUserName
        runAction(
            action = {
                marketRepo.createAdCampaign(
                    ownerName = name,
                    title = title,
                    description = description,
                    targetUrl = targetUrl,
                    rewardCoins = rewardCoins,
                    durationSeconds = durationSeconds,
                    totalViews = totalViews,
                    costPerView = cfg.costPerAdView,
                    currencySymbol = cfg.currencySymbol
                )
            },
            onSuccess = { "আপনার অ্যাড ক্যাম্পেইন লাইভ হয়েছে!" }
        )
    }

    fun toggleAdStatus(campaign: AdCampaign, newStatus: String) {
        runAction(
            action = { marketRepo.updateAdStatus(campaign.id, newStatus) },
            onSuccess = { "অ্যাড স্ট্যাটাস আপডেট হয়েছে: $newStatus" }
        )
    }

    fun deleteAd(campaignId: String) {
        runAction(
            action = { marketRepo.deleteAdCampaign(campaignId) },
            onSuccess = { "অ্যাড ডিলিট করা হয়েছে।" }
        )
    }

    fun createMicroJob(
        title: String,
        instructions: String,
        proofHint: String,
        targetUrl: String,
        rewardCoins: Long,
        totalSlots: Long
    ) {
        val cfg = appConfig.value
        val name = userProfile.value?.displayName ?: currentUserName
        runAction(
            action = {
                marketRepo.createMicroJob(
                    ownerName = name,
                    title = title,
                    instructions = instructions,
                    proofHint = proofHint,
                    targetUrl = targetUrl,
                    rewardCoins = rewardCoins,
                    totalSlots = totalSlots,
                    coinsPerUnit = cfg.coinsPerUnit,
                    platformFeePercent = cfg.jobPlatformFeePercent,
                    currencySymbol = cfg.currencySymbol
                )
            },
            onSuccess = { "আপনার জব সফলভাবে পোস্ট হয়েছে!" }
        )
    }

    fun toggleJobStatus(job: MicroJob, newStatus: String) {
        runAction(
            action = { marketRepo.updateJobStatus(job.id, newStatus) },
            onSuccess = { "জব স্ট্যাটাস আপডেট হয়েছে: $newStatus" }
        )
    }

    fun deleteJob(jobId: String) {
        runAction(
            action = { marketRepo.deleteJob(jobId) },
            onSuccess = { "জব ডিলিট করা হয়েছে।" }
        )
    }

    fun submitJobProof(job: MicroJob, proofText: String) {
        val name = userProfile.value?.displayName ?: currentUserName
        runAction(
            action = { marketRepo.submitJobProof(job, name, proofText) },
            onSuccess = { "কাজের প্রুফ সফলভাবে জমা হয়েছে!" }
        )
    }

    fun reviewSubmission(submission: JobSubmission, approve: Boolean, note: String) {
        val adminFlag = isAdmin.value
        runAction(
            action = { marketRepo.reviewSubmission(submission, approve, note, adminFlag) },
            onSuccess = {
                if (approve && adminFlag) "অনুমোদিত! কর্মীর কয়েন যোগ করা হয়েছে।"
                else if (approve) "প্রুফ অনুমোদিত! এডমিন কয়েন পেআউট নিশ্চিত করবেন।"
                else "প্রুফ বাতিল করা হয়েছে।"
            }
        )
    }

    // --- Admin Controls ---
    fun saveAppConfig(config: AppConfig) {
        runAction(
            action = { financeRepo.saveAppConfig(config) },
            onSuccess = { "অ্যাপ সেটআপ সফলভাবে সংরক্ষিত হয়েছে!" }
        )
    }

    fun savePaymentMethod(method: PaymentMethod) {
        runAction(
            action = { financeRepo.savePaymentMethod(method) },
            onSuccess = { "পেমেন্ট মেথড সংরক্ষিত হয়েছে!" }
        )
    }

    fun deletePaymentMethod(methodId: String) {
        runAction(
            action = { financeRepo.deletePaymentMethod(methodId) },
            onSuccess = { "পেমেন্ট মেথড মুছে ফেলা হয়েছে।" }
        )
    }

    fun reviewTopUp(req: TopUpRequest, approve: Boolean, note: String) {
        val sym = appConfig.value.currencySymbol
        runAction(
            action = { financeRepo.reviewTopUpRequest(req, approve, note, sym) },
            onSuccess = { if (approve) "টপ-আপ অনুমোদিত ও ব্যালেন্স যোগ হয়েছে।" else "টপ-আপ বাতিল করা হয়েছে।" }
        )
    }

    fun reviewWithdraw(req: WithdrawRequest, approve: Boolean, note: String) {
        val sym = appConfig.value.currencySymbol
        runAction(
            action = { financeRepo.reviewWithdrawRequest(req, approve, note, sym) },
            onSuccess = { if (approve) "উইথড্র অনুমোদিত!" else "উইথড্র বাতিল ও ব্যালেন্স রিফান্ড করা হয়েছে।" }
        )
    }

    fun toggleUserBan(user: UserProfile, banned: Boolean) {
        runAction(
            action = { userRepo.adminToggleBan(user.userId, banned) },
            onSuccess = { if (banned) "ইউজার সাসপেন্ড করা হয়েছে।" else "ইউজার আনব্লক করা হয়েছে।" }
        )
    }

    fun adjustUserBalance(user: UserProfile, coinDelta: Long, cashDelta: Double, note: String) {
        runAction(
            action = { userRepo.adminAdjustUserBalance(user.userId, coinDelta, cashDelta, note) },
            onSuccess = { "ইউজারের ব্যালেন্স আপডেট হয়েছে।" }
        )
    }

    fun updateProfileDetails(name: String, phone: String) {
        runAction(
            action = { userRepo.updateProfileDetails(name, phone) },
            onSuccess = { "প্রোফাইল সফলভাবে আপডেট হয়েছে!" }
        )
    }

    fun postMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    private fun <T> runAction(
        action: suspend () -> Result<T>,
        onSuccess: (T) -> String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = action()
            _isBusy.value = false
            result.onSuccess { value ->
                _messages.tryEmit(onSuccess(value))
            }.onFailure { err ->
                _messages.tryEmit(userFriendlyFirestoreError(err))
            }
        }
    }

    private fun <T> Flow<T>.safeCatch(fallback: T): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(fallback)
    }

    companion object {
        private const val STOP_TIMEOUT = 5000L
    }
}

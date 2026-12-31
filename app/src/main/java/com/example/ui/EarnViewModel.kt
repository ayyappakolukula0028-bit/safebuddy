package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.EarnViewRepository
import com.example.data.KycSubmission
import com.example.data.ReferralRecord
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.data.VideoReel
import com.example.data.WalletTransaction
import com.example.data.WatchClaim
import com.example.data.WithdrawalRequest
import com.example.data.friendlyMessage
import com.example.data.previewFallbackReels
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BannerMessage(
    val text: String,
    val isError: Boolean = false
)

class EarnViewModel(
    private val repository: EarnViewRepository
) : ViewModel() {

    val isAdmin: Boolean = repository.isCurrentUserAdmin()

    private val _banner = MutableStateFlow<BannerMessage?>(null)
    val banner: StateFlow<BannerMessage?> = _banner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _likedVideos = MutableStateFlow<Map<String, Boolean>>(emptyMap())
    val likedVideos: StateFlow<Map<String, Boolean>> = _likedVideos.asStateFlow()

    private val _sharedCounts = MutableStateFlow<Map<String, Long>>(emptyMap())
    val sharedCounts: StateFlow<Map<String, Long>> = _sharedCounts.asStateFlow()

    private fun <T> Flow<T>.safeState(initial: T): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            emit(initial)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), initial)

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile()
        .safeState(null)

    val appConfig: StateFlow<AppConfig> = repository.observeAppConfig()
        .safeState(AppConfig())

    val videos: StateFlow<List<VideoReel>> = repository.observeVideos()
        .safeState(emptyList())

    val myWatchClaims: StateFlow<List<WatchClaim>> = repository.observeMyWatchClaims()
        .safeState(emptyList())

    val myFollows: StateFlow<Set<String>> = repository.observeMyFollows()
        .safeState(emptySet())

    val myReferrals: StateFlow<List<ReferralRecord>> = repository.observeMyReferrals()
        .safeState(emptyList())

    val mySubmittedReferral: StateFlow<ReferralRecord?> = repository.observeMySubmittedReferral()
        .safeState(null)

    val myKyc: StateFlow<KycSubmission?> = repository.observeMyKyc()
        .safeState(null)

    val myWithdrawals: StateFlow<List<WithdrawalRequest>> = repository.observeMyWithdrawals()
        .safeState(emptyList())

    val myTransactions: StateFlow<List<WalletTransaction>> = repository.observeMyTransactions()
        .safeState(emptyList())

    val myNotifications: StateFlow<List<AppNotification>> = repository.observeMyNotifications()
        .safeState(emptyList())

    val myTickets: StateFlow<List<SupportTicket>> = repository.observeMyTickets()
        .safeState(emptyList())

    // Admin streams (active only when verified Admin)
    val adminUsers: StateFlow<List<UserProfile>> =
        if (isAdmin) repository.observeAdminUsers().safeState(emptyList())
        else MutableStateFlow<List<UserProfile>>(emptyList()).asStateFlow()

    val adminWatchClaims: StateFlow<List<WatchClaim>> =
        if (isAdmin) repository.observeAdminWatchClaims().safeState(emptyList())
        else MutableStateFlow<List<WatchClaim>>(emptyList()).asStateFlow()

    val adminReferrals: StateFlow<List<ReferralRecord>> =
        if (isAdmin) repository.observeAdminReferrals().safeState(emptyList())
        else MutableStateFlow<List<ReferralRecord>>(emptyList()).asStateFlow()

    val adminKyc: StateFlow<List<KycSubmission>> =
        if (isAdmin) repository.observeAdminKyc().safeState(emptyList())
        else MutableStateFlow<List<KycSubmission>>(emptyList()).asStateFlow()

    val adminWithdrawals: StateFlow<List<WithdrawalRequest>> =
        if (isAdmin) repository.observeAdminWithdrawals().safeState(emptyList())
        else MutableStateFlow<List<WithdrawalRequest>>(emptyList()).asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfileAndBootstrap()
                .onFailure { showError(it.friendlyMessage("Unable to initialize your account profile.")) }
        }
        viewModelScope.launch {
            videos
                .map { list ->
                    val effective = list.ifEmpty { previewFallbackReels }
                    effective.filterNot { it.isPreviewPlaceholder }.map { it.id }
                }
                .distinctUntilChanged()
                .collectLatest { liveIds ->
                    if (liveIds.isNotEmpty()) {
                        repository.observeMyLikes(liveIds)
                            .catch { err ->
                                if (err is CancellationException) throw err
                            }
                            .collect { likesMap -> _likedVideos.value = likesMap }
                    }
                }
        }
    }

    fun showInfo(text: String) {
        _banner.value = BannerMessage(text, isError = false)
    }

    fun showError(text: String) {
        _banner.value = BannerMessage(text, isError = true)
    }

    fun clearBanner() {
        _banner.value = null
    }

    private fun runMutation(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _isBusy.value = true
            block()
                .onSuccess { if (successMessage.isNotBlank()) showInfo(successMessage) }
                .onFailure { showError(it.friendlyMessage()) }
            _isBusy.value = false
        }
    }

    fun toggleLike(reel: VideoReel) {
        val currentlyLiked = _likedVideos.value[reel.id] == true
        _likedVideos.value = _likedVideos.value.toMutableMap().apply { put(reel.id, !currentlyLiked) }
        if (reel.isPreviewPlaceholder) return
        viewModelScope.launch {
            repository.toggleLike(reel.id, currentlyLiked)
                .onFailure {
                    _likedVideos.value = _likedVideos.value.toMutableMap().apply { put(reel.id, currentlyLiked) }
                    showError(it.friendlyMessage("Could not update like."))
                }
        }
    }

    fun recordShare(reelId: String) {
        _sharedCounts.value = _sharedCounts.value.toMutableMap().apply {
            put(reelId, (get(reelId) ?: 0L) + 1L)
        }
    }

    fun toggleFollow(reel: VideoReel) {
        val following = myFollows.value.contains(reel.creatorHandle)
        runMutation(if (following) "Unfollowed @${reel.creatorHandle}" else "Following @${reel.creatorHandle}") {
            repository.toggleFollow(reel.creatorHandle, reel.creatorName, following)
        }
    }

    fun submitWatchClaim(reel: VideoReel, watchedPercent: Double, elapsedSeconds: Double) {
        runMutation("Claim submitted for server verification (+₹${reel.rewardAmount.toInt()} pending)") {
            repository.submitWatchClaim(
                video = reel,
                watchedPercent = watchedPercent,
                elapsedSeconds = elapsedSeconds,
                configuredReward = appConfig.value.videoRewardAmount
            )
        }
    }

    fun updateProfile(displayName: String, phone: String, bio: String, upiId: String) {
        runMutation("Profile saved securely") {
            repository.updateProfile(displayName, phone, bio, upiId)
        }
    }

    fun submitReferralCode(code: String) {
        val profile = userProfile.value ?: return
        runMutation("Referral submitted! Verification unlocks ₹${appConfig.value.referralBonusAmount.toInt()} bonus.") {
            repository.submitReferralCode(
                code = code,
                myOwnCode = profile.referralCode,
                myName = profile.displayName,
                bonusAmount = appConfig.value.referralBonusAmount
            )
        }
    }

    fun submitKyc(legalName: String, docType: String, rawIdLast4: String, panLast4: String, uriRef: String) {
        runMutation("KYC submitted for verification") {
            repository.submitKyc(legalName, docType, rawIdLast4, panLast4, uriRef)
        }
    }

    fun requestWithdrawal(
        method: String,
        destination: String,
        accountHolder: String,
        amount: Double,
        onSuccess: () -> Unit = {}
    ) {
        val profile = userProfile.value ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.requestWithdrawal(
                method = method,
                rawDestination = destination,
                accountHolderName = accountHolder,
                grossAmount = amount,
                availableBalance = profile.availableBalance,
                kycStatus = profile.kycStatus,
                minWithdrawal = appConfig.value.minWithdrawalAmount
            ).onSuccess {
                showInfo("Demo withdrawal request submitted (awaiting review & provider confirmation).")
                onSuccess()
            }.onFailure {
                showError(it.friendlyMessage())
            }
            _isBusy.value = false
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            repository.markNotificationRead(notificationId)
        }
    }

    fun submitSupportTicket(subject: String, message: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.submitSupportTicket(subject, message)
                .onSuccess {
                    showInfo("Support ticket submitted. Our team will respond shortly.")
                    onSuccess()
                }
                .onFailure { showError(it.friendlyMessage()) }
            _isBusy.value = false
        }
    }

    // --- ADMIN ACTIONS ---

    fun adminPublishVideo(
        title: String,
        description: String,
        creatorName: String,
        creatorHandle: String,
        category: String,
        assetKey: String,
        durationSeconds: Long,
        rewardAmount: Double,
        videoUrl: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminPublishVideo(
                title, description, creatorName, creatorHandle,
                category, assetKey, durationSeconds, rewardAmount, videoUrl
            ).onSuccess {
                showInfo("New Reel published to live feed!")
                onSuccess()
            }.onFailure {
                showError(it.friendlyMessage())
            }
            _isBusy.value = false
        }
    }

    fun adminUpdateConfig(config: AppConfig) {
        runMutation("Reward configuration updated") {
            repository.adminUpdateConfig(config)
        }
    }

    fun adminReviewWatchClaim(claim: WatchClaim, approve: Boolean, note: String) {
        runMutation(if (approve) "Claim verified & wallet credited!" else "Claim flagged as suspicious") {
            repository.adminReviewWatchClaim(claim, approve, note)
        }
    }

    fun adminReviewReferral(record: ReferralRecord, approve: Boolean, note: String) {
        runMutation(if (approve) "Referral verified & ₹${record.bonusAmount.toInt()} credited!" else "Referral flagged") {
            repository.adminReviewReferral(record, approve, note)
        }
    }

    fun adminReviewKyc(kyc: KycSubmission, approve: Boolean, note: String) {
        runMutation(if (approve) "KYC approved!" else "KYC rejected") {
            repository.adminReviewKyc(kyc, approve, note)
        }
    }

    fun adminReviewWithdrawal(wd: WithdrawalRequest, simulateApprove: Boolean, note: String) {
        runMutation(if (simulateApprove) "Demo payout simulated (no real money moved)" else "Withdrawal rejected") {
            repository.adminReviewWithdrawal(wd, simulateApprove, note)
        }
    }

    fun adminToggleUserBlock(userId: String, blocked: Boolean) {
        runMutation(if (blocked) "User account blocked" else "User account restored") {
            repository.adminToggleUserBlock(userId, blocked)
        }
    }
}

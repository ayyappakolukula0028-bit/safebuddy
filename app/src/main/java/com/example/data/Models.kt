package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class AppConfig(
    @DocumentId val id: String = "",
    val videoRewardAmount: Double = 10.0,
    val referralBonusAmount: Double = 50.0,
    val withdrawalFeePercent: Double = 10.0,
    val minWithdrawalAmount: Double = 100.0,
    val dailyVideoCap: Long = 10L,
    val availableRewardPool: Double = 25000.0,
    val totalPoolDisbursed: Double = 0.0,
    val demoModeEnabled: Boolean = true,
    val payoutProviderName: String = "Demo Payout Simulator (No Live Transfers)",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val bio: String = "",
    val upiId: String = "",
    val photoUrl: String = "",
    val referralCode: String = "",
    val availableBalance: Double = 0.0,
    val pendingBalance: Double = 0.0,
    val totalEarnings: Double = 0.0,
    val referralBonus: Double = 0.0,
    val videosWatched: Long = 0L,
    val kycStatus: String = "NOT_SUBMITTED",
    val role: String = "USER",
    val blocked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VideoReel(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val creatorName: String = "",
    val creatorHandle: String = "",
    val category: String = "Tech",
    val assetKey: String = "reel_tech",
    val videoUrl: String = "",
    val durationSeconds: Long = 15L,
    val rewardAmount: Double = 10.0,
    val baseLikes: Long = 0L,
    val baseShares: Long = 0L,
    val active: Boolean = true,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isPreviewPlaceholder: Boolean
        get() = id.startsWith("preview_")
}

@Keep
@IgnoreExtraProperties
data class FollowRelation(
    @DocumentId val id: String = "",
    val followerId: String = "",
    val creatorHandle: String = "",
    val creatorName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WatchClaim(
    @DocumentId val id: String = "",
    val userId: String = "",
    val videoId: String = "",
    val videoTitle: String = "",
    val watchedPercent: Double = 0.0,
    val elapsedSeconds: Double = 0.0,
    val requiredSeconds: Double = 15.0,
    val rewardAmount: Double = 10.0,
    val status: String = "PENDING_VERIFICATION",
    val deviceFingerprint: String = "",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referredUserId: String = "",
    val referredName: String = "",
    val referrerCode: String = "",
    val referrerUid: String = "",
    val bonusAmount: Double = 50.0,
    val status: String = "PENDING_REVIEW",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class KycSubmission(
    @DocumentId val id: String = "",
    val userId: String = "",
    val legalName: String = "",
    val documentType: String = "PAN",
    val maskedIdLast4: String = "",
    val panLast4: String = "",
    val documentUriRef: String = "",
    val status: String = "PENDING_VERIFICATION",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val method: String = "UPI",
    val maskedDestination: String = "",
    val accountHolderName: String = "",
    val grossAmount: Double = 0.0,
    val feePercent: Double = 10.0,
    val feeAmount: Double = 0.0,
    val netAmount: Double = 0.0,
    val status: String = "PENDING_REVIEW",
    val providerStatus: String = "AWAITING_PROVIDER_CONFIRMATION",
    val payoutMode: String = "SIMULATED_DEMO",
    val reviewNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WalletTransaction(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "VIDEO_REWARD",
    val title: String = "",
    val subtitle: String = "",
    val amount: Double = 0.0,
    val creditFlag: Boolean = true,
    val referenceId: String = "",
    val status: String = "VERIFIED",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "SYSTEM",
    val readFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class AppTab(val route: String, val label: String) {
    HOME("home", "Home"),
    VIDEOS("videos", "Videos"),
    REWARDS("rewards", "Rewards"),
    REFER("refer", "Refer"),
    WALLET("wallet", "Wallet"),
    PROFILE("profile", "Profile")
}

@DrawableRes
fun reelDrawableForKey(assetKey: String): Int = when (assetKey) {
    "reel_tech" -> R.drawable.img_reel_tech_1798687086023
    "reel_finance" -> R.drawable.img_reel_finance_1798687088040
    "reel_travel" -> R.drawable.img_reel_travel_1798687086432
    "reel_fitness" -> R.drawable.img_reel_fitness_1798687087029
    else -> R.drawable.img_reel_tech_1798687086023
}

fun formatInr(amount: Double, showDecimals: Boolean = false): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.minimumFractionDigits = if (showDecimals) 2 else 0
    formatter.maximumFractionDigits = if (showDecimals) 2 else 0
    return formatter.format(amount)
}

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    return SimpleDateFormat("dd MMM, hh:mm a", Locale("en", "IN")).format(ts.toDate())
}

fun maskDestination(method: String, raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return "****"
    return if (method == "UPI" || trimmed.contains("@")) {
        val parts = trimmed.split("@")
        val handle = parts.firstOrNull().orEmpty()
        val domain = parts.getOrNull(1).orEmpty()
        val visible = handle.take(2)
        if (domain.isNotEmpty()) "$visible***@$domain" else "****${trimmed.takeLast(4)}"
    } else {
        "XXXX-${trimmed.takeLast(4)}"
    }
}

val ADMIN_BOOTSTRAP_EMAIL = "ayyappaswamy0028@gmail.com"

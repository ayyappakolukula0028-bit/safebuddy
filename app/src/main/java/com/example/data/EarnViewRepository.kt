package com.example.data

import android.content.Context
import android.os.Build
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToLong

class EarnViewRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google before continuing.")

    fun isCurrentUserAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true) && user.isEmailVerified
    }

    private fun buildDeviceFingerprint(uid: String): String {
        val raw = "${Build.MANUFACTURER}|${Build.MODEL}|${Build.BRAND}|$uid"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return "ev_" + digest.take(8).joinToString("") { "%02x".format(it) }
    }

    private fun generateReferralCode(displayName: String, uid: String): String {
        val cleanPrefix = displayName.uppercase(Locale.US).filter { it in 'A'..'Z' }.take(4).ifEmpty { "EARN" }
        val suffix = uid.uppercase(Locale.US).filter { it.isLetterOrDigit() }.takeLast(4).ifEmpty { "2026" }
        return "$cleanPrefix$suffix"
    }

    suspend fun ensureUserProfileAndBootstrap(): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
            val uid = user.uid
            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val snapshot = userRef.get().await()
            if (!snapshot.exists()) {
                val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "Creator")
                    .trim().take(80).ifEmpty { "Creator" }
                val safeEmail = (user.email ?: "user@example.com").trim().take(150)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to (user.photoUrl?.toString()?.take(500)),
                    "referralCode" to generateReferralCode(safeName, uid),
                    "availableBalance" to 0.0,
                    "pendingBalance" to 0.0,
                    "totalEarnings" to 0.0,
                    "referralBonus" to 0.0,
                    "videosWatched" to 0L,
                    "kycStatus" to "NOT_SUBMITTED",
                    "role" to "USER",
                    "blocked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()
            }

            if (isCurrentUserAdmin()) {
                ensureAdminBootstrapData(uid)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun ensureAdminBootstrapData(adminUid: String) {
        val configRef = db.collection("appConfig").document("rewards")
        val (configExists, videosEmpty) = coroutineScope {
            val configDeferred = async { configRef.get().await().exists() }
            val videosDeferred = async { db.collection("videos").limit(1).get().await().isEmpty }
            configDeferred.await() to videosDeferred.await()
        }
        if (!configExists) {
            configRef.set(
                mapOf(
                    "videoRewardAmount" to 10.0,
                    "referralBonusAmount" to 50.0,
                    "withdrawalFeePercent" to 10.0,
                    "minWithdrawalAmount" to 100.0,
                    "dailyVideoCap" to 10L,
                    "availableRewardPool" to 25000.0,
                    "totalPoolDisbursed" to 0.0,
                    "demoModeEnabled" to true,
                    "payoutProviderName" to "Demo Payout Simulator (No Live Transfers)",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        if (videosEmpty) {
            val batch = db.batch()
            val seeds = listOf(
                VideoReel(
                    id = "reel_tech_01",
                    title = "5 Smartphone Camera Tricks for Crisp Reels",
                    description = "Turn any budget phone into a cinema rig with lighting, 60fps lock, and framing hacks.",
                    creatorName = "Arjun Rao",
                    creatorHandle = "arjun_tech",
                    category = "Tech",
                    assetKey = "reel_tech",
                    durationSeconds = 15L,
                    rewardAmount = 10.0,
                    baseLikes = 1842L,
                    baseShares = 420L
                ),
                VideoReel(
                    id = "reel_finance_01",
                    title = "Smart UPI & Savings Rule: 50-30-20 Explained",
                    description = "Master monthly budgeting, emergency funds, and avoiding common digital payment traps.",
                    creatorName = "Priya Nair",
                    creatorHandle = "priya_finance",
                    category = "Finance",
                    assetKey = "reel_finance",
                    durationSeconds = 18L,
                    rewardAmount = 10.0,
                    baseLikes = 3190L,
                    baseShares = 865L
                ),
                VideoReel(
                    id = "reel_travel_01",
                    title = "Hidden Coastal Drives in South India",
                    description = "Golden-hour drone views along winding turquoise cliffs — budget weekend route included.",
                    creatorName = "Rohan Kulkarni",
                    creatorHandle = "rohan_travels",
                    category = "Travel",
                    assetKey = "reel_travel",
                    durationSeconds = 16L,
                    rewardAmount = 10.0,
                    baseLikes = 2740L,
                    baseShares = 610L
                ),
                VideoReel(
                    id = "reel_fitness_01",
                    title = "10-Minute Morning Sprint & Mobility Flow",
                    description = "Quick indoor energy boost designed for busy creators and students before work.",
                    creatorName = "Meera Iyer",
                    creatorHandle = "meera_fit",
                    category = "Fitness",
                    assetKey = "reel_fitness",
                    durationSeconds = 14L,
                    rewardAmount = 10.0,
                    baseLikes = 1530L,
                    baseShares = 290L
                )
            )
            seeds.forEach { reel ->
                batch.set(
                    db.collection("videos").document(reel.id),
                    mapOf(
                        "title" to reel.title,
                        "description" to reel.description,
                        "creatorName" to reel.creatorName,
                        "creatorHandle" to reel.creatorHandle,
                        "category" to reel.category,
                        "assetKey" to reel.assetKey,
                        "durationSeconds" to reel.durationSeconds,
                        "rewardAmount" to reel.rewardAmount,
                        "baseLikes" to reel.baseLikes,
                        "baseShares" to reel.baseShares,
                        "active" to true,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }

    // --- OBSERVATION FLOWS ---

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, uid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val toLog = fsError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, estimate) }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    fun observeAppConfig(): Flow<AppConfig> = flow {
        val uid = requireUserId()
        val path = "appConfig/rewards"
        emitAll(
            db.collection("appConfig").document("rewards")
                .snapshots()
                .map { it.toObject(AppConfig::class.java, estimate) ?: AppConfig() }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    fun observeVideos(): Flow<List<VideoReel>> = flow {
        val uid = requireUserId()
        val path = "videos"
        emitAll(
            db.collection("videos")
                .snapshots()
                .map { snap ->
                    snap.toObjects(VideoReel::class.java, estimate)
                        .filter { it.active }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyWatchClaims(): Flow<List<WatchClaim>> = flow {
        val uid = requireUserId()
        val path = "watchClaims"
        emitAll(
            db.collection("watchClaims")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WatchClaim::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyFollows(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "follows"
        emitAll(
            db.collection("follows")
                .whereEqualTo("followerId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FollowRelation::class.java, estimate)
                        .map { it.creatorHandle }
                        .toSet()
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyLikes(videoIds: List<String>): Flow<Map<String, Boolean>> = flow {
        val uid = requireUserId()
        val liveIds = videoIds.filterNot { it.startsWith("preview_") }
        if (liveIds.isEmpty()) {
            emit(emptyMap())
            return@flow
        }
        val result = coroutineScope {
            liveIds.map { vid ->
                async {
                    val liked = try {
                        db.collection("videos").document(vid).collection("likes").document(uid)
                            .get().await().exists()
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        false
                    }
                    vid to liked
                }
            }.awaitAll().toMap()
        }
        emit(result)
    }

    fun observeMyReferrals(): Flow<List<ReferralRecord>> = flow {
        val uid = requireUserId()
        val path = "referrals"
        emitAll(
            db.collection("referrals")
                .whereEqualTo("referrerUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMySubmittedReferral(): Flow<ReferralRecord?> = flow {
        val uid = requireUserId()
        val path = "referrals/$uid"
        emitAll(
            db.collection("referrals").document(uid)
                .snapshots()
                .map { it.toObject(ReferralRecord::class.java, estimate) }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    fun observeMyKyc(): Flow<KycSubmission?> = flow {
        val uid = requireUserId()
        val path = "kycSubmissions/$uid"
        emitAll(
            db.collection("kycSubmissions").document(uid)
                .snapshots()
                .map { it.toObject(KycSubmission::class.java, estimate) }
                .logAndRethrow(OperationType.GET, path, uid)
        )
    }

    fun observeMyWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        val path = "withdrawals"
        emitAll(
            db.collection("withdrawals")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyTransactions(): Flow<List<WalletTransaction>> = flow {
        val uid = requireUserId()
        val path = "transactions"
        emitAll(
            db.collection("transactions")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(WalletTransaction::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyNotifications(): Flow<List<AppNotification>> = flow {
        val uid = requireUserId()
        val path = "notifications"
        emitAll(
            db.collection("notifications")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AppNotification::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    fun observeMyTickets(): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        val path = "supportTickets"
        emitAll(
            db.collection("supportTickets")
                .whereEqualTo("userId", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, uid)
        )
    }

    // --- ADMIN OBSERVATION FLOWS ---

    fun observeAdminUsers(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(UserProfile::class.java, estimate) }
                .logAndRethrow(OperationType.LIST, "users", uid)
        )
    }

    fun observeAdminWatchClaims(): Flow<List<WatchClaim>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("watchClaims").snapshots()
                .map { snap ->
                    snap.toObjects(WatchClaim::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "watchClaims", uid)
        )
    }

    fun observeAdminReferrals(): Flow<List<ReferralRecord>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("referrals").snapshots()
                .map { snap ->
                    snap.toObjects(ReferralRecord::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "referrals", uid)
        )
    }

    fun observeAdminKyc(): Flow<List<KycSubmission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("kycSubmissions").snapshots()
                .map { snap ->
                    snap.toObjects(KycSubmission::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "kycSubmissions", uid)
        )
    }

    fun observeAdminWithdrawals(): Flow<List<WithdrawalRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("withdrawals").snapshots()
                .map { snap ->
                    snap.toObjects(WithdrawalRequest::class.java, estimate)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, "withdrawals", uid)
        )
    }

    // --- USER MUTATIONS ---

    suspend fun updateProfile(displayName: String, phone: String, bio: String, upiId: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim()
            require(cleanName.length in 1..80) { "Display name must be 1–80 characters." }
            val docRef = db.collection("users").document(uid)
            path = docRef.path
            docRef.update(
                mapOf(
                    "displayName" to cleanName,
                    "phone" to phone.trim().take(20),
                    "bio" to bio.trim().take(200),
                    "upiId" to upiId.trim().take(80),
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

    suspend fun toggleLike(videoId: String, currentlyLiked: Boolean): Result<Unit> {
        var path = "videos/$videoId/likes"
        return try {
            val uid = requireUserId()
            val ref = db.collection("videos").document(videoId).collection("likes").document(uid)
            path = ref.path
            if (currentlyLiked) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "videoId" to videoId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleFollow(creatorHandle: String, creatorName: String, currentlyFollowing: Boolean): Result<Unit> {
        var path = "follows"
        return try {
            val uid = requireUserId()
            val safeHandle = creatorHandle.trim().replace("@", "").filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            val docId = "${uid}_$safeHandle"
            val ref = db.collection("follows").document(docId)
            path = ref.path
            if (currentlyFollowing) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "followerId" to uid,
                        "creatorHandle" to safeHandle,
                        "creatorName" to creatorName.trim().take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWatchClaim(
        video: VideoReel,
        watchedPercent: Double,
        elapsedSeconds: Double,
        configuredReward: Double
    ): Result<Unit> {
        var path = "watchClaims"
        return try {
            val uid = requireUserId()
            require(!video.isPreviewPlaceholder) { "Preview reels cannot submit real claims. Sign in as Admin to publish live videos." }
            require(watchedPercent >= 95.0) { "Please watch the full video (at least 95%) to submit a claim." }
            require(elapsedSeconds >= video.durationSeconds.toDouble()) {
                "Full duration (${video.durationSeconds}s) required before claiming."
            }
            val claimId = "${uid}_${video.id}"
            val ref = db.collection("watchClaims").document(claimId)
            path = ref.path
            val reward = if (video.rewardAmount > 0) video.rewardAmount else configuredReward
            ref.set(
                mapOf(
                    "userId" to uid,
                    "videoId" to video.id,
                    "videoTitle" to video.title.take(120),
                    "watchedPercent" to watchedPercent.coerceAtMost(100.0),
                    "elapsedSeconds" to elapsedSeconds,
                    "requiredSeconds" to video.durationSeconds.toDouble(),
                    "rewardAmount" to reward,
                    "status" to "PENDING_VERIFICATION",
                    "deviceFingerprint" to buildDeviceFingerprint(uid),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReferralCode(code: String, myOwnCode: String, myName: String, bonusAmount: Double): Result<Unit> {
        var path = "referrals"
        return try {
            val uid = requireUserId()
            val cleanCode = code.trim().uppercase(Locale.US)
            require(cleanCode.length in 4..24) { "Enter a valid referral code (4–24 characters)." }
            require(cleanCode != myOwnCode.uppercase(Locale.US)) { "Self-referral is blocked by fraud protection." }
            val ref = db.collection("referrals").document(uid)
            path = ref.path
            ref.set(
                mapOf(
                    "referredUserId" to uid,
                    "referredName" to myName.trim().take(80).ifEmpty { "EarnView Member" },
                    "referrerCode" to cleanCode,
                    "bonusAmount" to bonusAmount.coerceIn(1.0, 1000.0),
                    "status" to "PENDING_REVIEW",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitKyc(
        legalName: String,
        documentType: String,
        rawIdInput: String,
        panLast4: String,
        documentUriRef: String
    ): Result<Unit> {
        var path = "kycSubmissions"
        return try {
            val uid = requireUserId()
            val cleanName = legalName.trim()
            val digitsOnly = rawIdInput.trim().filter { it.isLetterOrDigit() }
            require(cleanName.length in 2..100) { "Enter your full legal name (2–100 chars)." }
            require(digitsOnly.length >= 4) { "Enter at least the last 4 characters of your ID document." }
            val last4 = digitsOnly.takeLast(4).uppercase(Locale.US)
            val ref = db.collection("kycSubmissions").document(uid)
            path = ref.path
            val existingDoc = ref.get().await()
            if (existingDoc.exists() && existingDoc.getString("status") == "REJECTED") {
                ref.update(
                    mapOf(
                        "legalName" to cleanName,
                        "documentType" to documentType,
                        "maskedIdLast4" to last4,
                        "panLast4" to panLast4.trim().takeLast(4).uppercase(Locale.US),
                        "documentUriRef" to documentUriRef.take(300),
                        "status" to "PENDING_VERIFICATION",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "legalName" to cleanName,
                        "documentType" to documentType,
                        "maskedIdLast4" to last4,
                        "panLast4" to panLast4.trim().takeLast(4).uppercase(Locale.US),
                        "documentUriRef" to documentUriRef.take(300),
                        "status" to "PENDING_VERIFICATION",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ).filterValues { v -> !(v is String && v.isBlank()) }
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun requestWithdrawal(
        method: String,
        rawDestination: String,
        accountHolderName: String,
        grossAmount: Double,
        availableBalance: Double,
        kycStatus: String,
        minWithdrawal: Double
    ): Result<Unit> {
        var path = "withdrawals"
        return try {
            val uid = requireUserId()
            require(kycStatus == "VERIFIED") { "Complete KYC verification before requesting a withdrawal." }
            require(grossAmount >= minWithdrawal) { "Minimum withdrawal is ${formatInr(minWithdrawal)}." }
            require(grossAmount <= availableBalance) { "Insufficient available balance." }
            val cleanHolder = accountHolderName.trim()
            require(cleanHolder.length in 2..100) { "Enter account holder name." }
            val masked = maskDestination(method, rawDestination)
            require(masked.length >= 4) { "Enter a valid UPI ID or account number." }
            val feePercent = 10.0
            val feeAmount = ((grossAmount * feePercent / 100.0) * 100.0).roundToLong() / 100.0
            val netAmount = ((grossAmount - feeAmount) * 100.0).roundToLong() / 100.0
            val docRef = db.collection("withdrawals").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "method" to method,
                    "maskedDestination" to masked,
                    "accountHolderName" to cleanHolder,
                    "grossAmount" to grossAmount,
                    "feePercent" to feePercent,
                    "feeAmount" to feeAmount,
                    "netAmount" to netAmount,
                    "status" to "PENDING_REVIEW",
                    "providerStatus" to "AWAITING_PROVIDER_CONFIRMATION",
                    "payoutMode" to "SIMULATED_DEMO",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        val path = "notifications/$notificationId"
        return try {
            requireUserId()
            db.collection("notifications").document(notificationId)
                .update(
                    mapOf(
                        "readFlag" to true,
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

    suspend fun submitSupportTicket(subject: String, message: String): Result<Unit> {
        var path = "supportTickets"
        return try {
            val uid = requireUserId()
            val email = auth.currentUser?.email ?: "user@example.com"
            require(subject.trim().length in 3..120) { "Subject must be 3–120 characters." }
            require(message.trim().length in 10..1000) { "Message must be at least 10 characters." }
            val docRef = db.collection("supportTickets").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "userEmail" to email,
                    "subject" to subject.trim(),
                    "message" to message.trim(),
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- ADMIN OPERATIONS (PROTECTED BY FIRESTORE isAdmin() RULE) ---

    suspend fun adminPublishVideo(
        title: String,
        description: String,
        creatorName: String,
        creatorHandle: String,
        category: String,
        assetKey: String,
        durationSeconds: Long,
        rewardAmount: Double,
        videoUrl: String
    ): Result<Unit> {
        var path = "videos"
        return try {
            val uid = requireUserId()
            require(title.trim().length in 2..120) { "Title must be 2–120 characters." }
            val docRef = db.collection("videos").document()
            path = docRef.path
            val cleanHandle = creatorHandle.trim().replace("@", "").filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifEmpty { "earnview_creator" }
            val payload = mapOf(
                "title" to title.trim(),
                "description" to description.trim().ifEmpty { "Watch till completion for verified reward." }.take(500),
                "creatorName" to creatorName.trim().ifEmpty { "EarnView Creator" }.take(60),
                "creatorHandle" to cleanHandle.take(40),
                "category" to category.trim().ifEmpty { "Tech" }.take(30),
                "assetKey" to assetKey.ifEmpty { "reel_tech" },
                "videoUrl" to videoUrl.trim().take(500).ifBlank { null },
                "durationSeconds" to durationSeconds.coerceIn(5L, 300L),
                "rewardAmount" to rewardAmount.coerceIn(0.0, 1000.0),
                "baseLikes" to 100L,
                "baseShares" to 25L,
                "active" to true,
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateConfig(config: AppConfig): Result<Unit> {
        val path = "appConfig/rewards"
        return try {
            requireUserId()
            db.collection("appConfig").document("rewards").set(
                mapOf(
                    "videoRewardAmount" to config.videoRewardAmount.coerceIn(0.0, 1000.0),
                    "referralBonusAmount" to config.referralBonusAmount.coerceIn(0.0, 2000.0),
                    "withdrawalFeePercent" to config.withdrawalFeePercent.coerceIn(0.0, 50.0),
                    "minWithdrawalAmount" to config.minWithdrawalAmount.coerceIn(1.0, 50000.0),
                    "dailyVideoCap" to config.dailyVideoCap.coerceIn(1L, 100L),
                    "availableRewardPool" to config.availableRewardPool.coerceAtLeast(0.0),
                    "totalPoolDisbursed" to config.totalPoolDisbursed.coerceAtLeast(0.0),
                    "demoModeEnabled" to config.demoModeEnabled,
                    "payoutProviderName" to config.payoutProviderName.take(80).ifEmpty { "Demo Payout Simulator" },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewWatchClaim(claim: WatchClaim, approve: Boolean, note: String): Result<Unit> {
        val path = "watchClaims/${claim.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val claimRef = db.collection("watchClaims").document(claim.id)
            val newStatus = if (approve) "VERIFIED" else "FRAUD_FLAGGED"
            batch.update(
                claimRef,
                mapOf(
                    "status" to newStatus,
                    "reviewNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (approve) {
                val userRef = db.collection("users").document(claim.userId)
                batch.update(
                    userRef,
                    mapOf(
                        "availableBalance" to FieldValue.increment(claim.rewardAmount),
                        "totalEarnings" to FieldValue.increment(claim.rewardAmount),
                        "videosWatched" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val cfgRef = db.collection("appConfig").document("rewards")
                batch.update(
                    cfgRef,
                    mapOf(
                        "availableRewardPool" to FieldValue.increment(-claim.rewardAmount),
                        "totalPoolDisbursed" to FieldValue.increment(claim.rewardAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                val txRef = db.collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "userId" to claim.userId,
                        "type" to "VIDEO_REWARD",
                        "title" to "Verified Watch Reward",
                        "subtitle" to claim.videoTitle.take(120),
                        "amount" to claim.rewardAmount,
                        "creditFlag" to true,
                        "referenceId" to claim.id,
                        "status" to "VERIFIED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                val notifRef = db.collection("notifications").document()
                batch.set(
                    notifRef,
                    mapOf(
                        "userId" to claim.userId,
                        "title" to "+${formatInr(claim.rewardAmount)} Watch Reward Credited",
                        "body" to "Your completed view of \"${claim.videoTitle}\" passed verification.",
                        "category" to "REWARD",
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewReferral(refRecord: ReferralRecord, approve: Boolean, note: String): Result<Unit> {
        val path = "referrals/${refRecord.id}"
        return try {
            requireUserId()
            val referrerQuery = db.collection("users")
                .whereEqualTo("referralCode", refRecord.referrerCode.uppercase(Locale.US))
                .limit(1)
                .get()
                .await()
            val referrerUid = referrerQuery.documents.firstOrNull()?.id ?: refRecord.referrerUid
            val batch = db.batch()
            val refDoc = db.collection("referrals").document(refRecord.id)
            val updates = mutableMapOf<String, Any>(
                "status" to if (approve) "VERIFIED" else "FLAGGED_FRAUD",
                "reviewNote" to note.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (referrerUid.isNotBlank()) {
                updates["referrerUid"] = referrerUid
            }
            batch.update(refDoc, updates)
            if (approve && referrerUid.isNotBlank() && referrerUid != refRecord.referredUserId) {
                val userRef = db.collection("users").document(referrerUid)
                batch.update(
                    userRef,
                    mapOf(
                        "availableBalance" to FieldValue.increment(refRecord.bonusAmount),
                        "totalEarnings" to FieldValue.increment(refRecord.bonusAmount),
                        "referralBonus" to FieldValue.increment(refRecord.bonusAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("transactions").document(),
                    mapOf(
                        "userId" to referrerUid,
                        "type" to "REFERRAL_BONUS",
                        "title" to "Verified Referral Bonus",
                        "subtitle" to "Invited ${refRecord.referredName}",
                        "amount" to refRecord.bonusAmount,
                        "creditFlag" to true,
                        "referenceId" to refRecord.id,
                        "status" to "VERIFIED",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("notifications").document(),
                    mapOf(
                        "userId" to referrerUid,
                        "title" to "+${formatInr(refRecord.bonusAmount)} Referral Bonus!",
                        "body" to "${refRecord.referredName}'s referral was verified and credited.",
                        "category" to "REFERRAL",
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewKyc(kyc: KycSubmission, approve: Boolean, note: String): Result<Unit> {
        val path = "kycSubmissions/${kyc.id}"
        return try {
            requireUserId()
            val newStatus = if (approve) "VERIFIED" else "REJECTED"
            val batch = db.batch()
            batch.update(
                db.collection("kycSubmissions").document(kyc.id),
                mapOf(
                    "status" to newStatus,
                    "reviewNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(kyc.userId),
                mapOf(
                    "kycStatus" to newStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to kyc.userId,
                    "title" to if (approve) "KYC Verified" else "KYC Needs Attention",
                    "body" to if (approve) "You are now eligible for payout requests." else note.ifBlank { "Please re-submit clear masked details." },
                    "category" to "KYC",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminReviewWithdrawal(wd: WithdrawalRequest, simulateApprove: Boolean, note: String): Result<Unit> {
        val path = "withdrawals/${wd.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            val status = if (simulateApprove) "SIMULATED_PAYOUT_COMPLETED" else "REJECTED"
            val providerStatus = if (simulateApprove) "DEMO_SIMULATED" else "REJECTED_BY_REVIEW"
            batch.update(
                db.collection("withdrawals").document(wd.id),
                mapOf(
                    "status" to status,
                    "providerStatus" to providerStatus,
                    "reviewNote" to note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (simulateApprove) {
                batch.update(
                    db.collection("users").document(wd.userId),
                    mapOf(
                        "availableBalance" to FieldValue.increment(-wd.grossAmount),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("transactions").document(),
                    mapOf(
                        "userId" to wd.userId,
                        "type" to "WITHDRAWAL_REQUEST",
                        "title" to "Simulated Payout (${wd.method})",
                        "subtitle" to "DEMO ONLY · Net ${formatInr(wd.netAmount, true)} to ${wd.maskedDestination}",
                        "amount" to wd.netAmount,
                        "creditFlag" to false,
                        "referenceId" to wd.id,
                        "status" to "SIMULATED_DEMO",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    db.collection("transactions").document(),
                    mapOf(
                        "userId" to wd.userId,
                        "type" to "WITHDRAWAL_FEE",
                        "title" to "10% Withdrawal Fee (Demo)",
                        "subtitle" to "Fee on ${formatInr(wd.grossAmount, true)} withdrawal",
                        "amount" to wd.feeAmount,
                        "creditFlag" to false,
                        "referenceId" to wd.id,
                        "status" to "SIMULATED_DEMO",
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.set(
                db.collection("notifications").document(),
                mapOf(
                    "userId" to wd.userId,
                    "title" to if (simulateApprove) "Demo Payout Simulated" else "Withdrawal Rejected",
                    "body" to if (simulateApprove) {
                        "Simulated ${formatInr(wd.netAmount, true)} payout recorded (Demo Mode — no real transfer sent)."
                    } else {
                        note.ifBlank { "Withdrawal request was declined during review." }
                    },
                    "category" to "WALLET",
                    "readFlag" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleUserBlock(targetUserId: String, blocked: Boolean): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "blocked" to blocked,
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
}

val previewFallbackReels = listOf(
    VideoReel(
        id = "preview_tech_01",
        title = "5 Smartphone Camera Tricks for Crisp Reels",
        description = "Demo Preview · Publish live Reels via Admin Dashboard to unlock server-verified watch claims.",
        creatorName = "Arjun Rao",
        creatorHandle = "arjun_tech",
        category = "Tech",
        assetKey = "reel_tech",
        durationSeconds = 15L,
        rewardAmount = 10.0,
        baseLikes = 1842L,
        baseShares = 420L
    ),
    VideoReel(
        id = "preview_finance_01",
        title = "Smart UPI & Savings Rule: 50-30-20 Explained",
        description = "Demo Preview · Master digital payment safety and smart saving habits.",
        creatorName = "Priya Nair",
        creatorHandle = "priya_finance",
        category = "Finance",
        assetKey = "reel_finance",
        durationSeconds = 18L,
        rewardAmount = 10.0,
        baseLikes = 3190L,
        baseShares = 865L
    ),
    VideoReel(
        id = "preview_travel_01",
        title = "Hidden Coastal Drives in South India",
        description = "Demo Preview · Golden-hour coastal cliffs and weekend route inspiration.",
        creatorName = "Rohan Kulkarni",
        creatorHandle = "rohan_travels",
        category = "Travel",
        assetKey = "reel_travel",
        durationSeconds = 16L,
        rewardAmount = 10.0,
        baseLikes = 2740L,
        baseShares = 610L
    ),
    VideoReel(
        id = "preview_fitness_01",
        title = "10-Minute Morning Sprint & Mobility Flow",
        description = "Demo Preview · Quick indoor energy routine for daily focus.",
        creatorName = "Meera Iyer",
        creatorHandle = "meera_fit",
        category = "Fitness",
        assetKey = "reel_fitness",
        durationSeconds = 14L,
        rewardAmount = 10.0,
        baseLikes = 1530L,
        baseShares = 290L
    )
)

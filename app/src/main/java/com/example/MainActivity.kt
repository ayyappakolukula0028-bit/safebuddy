package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.lifecycle.viewmodel.initializer
import com.example.data.AppTab
import com.example.data.EarnViewRepository
import com.example.data.previewFallbackReels
import com.example.data.signOut
import com.example.ui.EarnViewModel
import com.example.ui.components.BannerToast
import com.example.ui.components.EarnViewBottomBar
import com.example.ui.components.EarnViewNavRail
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DeploymentGuideBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.KycBottomSheet
import com.example.ui.screens.NotificationsBottomSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReferScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SupportBottomSheet
import com.example.ui.screens.VideosReelsScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.theme.EarnViewTheme
import com.example.ui.theme.ObsidianBackground
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            EarnViewTheme {
                EarnViewRoot()
            }
        }
    }
}

@Composable
private fun EarnViewRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var manualAccountSelectionRequired by remember { mutableStateOf(false) }
    var authNotice by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    if (currentUser == null) {
        AuthScreen(
            skipAutoSignIn = manualAccountSelectionRequired,
            statusNotice = authNotice,
            onAuthSuccess = {
                manualAccountSelectionRequired = false
                authNotice = null
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedEarnViewApp(
                currentUserId = uid,
                onRequestManualSignIn = { notice ->
                    manualAccountSelectionRequired = true
                    authNotice = notice
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedEarnViewApp(
    currentUserId: String,
    onRequestManualSignIn: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: EarnViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                EarnViewModel(EarnViewRepository(context.applicationContext))
            }
        }
    )

    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val config by viewModel.appConfig.collectAsStateWithLifecycle()
    val liveVideos by viewModel.videos.collectAsStateWithLifecycle()
    val claims by viewModel.myWatchClaims.collectAsStateWithLifecycle()
    val follows by viewModel.myFollows.collectAsStateWithLifecycle()
    val likedMap by viewModel.likedVideos.collectAsStateWithLifecycle()
    val sharedCounts by viewModel.sharedCounts.collectAsStateWithLifecycle()
    val myReferrals by viewModel.myReferrals.collectAsStateWithLifecycle()
    val mySubmittedReferral by viewModel.mySubmittedReferral.collectAsStateWithLifecycle()
    val myKyc by viewModel.myKyc.collectAsStateWithLifecycle()
    val myWithdrawals by viewModel.myWithdrawals.collectAsStateWithLifecycle()
    val myTransactions by viewModel.myTransactions.collectAsStateWithLifecycle()
    val myNotifications by viewModel.myNotifications.collectAsStateWithLifecycle()
    val myTickets by viewModel.myTickets.collectAsStateWithLifecycle()
    val banner by viewModel.banner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    // Admin streams
    val adminUsers by viewModel.adminUsers.collectAsStateWithLifecycle()
    val adminClaims by viewModel.adminWatchClaims.collectAsStateWithLifecycle()
    val adminReferrals by viewModel.adminReferrals.collectAsStateWithLifecycle()
    val adminKyc by viewModel.adminKyc.collectAsStateWithLifecycle()
    val adminWithdrawals by viewModel.adminWithdrawals.collectAsStateWithLifecycle()

    val effectiveReels = remember(liveVideos) { liveVideos.ifEmpty { previewFallbackReels } }

    var currentTabName by rememberSaveable { mutableStateOf(AppTab.HOME.name) }
    val currentTab = remember(currentTabName) {
        AppTab.entries.firstOrNull { it.name == currentTabName } ?: AppTab.HOME
    }
    var reelStartIndex by rememberSaveable { mutableIntStateOf(0) }
    val setCurrentTab: (AppTab) -> Unit = { currentTabName = it.name }
    var showAdminScreen by remember { mutableStateOf(false) }
    var showKycSheet by remember { mutableStateOf(false) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var showSupportSheet by remember { mutableStateOf(false) }
    var showGuideSheet by remember { mutableStateOf(false) }

    // Auto-dismiss transient banner toast
    LaunchedEffect(banner) {
        if (banner != null) {
            delay(3800L)
            viewModel.clearBanner()
        }
    }

    // Back button returns to Home from secondary tabs
    BackHandler(enabled = !showAdminScreen && currentTab != AppTab.HOME) {
        setCurrentTab(AppTab.HOME)
    }

    if (showAdminScreen && viewModel.isAdmin) {
        AdminDashboardScreen(
            config = config,
            users = adminUsers,
            claims = adminClaims,
            referrals = adminReferrals,
            kycList = adminKyc,
            withdrawals = adminWithdrawals,
            isBusy = isBusy,
            onBack = { showAdminScreen = false },
            onUpdateConfig = viewModel::adminUpdateConfig,
            onReviewClaim = viewModel::adminReviewWatchClaim,
            onReviewReferral = viewModel::adminReviewReferral,
            onReviewKyc = viewModel::adminReviewKyc,
            onReviewWithdrawal = viewModel::adminReviewWithdrawal,
            onPublishVideo = { title, desc, creator, handle, cat, asset, sec, reward, url ->
                viewModel.adminPublishVideo(title, desc, creator, handle, cat, asset, sec, reward, url)
            },
            onToggleBlock = viewModel::adminToggleUserBlock
        )
        return
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = ObsidianBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (!useNavRail) {
                    EarnViewBottomBar(
                        currentTab = currentTab,
                        onSelectTab = setCurrentTab
                    )
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize()) {
                if (useNavRail) {
                    EarnViewNavRail(
                        currentTab = currentTab,
                        onSelectTab = setCurrentTab,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing)
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .then(
                            if (currentTab == AppTab.VIDEOS) Modifier.padding(bottom = innerPadding.calculateBottomPadding())
                            else Modifier
                                .padding(bottom = innerPadding.calculateBottomPadding())
                                .statusBarsPadding()
                        )
                ) {
                    when (currentTab) {
                        AppTab.HOME -> HomeScreen(
                            profile = profile,
                            config = config,
                            reels = effectiveReels,
                            claims = claims,
                            notifications = myNotifications,
                            onNavigateTab = setCurrentTab,
                            onOpenReel = { idx ->
                                reelStartIndex = idx
                                setCurrentTab(AppTab.VIDEOS)
                            },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onOpenSupport = { showSupportSheet = true },
                            onOpenKyc = { showKycSheet = true }
                        )

                        AppTab.VIDEOS -> VideosReelsScreen(
                            reels = effectiveReels,
                            initialReelIndex = reelStartIndex,
                            likedMap = likedMap,
                            sharedCounts = sharedCounts,
                            followedHandles = follows,
                            myClaims = claims,
                            isBusy = isBusy,
                            onToggleLike = viewModel::toggleLike,
                            onRecordShare = viewModel::recordShare,
                            onToggleFollow = viewModel::toggleFollow,
                            onSubmitClaim = viewModel::submitWatchClaim
                        )

                        AppTab.REWARDS -> RewardsScreen(
                            config = config,
                            claims = claims,
                            onNavigateVideos = setCurrentTab
                        )

                        AppTab.REFER -> ReferScreen(
                            profile = profile,
                            config = config,
                            myReferrals = myReferrals,
                            mySubmittedReferral = mySubmittedReferral,
                            isBusy = isBusy,
                            onCopySuccess = { viewModel.showInfo("Referral code copied!") },
                            onSubmitReferralCode = viewModel::submitReferralCode
                        )

                        AppTab.WALLET -> WalletScreen(
                            profile = profile,
                            config = config,
                            claims = claims,
                            withdrawals = myWithdrawals,
                            transactions = myTransactions,
                            isBusy = isBusy,
                            onOpenKyc = { showKycSheet = true },
                            onRequestWithdrawal = viewModel::requestWithdrawal
                        )

                        AppTab.PROFILE -> ProfileScreen(
                            profile = profile,
                            notifications = myNotifications,
                            isAdmin = viewModel.isAdmin,
                            isBusy = isBusy,
                            onSaveProfile = viewModel::updateProfile,
                            onOpenKyc = { showKycSheet = true },
                            onOpenNotifications = { showNotificationsSheet = true },
                            onOpenSupport = { showSupportSheet = true },
                            onOpenAdmin = { showAdminScreen = true },
                            onOpenGuide = { showGuideSheet = true },
                            onSwitchAccount = {
                                onRequestManualSignIn("Choose the Google email account you want to sign in with.")
                                signOut(credentialManager, scope)
                            },
                            onSignOut = {
                                onRequestManualSignIn("You logged out. Select a Google email manually to sign back in.")
                                signOut(credentialManager, scope)
                            }
                        )
                    }
                }
            }
        }

        // Global animated status banner toast
        BannerToast(
            message = banner,
            onDismiss = viewModel::clearBanner,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(top = 4.dp)
        )
    }

    if (showKycSheet) {
        KycBottomSheet(
            existingKyc = myKyc,
            isBusy = isBusy,
            onDismiss = { showKycSheet = false },
            onSubmitKyc = viewModel::submitKyc
        )
    }

    if (showNotificationsSheet) {
        NotificationsBottomSheet(
            notifications = myNotifications,
            onMarkRead = viewModel::markNotificationRead,
            onDismiss = { showNotificationsSheet = false }
        )
    }

    if (showSupportSheet) {
        SupportBottomSheet(
            tickets = myTickets,
            isBusy = isBusy,
            onSubmit = viewModel::submitSupportTicket,
            onDismiss = { showSupportSheet = false }
        )
    }

    if (showGuideSheet) {
        DeploymentGuideBottomSheet(onDismiss = { showGuideSheet = false })
    }
}

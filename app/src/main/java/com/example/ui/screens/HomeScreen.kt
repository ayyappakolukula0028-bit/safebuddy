package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowOutward
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.AppConfig
import com.example.data.AppNotification
import com.example.data.AppTab
import com.example.data.UserProfile
import com.example.data.VideoReel
import com.example.data.WatchClaim
import com.example.data.formatInr
import com.example.data.reelDrawableForKey
import com.example.ui.components.DemoModePill
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusColors
import com.example.ui.components.statusDisplayLabel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CoralRose
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletSpark

@Composable
fun HomeScreen(
    profile: UserProfile?,
    config: AppConfig,
    reels: List<VideoReel>,
    claims: List<WatchClaim>,
    notifications: List<AppNotification>,
    onNavigateTab: (AppTab) -> Unit,
    onOpenReel: (Int) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenKyc: () -> Unit
) {
    val unreadCount = remember(notifications) { notifications.count { !it.readFlag } }
    val pendingRewards = remember(claims) {
        claims.filter { it.status == "PENDING_VERIFICATION" }.sumOf { it.rewardAmount }
    }
    val watchedTodayCount = remember(claims) {
        claims.count { it.status != "REJECTED" && it.status != "FRAUD_FLAGGED" }
    }
    val dailyProgress = remember(watchedTodayCount, config.dailyVideoCap) {
        (watchedTodayCount.toFloat() / config.dailyVideoCap.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    }
    val poolTotal = remember(config.availableRewardPool, config.totalPoolDisbursed) {
        (config.availableRewardPool + config.totalPoolDisbursed).coerceAtLeast(1.0)
    }
    val poolFraction = remember(config.availableRewardPool, poolTotal) {
        (config.availableRewardPool / poolTotal).toFloat().coerceIn(0f, 1f)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Top Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "EarnView AI",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        DemoModePill()
                    }
                    Text(
                        text = "Welcome back, ${profile?.displayName?.substringBefore(" ") ?: "Creator"}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Row {
                    IconButton(
                        onClick = onOpenSupport,
                        modifier = Modifier.testTag("home_support_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Support",
                            tint = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge(containerColor = CoralRose) {
                                        Text("$unreadCount")
                                    }
                                }
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Notifications,
                                contentDescription = "Notifications",
                                tint = TextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Live Wallet Balance Hero Card
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_wallet_hero_card"),
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, CoralRose.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF2B122C),
                                    Color(0xFF131D33),
                                    Color(0xFF0A2E25)
                                )
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Available Wallet Balance",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary
                            )
                            StatusBadge(
                                label = if (config.demoModeEnabled) "SIMULATED DEMO" else "LIVE",
                                color = AmberGold,
                                backgroundColor = AmberGold.copy(alpha = 0.14f)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = formatInr(profile?.availableBalance ?: 0.0, showDecimals = true),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMono),
                            color = EmeraldMint,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Pending Review", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = formatInr(pendingRewards + (profile?.pendingBalance ?: 0.0)),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    color = AmberGold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Total Earned", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = formatInr(profile?.totalEarnings ?: 0.0),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    color = TextPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Refer Bonus", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = formatInr(profile?.referralBonus ?: 0.0),
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                    color = VioletSpark
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GradientActionButton(
                                text = "Watch & Earn ₹${config.videoRewardAmount.toInt()}",
                                leadingIcon = Icons.Rounded.PlayArrow,
                                onClick = { onNavigateTab(AppTab.VIDEOS) },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("home_watch_cta")
                            )
                            GradientActionButton(
                                text = "Wallet",
                                leadingIcon = Icons.Rounded.ArrowOutward,
                                onClick = { onNavigateTab(AppTab.WALLET) },
                                brush = Brush.horizontalGradient(listOf(EmeraldMint.copy(alpha = 0.85f), Color(0xFF00B87C))),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("home_wallet_cta")
                            )
                        }
                    }
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "Refer ₹${config.referralBonusAmount.toInt()}",
                    icon = Icons.Rounded.GroupAdd,
                    color = VioletSpark,
                    onClick = { onNavigateTab(AppTab.REFER) },
                    modifier = Modifier.weight(1f).testTag("home_quick_refer")
                )
                QuickActionTile(
                    title = "Rewards",
                    icon = Icons.Rounded.TrendingUp,
                    color = AmberGold,
                    onClick = { onNavigateTab(AppTab.REWARDS) },
                    modifier = Modifier.weight(1f).testTag("home_quick_rewards")
                )
                QuickActionTile(
                    title = if (profile?.kycStatus == "VERIFIED") "KYC Done" else "Verify KYC",
                    icon = Icons.Rounded.VerifiedUser,
                    color = if (profile?.kycStatus == "VERIFIED") EmeraldMint else SkyInfo,
                    onClick = onOpenKyc,
                    modifier = Modifier.weight(1f).testTag("home_quick_kyc")
                )
                QuickActionTile(
                    title = "Withdraw",
                    icon = Icons.Rounded.AccountBalanceWallet,
                    color = CoralRose,
                    onClick = { onNavigateTab(AppTab.WALLET) },
                    modifier = Modifier.weight(1f).testTag("home_quick_withdraw")
                )
            }
        }

        // Daily Cap & Business Reward Pool Transparency Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Daily Goal & Funded Pool",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "$watchedTodayCount/${config.dailyVideoCap} reels",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralRose
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { dailyProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = CoralRose,
                        trackColor = ElevatedCard,
                        strokeCap = StrokeCap.Round
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Available Reward Pool",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Text(
                            text = "${formatInr(config.availableRewardPool)} funded",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldMint
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { poolFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = EmeraldMint,
                        trackColor = ElevatedCard,
                        strokeCap = StrokeCap.Round
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Rewards are capped by daily limits and available business/ad revenue pool. No unlimited earnings.",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                }
            }
        }

        // Featured Vertical Reels Carousel
        item {
            SectionHeader(
                title = "Trending Reels",
                subtitle = "Swipe & watch till 100% for verified reward claims",
                actionLabel = "See All",
                onAction = { onNavigateTab(AppTab.VIDEOS) }
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                itemsIndexed(reels, key = { _, r -> r.id }) { index, reel ->
                    FeaturedReelPoster(
                        reel = reel,
                        onClick = { onOpenReel(index) }
                    )
                }
            }
        }

        // Stats Snapshot
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MetricMiniCard(
                    label = "Verified Views",
                    value = "${profile?.videosWatched ?: 0}",
                    accent = EmeraldMint,
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.weight(1f)
                )
                MetricMiniCard(
                    label = "Pending Claims",
                    value = "${claims.count { it.status == "PENDING_VERIFICATION" }}",
                    accent = AmberGold,
                    icon = Icons.Rounded.HourglassTop,
                    modifier = Modifier.weight(1f)
                )
                val (kycColor, _) = statusColors(profile?.kycStatus ?: "NOT_SUBMITTED")
                MetricMiniCard(
                    label = "KYC Status",
                    value = statusDisplayLabel(profile?.kycStatus ?: "NOT_SUBMITTED").take(9),
                    accent = kycColor,
                    icon = Icons.Rounded.VerifiedUser,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = color,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                color = TextPrimary,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FeaturedReelPoster(
    reel: VideoReel,
    onClick: () -> Unit
) {
    val drawableId = reelDrawableForKey(reel.assetKey)
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableId) else null

    Box(
        modifier = Modifier
            .width(146.dp)
            .height(220.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("featured_reel_${reel.id}")
    ) {
        AsyncImage(
            model = drawableId,
            contentDescription = reel.title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)),
                        startY = 180f
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .clip(RoundedCornerShape(50))
                .background(EmeraldMint)
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "+₹${reel.rewardAmount.toInt()}",
                color = Color(0xFF042117),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = reel.category.uppercase(),
                color = CoralRose,
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                text = reel.title,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.VideoReel
import com.example.data.WatchClaim
import com.example.data.reelDrawableForKey
import com.example.ui.components.DemoModePill
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.TextPrimary
import kotlinx.coroutines.delay

@Composable
fun VideosReelsScreen(
    reels: List<VideoReel>,
    initialReelIndex: Int,
    likedMap: Map<String, Boolean>,
    sharedCounts: Map<String, Long>,
    followedHandles: Set<String>,
    myClaims: List<WatchClaim>,
    isBusy: Boolean,
    onToggleLike: (VideoReel) -> Unit,
    onRecordShare: (String) -> Unit,
    onToggleFollow: (VideoReel) -> Unit,
    onSubmitClaim: (VideoReel, Double, Double) -> Unit
) {
    val categories = remember { listOf("All", "Tech", "Finance", "Travel", "Fitness") }
    var selectedCategory by remember { mutableStateOf("All") }

    val filteredReels = remember(reels, selectedCategory) {
        if (selectedCategory == "All") reels
        else reels.filter { it.category.equals(selectedCategory, ignoreCase = true) }.ifEmpty { reels }
    }
    val claimsByVideoId = remember(myClaims) {
        myClaims.associateBy { it.videoId }
    }

    val safeInitial = initialReelIndex.coerceIn(0, (filteredReels.size - 1).coerceAtLeast(0))
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { filteredReels.size })

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
    ) {
        if (filteredReels.isNotEmpty()) {
            VerticalPager(
                state = pagerState,
                beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize(),
                key = { idx -> filteredReels[idx].id }
            ) { page ->
                val reel = filteredReels[page]
                val existingClaim = claimsByVideoId[reel.id]
                val isCurrentPage by remember(page) {
                    derivedStateOf { pagerState.currentPage == page }
                }
                ReelPlayerPage(
                    reel = reel,
                    isActivePage = isCurrentPage,
                    liked = likedMap[reel.id] == true,
                    shareExtra = sharedCounts[reel.id] ?: 0L,
                    following = followedHandles.contains(reel.creatorHandle),
                    existingClaim = existingClaim,
                    isBusy = isBusy,
                    onToggleLike = { onToggleLike(reel) },
                    onRecordShare = { onRecordShare(reel.id) },
                    onToggleFollow = { onToggleFollow(reel) },
                    onSubmitClaim = { pct, elapsed -> onSubmitClaim(reel, pct, elapsed) }
                )
            }
        }

        // Top floating category filter strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .background(
                    Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent))
                )
                .statusBarsPadding()
                .padding(top = 8.dp, bottom = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "EarnView Reels",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                DemoModePill(text = "VERIFIED TIMER")
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(categories, key = { it }) { category ->
                    val selected = selectedCategory == category
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) CoralRose else Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(
                            1.dp,
                            if (selected) CoralRose else Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clickable { selectedCategory = category }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = category,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ReelPlayerPage(
    reel: VideoReel,
    isActivePage: Boolean,
    liked: Boolean,
    shareExtra: Long,
    following: Boolean,
    existingClaim: WatchClaim?,
    isBusy: Boolean,
    onToggleLike: () -> Unit,
    onRecordShare: () -> Unit,
    onToggleFollow: () -> Unit,
    onSubmitClaim: (Double, Double) -> Unit
) {
    val context = LocalContext.current
    var isPlaying by remember(reel.id) { mutableStateOf(true) }
    var elapsedSeconds by remember(reel.id) { mutableDoubleStateOf(0.0) }
    var showHeartBurst by remember { mutableStateOf(false) }
    var showPauseIcon by remember { mutableStateOf(false) }

    val required = remember(reel.durationSeconds) {
        reel.durationSeconds.coerceAtLeast(5L).toDouble()
    }
    val completed by remember(reel.id, required) {
        derivedStateOf { elapsedSeconds >= required }
    }
    val progressProvider: () -> Float = remember(reel.id, required) {
        { (elapsedSeconds / required).toFloat().coerceIn(0f, 1f) }
    }
    val remainingSecondsProvider: () -> Int = remember(reel.id, required) {
        { (required - elapsedSeconds).toInt().coerceAtLeast(1) }
    }

    // Reset play state cleanly when swiping onto this page
    LaunchedEffect(isActivePage) {
        if (isActivePage) isPlaying = true
    }

    // Active anti-skip watch timer (only ticks when visible AND playing)
    LaunchedEffect(isActivePage, isPlaying, completed) {
        while (isActivePage && isPlaying && !completed) {
            delay(250L)
            elapsedSeconds = (elapsedSeconds + 0.25).coerceAtMost(required)
        }
    }

    LaunchedEffect(showHeartBurst) {
        if (showHeartBurst) {
            delay(650L)
            showHeartBurst = false
        }
    }

    LaunchedEffect(showPauseIcon) {
        if (showPauseIcon) {
            delay(550L)
            showPauseIcon = false
        }
    }

    val drawableId = remember(reel.assetKey) { reelDrawableForKey(reel.assetKey) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(reel.id) {
                detectTapGestures(
                    onTap = {
                        isPlaying = !isPlaying
                        showPauseIcon = true
                    },
                    onDoubleTap = {
                        if (!liked) onToggleLike()
                        showHeartBurst = true
                    }
                )
            }
    ) {
        ReelKenBurnsImage(
            drawableId = drawableId,
            animate = isActivePage && isPlaying
        )

        // Cinematic bottom vignette gradient for readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            Color.Black.copy(alpha = 0.52f),
                            Color.Black.copy(alpha = 0.90f)
                        )
                    )
                )
        )

        // Double-tap heart burst
        AnimatedVisibility(
            visible = showHeartBurst,
            enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = null,
                tint = CoralRose,
                modifier = Modifier.size(110.dp)
            )
        }

        // Play/Pause indicator flash
        AnimatedVisibility(
            visible = showPauseIcon || !isPlaying,
            enter = scaleIn() + fadeIn(),
            exit = fadeOut() + scaleOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                    contentDescription = stringResource(R.string.cd_play_pause),
                    tint = Color.White,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        // Right-side Reels Action Rail
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Animated Watch Completion Ring (isolated so timer ticks never recompose the page)
            WatchTimerRing(
                progressProvider = progressProvider,
                completed = completed,
                hasClaim = existingClaim != null,
                rewardAmount = reel.rewardAmount
            )

            // Like
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("reel_like_${reel.id}")
                ) {
                    Icon(
                        imageVector = if (liked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                        contentDescription = stringResource(R.string.cd_like_reel),
                        tint = if (liked) CoralRose else Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${reel.baseLikes + if (liked) 1 else 0}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }

            // Share
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = {
                        onRecordShare()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Check out \"${reel.title}\" on EarnView AI! Watch short reels & earn verified demo rewards."
                            )
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Reel"))
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .testTag("reel_share_${reel.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = stringResource(R.string.cd_share_reel),
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${reel.baseShares + shareExtra}",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }

        // Bottom Creator Overlay + Reward Claim CTA
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 82.dp, bottom = 22.dp)
        ) {
            if (reel.isPreviewPlaceholder) {
                StatusBadge(
                    label = "PREVIEW REEL · ADMIN PUBLISH REQUIRED",
                    color = AmberGold,
                    backgroundColor = Color.Black.copy(alpha = 0.65f)
                )
                Spacer(Modifier.height(8.dp))
            }

            // Creator row + Follow pill
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(CoralRose, AmberGold))),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = reel.creatorName.take(1).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "@${reel.creatorHandle}",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = "Verified creator",
                            tint = EmeraldMint,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (following) EmeraldMint.copy(alpha = 0.2f) else CoralRose,
                    border = BorderStroke(1.dp, if (following) EmeraldMint else Color.White.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { onToggleFollow() }
                        .testTag("reel_follow_${reel.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (following) Icons.Rounded.Check else Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_follow_creator),
                            tint = if (following) EmeraldMint else Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (following) "Following" else "Follow",
                            color = if (following) EmeraldMint else Color.White,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = reel.title,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = reel.description,
                color = TextPrimary.copy(alpha = 0.86f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(12.dp))

            WatchClaimFooter(
                reel = reel,
                existingClaim = existingClaim,
                completed = completed,
                isBusy = isBusy,
                remainingSecondsProvider = remainingSecondsProvider,
                onClaim = { onSubmitClaim(100.0, elapsedSeconds) }
            )
        }

        // Bottom thin progress track (read inside draw/progress lambda only)
        LinearProgressIndicator(
            progress = progressProvider,
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .align(Alignment.BottomCenter),
            color = if (completed) EmeraldMint else CoralRose,
            trackColor = Color.White.copy(alpha = 0.25f),
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun ReelKenBurnsImage(
    drawableId: Int,
    animate: Boolean
) {
    val previewPainter = if (LocalInspectionMode.current) painterResource(drawableId) else null
    val scaleModifier = if (animate) {
        val motion by rememberInfiniteTransition(label = "kenBurns").animateFloat(
            initialValue = 1.0f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(
                animation = tween(10000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "scale"
        )
        Modifier.graphicsLayer {
            scaleX = motion
            scaleY = motion
        }
    } else {
        Modifier
    }

    AsyncImage(
        model = drawableId,
        contentDescription = stringResource(R.string.cd_reel_preview),
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxSize()
            .then(scaleModifier)
    )
}

@Composable
private fun WatchTimerRing(
    progressProvider: () -> Float,
    completed: Boolean,
    hasClaim: Boolean,
    rewardAmount: Double
) {
    val percent = (progressProvider() * 100).toInt()
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f)),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(
            progress = progressProvider,
            modifier = Modifier.size(54.dp),
            color = if (completed) EmeraldMint else AmberGold,
            trackColor = Color.White.copy(alpha = 0.2f),
            strokeWidth = 4.dp
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (completed || hasClaim) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Watch complete",
                    tint = EmeraldMint,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Text(
                    text = "$percent%",
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "+₹${rewardAmount.toInt()}",
                color = EmeraldMint,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
private fun WatchClaimFooter(
    reel: VideoReel,
    existingClaim: WatchClaim?,
    completed: Boolean,
    isBusy: Boolean,
    remainingSecondsProvider: () -> Int,
    onClaim: () -> Unit
) {
    when {
        existingClaim != null -> {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = EmeraldMint.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.55f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldMint,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = when (existingClaim.status) {
                            "VERIFIED" -> "Reward +₹${existingClaim.rewardAmount.toInt()} Credited"
                            "FRAUD_FLAGGED" -> "Claim Flagged During Review"
                            else -> "Claim Submitted · Pending Verification"
                        },
                        color = Color.White,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        completed -> {
            GradientActionButton(
                text = if (reel.isPreviewPlaceholder) "Preview Complete" else "Claim +₹${reel.rewardAmount.toInt()} (Verify)",
                onClick = { if (!reel.isPreviewPlaceholder) onClaim() },
                enabled = !isBusy && !reel.isPreviewPlaceholder,
                brush = Brush.horizontalGradient(listOf(EmeraldMint, Color(0xFF00B87C))),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reel_claim_button_${reel.id}")
            )
        }
        else -> {
            val remaining = remainingSecondsProvider()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Watch ${remaining}s more to unlock +₹${reel.rewardAmount.toInt()}",
                    color = AmberGold,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono)
                )
            }
        }
    }
}

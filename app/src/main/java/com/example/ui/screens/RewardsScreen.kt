package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.AppTab
import com.example.data.WatchClaim
import com.example.data.formatInr
import com.example.data.formatTimestamp
import com.example.ui.components.GradientActionButton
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

@Composable
fun RewardsScreen(
    config: AppConfig,
    claims: List<WatchClaim>,
    onNavigateVideos: (AppTab) -> Unit
) {
    val verifiedCount = remember(claims) { claims.count { it.status == "VERIFIED" } }
    val pendingCount = remember(claims) { claims.count { it.status == "PENDING_VERIFICATION" } }
    val pendingAmount = remember(claims) {
        claims.filter { it.status == "PENDING_VERIFICATION" }.sumOf { it.rewardAmount }
    }
    val verifiedAmount = remember(claims) {
        claims.filter { it.status == "VERIFIED" }.sumOf { it.rewardAmount }
    }
    val capProgress = remember(claims.size, config.dailyVideoCap) {
        (claims.size.toFloat() / config.dailyVideoCap.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Rewards Hub",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Earn ${formatInr(config.videoRewardAmount)} per verified watch within daily pool limits",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Streak & Progress Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF3A2405), Color(0xFF1A2133), Color(0xFF281020))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = AmberGold,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Daily Earning Progress",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                            }
                            Text(
                                text = "${claims.size}/${config.dailyVideoCap}",
                                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMono),
                                color = AmberGold
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { capProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = AmberGold,
                            trackColor = ElevatedCard,
                            strokeCap = StrokeCap.Round
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Verified Earnings", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = formatInr(verifiedAmount),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    color = EmeraldMint
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Pending Review ($pendingCount)", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = formatInr(pendingAmount),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    color = AmberGold
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        GradientActionButton(
                            text = "Watch Next Eligible Reel",
                            leadingIcon = Icons.Rounded.PlayArrow,
                            onClick = { onNavigateVideos(AppTab.VIDEOS) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Anti-Fraud Rules Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "How Verification Protects Rewards",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    RewardRuleRow(Icons.Rounded.Timer, CoralRose, "Full duration required", "Watch 95%+ with active playback timer before claiming.")
                    RewardRuleRow(Icons.Rounded.Security, SkyInfo, "One claim per reel", "Deterministic IDs block duplicate reward claims automatically.")
                    RewardRuleRow(Icons.Rounded.Shield, EmeraldMint, "Server-verified balance", "Claims move to wallet only after verification & pool availability.")
                }
            }
        }

        item {
            SectionHeader(
                title = "Your Watch Claims",
                subtitle = "$verifiedCount verified · $pendingCount awaiting review"
            )
        }

        if (claims.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("No reward claims yet", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Watch a live Reel to 100% completion to submit your first verified claim.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(claims, key = { it.id }) { claim ->
                val (fg, bg) = statusColors(claim.status)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(fg.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "₹${claim.rewardAmount.toInt()}",
                                color = fg,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = claim.videoTitle,
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1
                            )
                            Text(
                                text = "${claim.watchedPercent.toInt()}% watched · ${formatTimestamp(claim.createdAt)}",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (claim.reviewNote.isNotBlank()) {
                                Text(
                                    text = claim.reviewNote,
                                    color = SkyInfo,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        StatusBadge(
                            label = statusDisplayLabel(claim.status),
                            color = fg,
                            backgroundColor = bg
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardRuleRow(icon: ImageVector, tint: Color, title: String, desc: String) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
            Text(desc, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

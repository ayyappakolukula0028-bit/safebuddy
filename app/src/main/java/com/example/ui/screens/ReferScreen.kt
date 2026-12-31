package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AppConfig
import com.example.data.ReferralRecord
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.data.formatTimestamp
import com.example.ui.components.GradientActionButton
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusColors
import com.example.ui.components.statusDisplayLabel
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletSpark

@Composable
fun ReferScreen(
    profile: UserProfile?,
    config: AppConfig,
    myReferrals: List<ReferralRecord>,
    mySubmittedReferral: ReferralRecord?,
    isBusy: Boolean,
    onCopySuccess: () -> Unit,
    onSubmitReferralCode: (String) -> Unit
) {
    val context = LocalContext.current
    var inputCode by remember { mutableStateOf("") }
    val myCode = profile?.referralCode.orEmpty().ifEmpty { "EARN2026" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Refer & Earn",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = "Invite real friends and earn ${formatInr(config.referralBonusAmount)} per verified referral",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        // Refer Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, VioletSpark.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF28164F), Color(0xFF141925), Color(0xFF0A2E25))
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(VioletSpark.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GroupAdd,
                                contentDescription = null,
                                tint = VioletSpark,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = "Earn ${formatInr(config.referralBonusAmount)} per Friend",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Bonus unlocks after duplicate-account & fraud review passes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(18.dp))

                        // Referral Code Copy Box
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(ElevatedCard.copy(alpha = 0.85f))
                                .border(1.dp, VioletSpark.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                                .padding(start = 18.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("YOUR REFERRAL CODE", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                Text(
                                    text = myCode,
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMono),
                                    color = EmeraldMint,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("EarnView Referral Code", myCode))
                                    onCopySuccess()
                                },
                                modifier = Modifier.testTag("refer_copy_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(R.string.cd_copy_code),
                                    tint = EmeraldMint
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        GradientActionButton(
                            text = "Share Invite Link",
                            leadingIcon = Icons.Rounded.Share,
                            brush = Brush.horizontalGradient(listOf(VioletSpark, Color(0xFF6366F1))),
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join me on EarnView AI! Use my referral code $myCode when you sign up to watch reels & earn verified rewards."
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Referral Code"))
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("refer_share_button")
                        )
                    }
                }
            }
        }

        // Apply Friend's Referral Code (1 time per account)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = SlateCard,
                border = BorderStroke(1.dp, CardBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Have a Friend's Referral Code?",
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    if (mySubmittedReferral != null) {
                        val (fg, bg) = statusColors(mySubmittedReferral.status)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Applied code: ${mySubmittedReferral.referrerCode}",
                                    color = EmeraldMint,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = "Limit: 1 referral attribution per account",
                                    color = TextSecondary,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            StatusBadge(
                                label = statusDisplayLabel(mySubmittedReferral.status),
                                color = fg,
                                backgroundColor = bg
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = inputCode,
                            onValueChange = { inputCode = it.uppercase().take(20) },
                            label = { Text("Enter referral code") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = VioletSpark,
                                unfocusedBorderColor = CardBorder,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("refer_code_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        GradientActionButton(
                            text = "Submit Code for Review",
                            onClick = {
                                onSubmitReferralCode(inputCode)
                                inputCode = ""
                            },
                            enabled = !isBusy && inputCode.trim().length >= 4,
                            brush = Brush.horizontalGradient(listOf(EmeraldMint.copy(alpha = 0.9f), Color(0xFF00B87C))),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("refer_submit_button")
                        )
                    }
                }
            }
        }

        // Referral History
        item {
            SectionHeader(
                title = "Your Referrals (${myReferrals.size})",
                subtitle = "Earned: ${formatInr(profile?.referralBonus ?: 0.0)}"
            )
        }

        if (myReferrals.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Text(
                        text = "No verified referrals yet. Share your code above to start inviting friends.",
                        color = TextSecondary,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(18.dp)
                    )
                }
            }
        } else {
            items(myReferrals, key = { it.id }) { item ->
                val (fg, bg) = statusColors(item.status)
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(VioletSpark.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.referredName.take(1).uppercase(),
                                color = VioletSpark,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.referredName, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${formatInr(item.bonusAmount)} · ${formatTimestamp(item.createdAt)}",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        StatusBadge(
                            label = statusDisplayLabel(item.status),
                            color = fg,
                            backgroundColor = bg
                        )
                    }
                }
            }
        }
    }
}

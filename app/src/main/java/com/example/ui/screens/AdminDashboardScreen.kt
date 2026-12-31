package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.KycSubmission
import com.example.data.ReferralRecord
import com.example.data.UserProfile
import com.example.data.WatchClaim
import com.example.data.WithdrawalRequest
import com.example.data.formatInr
import com.example.data.formatTimestamp
import com.example.ui.components.DemoModePill
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusColors
import com.example.ui.components.statusDisplayLabel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DangerRed
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletSpark

private enum class AdminSection(val label: String) {
    POOL("Pool"),
    CLAIMS("Claims & Fraud"),
    REFERRALS("Referrals"),
    PAYOUTS("KYC & Payouts"),
    UPLOAD("Upload Reel"),
    USERS("Users")
}

@Composable
fun AdminDashboardScreen(
    config: AppConfig,
    users: List<UserProfile>,
    claims: List<WatchClaim>,
    referrals: List<ReferralRecord>,
    kycList: List<KycSubmission>,
    withdrawals: List<WithdrawalRequest>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onUpdateConfig: (AppConfig) -> Unit,
    onReviewClaim: (WatchClaim, Boolean, String) -> Unit,
    onReviewReferral: (ReferralRecord, Boolean, String) -> Unit,
    onReviewKyc: (KycSubmission, Boolean, String) -> Unit,
    onReviewWithdrawal: (WithdrawalRequest, Boolean, String) -> Unit,
    onPublishVideo: (title: String, desc: String, creator: String, handle: String, cat: String, asset: String, sec: Long, reward: Double, url: String) -> Unit,
    onToggleBlock: (String, Boolean) -> Unit
) {
    BackHandler(onBack = onBack)

    var section by remember { mutableStateOf(AdminSection.CLAIMS) }
    val pendingClaims = claims.count { it.status == "PENDING_VERIFICATION" }
    val pendingWithdrawals = withdrawals.count { it.status == "PENDING_REVIEW" }
    val fraudDeviceMap = remember(claims) {
        claims.groupBy { it.deviceFingerprint }.filter { it.value.map { c -> c.userId }.distinct().size > 1 }.keys
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground)
            .safeDrawingPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Admin Command Center", style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                Text("Protected RBAC · Server-verified actions", style = MaterialTheme.typography.labelMedium, color = VioletSpark)
            }
            DemoModePill(text = "ADMIN")
        }

        // Sub-tab Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AdminSection.entries) { tab ->
                val selected = section == tab
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (selected) VioletSpark else SlateCard,
                    border = BorderStroke(1.dp, if (selected) VioletSpark else CardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { section = tab }
                        .testTag("admin_tab_${tab.name.lowercase()}")
                ) {
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                        Text(tab.label, color = if (selected) Color.White else TextSecondary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricMiniCard("Users", "${users.size}", VioletSpark, Icons.Rounded.CheckCircle, Modifier.weight(1f))
                    MetricMiniCard("Claims Q", "$pendingClaims", AmberGold, Icons.Rounded.Flag, Modifier.weight(1f))
                    MetricMiniCard("Payout Q", "$pendingWithdrawals", CoralRose, Icons.Rounded.Warning, Modifier.weight(1f))
                }
            }

            when (section) {
                AdminSection.POOL -> item {
                    AdminPoolConfigCard(config = config, isBusy = isBusy, onUpdateConfig = onUpdateConfig)
                }

                AdminSection.CLAIMS -> {
                    if (fraudDeviceMap.isNotEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = DangerRed.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f))
                            ) {
                                Text(
                                    text = "Fraud Alert: ${fraudDeviceMap.size} device fingerprint(s) shared across multiple accounts!",
                                    color = DangerRed,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                    }
                    if (claims.isEmpty()) {
                        item { AdminEmptyState("No watch claims submitted yet.") }
                    } else {
                        items(claims, key = { it.id }) { claim ->
                            val suspicious = fraudDeviceMap.contains(claim.deviceFingerprint) || claim.elapsedSeconds < claim.requiredSeconds
                            val (fg, bg) = statusColors(claim.status)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = SlateCard,
                                border = BorderStroke(1.dp, if (suspicious) DangerRed.copy(alpha = 0.7f) else CardBorder)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(claim.videoTitle, color = TextPrimary, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusBadge(statusDisplayLabel(claim.status), fg, bg)
                                    }
                                    Text(
                                        text = "Watched ${claim.watchedPercent.toInt()}% (${claim.elapsedSeconds.toInt()}s/${claim.requiredSeconds.toInt()}s) · ${formatInr(claim.rewardAmount)}",
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        text = "Device: ${claim.deviceFingerprint}${if (suspicious) " [SUSPICIOUS]" else ""}",
                                        color = if (suspicious) DangerRed else TextSecondary,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono)
                                    )
                                    if (claim.status == "PENDING_VERIFICATION") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onReviewClaim(claim, true, "Verified by admin review") },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = Color(0xFF042117)),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Verify & Credit") }
                                            OutlinedButton(
                                                onClick = { onReviewClaim(claim, false, "Flagged during fraud check") },
                                                enabled = !isBusy,
                                                border = BorderStroke(1.dp, DangerRed),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Flag Fraud", color = DangerRed) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminSection.REFERRALS -> {
                    if (referrals.isEmpty()) {
                        item { AdminEmptyState("No referral claims waiting for review.") }
                    } else {
                        items(referrals, key = { it.id }) { ref ->
                            val (fg, bg) = statusColors(ref.status)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = SlateCard,
                                border = BorderStroke(1.dp, CardBorder)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${ref.referredName} -> ${ref.referrerCode}", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                        StatusBadge(statusDisplayLabel(ref.status), fg, bg)
                                    }
                                    Text("Bonus: ${formatInr(ref.bonusAmount)} · ${formatTimestamp(ref.createdAt)}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                    if (ref.status == "PENDING_REVIEW") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onReviewReferral(ref, true, "Referral verified") },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = Color(0xFF042117)),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Verify & Credit") }
                                            OutlinedButton(
                                                onClick = { onReviewReferral(ref, false, "Duplicate/invalid referral") },
                                                enabled = !isBusy,
                                                border = BorderStroke(1.dp, DangerRed),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Flag", color = DangerRed) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminSection.PAYOUTS -> {
                    item { Text("KYC Submissions (${kycList.size})", color = TextPrimary, style = MaterialTheme.typography.titleMedium) }
                    if (kycList.isEmpty()) {
                        item { AdminEmptyState("No KYC submissions yet.") }
                    } else {
                        items(kycList, key = { it.id }) { kyc ->
                            val (fg, bg) = statusColors(kyc.status)
                            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SlateCard, border = BorderStroke(1.dp, CardBorder)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(kyc.legalName, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                        StatusBadge(statusDisplayLabel(kyc.status), fg, bg)
                                    }
                                    Text("${kyc.documentType} · XXXX-${kyc.maskedIdLast4}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                    if (kyc.status == "PENDING_VERIFICATION") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onReviewKyc(kyc, true, "Masked ID verified") },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldMint, contentColor = Color(0xFF042117)),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Approve KYC") }
                                            OutlinedButton(
                                                onClick = { onReviewKyc(kyc, false, "Details unclear, please re-submit") },
                                                enabled = !isBusy,
                                                border = BorderStroke(1.dp, DangerRed),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Reject", color = DangerRed) }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Text("Withdrawal Requests (${withdrawals.size})", color = TextPrimary, style = MaterialTheme.typography.titleMedium) }
                    if (withdrawals.isEmpty()) {
                        item { AdminEmptyState("No withdrawal requests yet.") }
                    } else {
                        items(withdrawals, key = { it.id }) { wd ->
                            val (fg, bg) = statusColors(wd.status)
                            Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SlateCard, border = BorderStroke(1.dp, CardBorder)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${wd.accountHolderName} · ${wd.method}", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                        StatusBadge(statusDisplayLabel(wd.status), fg, bg)
                                    }
                                    Text(
                                        text = "${wd.maskedDestination} | Gross ${formatInr(wd.grossAmount, true)} | Fee ${formatInr(wd.feeAmount, true)} | Net ${formatInr(wd.netAmount, true)}",
                                        color = TextSecondary,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    if (wd.status == "PENDING_REVIEW") {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onReviewWithdrawal(wd, true, "Simulated demo payout completed (no real money transferred)") },
                                                enabled = !isBusy,
                                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = Color(0xFF281B00)),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Simulate Payout") }
                                            OutlinedButton(
                                                onClick = { onReviewWithdrawal(wd, false, "Declined by review") },
                                                enabled = !isBusy,
                                                border = BorderStroke(1.dp, DangerRed),
                                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                                            ) { Text("Reject", color = DangerRed) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                AdminSection.UPLOAD -> item {
                    AdminUploadReelCard(isBusy = isBusy, defaultReward = config.videoRewardAmount, onPublish = onPublishVideo)
                }

                AdminSection.USERS -> {
                    items(users, key = { it.id }) { u ->
                        Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SlateCard, border = BorderStroke(1.dp, CardBorder)) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.displayName, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                                    Text(u.email, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "Bal ${formatInr(u.availableBalance)} · KYC ${u.kycStatus} · ${if (u.blocked) "BLOCKED" else "ACTIVE"}",
                                        color = if (u.blocked) DangerRed else EmeraldMint,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                                IconButton(
                                    onClick = { onToggleBlock(u.id, !u.blocked) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Block,
                                        contentDescription = if (u.blocked) "Unblock user" else "Block user",
                                        tint = if (u.blocked) EmeraldMint else DangerRed
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminPoolConfigCard(config: AppConfig, isBusy: Boolean, onUpdateConfig: (AppConfig) -> Unit) {
    var reward by remember(config.videoRewardAmount) { mutableStateOf(config.videoRewardAmount.toInt().toString()) }
    var refer by remember(config.referralBonusAmount) { mutableStateOf(config.referralBonusAmount.toInt().toString()) }
    var cap by remember(config.dailyVideoCap) { mutableStateOf(config.dailyVideoCap.toString()) }
    var pool by remember(config.availableRewardPool) { mutableStateOf(config.availableRewardPool.toInt().toString()) }
    var demoMode by remember(config.demoModeEnabled) { mutableStateOf(config.demoModeEnabled) }

    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = SlateCard, border = BorderStroke(1.dp, CardBorder)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Business Funding & Reward Rules", color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = reward, onValueChange = { reward = it.filter(Char::isDigit) }, label = { Text("Per Video ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), colors = adminInputColors())
                OutlinedTextField(value = refer, onValueChange = { refer = it.filter(Char::isDigit) }, label = { Text("Referral ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), colors = adminInputColors())
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = cap, onValueChange = { cap = it.filter(Char::isDigit) }, label = { Text("Daily Cap") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), colors = adminInputColors())
                OutlinedTextField(value = pool, onValueChange = { pool = it.filter(Char::isDigit) }, label = { Text("Pool Fund ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), colors = adminInputColors())
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Demo Simulation Mode", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                Switch(checked = demoMode, onCheckedChange = { demoMode = it })
            }
            GradientActionButton(
                text = "Save Reward Config",
                enabled = !isBusy,
                onClick = {
                    onUpdateConfig(
                        config.copy(
                            videoRewardAmount = reward.toDoubleOrNull() ?: 10.0,
                            referralBonusAmount = refer.toDoubleOrNull() ?: 50.0,
                            dailyVideoCap = cap.toLongOrNull() ?: 10L,
                            availableRewardPool = pool.toDoubleOrNull() ?: config.availableRewardPool,
                            demoModeEnabled = demoMode
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AdminUploadReelCard(
    isBusy: Boolean,
    defaultReward: Double,
    onPublish: (title: String, desc: String, creator: String, handle: String, cat: String, asset: String, sec: Long, reward: Double, url: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var creator by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Tech") }
    var assetKey by remember { mutableStateOf("reel_tech") }
    var duration by remember { mutableStateOf("15") }
    var reward by remember { mutableStateOf(defaultReward.toInt().toString()) }
    var videoUrl by remember { mutableStateOf("") }

    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = SlateCard, border = BorderStroke(1.dp, CardBorder)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Publish New Vertical Reel", color = TextPrimary, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Reel Title") }, modifier = Modifier.fillMaxWidth(), colors = adminInputColors())
            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), colors = adminInputColors())
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = creator, onValueChange = { creator = it }, label = { Text("Creator Name") }, modifier = Modifier.weight(1f), colors = adminInputColors())
                OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Handle") }, modifier = Modifier.weight(1f), colors = adminInputColors())
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val presets = listOf("reel_tech" to "Tech", "reel_finance" to "Finance", "reel_travel" to "Travel", "reel_fitness" to "Fitness")
                items(presets) { (key, cat) ->
                    val selected = assetKey == key
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) CoralRose else ObsidianBackground,
                        border = BorderStroke(1.dp, if (selected) CoralRose else CardBorder),
                        modifier = Modifier.heightIn(min = 48.dp).clickable { assetKey = key; category = cat }
                    ) {
                        Box(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), contentAlignment = Alignment.Center) {
                            Text(cat, color = Color.White, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = duration, onValueChange = { duration = it.filter(Char::isDigit) }, label = { Text("Duration (s)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), colors = adminInputColors())
                OutlinedTextField(value = reward, onValueChange = { reward = it.filter(Char::isDigit) }, label = { Text("Reward ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f), colors = adminInputColors())
            }
            OutlinedTextField(value = videoUrl, onValueChange = { videoUrl = it }, label = { Text("Optional Video Stream URL") }, modifier = Modifier.fillMaxWidth(), colors = adminInputColors())
            GradientActionButton(
                text = "Publish Live Reel",
                enabled = !isBusy && title.trim().length >= 2,
                onClick = {
                    onPublish(
                        title, desc, creator, handle, category, assetKey,
                        duration.toLongOrNull() ?: 15L,
                        reward.toDoubleOrNull() ?: 10.0,
                        videoUrl
                    )
                    title = ""; desc = ""; videoUrl = ""
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun AdminEmptyState(text: String) {
    Surface(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), color = SlateCard, border = BorderStroke(1.dp, CardBorder)) {
        Text(text, color = TextSecondary, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(18.dp))
    }
}

@Composable
private fun adminInputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = VioletSpark,
    unfocusedBorderColor = CardBorder,
    focusedTextColor = TextPrimary,
    unfocusedTextColor = TextPrimary
)

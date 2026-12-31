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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConfig
import com.example.data.UserProfile
import com.example.data.WalletTransaction
import com.example.data.WatchClaim
import com.example.data.WithdrawalRequest
import com.example.data.formatInr
import com.example.data.formatTimestamp
import com.example.ui.components.DemoModePill
import com.example.ui.components.GradientActionButton
import com.example.ui.components.MetricMiniCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusColors
import com.example.ui.components.statusDisplayLabel
import com.example.ui.theme.AmberDark
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CoralRose
import com.example.ui.theme.DangerRed
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletSpark
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WalletScreen(
    profile: UserProfile?,
    config: AppConfig,
    claims: List<WatchClaim>,
    withdrawals: List<WithdrawalRequest>,
    transactions: List<WalletTransaction>,
    isBusy: Boolean,
    onOpenKyc: () -> Unit,
    onRequestWithdrawal: (method: String, destination: String, holderName: String, amount: Double, onDone: () -> Unit) -> Unit
) {
    var showWithdrawSheet by remember { mutableStateOf(false) }
    var txFilter by remember { mutableStateOf("ALL") }

    val available = profile?.availableBalance ?: 0.0
    val pending = remember(claims, profile?.pendingBalance) {
        claims.filter { it.status == "PENDING_VERIFICATION" }.sumOf { it.rewardAmount } +
            (profile?.pendingBalance ?: 0.0)
    }
    val filteredTx = remember(transactions, txFilter) {
        when (txFilter) {
            "CREDITS" -> transactions.filter { it.creditFlag }
            "DEBITS" -> transactions.filter { !it.creditFlag }
            else -> transactions
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Wallet & Payouts", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                    Text("Transparent ledger with 10% withdrawal fee preview", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
                DemoModePill()
            }
        }

        // Balance Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.4f))
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(listOf(Color(0xFF062C22), Color(0xFF131A2D), Color(0xFF1E142D)))
                        )
                        .padding(22.dp)
                ) {
                    Column {
                        Text("AVAILABLE TO WITHDRAW", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = formatInr(available, showDecimals = true),
                            style = MaterialTheme.typography.displayLarge.copy(fontFamily = JetBrainsMono),
                            color = EmeraldMint,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = AmberDark.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Demo Mode: Real payouts require an approved payment provider after compliance verification.",
                                    color = TextPrimary,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GradientActionButton(
                                text = "Withdraw Funds",
                                leadingIcon = Icons.Rounded.AccountBalance,
                                onClick = { showWithdrawSheet = true },
                                brush = Brush.horizontalGradient(listOf(EmeraldMint, Color(0xFF00B87C))),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .testTag("wallet_withdraw_button")
                            )
                            GradientActionButton(
                                text = if (profile?.kycStatus == "VERIFIED") "KYC Verified" else "Verify KYC",
                                leadingIcon = Icons.Rounded.VerifiedUser,
                                onClick = onOpenKyc,
                                brush = Brush.horizontalGradient(listOf(VioletSpark, Color(0xFF6366F1))),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("wallet_kyc_button")
                            )
                        }
                    }
                }
            }
        }

        // Balance Breakdown Grid
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricMiniCard("Pending", formatInr(pending), AmberGold, Icons.Rounded.HourglassTop, Modifier.weight(1f))
                MetricMiniCard("Total Earned", formatInr(profile?.totalEarnings ?: 0.0), EmeraldMint, Icons.Rounded.TrendingUp, Modifier.weight(1f))
                MetricMiniCard("Referrals", formatInr(profile?.referralBonus ?: 0.0), VioletSpark, Icons.Rounded.Payments, Modifier.weight(1f))
            }
        }

        // Active / Past Withdrawal Requests
        if (withdrawals.isNotEmpty()) {
            item {
                SectionHeader("Withdrawal Requests", "10% proposed fee applied transparently")
            }
            items(withdrawals, key = { it.id }) { wd ->
                val (fg, bg) = statusColors(wd.status)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, CardBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${wd.method.replace("_", " ")} · ${wd.maskedDestination}",
                                color = TextPrimary,
                                style = MaterialTheme.typography.titleSmall
                            )
                            StatusBadge(statusDisplayLabel(wd.status), fg, bg)
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Gross ${formatInr(wd.grossAmount, true)}  •  10% Fee ${formatInr(wd.feeAmount, true)}",
                                color = TextSecondary,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Net ${formatInr(wd.netAmount, true)}",
                                color = EmeraldMint,
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMono)
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Mode: SIMULATED_DEMO (${wd.providerStatus.replace("_", " ")}) · ${formatTimestamp(wd.createdAt)}",
                            color = AmberGold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Transaction History
        item {
            SectionHeader("Transaction History", "${transactions.size} immutable ledger entries")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All", "CREDITS" to "Credits", "DEBITS" to "Debits").forEach { (key, label) ->
                    val selected = txFilter == key
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (selected) CoralRose else SlateCard,
                        border = BorderStroke(1.dp, if (selected) CoralRose else CardBorder),
                        modifier = Modifier
                            .heightIn(min = 40.dp)
                            .clickable { txFilter = key }
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, color = if (selected) Color.White else TextSecondary, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        if (filteredTx.isEmpty()) {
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
                        Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("No transactions yet", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Verified video rewards, referrals, and demo withdrawals appear here permanently.",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        } else {
            items(filteredTx, key = { it.id }) { tx ->
                val accent = if (tx.creditFlag) EmeraldMint else CoralRose
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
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
                                .background(accent.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (tx.creditFlag) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.title, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                            Text(tx.subtitle, color = TextSecondary, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
                            Text(formatTimestamp(tx.createdAt), color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = (if (tx.creditFlag) "+" else "-") + formatInr(tx.amount, true),
                                color = accent,
                                style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                fontWeight = FontWeight.Bold
                            )
                            Text(statusDisplayLabel(tx.status), color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }

    if (showWithdrawSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showWithdrawSheet = false },
            sheetState = sheetState,
            containerColor = MidnightSurface
        ) {
            WithdrawSheetContent(
                profile = profile,
                config = config,
                isBusy = isBusy,
                onDismiss = { showWithdrawSheet = false },
                onOpenKyc = {
                    showWithdrawSheet = false
                    onOpenKyc()
                },
                onConfirm = { method, dest, holder, amount ->
                    onRequestWithdrawal(method, dest, holder, amount) {
                        showWithdrawSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun WithdrawSheetContent(
    profile: UserProfile?,
    config: AppConfig,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onOpenKyc: () -> Unit,
    onConfirm: (method: String, dest: String, holder: String, amount: Double) -> Unit
) {
    val methods = listOf(
        "UPI" to "UPI ID",
        "BANK_TRANSFER" to "Bank Transfer",
        "WALLET_PHONEPE" to "PhonePe",
        "WALLET_PAYTM" to "Paytm"
    )
    var selectedMethod by remember { mutableStateOf("UPI") }
    var destination by remember { mutableStateOf(profile?.upiId.orEmpty()) }
    var holderName by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var amountText by remember { mutableStateOf(config.minWithdrawalAmount.toInt().toString()) }

    val gross = amountText.toDoubleOrNull() ?: 0.0
    val feePercent = 10.0
    val feeAmount = ((gross * feePercent / 100.0) * 100.0).roundToLong() / 100.0
    val netAmount = ((gross - feeAmount) * 100.0).roundToLong() / 100.0
    val isKycVerified = profile?.kycStatus == "VERIFIED"
    val available = profile?.availableBalance ?: 0.0
    val canSubmit = isKycVerified &&
        gross >= config.minWithdrawalAmount &&
        gross <= available &&
        destination.trim().length >= 4 &&
        holderName.trim().length >= 2 &&
        !isBusy

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Withdraw Funds (Demo)", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
            IconButton(onClick = onDismiss) {
                Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary)
            }
        }

        // Explicit Demo Simulation Notice
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = AmberDark,
            border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.5f))
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = AmberGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "SIMULATED PAYOUT ONLY: No real bank/UPI transfer occurs without an approved payment provider integration.",
                    color = TextPrimary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (!isKycVerified) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = DangerRed.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, DangerRed.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "KYC verification required before withdrawing.",
                        color = DangerRed,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Verify",
                        color = EmeraldMint,
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clickable(onClick = onOpenKyc)
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Text("Select Payment Method", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(methods) { (code, label) ->
                val selected = selectedMethod == code
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) EmeraldMint.copy(alpha = 0.2f) else SlateCard,
                    border = BorderStroke(1.dp, if (selected) EmeraldMint else CardBorder),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .clickable { selectedMethod = code }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = if (selected) EmeraldMint else TextPrimary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        OutlinedTextField(
            value = holderName,
            onValueChange = { holderName = it },
            label = { Text("Account Holder Name") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldMint, unfocusedBorderColor = CardBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            modifier = Modifier.fillMaxWidth().testTag("withdraw_holder_input")
        )

        OutlinedTextField(
            value = destination,
            onValueChange = { destination = it },
            label = {
                Text(
                    when (selectedMethod) {
                        "UPI" -> "UPI ID (e.g. name@okaxis — stored masked)"
                        "BANK_TRANSFER" -> "Account Number (last 4 stored masked)"
                        else -> "Registered Mobile / Handle (masked)"
                    }
                )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldMint, unfocusedBorderColor = CardBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            modifier = Modifier.fillMaxWidth().testTag("withdraw_dest_input")
        )

        OutlinedTextField(
            value = amountText,
            onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
            label = { Text("Amount in INR (Min ${formatInr(config.minWithdrawalAmount)})") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldMint, unfocusedBorderColor = CardBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
            modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
        )

        // Crystal-clear 10% Withdrawal Fee Breakdown Box BEFORE confirming
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ElevatedCard,
            border = BorderStroke(1.dp, EmeraldMint.copy(alpha = 0.35f))
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Fee Breakdown (Before Confirmation)", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                FeeRow("Requested Amount", formatInr(gross, true), TextPrimary)
                FeeRow("Proposed Withdrawal Fee (10%)", "- ${formatInr(feeAmount, true)}", CoralRose)
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(CardBorder))
                FeeRow("Estimated Net Payout", formatInr(netAmount, true), EmeraldMint, bold = true)
                Text(
                    text = "Available balance: ${formatInr(available, true)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        GradientActionButton(
            text = "Confirm Demo Withdrawal (${formatInr(netAmount, true)} Net)",
            onClick = { onConfirm(selectedMethod, destination, holderName, gross) },
            enabled = canSubmit,
            brush = Brush.horizontalGradient(listOf(EmeraldMint, Color(0xFF00B87C))),
            modifier = Modifier.fillMaxWidth().testTag("withdraw_confirm_button")
        )
    }
}

@Composable
private fun FeeRow(label: String, value: String, valueColor: Color, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) TextPrimary else TextSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
            color = valueColor,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

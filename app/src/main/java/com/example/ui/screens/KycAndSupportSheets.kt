package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppNotification
import com.example.data.KycSubmission
import com.example.data.SupportTicket
import com.example.data.formatTimestamp
import com.example.ui.components.GradientActionButton
import com.example.ui.components.StatusBadge
import com.example.ui.components.statusColors
import com.example.ui.components.statusDisplayLabel
import com.example.ui.theme.AmberGold
import com.example.ui.theme.CardBorder
import com.example.ui.theme.CoralRose
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightSurface
import com.example.ui.theme.SkyInfo
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KycBottomSheet(
    existingKyc: KycSubmission?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmitKyc: (legalName: String, docType: String, last4: String, panLast4: String, uriRef: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var legalName by remember(existingKyc?.legalName) { mutableStateOf(existingKyc?.legalName.orEmpty()) }
    var docType by remember(existingKyc?.documentType) { mutableStateOf(existingKyc?.documentType ?: "PAN") }
    var last4 by remember(existingKyc?.maskedIdLast4) { mutableStateOf(existingKyc?.maskedIdLast4.orEmpty()) }
    var panLast4 by remember(existingKyc?.panLast4) { mutableStateOf(existingKyc?.panLast4.orEmpty()) }
    var selectedDocUri by remember { mutableStateOf(existingKyc?.documentUriRef.orEmpty()) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedDocUri = "photo_picker:${uri.lastPathSegment ?: "document"}"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MidnightSurface
    ) {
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
                Text("KYC Verification", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary) }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SkyInfo.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, SkyInfo.copy(alpha = 0.4f))
            ) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = SkyInfo, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Privacy First: Enter ONLY the last 4 characters. Full Aadhaar/PAN numbers are never stored.",
                        color = TextPrimary,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            if (existingKyc != null && existingKyc.status != "REJECTED") {
                val (fg, bg) = statusColors(existingKyc.status)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = SlateCard,
                    border = BorderStroke(1.dp, fg.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(existingKyc.legalName, color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                            StatusBadge(statusDisplayLabel(existingKyc.status), fg, bg)
                        }
                        Text("${existingKyc.documentType} · XXXX-${existingKyc.maskedIdLast4}", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                        if (existingKyc.reviewNote.isNotBlank()) {
                            Text(existingKyc.reviewNote, color = SkyInfo, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("PAN", "AADHAAR_MASKED", "PASSPORT").forEach { dt ->
                        val selected = docType == dt
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) EmeraldMint.copy(alpha = 0.2f) else SlateCard,
                            border = BorderStroke(1.dp, if (selected) EmeraldMint else CardBorder),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clickable { docType = dt }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(dt.replace("_", " "), color = if (selected) EmeraldMint else TextPrimary, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = legalName,
                    onValueChange = { legalName = it },
                    label = { Text("Full Legal Name (as on ID)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldMint, unfocusedBorderColor = CardBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                    modifier = Modifier.fillMaxWidth().testTag("kyc_name_input")
                )

                OutlinedTextField(
                    value = last4,
                    onValueChange = { last4 = it.filter { ch -> ch.isLetterOrDigit() }.take(4).uppercase() },
                    label = { Text("Last 4 chars of ${docType.replace("_", " ")}") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldMint, unfocusedBorderColor = CardBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                    modifier = Modifier.fillMaxWidth().testTag("kyc_last4_input")
                )

                OutlinedTextField(
                    value = panLast4,
                    onValueChange = { panLast4 = it.filter { ch -> ch.isLetterOrDigit() }.take(4).uppercase() },
                    label = { Text("PAN Last 4 (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = EmeraldMint, unfocusedBorderColor = CardBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                    modifier = Modifier.fillMaxWidth()
                )

                // Zero-permission Android Photo Picker
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
                ) {
                    Icon(
                        imageVector = if (selectedDocUri.isNotEmpty()) Icons.Rounded.CheckCircle else Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = if (selectedDocUri.isNotEmpty()) EmeraldMint else TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selectedDocUri.isNotEmpty()) "Document Attached ($selectedDocUri)" else "Attach Masked ID Photo (Photo Picker)",
                        color = if (selectedDocUri.isNotEmpty()) EmeraldMint else TextPrimary
                    )
                }

                GradientActionButton(
                    text = "Submit Masked KYC for Review",
                    enabled = !isBusy && legalName.trim().length >= 2 && last4.length == 4,
                    onClick = {
                        onSubmitKyc(legalName, docType, last4, panLast4, selectedDocUri)
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().testTag("kyc_submit_button")
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsBottomSheet(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MidnightSurface) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary) }
            }
            if (notifications.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(38.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No alerts yet", color = TextPrimary, style = MaterialTheme.typography.titleSmall)
                    Text("Reward credits, referral updates, and KYC alerts show up here.", color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                notifications.forEach { n ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (!n.readFlag) onMarkRead(n.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, if (!n.readFlag) AmberGold.copy(alpha = 0.6f) else CardBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(n.title, color = TextPrimary, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (!n.readFlag) {
                                    StatusBadge("NEW", AmberGold, AmberGold.copy(alpha = 0.16f))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(n.body, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(formatTimestamp(n.createdAt), color = TextSecondary, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportBottomSheet(
    tickets: List<SupportTicket>,
    isBusy: Boolean,
    onSubmit: (subject: String, message: String, onDone: () -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MidnightSurface) {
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
                Text("Support & Help", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary) }
            }
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it.take(120) },
                label = { Text("Subject (e.g. KYC or payout question)") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CoralRose, unfocusedBorderColor = CardBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.fillMaxWidth().testTag("support_subject_input")
            )
            OutlinedTextField(
                value = message,
                onValueChange = { message = it.take(1000) },
                label = { Text("Describe your issue (min 10 characters)") },
                minLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = CoralRose, unfocusedBorderColor = CardBorder, focusedTextColor = TextPrimary, unfocusedTextColor = TextPrimary),
                modifier = Modifier.fillMaxWidth().testTag("support_message_input")
            )
            GradientActionButton(
                text = "Send Support Request",
                enabled = !isBusy && subject.trim().length >= 3 && message.trim().length >= 10,
                onClick = {
                    onSubmit(subject, message) {
                        subject = ""
                        message = ""
                    }
                },
                modifier = Modifier.fillMaxWidth().testTag("support_submit_button")
            )
            if (tickets.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text("Your Recent Tickets", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                tickets.forEach { t ->
                    val (fg, bg) = statusColors(t.status)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = SlateCard,
                        border = BorderStroke(1.dp, CardBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.subject, color = TextPrimary, style = MaterialTheme.typography.labelLarge)
                                StatusBadge(statusDisplayLabel(t.status), fg, bg)
                            }
                            Text(t.message, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            if (t.adminReply.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Reply: ${t.adminReply}", color = EmeraldMint, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeploymentGuideBottomSheet(onDismiss: () -> Unit) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = MidnightSurface) {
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
                Text("Setup & Live Launch Guide", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = TextSecondary) }
            }
            GuideCard("1. Built-in Security", "Users authenticate via Google Sign-In. Firestore Security Rules lock wallet balances, transactions, and KYC status so users cannot edit their own balance. Watch claims use deterministic IDs ({uid}_{videoId}) to prevent duplicate payouts.")
            GuideCard("2. Demo Mode vs Real Payouts", "All withdrawals inside this build run in SIMULATED_DEMO mode with a transparent 10% withdrawal fee preview. To enable real UPI/Bank payouts, integrate an approved provider (e.g., RazorpayX, Cashfree Payouts) via secure server Cloud Functions with webhook signature verification after KYC/business compliance checks.")
            GuideCard("3. Testing on Mobile via AI Studio", "Open EarnView AI in Google AI Studio from your phone browser, preview the streaming Android emulator, sign in with your verified Google account (admin tools automatically unlock for your configured admin email), approve claims/KYC/demo payouts, or export the APK/AAB from the settings menu.")
            GuideCard("4. Funding Pool Sustainability", "Never promise unlimited earnings. Use the Admin Command Center -> Pool tab to configure daily video caps, reward per view (₹10), referral bonuses (₹50), and total funded business/ad revenue pool.")
        }
    }
}

@Composable
private fun GuideCard(title: String, body: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = SlateCard,
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, color = EmeraldMint, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(body, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

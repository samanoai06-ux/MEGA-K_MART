package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreditCardOff
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppConfig
import com.example.data.model.UserProfile
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.MegaCard
import com.example.ui.components.OfficialQrPreview
import com.example.ui.components.StatusChip
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.MegaGreenDark
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaGreenSoft
import com.example.ui.theme.MegaTextMuted
import com.example.ui.theme.MegaTextSecondary

@Composable
fun AddMoneyScreen(
    profile: UserProfile,
    config: AppConfig,
    transactions: List<WalletTransaction>,
    onBack: () -> Unit,
    onSubmitTopUp: (Double, String, String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val quickAmounts = listOf(290, 500, 1000, 2900, 5000, 9900, 18900, 37900)
    val channels = buildList {
        if (config.qrEnabled) add("QR Code")
        if (config.upiEnabled) add("UPI Direct")
        if (config.bankPayEnabled) add("BankPay")
        if (config.gatewayPayEnabled) add("Gateway Pay")
    }.ifEmpty { listOf("QR Code") }

    var amountText by remember { mutableStateOf("1000") }
    var selectedChannel by remember(channels) { mutableStateOf(channels.first()) }
    var utrText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top Bar
        Surface(color = Color.White, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Add Money", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Illustration Header
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallet_hero),
                        contentDescription = "Wallet Top-up",
                        modifier = Modifier.size(110.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Current Shopping Wallet: ${formatInr(profile.walletBalance)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = MegaGreenPrimary
                    )
                    Text(
                        "Allowed limit: ${formatInr(config.minTopUp)} – ${formatInr(config.maxTopUp)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MegaTextSecondary
                    )
                }
            }

            // Deposit Amount Input (Screenshot 1)
            item {
                MegaCard {
                    Text("Deposit Amount", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().testTag("topup_amount_input")
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    Text("Quick Amount", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))

                    quickAmounts.chunked(4).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { amt ->
                                val selected = amountText == amt.toString()
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(54.dp)
                                        .clip(CircleShape)
                                        .clickable { amountText = amt.toString() },
                                    shape = CircleShape,
                                    color = if (selected) MegaGreenSoft else Color.White,
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MegaGreenPrimary else MaterialTheme.colorScheme.outline
                                    )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$amt",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) MegaGreenPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Payment Channels (Screenshot 1)
            item {
                MegaCard {
                    Text("Payment Channels", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(8.dp))
                    channels.forEach { ch ->
                        val selected = selectedChannel == ch
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { selectedChannel = ch },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MegaGreenSoft else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, if (selected) MegaGreenPrimary else Color.Transparent)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(ch, style = MaterialTheme.typography.titleSmall)
                                RadioButton(
                                    selected = selected,
                                    onClick = { selectedChannel = ch },
                                    colors = RadioButtonDefaults.colors(selectedColor = MegaGreenPrimary)
                                )
                            }
                        }
                    }
                }
            }

            // Official QR Code & UTR Submission
            item {
                MegaCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MegaGreenPrimary)
                        Text("Official Payment QR & UPI", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OfficialQrPreview(
                            officialQrUrl = config.officialQrUrl,
                            modifier = Modifier.size(190.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MegaGreenSoft,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("UPI: ${config.officialUpiId}", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = MegaGreenDark)
                            IconButton(onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("UPI ID", config.officialUpiId))
                                onMessage("Official UPI ID copied!")
                            }) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy UPI", tint = MegaGreenPrimary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = utrText,
                        onValueChange = { utrText = it },
                        label = { Text("UTR / Payment Reference ID") },
                        placeholder = { Text("Enter 12-digit UTR or Gateway Ref") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("topup_utr_input")
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val amt = amountText.toDoubleOrNull() ?: 0.0
                            onSubmitTopUp(amt, selectedChannel, utrText)
                            utrText = ""
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("deposit_now_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                    ) {
                        Text("Deposit Now", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
            }

            // Payment History
            item {
                Text("Payment History", style = MaterialTheme.typography.titleLarge)
            }
            val topUps = transactions.filter { it.type == "TOPUP" }
            if (topUps.isEmpty()) {
                item {
                    MegaCard {
                        Text("No wallet top-ups yet", style = MaterialTheme.typography.bodyMedium, color = MegaTextSecondary)
                    }
                }
            } else {
                items(topUps, key = { it.id }) { tx ->
                    MegaCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(formatInr(tx.amount), style = MaterialTheme.typography.titleMedium, color = MegaGreenPrimary)
                                Text("${tx.channel} • Ref: ${tx.referenceId}", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                Text(formatTimestamp(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
                            }
                            StatusChip(tx.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WithdrawScreen(
    profile: UserProfile,
    config: AppConfig,
    withdrawals: List<WithdrawalRequest>,
    onBack: () -> Unit,
    onBindBankCard: () -> Unit,
    onSetTxPassword: () -> Unit,
    onSubmitWithdraw: (Double, String, String) -> Unit
) {
    val hasBank = profile.bankAccountNumber.isNotBlank() && profile.bankIfsc.isNotBlank()
    val hasUpi = profile.upiId.isNotBlank()
    val hasAnyPayout = hasBank || hasUpi

    var showBindReminder by remember(hasAnyPayout) { mutableStateOf(!hasAnyPayout) }
    var amountText by remember { mutableStateOf("") }
    var txPassword by remember { mutableStateOf("") }
    var method by remember(hasBank, hasUpi) { mutableStateOf(if (hasBank) "BANK" else "UPI") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = Color.White, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Withdraw Rewards", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                Spacer(modifier = Modifier.width(48.dp))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_wallet_hero),
                        contentDescription = "Withdraw Rewards",
                        modifier = Modifier.size(100.dp).clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Available Approved Rewards Balance", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                    Text(formatInr(profile.rewardsBalance), style = MaterialTheme.typography.displaySmall, color = MegaGreenPrimary)
                    Text(
                        "Note: Pending cashback (${formatInr(profile.cashbackBalance)}) must be verified & transferred before withdrawal.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MegaTextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }

            item {
                MegaCard {
                    Text("Withdrawal Amount", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                        placeholder = { Text("Amount between ₹${config.minWithdraw.toInt()} to ₹${config.maxWithdraw.toInt()}") },
                        prefix = { Text("₹ ") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("withdraw_amount_input")
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Transaction Password", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (profile.txPasswordHash.isBlank()) {
                        OutlinedButton(onClick = onSetTxPassword, modifier = Modifier.fillMaxWidth()) {
                            Text("Set Transaction Password First", color = MegaGreenPrimary)
                        }
                    } else {
                        OutlinedTextField(
                            value = txPassword,
                            onValueChange = { txPassword = it },
                            placeholder = { Text("Enter transaction password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("withdraw_pin_input")
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Select Payout Destination", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (hasBank) method = "BANK" else showBindReminder = true
                                },
                            color = if (method == "BANK" && hasBank) MegaGreenSoft else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (method == "BANK" && hasBank) MegaGreenPrimary else Color.Transparent)
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = MegaGreenPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (hasBank) "Bank ••••${profile.bankAccountNumber.takeLast(4)}" else "Bind Bank",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    if (hasUpi) method = "UPI" else showBindReminder = true
                                },
                            color = if (method == "UPI" && hasUpi) MegaGreenSoft else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, if (method == "UPI" && hasUpi) MegaGreenPrimary else Color.Transparent)
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MegaGreenPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    if (hasUpi) profile.upiId else "Bind UPI ID",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (!hasAnyPayout) {
                                showBindReminder = true
                            } else {
                                val amt = amountText.toDoubleOrNull() ?: 0.0
                                onSubmitWithdraw(amt, method, txPassword)
                                txPassword = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_withdraw_button"),
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                    ) {
                        Text("Submit Withdrawal Request", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    }
                }
            }

            item {
                Text("Withdrawal History", style = MaterialTheme.typography.titleLarge)
            }
            if (withdrawals.isEmpty()) {
                item {
                    MegaCard {
                        Text("No withdrawal requests yet.", style = MaterialTheme.typography.bodyMedium, color = MegaTextSecondary)
                    }
                }
            } else {
                items(withdrawals, key = { it.id }) { wd ->
                    MegaCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(formatInr(wd.amount), style = MaterialTheme.typography.titleMedium, color = MegaGreenPrimary)
                                Text("${wd.method} • ${wd.destinationSummary}", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                if (wd.adminNote.isNotBlank()) {
                                    Text(wd.adminNote, style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
                                }
                                Text(formatTimestamp(wd.createdAt), style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
                            }
                            StatusChip(wd.status)
                        }
                    }
                }
            }
        }
    }

    // "Kind reminder" Modal (Matching Screenshot 2!)
    if (showBindReminder) {
        AlertDialog(
            onDismissRequest = { showBindReminder = false },
            icon = {
                Box(
                    modifier = Modifier.size(56.dp).clip(CircleShape).background(MegaGreenSoft),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.CreditCardOff, contentDescription = null, tint = MegaGreenPrimary, modifier = Modifier.size(30.dp))
                }
            },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = MegaGreenPrimary, modifier = Modifier.size(20.dp))
                    Text("Kind reminder", color = MegaGreenPrimary)
                }
            },
            text = {
                Text("You have not linked your bank card or UPI ID yet. Please link your payout account first.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showBindReminder = false
                        onBindBankCard()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Bind Bank Card")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showBindReminder = false },
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

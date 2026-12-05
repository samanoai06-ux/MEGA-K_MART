package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConfig
import com.example.data.model.Notice
import com.example.data.model.PersonalNotice
import com.example.data.model.UserProfile
import com.example.data.model.VipPlan
import com.example.data.model.WalletTransaction
import com.example.ui.components.MegaCard
import com.example.ui.components.StatusChip
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.MegaError
import com.example.ui.theme.MegaErrorSoft
import com.example.ui.theme.MegaGold
import com.example.ui.theme.MegaGoldSoft
import com.example.ui.theme.MegaGreenDark
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaGreenSoft
import com.example.ui.theme.MegaTextMuted
import com.example.ui.theme.MegaTextSecondary
import com.google.firebase.Timestamp

private sealed class UnifiedNoticeItem(val sortTs: Timestamp?) {
    data class Personal(val item: PersonalNotice) : UnifiedNoticeItem(item.createdAt)
    data class Global(val item: Notice) : UnifiedNoticeItem(item.createdAt)
}

@Composable
fun NoticeScreen(
    notices: List<Notice>,
    personalNotices: List<PersonalNotice>,
    onMarkRead: (String) -> Unit
) {
    var filterTab by remember { mutableIntStateOf(0) } // 0=All, 1=Personal, 2=Announcements
    val unreadIds = remember(personalNotices) { personalNotices.filter { !it.read }.map { it.id } }

    val items = remember(notices, personalNotices, filterTab) {
        when (filterTab) {
            1 -> personalNotices.map { UnifiedNoticeItem.Personal(it) }
            2 -> notices.map { UnifiedNoticeItem.Global(it) }
            else -> (personalNotices.map { UnifiedNoticeItem.Personal(it) } +
                notices.map { UnifiedNoticeItem.Global(it) })
                .sortedByDescending { it.sortTs ?: Timestamp(0, 0) }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(MegaGreenDark, MegaGreenPrimary)))
                .padding(horizontal = 16.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Notifications & Notices", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Text(
                        "${unreadIds.size} unread alert(s) • ${notices.size} platform announcements",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                if (unreadIds.isNotEmpty()) {
                    TextButton(
                        onClick = { unreadIds.forEach { onMarkRead(it) } }
                    ) {
                        Text("Mark all read", color = MegaGold, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Personal (${personalNotices.size})", "Announcements").forEachIndexed { idx, label ->
                FilterChip(
                    selected = filterTab == idx,
                    onClick = { filterTab = idx },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MegaGreenPrimary,
                        selectedLabelColor = Color.White
                    ),
                    modifier = Modifier.testTag("notice_filter_$idx")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (items.isEmpty()) {
                item {
                    MegaCard {
                        Text("You're all caught up!", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Order updates, daily check-ins, cashback credits, and promotions will appear here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MegaTextSecondary
                        )
                    }
                }
            } else {
                items(items) { entry ->
                    when (entry) {
                        is UnifiedNoticeItem.Personal -> {
                            val n = entry.item
                            MegaCard(
                                containerColor = if (!n.read) Color(0xFFF1F9F3) else Color.White,
                                borderColor = if (!n.read) MegaGreenPrimary.copy(alpha = 0.25f) else null,
                                onClick = { if (!n.read && n.id.isNotBlank()) onMarkRead(n.id) }
                            ) {
                                Row(verticalAlignment = Alignment.Top) {
                                    NoticeCategoryBadge(category = n.category)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(n.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            if (!n.read) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(MegaGreenPrimary)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "${n.category} • ${formatTimestamp(n.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MegaTextMuted
                                        )
                                    }
                                }
                            }
                        }

                        is UnifiedNoticeItem.Global -> {
                            val n = entry.item
                            MegaCard {
                                Row(verticalAlignment = Alignment.Top) {
                                    NoticeCategoryBadge(category = n.category)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            "Official • ${n.category} • ${formatTimestamp(n.createdAt)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MegaTextMuted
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
}

@Composable
private fun NoticeCategoryBadge(category: String) {
    val icon = when (category.uppercase()) {
        "PROMO" -> Icons.Filled.LocalOffer
        "ORDER" -> Icons.Filled.ShoppingBag
        "CASHBACK" -> Icons.Filled.Payments
        "MEMBERSHIP" -> Icons.Filled.CardMembership
        "CHECKIN" -> Icons.Filled.CheckCircle
        "LUCKY_DRAW" -> Icons.Filled.Casino
        "REFERRAL" -> Icons.Filled.Groups
        else -> Icons.Filled.Campaign
    }
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(MegaGreenSoft),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = category, tint = MegaGreenPrimary, modifier = Modifier.size(19.dp))
    }
}

@Composable
fun AccountScreen(
    profile: UserProfile,
    vipPlans: List<VipPlan>,
    transactions: List<WalletTransaction>,
    config: AppConfig,
    isAdmin: Boolean,
    onAddMoney: () -> Unit,
    onWithdraw: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenTeam: () -> Unit,
    onOpenVip: () -> Unit,
    onOpenAdmin: () -> Unit,
    onUpdateBankUpi: (holder: String, account: String, ifsc: String, upi: String) -> Unit,
    onSetTxPin: (String) -> Unit,
    onUpdateProfile: (name: String, phone: String) -> Unit,
    onSaveAddresses: (List<String>) -> Unit,
    onLogout: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var showBankDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showAddressDialog by remember { mutableStateOf(false) }
    var showTxHistoryDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showTermsDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }

    val nextVip = vipPlans.firstOrNull { it.level == profile.vipLevel + 1 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Green Account Header
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(MegaGreenDark, MegaGreenPrimary)))
                    .padding(horizontal = 16.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = profile.displayName.take(1).uppercase().ifBlank { "M" },
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = profile.displayName.ifBlank { "MEGA Member" },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Surface(color = MegaGold, shape = RoundedCornerShape(50)) {
                                    Text(
                                        text = "VIP ${profile.vipLevel}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = Color.Black,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = profile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (profile.phone.isNotBlank()) "Mobile: ${profile.phone}" else "Mobile: Not linked (Tap Edit)",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                        IconButton(onClick = { showEditProfileDialog = true }, modifier = Modifier.testTag("account_edit_profile")) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Profile", tint = Color.White)
                        }
                    }

                    // User ID & Copy
                    Surface(
                        color = Color.White.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "ID: ${profile.userId.take(12)} • Code: ${profile.referralCode}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White
                            )
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("User ID", profile.userId))
                                    onMessage("User ID copied!")
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy User ID", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // Balances row
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wallet Balance", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            Text(formatInr(profile.walletBalance), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Rewards Balance", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            Text(formatInr(profile.rewardsBalance), style = MaterialTheme.typography.titleMedium, color = Color.White)
                        }
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("Cashback", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            Text(formatInr(profile.cashbackBalance), style = MaterialTheme.typography.titleMedium, color = MegaGold)
                        }
                    }

                    // VIP progress
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Membership Tier Progress", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                            Text(
                                if (nextVip != null) "Next: ${nextVip.name}" else "Max VIP 8 Reached",
                                style = MaterialTheme.typography.labelSmall,
                                color = MegaGold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { (profile.vipLevel / 8f).coerceIn(0.08f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                            color = MegaGold,
                            trackColor = Color.White.copy(alpha = 0.25f)
                        )
                    }
                }
            }
        }

        // 4 Quick Shortcuts Card
        item {
            MegaCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    AccountShortcut(Icons.Filled.ReceiptLong, "Orders", onOpenOrders)
                    AccountShortcut(Icons.Filled.Groups, "My Team", onOpenTeam)
                    AccountShortcut(Icons.Filled.AccountBalance, "Bank / UPI") { showBankDialog = true }
                    AccountShortcut(Icons.Filled.CardMembership, "VIP Tiers", onOpenVip)
                }
            }
        }

        // Admin Access Banner (Role-gated)
        if (isAdmin) {
            item {
                MegaCard(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    containerColor = MegaGoldSoft,
                    borderColor = MegaGold,
                    onClick = onOpenAdmin
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(Color(0xFF92400E)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = "Admin Dashboard", tint = Color.White)
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Complete Admin Panel", style = MaterialTheme.typography.titleMedium, color = Color(0xFF78350F))
                            Text("Manage users, products, top-ups, withdrawals, VIP rules & QR", style = MaterialTheme.typography.bodySmall, color = Color(0xFF92400E))
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color(0xFF78350F))
                    }
                }
            }
        }

        // Wallet & Security Menu
        item {
            MegaCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Wallet & Payout Security", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                AccountMenuRow(Icons.Filled.AccountBalanceWallet, "Add Money to Wallet", "Current: ${formatInr(profile.walletBalance)}", onAddMoney)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AccountMenuRow(Icons.Filled.Payments, "Withdraw Approved Rewards", "Available: ${formatInr(profile.rewardsBalance)}", onWithdraw)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AccountMenuRow(Icons.Filled.AccountBalance, "Bank Account & UPI ID", if (profile.bankAccountNumber.isNotBlank() || profile.upiId.isNotBlank()) "Payout linked" else "Not linked yet") { showBankDialog = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AccountMenuRow(Icons.Filled.Lock, "Transaction Password (PIN)", if (profile.txPasswordHash.isNotBlank()) "Configured (SHA-256)" else "Set withdrawal PIN") { showPinDialog = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AccountMenuRow(Icons.Filled.History, "Transaction History", "${transactions.size} recorded ledger entries") { showTxHistoryDialog = true }
            }
        }

        // Shopping & Account Menu
        item {
            MegaCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text("Shopping & Support", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                AccountMenuRow(Icons.Filled.LocationOn, "Delivery Addresses", "${profile.addresses.size} saved address(es)") { showAddressDialog = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AccountMenuRow(Icons.Filled.SupportAgent, "Help & Support", "Telegram desk & email support") { showSupportDialog = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AccountMenuRow(Icons.Filled.Policy, "Privacy Policy", "Data protection & security practices") { showPrivacyDialog = true }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                AccountMenuRow(Icons.Filled.Description, "Terms & Conditions", "Membership, cashback & withdrawal policy") { showTermsDialog = true }
            }
        }

        // Logout Button
        item {
            OutlinedButton(
                onClick = { showLogoutConfirm = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(50.dp)
                    .testTag("account_logout_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MegaError.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = MegaErrorSoft)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = MegaError)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Logout", color = MegaError, style = MaterialTheme.typography.titleSmall)
            }
        }
    }

    // Bind Bank & UPI Dialog
    if (showBankDialog) {
        var holder by remember { mutableStateOf(profile.bankHolderName.ifBlank { profile.displayName }) }
        var acct by remember { mutableStateOf(profile.bankAccountNumber) }
        var ifsc by remember { mutableStateOf(profile.bankIfsc) }
        var upi by remember { mutableStateOf(profile.upiId) }

        AlertDialog(
            onDismissRequest = { showBankDialog = false },
            title = { Text("Bank Account & UPI ID") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = holder, onValueChange = { holder = it }, label = { Text("Account Holder Name") }, singleLine = true)
                    OutlinedTextField(value = acct, onValueChange = { acct = it }, label = { Text("Bank Account Number") }, singleLine = true)
                    OutlinedTextField(value = ifsc, onValueChange = { ifsc = it.uppercase() }, label = { Text("IFSC / Routing Code") }, singleLine = true)
                    OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID (e.g. name@upi)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateBankUpi(holder, acct, ifsc, upi)
                        showBankDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBankDialog = false }) { Text("Cancel") } }
        )
    }

    // Transaction Password Dialog
    if (showPinDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text("Set Transaction Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Used to authorize rewards withdrawal requests.", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                    OutlinedTextField(value = pin1, onValueChange = { pin1 = it }, label = { Text("New Password (4-32 chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                    OutlinedTextField(value = pin2, onValueChange = { pin2 = it }, label = { Text("Confirm Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (pin1 != pin2) onMessage("Passwords do not match")
                        else {
                            onSetTxPin(pin1)
                            showPinDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Update PIN") }
            },
            dismissButton = { TextButton(onClick = { showPinDialog = false }) { Text("Cancel") } }
        )
    }

    // Edit Profile Dialog
    if (showEditProfileDialog) {
        var name by remember { mutableStateOf(profile.displayName) }
        var phone by remember { mutableStateOf(profile.phone) }
        AlertDialog(
            onDismissRequest = { showEditProfileDialog = false },
            title = { Text("Edit Profile Information") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Registered Mobile Number") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(name, phone)
                        showEditProfileDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditProfileDialog = false }) { Text("Cancel") } }
        )
    }

    // Delivery Addresses Dialog
    if (showAddressDialog) {
        var newAddr by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddressDialog = false },
            title = { Text("Delivery Addresses") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (profile.addresses.isEmpty()) {
                        Text("No saved delivery addresses yet.", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                    } else {
                        profile.addresses.forEach { addr ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("• $addr", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onSaveAddresses(profile.addresses.filterNot { it == addr }) }) {
                                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove Address", tint = MegaError, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    OutlinedTextField(value = newAddr, onValueChange = { newAddr = it }, label = { Text("Add New Address") }, placeholder = { Text("Flat, Street, City, PIN") })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newAddr.trim().length >= 5) {
                            onSaveAddresses((profile.addresses + newAddr.trim()).distinct())
                            newAddr = ""
                        } else onMessage("Address must be at least 5 characters.")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddressDialog = false }) { Text("Close") } }
        )
    }

    // Transaction History Modal
    if (showTxHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showTxHistoryDialog = false },
            title = { Text("Transaction History") },
            text = {
                LazyColumn(modifier = Modifier.height(340.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (transactions.isEmpty()) {
                        item { Text("No wallet transactions recorded yet.", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary) }
                    } else {
                        items(transactions, key = { it.id }) { tx ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f), shape = RoundedCornerShape(10.dp)) {
                                Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${tx.type} • ${formatInr(tx.amount)}", style = MaterialTheme.typography.titleSmall)
                                        Text(tx.note.ifBlank { tx.channel }, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                        Text(formatTimestamp(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
                                    }
                                    StatusChip(tx.status)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showTxHistoryDialog = false }) { Text("Close") } }
        )
    }

    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Help & Support") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Telegram Support: ${config.telegramUrl}", style = MaterialTheme.typography.bodySmall)
                    Text("Support Email: ${config.supportEmail}", style = MaterialTheme.typography.bodySmall)
                    Text("All wallet top-ups and reward withdrawals are audited by the MEGA K-MART billing desk.", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(config.telegramUrl))) }
                        showSupportDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Open Telegram") }
            },
            dismissButton = { TextButton(onClick = { showSupportDialog = false }) { Text("Close") } }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Text(
                    "MEGA K-MART stores only essential profile, order, wallet, and payout binding fields protected by Firebase Authentication and strict server-side security rules. Transaction passwords are salted and SHA-256 hashed before storage.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = { TextButton(onClick = { showPrivacyDialog = false }) { Text("Understand") } }
        )
    }

    if (showTermsDialog) {
        AlertDialog(
            onDismissRequest = { showTermsDialog = false },
            title = { Text("Terms & Conditions") },
            text = {
                Text(
                    "${config.cashbackDisclosure}\n\n• Minimum/maximum wallet top-up and withdrawal limits are enforced per platform policy.\n• Pending wallet top-ups and unverified cashback cannot be withdrawn until verified.\n• Duplicate payment UTR submissions are rejected automatically.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = { TextButton(onClick = { showTermsDialog = false }) { Text("Agree") } }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Sign Out") },
            text = { Text("Are you sure you want to log out of MEGA K-MART?") },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutConfirm = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaError)
                ) { Text("Logout") }
            },
            dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AccountShortcut(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Box(
            modifier = Modifier.size(42.dp).clip(CircleShape).background(MegaGreenSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = MegaGreenPrimary, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
    }
}

@Composable
private fun AccountMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(MegaGreenSoft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = MegaGreenPrimary, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MegaTextMuted)
    }
}

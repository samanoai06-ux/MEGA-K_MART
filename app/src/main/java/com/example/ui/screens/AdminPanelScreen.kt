package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.ActivityLog
import com.example.data.model.AppConfig
import com.example.data.model.Coupon
import com.example.data.model.Notice
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.model.VipPlan
import com.example.data.model.WalletTransaction
import com.example.data.model.WithdrawalRequest
import com.example.ui.components.MegaCard
import com.example.ui.components.StatusChip
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.MegaError
import com.example.ui.theme.MegaErrorSoft
import com.example.ui.theme.MegaGoldSoft
import com.example.ui.theme.MegaGreenDark
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaGreenSoft
import com.example.ui.theme.MegaTextMuted
import com.example.ui.theme.MegaTextSecondary

@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    adminEmail: String,
    adminPasscodeHash: String,
    isPasscodeUnlocked: Boolean,
    users: List<UserProfile>,
    orders: List<Order>,
    transactions: List<WalletTransaction>,
    withdrawals: List<WithdrawalRequest>,
    products: List<Product>,
    coupons: List<Coupon>,
    vipPlans: List<VipPlan>,
    notices: List<Notice>,
    activityLogs: List<ActivityLog>,
    config: AppConfig,
    onBack: () -> Unit,
    onClaimAdminPasscode: (String, String) -> Unit,
    onUnlockAdminPasscode: (String) -> Unit,
    onLockAdminPanel: () -> Unit,
    onReviewTopUp: (WalletTransaction, Boolean, String) -> Unit,
    onReviewWithdrawal: (WithdrawalRequest, Boolean, String) -> Unit,
    onUpdateOrderStatus: (Order, String) -> Unit,
    onSaveProduct: (Product) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSaveVipPlan: (VipPlan) -> Unit,
    onPublishNotice: (String, String, String) -> Unit,
    onDeleteNotice: (String) -> Unit,
    onSaveAppConfig: (AppConfig) -> Unit,
    onToggleUserBlock: (UserProfile) -> Unit,
    onAdjustUserBalance: (UserProfile, Double, Double, String) -> Unit,
    onSeedDefaults: () -> Unit,
    onMessage: (String) -> Unit
) {
    if (!isAdmin) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            MegaCard {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = MegaError, modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Restricted Admin Area", style = MaterialTheme.typography.titleLarge)
                Text("Only authorized administrators can access platform controls.", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)) {
                    Text("Return")
                }
            }
        }
        return
    }

    if (!isPasscodeUnlocked) {
        AdminPasscodeGate(
            adminEmail = adminEmail,
            hasExistingPasscode = adminPasscodeHash.isNotBlank(),
            onBack = onBack,
            onClaimPasscode = onClaimAdminPasscode,
            onUnlockPasscode = onUnlockAdminPasscode
        )
        return
    }

    val tabs = listOf("Overview", "Payments", "Orders & Users", "Catalog", "VIP & Notices", "Settings & QR")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MegaGreenDark, shadowElevation = 4.dp) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("MEGA K-MART Admin", style = MaterialTheme.typography.titleLarge, color = Color.White)
                        Text("Role-verified console • ${users.size} users • ${orders.size} orders", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                    IconButton(onClick = onLockAdminPanel) {
                        Icon(Icons.Filled.Lock, contentDescription = "Lock Admin Panel", tint = Color.White)
                    }
                    IconButton(onClick = onSeedDefaults) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Sync Defaults", tint = Color.White)
                    }
                }
                ScrollableTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MegaGreenPrimary,
                    contentColor = Color.White,
                    edgePadding = 12.dp
                ) {
                    tabs.forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("admin_tab_$idx")
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> AdminOverviewTab(users, orders, transactions, withdrawals, activityLogs, onSeedDefaults)
            1 -> AdminPaymentsTab(transactions, withdrawals, onReviewTopUp, onReviewWithdrawal)
            2 -> AdminOrdersAndUsersTab(orders, users, onUpdateOrderStatus, onToggleUserBlock, onAdjustUserBalance)
            3 -> AdminCatalogTab(products, coupons, onSaveProduct, onDeleteProduct, onSaveCoupon, onDeleteCoupon)
            4 -> AdminVipAndNoticesTab(vipPlans, notices, onSaveVipPlan, onPublishNotice, onDeleteNotice)
            else -> AdminSettingsAndQrTab(config, onSaveAppConfig, onClaimAdminPasscode, onMessage)
        }
    }
}

@Composable
private fun AdminPasscodeGate(
    adminEmail: String,
    hasExistingPasscode: Boolean,
    onBack: () -> Unit,
    onClaimPasscode: (String, String) -> Unit,
    onUnlockPasscode: (String) -> Unit
) {
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MegaGreenDark, shadowElevation = 4.dp) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text("Admin Security Verification", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
        }

        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
            MegaCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MegaGreenPrimary, modifier = Modifier.size(30.dp))
                    Column {
                        Text(
                            if (hasExistingPasscode) "Unlock Admin Panel" else "Set Admin Panel Password",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text("Admin ID: $adminEmail", style = MaterialTheme.typography.labelMedium, color = MegaGreenPrimary)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    if (hasExistingPasscode) {
                        "Your Google Admin identity is verified. Enter your Admin Panel password to unlock console controls."
                    } else {
                        "First-time setup: Create your Admin Panel password (6–64 chars). It is salted and SHA-256 hashed in your protected admin record."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MegaTextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Admin Panel Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_unlock_password_input")
                )
                if (!hasExistingPasscode) {
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it },
                        label = { Text("Confirm Admin Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_confirm_password_input")
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        if (hasExistingPasscode) onUnlockPasscode(password)
                        else onClaimPasscode(password, confirmPassword)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag(if (hasExistingPasscode) "admin_unlock_button" else "admin_claim_passcode_button")
                ) {
                    Text(if (hasExistingPasscode) "Unlock Admin Panel" else "Save & Unlock Admin Panel", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    users: List<UserProfile>,
    orders: List<Order>,
    transactions: List<WalletTransaction>,
    withdrawals: List<WithdrawalRequest>,
    activityLogs: List<ActivityLog>,
    onSeedDefaults: () -> Unit
) {
    val context = LocalContext.current
    val activeUsers = users.count { !it.blocked }
    val totalSales = orders.sumOf { it.totalPaid }
    val approvedTopUps = transactions.filter { it.type == "TOPUP" && it.status == "SUCCESSFUL" }.sumOf { it.amount }
    val pendingTopUps = transactions.count { it.type == "TOPUP" && it.status == "PENDING" }
    val pendingWithdrawals = withdrawals.count { it.status == "PENDING" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Total Users", "${users.size}", "Active: $activeUsers", Modifier.weight(1f))
                KpiTile("Total Orders", "${orders.size}", "Sales: ${formatInr(totalSales)}", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiTile("Approved Top-Ups", formatInr(approvedTopUps), "Pending: $pendingTopUps", Modifier.weight(1f))
                KpiTile("Pending Payouts", "$pendingWithdrawals", "Total Logs: ${activityLogs.size}", Modifier.weight(1f))
            }
        }
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        val csv = buildString {
                            appendLine("MEGA K-MART ADMIN REPORT")
                            appendLine("Users,${users.size},Active,$activeUsers")
                            appendLine("Orders,${orders.size},TotalSales,${"%.2f".format(totalSales)}")
                            appendLine("ApprovedTopUps,${"%.2f".format(approvedTopUps)},PendingTopUps,$pendingTopUps,PendingWithdrawals,$pendingWithdrawals")
                            appendLine("--- RECENT TRANSACTIONS ---")
                            transactions.take(50).forEach { tx ->
                                appendLine("${tx.id},${tx.type},${tx.amount},${tx.status},${tx.referenceId}")
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "MEGA K-MART Admin Report")
                            putExtra(Intent.EXTRA_TEXT, csv)
                        }
                        context.startActivity(Intent.createChooser(intent, "Export Admin CSV Report"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                    modifier = Modifier.weight(1f).testTag("admin_export_csv")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Export CSV")
                }
                OutlinedButton(
                    onClick = onSeedDefaults,
                    border = BorderStroke(1.dp, MegaGreenPrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Sync Defaults", color = MegaGreenPrimary)
                }
            }
        }
        item { Text("Recent Audit Activity Logs", style = MaterialTheme.typography.titleMedium) }
        if (activityLogs.isEmpty()) {
            item {
                MegaCard { Text("No admin activity logs yet.", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary) }
            }
        } else {
            items(activityLogs.take(25), key = { it.id }) { log ->
                MegaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(log.action, style = MaterialTheme.typography.titleSmall, color = MegaGreenPrimary)
                        Text(formatTimestamp(log.createdAt), style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
                    }
                    Text(log.details, style = MaterialTheme.typography.bodySmall)
                    Text("By: ${log.actorEmail.ifBlank { log.actorUid }}", style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
                }
            }
        }
    }
}

@Composable
private fun KpiTile(title: String, value: String, sub: String, modifier: Modifier = Modifier) {
    MegaCard(modifier = modifier, containerColor = Color.White) {
        Text(title, style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MegaGreenPrimary)
        Text(sub, style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
    }
}

@Composable
private fun AdminPaymentsTab(
    transactions: List<WalletTransaction>,
    withdrawals: List<WithdrawalRequest>,
    onReviewTopUp: (WalletTransaction, Boolean, String) -> Unit,
    onReviewWithdrawal: (WithdrawalRequest, Boolean, String) -> Unit
) {
    val topUps = transactions.filter { it.type == "TOPUP" }
    var subFilter by remember { mutableIntStateOf(0) } // 0=TopUps, 1=Withdrawals

    Column(modifier = Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = subFilter == 0,
                onClick = { subFilter = 0 },
                label = { Text("Top-Ups (${topUps.count { it.status == "PENDING" }} pending)") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MegaGreenPrimary, selectedLabelColor = Color.White)
            )
            FilterChip(
                selected = subFilter == 1,
                onClick = { subFilter = 1 },
                label = { Text("Withdrawals (${withdrawals.count { it.status == "PENDING" }} pending)") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MegaGreenPrimary, selectedLabelColor = Color.White)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (subFilter == 0) {
                items(topUps, key = { it.id }) { tx ->
                    MegaCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${tx.userName} • ${formatInr(tx.amount)}", style = MaterialTheme.typography.titleSmall)
                                Text("${tx.channel} • Ref: ${tx.referenceId}", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                Text(formatTimestamp(tx.createdAt), style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
                            }
                            StatusChip(tx.status)
                        }
                        if (tx.status == "PENDING") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onReviewTopUp(tx, true, "Verified by Admin") },
                                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Approve") }
                                OutlinedButton(
                                    onClick = { onReviewTopUp(tx, false, "Reference not matched") },
                                    border = BorderStroke(1.dp, MegaError),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = MegaErrorSoft),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Reject", color = MegaError) }
                            }
                        }
                    }
                }
            } else {
                items(withdrawals, key = { it.id }) { wd ->
                    MegaCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${wd.userName} • ${formatInr(wd.amount)}", style = MaterialTheme.typography.titleSmall)
                                Text("${wd.method} • ${wd.destinationSummary}", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                Text(formatTimestamp(wd.createdAt), style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
                            }
                            StatusChip(wd.status)
                        }
                        if (wd.status == "PENDING") {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onReviewWithdrawal(wd, true, "Payout released") },
                                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Approve") }
                                OutlinedButton(
                                    onClick = { onReviewWithdrawal(wd, false, "Payout returned to balance") },
                                    border = BorderStroke(1.dp, MegaError),
                                    colors = ButtonDefaults.outlinedButtonColors(containerColor = MegaErrorSoft),
                                    modifier = Modifier.weight(1f)
                                ) { Text("Reject & Refund", color = MegaError) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminOrdersAndUsersTab(
    orders: List<Order>,
    users: List<UserProfile>,
    onUpdateOrderStatus: (Order, String) -> Unit,
    onToggleUserBlock: (UserProfile) -> Unit,
    onAdjustUserBalance: (UserProfile, Double, Double, String) -> Unit
) {
    var subFilter by remember { mutableIntStateOf(0) } // 0=Orders, 1=Users
    var adjustTarget by remember { mutableStateOf<UserProfile?>(null) }
    val orderStatuses = listOf("PLACED", "CONFIRMED", "PACKED", "SHIPPED", "DELIVERED", "CANCELLED")

    Column(modifier = Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = subFilter == 0,
                onClick = { subFilter = 0 },
                label = { Text("Orders (${orders.size})") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MegaGreenPrimary, selectedLabelColor = Color.White)
            )
            FilterChip(
                selected = subFilter == 1,
                onClick = { subFilter = 1 },
                label = { Text("Users (${users.size})") },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MegaGreenPrimary, selectedLabelColor = Color.White)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (subFilter == 0) {
                items(orders, key = { it.id }) { order ->
                    MegaCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("#${order.id.take(8).uppercase()} • ${order.userName}", style = MaterialTheme.typography.titleSmall)
                            StatusChip(order.status)
                        }
                        Text("Paid: ${formatInr(order.totalPaid)} • ${order.deliveryAddress}", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(orderStatuses) { status ->
                                FilterChip(
                                    selected = order.status == status,
                                    onClick = { onUpdateOrderStatus(order, status) },
                                    label = { Text(status, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = MegaGreenSoft, selectedLabelColor = MegaGreenDark)
                                )
                            }
                        }
                    }
                }
            } else {
                items(users, key = { it.userId }) { u ->
                    MegaCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.displayName} (VIP ${u.vipLevel})", style = MaterialTheme.typography.titleSmall)
                                Text(u.email, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                Text("Wallet: ${formatInr(u.walletBalance)} • Rewards: ${formatInr(u.rewardsBalance)}", style = MaterialTheme.typography.labelSmall, color = MegaGreenPrimary)
                            }
                            StatusChip(if (u.blocked) "BLOCKED" else "ACTIVE")
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { adjustTarget = u }, modifier = Modifier.weight(1f)) {
                                Text("Adjust Balance")
                            }
                            Button(
                                onClick = { onToggleUserBlock(u) },
                                colors = ButtonDefaults.buttonColors(containerColor = if (u.blocked) MegaGreenPrimary else MegaError),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (u.blocked) "Unblock" else "Block")
                            }
                        }
                    }
                }
            }
        }
    }

    adjustTarget?.let { target ->
        var walletDelta by remember { mutableStateOf("0") }
        var rewardsDelta by remember { mutableStateOf("0") }
        var reason by remember { mutableStateOf("Admin manual adjustment") }
        AlertDialog(
            onDismissRequest = { adjustTarget = null },
            title = { Text("Adjust Balance: ${target.displayName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = walletDelta,
                        onValueChange = { walletDelta = it },
                        label = { Text("Wallet Delta (+/- ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = rewardsDelta,
                        onValueChange = { rewardsDelta = it },
                        label = { Text("Rewards Delta (+/- ₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAdjustUserBalance(
                            target,
                            walletDelta.toDoubleOrNull() ?: 0.0,
                            rewardsDelta.toDoubleOrNull() ?: 0.0,
                            reason
                        )
                        adjustTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { adjustTarget = null }) { Text("Cancel") } }
        )
    }
}

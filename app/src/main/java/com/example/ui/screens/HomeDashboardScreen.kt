package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MegaKMartRepository
import com.example.data.model.AppConfig
import com.example.data.model.Notice
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.ui.components.MegaCard
import com.example.ui.components.MegaKMartLogoBadge
import com.example.ui.components.formatInr
import com.example.ui.theme.MegaGold
import com.example.ui.theme.MegaGoldSoft
import com.example.ui.theme.MegaGreenDark
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaGreenSoft
import com.example.ui.theme.MegaTextMuted
import com.example.ui.theme.MegaTextSecondary

@Composable
fun HomeDashboardScreen(
    profile: UserProfile,
    config: AppConfig,
    featuredProducts: List<Product>,
    latestNotices: List<Notice>,
    cartCount: Int,
    isAdmin: Boolean,
    onAddMoney: () -> Unit,
    onWithdraw: () -> Unit,
    onMyTeam: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenAdmin: () -> Unit,
    onClaimCheckIn: () -> Unit,
    onClaimCashback: () -> Unit,
    onOpenLuckyDraw: () -> Unit,
    onOpenTasks: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenNotices: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val today = MegaKMartRepository.todayKey()
    val checkedInToday = profile.lastCheckInDate == today
    val referralLink = "https://megakmart.app/?invite=${profile.referralCode}"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top Brand Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MegaKMartLogoBadge()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isAdmin) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable(onClick = onOpenAdmin)
                                .testTag("home_admin_button"),
                            color = MegaGoldSoft
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.AdminPanelSettings,
                                    contentDescription = "Admin Panel",
                                    tint = Color(0xFF92400E),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    "Admin",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF92400E)
                                )
                            }
                        }
                    }
                    Surface(
                        color = MegaGreenSoft,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = "VIP ${profile.vipLevel}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MegaGreenPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                    IconButton(onClick = onOpenCart, modifier = Modifier.testTag("home_cart_button")) {
                        BadgedBox(badge = {
                            if (cartCount > 0) Badge { Text(cartCount.toString()) }
                        }) {
                            Icon(Icons.Filled.ShoppingCart, contentDescription = "Cart", tint = MegaGreenPrimary)
                        }
                    }
                }
            }
        }

        // Hero Green Balance Card (Matching Screenshot 4)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(MegaGreenPrimary, MegaGreenDark)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        BalanceStat(
                            label = "Wallet Balance",
                            value = formatInr(profile.walletBalance),
                            modifier = Modifier.weight(1f)
                        )
                        BalanceStat(
                            label = "Rewards Balance",
                            value = formatInr(profile.rewardsBalance),
                            modifier = Modifier.weight(1f)
                        )
                        BalanceStat(
                            label = "Cashback Balance",
                            value = formatInr(profile.cashbackBalance),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (profile.cashbackBalance >= 1.0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onClaimCashback)
                        ) {
                            Text(
                                text = "Tap to transfer ${formatInr(profile.cashbackBalance)} verified cashback to Withdraw Balance →",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        HeroQuickAction(
                            icon = Icons.Filled.AccountBalanceWallet,
                            label = "Add Money",
                            tag = "hero_add_money",
                            onClick = onAddMoney
                        )
                        HeroQuickAction(
                            icon = Icons.Filled.Payments,
                            label = "Withdraw",
                            tag = "hero_withdraw",
                            onClick = onWithdraw
                        )
                        HeroQuickAction(
                            icon = Icons.Filled.Groups,
                            label = "My Team",
                            tag = "hero_my_team",
                            onClick = onMyTeam
                        )
                        HeroQuickAction(
                            icon = Icons.AutoMirrored.Filled.Send,
                            label = "Telegram",
                            tag = "hero_telegram",
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(config.telegramUrl)))
                                }.onFailure {
                                    onMessage("Telegram support: ${config.telegramUrl}")
                                }
                            }
                        )
                    }
                }
            }
        }

        // Announcement Banner
        if (config.announcementBanner.isNotBlank()) {
            item {
                Surface(
                    color = MegaGreenSoft,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MegaGreenPrimary.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenNotices)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Filled.Campaign, contentDescription = "Announcement", tint = MegaGreenPrimary)
                        Text(
                            text = config.announcementBanner,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MegaGreenDark,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // My Team / Referral Banner Card (Screenshot 4)
        item {
            MegaCard(
                containerColor = Color(0xFFF6FAF7),
                borderColor = MegaGreenPrimary.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("My Team", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = referralLink,
                            style = MaterialTheme.typography.bodySmall,
                            color = MegaTextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("Referral Link", referralLink))
                                    onMessage("Referral link copied!")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("home_copy_referral")
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy", style = MaterialTheme.typography.labelLarge)
                            }
                            OutlinedButton(
                                onClick = onMyTeam,
                                shape = RoundedCornerShape(50),
                                border = BorderStroke(1.dp, MegaGreenPrimary),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("home_go_team")
                            ) {
                                Text("Go To", color = MegaGreenPrimary, style = MaterialTheme.typography.labelLarge)
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MegaGreenPrimary, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(MegaGreenSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Groups, contentDescription = "My Team", tint = MegaGreenPrimary, modifier = Modifier.size(34.dp))
                    }
                }
            }
        }

        // Daily Check-in Card (Screenshot 4)
        item {
            MegaCard(
                containerColor = Color(0xFFECF7EE),
                borderColor = MegaGreenPrimary.copy(alpha = 0.16f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sign in to receive rewards", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Daily check-in credits ${formatInr(config.dailyCheckInReward)} • Streak: ${profile.checkInStreak} day(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MegaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onClaimCheckIn,
                            enabled = !checkedInToday,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MegaGreenPrimary,
                                disabledContainerColor = MegaGreenPrimary.copy(alpha = 0.4f)
                            ),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("home_checkin_button")
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (checkedInToday) "Checked in Today" else "Sign in now")
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_wallet_hero),
                        contentDescription = "Daily Check-in Rewards",
                        modifier = Modifier
                            .size(80.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        // Lucky Draw Card (Screenshot 4)
        item {
            MegaCard(
                containerColor = Color.White,
                borderColor = MegaGreenPrimary.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lucky Draw", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Spin the lucky wheel daily for instant shopping rewards up to ₹200!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MegaTextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onOpenLuckyDraw,
                            colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("home_lucky_draw_button")
                        ) {
                            Text("Go To")
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.img_rewards_treasure),
                        contentDescription = "Lucky Draw Wheel",
                        modifier = Modifier
                            .size(92.dp)
                            .clip(RoundedCornerShape(14.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }

        // Shopping Task Rewards Card
        item {
            MegaCard(
                containerColor = Color(0xFFF3F6FC),
                borderColor = MegaGreenPrimary.copy(alpha = 0.14f),
                onClick = onOpenTasks
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Shopping Task Rewards", style = MaterialTheme.typography.titleLarge)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${profile.completedTaskIds.size}/4 tasks completed • Earn up to ₹190 bonus",
                            style = MaterialTheme.typography.bodySmall,
                            color = MegaTextSecondary
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MegaGreenPrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.TaskAlt, contentDescription = "Open Tasks", tint = Color.White)
                    }
                }
            }
        }

        // Featured Shopping Deals
        if (featuredProducts.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Featured Offers", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "View Shop →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MegaGreenPrimary,
                        modifier = Modifier.clickable(onClick = onOpenShop)
                    )
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(featuredProducts.take(6)) { product ->
                        Surface(
                            modifier = Modifier
                                .width(190.dp)
                                .clickable(onClick = onOpenShop),
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            shadowElevation = 2.dp
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Surface(
                                    color = MegaGreenSoft,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = product.category,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MegaGreenPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = product.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = formatInr(product.discountedPrice),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MegaGreenPrimary
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = formatInr(product.originalPrice),
                                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                        color = MegaTextMuted
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Star, contentDescription = null, tint = MegaGold, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("${product.rating} • ${product.stock} left", style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Latest Announcements Preview
        if (latestNotices.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Latest Updates", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "All Notices →",
                        style = MaterialTheme.typography.labelLarge,
                        color = MegaGreenPrimary,
                        modifier = Modifier.clickable(onClick = onOpenNotices)
                    )
                }
            }
            items(latestNotices.take(2)) { notice ->
                MegaCard(onClick = onOpenNotices) {
                    Text(notice.title, style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(notice.body, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun BalanceStat(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.86f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HeroQuickAction(
    icon: ImageVector,
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.MegaKMartRepository
import com.example.data.model.AppConfig
import com.example.data.model.ReferralRecord
import com.example.data.model.ShoppingTask
import com.example.data.model.UserProfile
import com.example.ui.components.MegaCard
import com.example.ui.components.formatInr
import com.example.ui.theme.MegaGold
import com.example.ui.theme.MegaGoldSoft
import com.example.ui.theme.MegaGreenBright
import com.example.ui.theme.MegaGreenDark
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaGreenSoft
import com.example.ui.theme.MegaTextMuted
import com.example.ui.theme.MegaTextSecondary
import kotlinx.coroutines.launch
import kotlin.random.Random

@Composable
fun RewardsHubScreen(
    profile: UserProfile,
    config: AppConfig,
    tasks: List<ShoppingTask>,
    onClaimCheckIn: () -> Unit,
    onSpinWin: (Double, String) -> Unit,
    onClaimTask: (ShoppingTask) -> Unit,
    onClaimCashback: () -> Unit,
    onOpenTeam: () -> Unit,
    onWithdraw: () -> Unit
) {
    val today = MegaKMartRepository.todayKey()
    val checkedInToday = profile.lastCheckInDate == today
    val spunToday = profile.lastSpinDate == today

    val wheelPrizes = remember {
        listOf(
            "₹5" to 5.0,
            "₹15" to 15.0,
            "₹25" to 25.0,
            "Try Again" to 0.0,
            "₹50" to 50.0,
            "₹10" to 10.0,
            "₹100" to 100.0,
            "₹200" to 200.0
        )
    }
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .background(Brush.linearGradient(listOf(MegaGreenPrimary, MegaGreenDark)))
                        .padding(18.dp)
                ) {
                    Text("Rewards & Lucky Draw Hub", style = MaterialTheme.typography.headlineSmall, color = Color.White)
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Approved Rewards", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            Text(formatInr(profile.rewardsBalance), style = MaterialTheme.typography.headlineMedium, color = Color.White)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Pending Cashback", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                            Text(formatInr(profile.cashbackBalance), style = MaterialTheme.typography.headlineSmall, color = MegaGold)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onWithdraw,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Withdraw", color = MegaGreenPrimary)
                        }
                        if (profile.cashbackBalance >= 1.0) {
                            OutlinedButton(
                                onClick = onClaimCashback,
                                border = BorderStroke(1.dp, Color.White),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Claim Cashback", color = Color.White)
                            }
                        } else {
                            OutlinedButton(
                                onClick = onOpenTeam,
                                border = BorderStroke(1.dp, Color.White),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("My Team", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // Daily Check-in
        item {
            MegaCard(containerColor = Color(0xFFECF7EE)) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Daily Check-In Streak: ${profile.checkInStreak} Days", style = MaterialTheme.typography.titleMedium)
                        Text("Earn ${formatInr(config.dailyCheckInReward)} every day", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                    }
                    Button(
                        onClick = onClaimCheckIn,
                        enabled = !checkedInToday,
                        colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(if (checkedInToday) "Claimed" else "Check In")
                    }
                }
            }
        }

        // Animated Lucky Wheel
        item {
            MegaCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Casino, contentDescription = null, tint = MegaGreenPrimary)
                    Text("Daily Lucky Wheel", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    if (spunToday) "Today's spin completed! Come back tomorrow." else "Spin once daily to win up to ₹200 bonus rewards.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MegaTextSecondary
                )
                Spacer(modifier = Modifier.height(14.dp))

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Box(modifier = Modifier.size(210.dp), contentAlignment = Alignment.TopCenter) {
                        Canvas(modifier = Modifier.size(200.dp).align(Alignment.Center)) {
                            val sliceAngle = 360f / wheelPrizes.size
                            rotate(rotation.value) {
                                wheelPrizes.forEachIndexed { idx, _ ->
                                    val color = if (idx % 2 == 0) MegaGreenPrimary else MegaGold
                                    drawArc(
                                        color = color,
                                        startAngle = idx * sliceAngle - 90f,
                                        sweepAngle = sliceAngle,
                                        useCenter = true,
                                        size = Size(size.width, size.height)
                                    )
                                }
                                drawCircle(color = Color.White, radius = size.minDimension * 0.14f)
                            }
                        }
                        // Top pointer triangle
                        Canvas(modifier = Modifier.size(22.dp)) {
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                lineTo(size.width, 0f)
                                lineTo(size.width / 2f, size.height)
                                close()
                            }
                            drawPath(path, color = Color(0xFFB91C1C))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Prizes: ${wheelPrizes.joinToString(" • ") { it.first }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MegaTextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (isSpinning || spunToday) return@Button
                        isSpinning = true
                        val winningIdx = Random.nextInt(wheelPrizes.size)
                        val sliceAngle = 360f / wheelPrizes.size
                        val targetAngle = rotation.value + 1440f + (360f - (winningIdx * sliceAngle + sliceAngle / 2f))
                        scope.launch {
                            rotation.animateTo(
                                targetValue = targetAngle,
                                animationSpec = tween(durationMillis = 2200, easing = FastOutSlowInEasing)
                            )
                            isSpinning = false
                            val (label, amt) = wheelPrizes[winningIdx]
                            onSpinWin(amt, label)
                        }
                    },
                    enabled = !spunToday && !isSpinning,
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("spin_wheel_button"),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) {
                    Text(if (isSpinning) "Spinning..." else if (spunToday) "Spun Today" else "Spin Lucky Wheel")
                }
            }
        }

        // Shopping Task Rewards
        item {
            Text("Shopping Task Rewards", style = MaterialTheme.typography.titleLarge)
        }
        items(tasks, key = { it.id }) { task ->
            val claimed = profile.completedTaskIds.contains(task.id)
            val eligible = task.isEligible(profile)
            MegaCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (claimed) MegaGreenSoft else MegaGoldSoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (claimed) Icons.Filled.CheckCircle else Icons.Filled.TaskAlt,
                                contentDescription = null,
                                tint = if (claimed) MegaGreenPrimary else Color(0xFFB45309)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(task.title, style = MaterialTheme.typography.titleSmall)
                            Text(task.subtitle, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                            Text("+${formatInr(task.rewardAmount)} Reward", style = MaterialTheme.typography.labelSmall, color = MegaGreenPrimary)
                        }
                    }
                    Button(
                        onClick = { onClaimTask(task) },
                        enabled = eligible && !claimed,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            when {
                                claimed -> "Claimed"
                                eligible -> "Claim"
                                else -> "Locked"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ReferralTeamScreen(
    profile: UserProfile,
    config: AppConfig,
    team: List<ReferralRecord>,
    onBack: () -> Unit,
    onApplyReferralCode: (String) -> Unit,
    onClaimCommissions: () -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val referralLink = "https://megakmart.app/?invite=${profile.referralCode}"
    val totalCommission = team.sumOf { it.totalCommissionEarned }
    val claimableCommission = team.sumOf { (it.totalCommissionEarned - it.claimedCommission).coerceAtLeast(0.0) }
    val activeMembers = team.count { it.activeMember }
    var inviteCodeInput by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().background(MegaGreenPrimary)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Text("My Team & Referrals", style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.width(48.dp))
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Total Commission Card (Screenshot 3)
            item {
                MegaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Total Commission", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                            Text(formatInr(totalCommission), style = MaterialTheme.typography.displaySmall, color = MegaGreenPrimary)
                            if (claimableCommission >= 1.0) {
                                Text("Unclaimed: ${formatInr(claimableCommission)}", style = MaterialTheme.typography.labelSmall, color = MegaGreenDark)
                            }
                        }
                        if (claimableCommission >= 1.0) {
                            Button(
                                onClick = onClaimCommissions,
                                colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text("Claim")
                            }
                        } else {
                            Icon(Icons.Filled.CardGiftcard, contentDescription = null, tint = MegaGold, modifier = Modifier.size(40.dp))
                        }
                    }
                }
            }

            // Share Referral Link Card (Screenshot 3)
            item {
                MegaCard {
                    Text("Share your referral link and start earning", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Code: ${profile.referralCode}", style = MaterialTheme.typography.titleMedium, color = MegaGreenPrimary)
                    Text(referralLink, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Referral Link", referralLink))
                                onMessage("Referral link copied!")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Link")
                        }
                        OutlinedButton(
                            onClick = {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Join MEGA K-MART with my invite code ${profile.referralCode} and unlock VIP shopping rewards: $referralLink"
                                    )
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share Referral Link"))
                            },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MegaGreenPrimary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Share, contentDescription = null, tint = MegaGreenPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share", color = MegaGreenPrimary)
                        }
                    }
                }
            }

            // Team Summary Bar (Screenshot 3)
            item {
                MegaCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${team.size}", style = MaterialTheme.typography.titleLarge)
                            Text("Team Size", style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$activeMembers", style = MaterialTheme.typography.titleLarge, color = MegaGreenPrimary)
                            Text("Active", style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val totalRate = (config.referralL1Rate + config.referralL2Rate + config.referralL3Rate).toInt()
                            Text("$totalRate%", style = MaterialTheme.typography.titleLarge)
                            Text("Max Rate", style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
                        }
                    }
                }
            }

            // 3-Tier Medal Cards (Screenshot 3)
            item {
                val l1 = team.filter { it.level == 1L }
                val l2 = team.filter { it.level == 2L }
                val l3 = team.filter { it.level == 3L }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TierMedalCard("Level 1", "${l1.size}/${l1.count { it.activeMember }}", "${config.referralL1Rate.toInt()}%", l1.sumOf { it.totalCommissionEarned }, Color(0xFF94A3B8), Modifier.weight(1f))
                    TierMedalCard("Level 2", "${l2.size}/${l2.count { it.activeMember }}", "${config.referralL2Rate.toInt()}%", l2.sumOf { it.totalCommissionEarned }, Color(0xFFB45309), Modifier.weight(1f))
                    TierMedalCard("Level 3", "${l3.size}/${l3.count { it.activeMember }}", "${config.referralL3Rate.toInt()}%", l3.sumOf { it.totalCommissionEarned }, MegaGold, Modifier.weight(1f))
                }
            }

            // Optional Inviter Code Binding
            if (profile.referredByCode.isBlank()) {
                item {
                    MegaCard {
                        Text("Have an Inviter's Referral Code?", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = inviteCodeInput,
                                onValueChange = { inviteCodeInput = it.uppercase() },
                                placeholder = { Text("Enter code (e.g. MK1234)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { onApplyReferralCode(inviteCodeInput) },
                                colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                            ) {
                                Text("Link")
                            }
                        }
                    }
                }
            }

            // Disclosure
            item {
                Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(12.dp)) {
                    Text(
                        text = config.cashbackDisclosure,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Team Details List
            item {
                Text("Team Details (${team.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
            }
            if (team.isEmpty()) {
                item {
                    MegaCard {
                        Text("Invite friends using your link to build your team.", style = MaterialTheme.typography.bodyMedium, color = MegaTextSecondary)
                    }
                }
            } else {
                items(team, key = { it.id }) { member ->
                    MegaCard {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column {
                                Text("${member.maskedName} (Level ${member.level})", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "VIP ${member.vipLevel} • ${if (member.activeMember) "Active Buyer" else "Registered"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MegaTextSecondary
                                )
                            }
                            Text(
                                "+${formatInr(member.totalCommissionEarned)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MegaGreenPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TierMedalCard(
    title: String,
    regActive: String,
    rate: String,
    income: Double,
    medalColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Filled.EmojiEvents, contentDescription = title, tint = medalColor, modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(title, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
            Text("Reg/Active", style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
            Text(regActive, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text("Rate", style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
            Text(rate, style = MaterialTheme.typography.titleSmall, color = MegaGreenPrimary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(formatInr(income), style = MaterialTheme.typography.labelMedium, color = MegaGreenDark)
        }
    }
}

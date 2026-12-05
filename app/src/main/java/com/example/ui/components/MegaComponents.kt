package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.CardGiftcard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.MegaError
import com.example.ui.theme.MegaErrorSoft
import com.example.ui.theme.MegaGold
import com.example.ui.theme.MegaGoldSoft
import com.example.ui.theme.MegaGreenDark
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaGreenSoft
import com.example.ui.theme.MegaInfo
import com.example.ui.theme.MegaSuccess
import com.example.ui.theme.MegaTextMuted
import com.example.ui.theme.MegaTextSecondary
import com.example.ui.theme.MegaWarning
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

fun formatInr(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "₹${nf.format(amount)}"
}

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Just now"
    return SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(ts.toDate())
}

@Composable
fun MegaKMartLogoBadge(modifier: Modifier = Modifier, lightOnDark: Boolean = false) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(
                    Brush.linearGradient(
                        if (lightOnDark) listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.10f))
                        else listOf(MegaGreenPrimary, MegaGreenDark)
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.ShoppingBag,
                contentDescription = "MEGA K-MART Logo",
                tint = if (lightOnDark) MegaGold else Color.White,
                modifier = Modifier.size(21.dp)
            )
        }
        Column {
            Text(
                text = "MEGA K-MART",
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                ),
                color = if (lightOnDark) Color.White else MegaGreenPrimary
            )
            Text(
                text = "PREMIUM REWARDS",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.1.sp),
                color = if (lightOnDark) Color.White.copy(alpha = 0.8f) else MegaTextSecondary
            )
        }
    }
}

@Composable
fun MegaCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = modifier
        .fillMaxWidth()
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = borderColor?.let { BorderStroke(1.dp, it) }
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun StatusChip(status: String, modifier: Modifier = Modifier) {
    val upper = status.uppercase(Locale.ROOT)
    val (bg, fg) = when (upper) {
        "SUCCESSFUL", "APPROVED", "DELIVERED", "ACTIVE" -> MegaGreenSoft to MegaSuccess
        "PENDING", "PLACED", "CONFIRMED" -> MegaGoldSoft to MegaWarning
        "PACKED", "SHIPPED" -> Color(0xFFE0F2FE) to MegaInfo
        "REJECTED", "CANCELLED", "BLOCKED" -> MegaErrorSoft to MegaError
        else -> MaterialTheme.colorScheme.surfaceVariant to MegaTextSecondary
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = upper,
            color = fg,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun OfficialQrPreview(officialQrUrl: String, modifier: Modifier = Modifier) {
    val decodedBitmap = remember(officialQrUrl) {
        if (officialQrUrl.startsWith("data:image")) {
            try {
                val base64Part = officialQrUrl.substringAfter("base64,", "")
                if (base64Part.isNotBlank()) {
                    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                } else null
            } catch (_: Exception) {
                null
            }
        } else null
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, MegaGreenPrimary.copy(alpha = 0.25f))
    ) {
        when {
            decodedBitmap != null -> Image(
                bitmap = decodedBitmap,
                contentDescription = "Official Payment QR Code",
                modifier = Modifier.padding(10.dp),
                contentScale = ContentScale.Fit
            )
            officialQrUrl.startsWith("http") -> AsyncImage(
                model = officialQrUrl,
                contentDescription = "Official Payment QR Code",
                modifier = Modifier.padding(10.dp),
                contentScale = ContentScale.Fit
            )
            else -> Image(
                painter = painterResource(id = R.drawable.img_official_qr),
                contentDescription = "Official MEGA K-MART Payment QR Code",
                modifier = Modifier.padding(10.dp),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
fun FloatingSupportRail(
    onTelegramClick: () -> Unit,
    onTasksClick: () -> Unit,
    onSupportClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.shadow(6.dp, RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp)),
        shape = RoundedCornerShape(topStart = 22.dp, bottomStart = 22.dp),
        color = Color.White.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MegaGreenSoft)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            listOf(
                Triple(Icons.AutoMirrored.Filled.Send, "Telegram Support", onTelegramClick),
                Triple(Icons.Filled.TaskAlt, "Shopping Tasks", onTasksClick),
                Triple(Icons.Filled.SupportAgent, "Help Center", onSupportClick)
            ).forEach { (icon, desc, action) ->
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MegaGreenPrimary)
                        .clickable(onClick = action),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = desc,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

enum class MainTab(val label: String) {
    HOME("Home"),
    SHOP("Shop"),
    REWARDS("Rewards"),
    NOTICE("Notice"),
    ACCOUNT("Account")
}

@Composable
fun MegaBottomNavigationBar(
    currentTab: MainTab,
    unreadCount: Int,
    onTabSelected: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(12.dp),
        color = Color.White
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .height(66.dp)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = currentTab == tab
                val isCenter = tab == MainTab.REWARDS
                if (isCenter) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("nav_tab_rewards")
                            .clickable { onTabSelected(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(y = (-6).dp)
                                .size(44.dp)
                                .shadow(6.dp, CircleShape)
                                .clip(CircleShape)
                                .background(if (selected) MegaGreenDark else MegaGreenPrimary)
                                .border(2.5.dp, Color.White, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (selected) Icons.Filled.CardGiftcard else Icons.Outlined.CardGiftcard,
                                contentDescription = tab.label,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MegaGreenPrimary else MegaTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.offset(y = (-4).dp)
                        )
                    }
                } else {
                    val icon = when (tab) {
                        MainTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                        MainTab.SHOP -> if (selected) Icons.Filled.ShoppingBag else Icons.Outlined.ShoppingBag
                        MainTab.NOTICE -> if (selected) Icons.Filled.Notifications else Icons.Outlined.Notifications
                        MainTab.ACCOUNT -> if (selected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle
                        MainTab.REWARDS -> Icons.Filled.CardGiftcard
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("nav_tab_${tab.name.lowercase()}")
                            .clickable { onTabSelected(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        if (tab == MainTab.NOTICE && unreadCount > 0) {
                            BadgedBox(badge = { Badge { Text(unreadCount.coerceAtMost(99).toString()) } }) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = tab.label,
                                    tint = if (selected) MegaGreenPrimary else MegaTextMuted,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (selected) MegaGreenPrimary else MegaTextMuted,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) MegaGreenPrimary else MegaTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

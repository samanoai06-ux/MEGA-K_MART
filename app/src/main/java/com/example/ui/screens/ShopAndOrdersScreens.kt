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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.CardMembership
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppConfig
import com.example.data.model.CartItem
import com.example.data.model.Coupon
import com.example.data.model.Order
import com.example.data.model.Product
import com.example.data.model.UserProfile
import com.example.data.model.VipPlan
import com.example.ui.components.MegaCard
import com.example.ui.components.StatusChip
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.theme.MegaGold
import com.example.ui.theme.MegaGoldSoft
import com.example.ui.theme.MegaGreenDark
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaGreenSoft
import com.example.ui.theme.MegaTextMuted
import com.example.ui.theme.MegaTextSecondary
import kotlin.math.min
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopScreen(
    profile: UserProfile,
    config: AppConfig,
    products: List<Product>,
    vipPlans: List<VipPlan>,
    coupons: List<Coupon>,
    orders: List<Order>,
    cart: List<CartItem>,
    initialSection: Int = 0,
    onAddToCart: (Product) -> Unit,
    onUpdateCartQty: (Product, Int) -> Unit,
    onCheckoutCart: (Coupon?, String) -> Unit,
    onBuyNowSingle: (Product, Coupon?, String) -> Unit,
    onUpgradeVip: (VipPlan) -> Unit,
    onSaveAddresses: (List<String>) -> Unit,
    onAddMoney: () -> Unit
) {
    var selectedSection by remember(initialSection) { mutableIntStateOf(initialSection) } // 0=Catalog, 1=VIP Plans, 2=Orders
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("All") }
    var detailProduct by remember { mutableStateOf<Product?>(null) }
    var showCartSheet by remember { mutableStateOf(false) }
    var buyNowProduct by remember { mutableStateOf<Product?>(null) }

    val categories = remember(products) {
        listOf("All") + products.map { it.category }.distinct().sorted()
    }
    val filteredProducts = remember(products, searchQuery, selectedCategory) {
        products.filter { it.active }.filter { p ->
            (selectedCategory == "All" || p.category == selectedCategory) &&
                (searchQuery.isBlank() ||
                    p.name.contains(searchQuery, ignoreCase = true) ||
                    p.description.contains(searchQuery, ignoreCase = true))
        }
    }

    val currentVip = vipPlans.firstOrNull { it.level == profile.vipLevel }

    Column(modifier = Modifier.fillMaxSize()) {
        // Green Header + Overlapping Rounded Switcher (Inspired by Screenshot 5)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(MegaGreenDark, MegaGreenPrimary)))
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = when (selectedSection) {
                            0 -> "Shopping Catalog"
                            1 -> "VIP Membership Tiers"
                            else -> "Order History & Tracking"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Wallet: ${formatInr(profile.walletBalance)} • VIP ${profile.vipLevel} (${currentVip?.discountPercent?.toInt() ?: 0}% OFF)",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
                IconButton(onClick = { showCartSheet = true }, modifier = Modifier.testTag("shop_cart_button")) {
                    BadgedBox(badge = {
                        val count = cart.sumOf { it.quantity }
                        if (count > 0) Badge { Text(count.toString()) }
                    }) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = "Open Cart", tint = Color.White)
                    }
                }
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .offset(y = (-16).dp),
            shape = RoundedCornerShape(16.dp),
            color = Color.White,
            shadowElevation = 4.dp
        ) {
            Row(modifier = Modifier.padding(6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    Triple(0, "Products", Icons.Filled.ShoppingBag),
                    Triple(1, "VIP Plans", Icons.Filled.CardMembership),
                    Triple(2, "Orders (${orders.size})", Icons.Filled.ReceiptLong)
                ).forEach { (idx, title, icon) ->
                    val active = selectedSection == idx
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedSection = idx }
                            .testTag("shop_subtab_$idx"),
                        color = if (active) MegaGreenSoft else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (active) MegaGreenPrimary else MegaTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) MegaGreenPrimary else MegaTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        when (selectedSection) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search products, electronics, groceries...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(categories) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MegaGreenPrimary,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }
                    if (coupons.any { it.active }) {
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(coupons.filter { it.active }) { c ->
                                    Surface(
                                        color = MegaGoldSoft,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, MegaGold.copy(alpha = 0.4f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Filled.LocalOffer, contentDescription = null, tint = Color(0xFF92400E), modifier = Modifier.size(14.dp))
                                            Text(
                                                "${c.code}: ${c.discountPercent.toInt()}% OFF (Min ₹${c.minOrderAmount.toInt()})",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = Color(0xFF92400E)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (filteredProducts.isEmpty()) {
                        item {
                            MegaCard {
                                Text("No matching products found", style = MaterialTheme.typography.titleMedium)
                                Text("Try clearing filters or check back for new arrivals.", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                            }
                        }
                    } else {
                        items(filteredProducts, key = { it.id.ifBlank { it.name } }) { product ->
                            ProductCard(
                                product = product,
                                onOpenDetails = { detailProduct = product },
                                onAddToCart = { onAddToCart(product) },
                                onBuyNow = { buyNowProduct = product }
                            )
                        }
                    }
                }
            }

            1 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            color = MegaGreenSoft,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = config.cashbackDisclosure,
                                style = MaterialTheme.typography.bodySmall,
                                color = MegaGreenDark,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                    items(vipPlans.filter { it.active }.sortedBy { it.level }, key = { it.level }) { plan ->
                        VipPlanCard(
                            plan = plan,
                            currentUserLevel = profile.vipLevel,
                            onUpgrade = { onUpgradeVip(plan) }
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (orders.isEmpty()) {
                        item {
                            MegaCard {
                                Text("No orders yet", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Browse the catalog and earn verified VIP cashback on every order!", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = { selectedSection = 0 },
                                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                                ) {
                                    Text("Explore Products")
                                }
                            }
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            OrderTrackingCard(order = order)
                        }
                    }
                }
            }
        }
    }

    // Product Detail Dialog
    detailProduct?.let { prod ->
        AlertDialog(
            onDismissRequest = { detailProduct = null },
            title = { Text(prod.name, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        StatusChip(prod.category)
                        Text("Stock: ${prod.stock}", style = MaterialTheme.typography.labelMedium, color = MegaTextSecondary)
                    }
                    Text(prod.description, style = MaterialTheme.typography.bodyMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatInr(prod.discountedPrice), style = MaterialTheme.typography.headlineSmall, color = MegaGreenPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            formatInr(prod.originalPrice),
                            style = MaterialTheme.typography.bodyMedium.copy(textDecoration = TextDecoration.LineThrough),
                            color = MegaTextMuted
                        )
                    }
                    if (currentVip != null) {
                        Text(
                            "Your VIP ${currentVip.level} perks: ${currentVip.discountPercent}% extra discount + ${currentVip.cashbackPercent}% cashback.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MegaGreenDark
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddToCart(prod)
                        detailProduct = null
                    },
                    enabled = prod.stock > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) {
                    Text("Add to Cart")
                }
            },
            dismissButton = {
                TextButton(onClick = { detailProduct = null }) { Text("Close") }
            }
        )
    }

    // Cart or Express Buy-Now Checkout Sheet
    if (showCartSheet || buyNowProduct != null) {
        val checkoutItems = if (buyNowProduct != null) listOf(CartItem(buyNowProduct!!, 1)) else cart
        ModalBottomSheet(onDismissRequest = {
            showCartSheet = false
            buyNowProduct = null
        }) {
            CheckoutBottomSheetContent(
                profile = profile,
                items = checkoutItems,
                isExpress = buyNowProduct != null,
                coupons = coupons.filter { it.active },
                vipPlan = currentVip,
                onUpdateQty = onUpdateCartQty,
                onAddMoney = {
                    showCartSheet = false
                    buyNowProduct = null
                    onAddMoney()
                },
                onSaveAddress = { newAddr ->
                    onSaveAddresses((profile.addresses + newAddr).distinct().take(10))
                },
                onConfirmOrder = { coupon, address ->
                    if (buyNowProduct != null) {
                        onBuyNowSingle(buyNowProduct!!, coupon, address)
                        buyNowProduct = null
                    } else {
                        onCheckoutCart(coupon, address)
                        showCartSheet = false
                    }
                }
            )
        }
    }
}

@Composable
private fun ProductCard(
    product: Product,
    onOpenDetails: () -> Unit,
    onAddToCart: () -> Unit,
    onBuyNow: () -> Unit
) {
    val discountPct = if (product.originalPrice > 0) {
        (((product.originalPrice - product.discountedPrice) / product.originalPrice) * 100.0).roundToInt()
    } else 0

    MegaCard(onClick = onOpenDetails) {
        if (product.imageUrl.startsWith("http")) {
            AsyncImage(
                model = product.imageUrl,
                contentDescription = product.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(10.dp))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(color = MegaGreenSoft, shape = RoundedCornerShape(8.dp)) {
                Text(
                    product.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = MegaGreenPrimary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (discountPct > 0) {
                    Surface(color = MegaGoldSoft, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "$discountPct% OFF",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFF92400E),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                Text(
                    text = if (product.stock > 0) "${product.stock} in stock" else "Out of stock",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (product.stock > 0) MegaGreenPrimary else MaterialTheme.colorScheme.error
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(product.name, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            product.description,
            style = MaterialTheme.typography.bodySmall,
            color = MegaTextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        formatInr(product.discountedPrice),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MegaGreenPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        formatInr(product.originalPrice),
                        style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                        color = MegaTextMuted
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Star, contentDescription = null, tint = MegaGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text("${product.rating}", style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onAddToCart,
                    enabled = product.stock > 0,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, MegaGreenPrimary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Filled.AddShoppingCart, contentDescription = "Add to Cart", tint = MegaGreenPrimary, modifier = Modifier.size(16.dp))
                }
                Button(
                    onClick = onBuyNow,
                    enabled = product.stock > 0,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text("Buy Now")
                }
            }
        }
    }
}

@Composable
private fun VipPlanCard(
    plan: VipPlan,
    currentUserLevel: Long,
    onUpgrade: () -> Unit
) {
    val isCurrent = currentUserLevel == plan.level
    val isUnlocked = currentUserLevel >= plan.level

    MegaCard(
        borderColor = if (isCurrent) MegaGreenPrimary else null,
        containerColor = if (isCurrent) Color(0xFFF3FBF5) else Color.White
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(plan.name, style = MaterialTheme.typography.titleLarge)
                Text(
                    "Validity: ${plan.validityDays} Days",
                    style = MaterialTheme.typography.bodySmall,
                    color = MegaTextSecondary
                )
            }
            Surface(
                color = if (isCurrent) MegaGreenPrimary else MegaGreenSoft,
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = if (isCurrent) "ACTIVE" else "VIP ${plan.level}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (isCurrent) Color.White else MegaGreenPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text(
                    if (plan.price == 0.0) "Free" else formatInr(plan.price),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MegaGreenPrimary
                )
                Text("Membership Price", style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
            }
            Column {
                Text(
                    "${plan.discountPercent}%",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MegaGreenPrimary
                )
                Text("Shop Discount", style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
            }
            Column {
                Text(
                    "${plan.cashbackPercent}%",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MegaGreenPrimary
                )
                Text("Cashback Rate", style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
            }
        }
        if (plan.benefits.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
            Spacer(modifier = Modifier.height(8.dp))
            plan.benefits.forEach { b ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 2.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MegaGreenPrimary, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(b, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onUpgrade,
            enabled = !isUnlocked,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = MegaGreenPrimary,
                disabledContainerColor = MegaGreenSoft
            )
        ) {
            Text(
                text = when {
                    isCurrent -> "Current Membership"
                    isUnlocked -> "Already Unlocked"
                    else -> "Upgrade Membership (${formatInr(plan.price)})"
                },
                color = if (isUnlocked) MegaGreenPrimary else Color.White
            )
        }
    }
}

@Composable
private fun OrderTrackingCard(order: Order) {
    val steps = listOf("PLACED", "CONFIRMED", "PACKED", "SHIPPED", "DELIVERED")
    val currentIdx = steps.indexOf(order.status.uppercase())

    MegaCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Order #${order.id.take(8).uppercase()}", style = MaterialTheme.typography.titleMedium)
            StatusChip(order.status)
        }
        Text(formatTimestamp(order.createdAt), style = MaterialTheme.typography.labelSmall, color = MegaTextMuted)
        Spacer(modifier = Modifier.height(8.dp))
        order.itemsSummary.forEach { itemText ->
            Text("• $itemText", style = MaterialTheme.typography.bodySmall)
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Total Paid: ${formatInr(order.totalPaid)}", style = MaterialTheme.typography.titleSmall, color = MegaGreenPrimary)
            Text("Cashback: +${formatInr(order.cashbackEarned)}", style = MaterialTheme.typography.labelMedium, color = MegaGreenDark)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MegaTextMuted, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(order.deliveryAddress, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary, maxLines = 2)
        }
        if (currentIdx >= 0) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                steps.forEachIndexed { idx, step ->
                    val done = idx <= currentIdx
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (done) MegaGreenPrimary else MaterialTheme.colorScheme.surfaceVariant),
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            step.take(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (done) MegaGreenPrimary else MegaTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckoutBottomSheetContent(
    profile: UserProfile,
    items: List<CartItem>,
    isExpress: Boolean,
    coupons: List<Coupon>,
    vipPlan: VipPlan?,
    onUpdateQty: (Product, Int) -> Unit,
    onAddMoney: () -> Unit,
    onSaveAddress: (String) -> Unit,
    onConfirmOrder: (Coupon?, String) -> Unit
) {
    var couponCodeInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<Coupon?>(null) }
    var selectedAddress by remember(profile.addresses) {
        mutableStateOf(profile.addresses.firstOrNull() ?: "")
    }
    var newAddressInput by remember { mutableStateOf("") }

    val subtotal = items.sumOf { it.product.discountedPrice * it.quantity }
    val vipDiscount = subtotal * ((vipPlan?.discountPercent ?: 0.0) / 100.0)
    val couponDiscount = appliedCoupon?.let { c ->
        if (subtotal >= c.minOrderAmount) min(subtotal * (c.discountPercent / 100.0), c.maxDiscount) else 0.0
    } ?: 0.0
    val totalPayable = (subtotal - vipDiscount - couponDiscount).coerceAtLeast(0.0)
    val cashbackEarned = totalPayable * ((vipPlan?.cashbackPercent ?: 1.0) / 100.0)
    val hasSufficientWallet = profile.walletBalance >= totalPayable

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(if (isExpress) "Express Checkout" else "Shopping Cart Checkout", style = MaterialTheme.typography.headlineSmall)

        if (items.isEmpty()) {
            Text("Your cart is currently empty.", style = MaterialTheme.typography.bodyMedium, color = MegaTextSecondary)
            Spacer(modifier = Modifier.height(20.dp))
            return
        }

        items.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${formatInr(item.product.discountedPrice)} each", style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                }
                if (!isExpress) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onUpdateQty(item.product, -1) }) {
                            Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                        }
                        Text("${item.quantity}", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { onUpdateQty(item.product, 1) }) {
                            Icon(Icons.Filled.Add, contentDescription = "Increase")
                        }
                    }
                } else {
                    Text("x1", style = MaterialTheme.typography.titleSmall)
                }
            }
        }

        HorizontalDivider()

        // Coupon input
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = couponCodeInput,
                onValueChange = { couponCodeInput = it.uppercase() },
                label = { Text("Coupon Code") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    appliedCoupon = coupons.firstOrNull { it.code.equals(couponCodeInput.trim(), ignoreCase = true) }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
            ) {
                Text("Apply")
            }
        }

        // Address picker / input
        if (profile.addresses.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(profile.addresses) { addr ->
                    FilterChip(
                        selected = selectedAddress == addr,
                        onClick = { selectedAddress = addr },
                        label = { Text(addr, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }
        OutlinedTextField(
            value = selectedAddress.ifBlank { newAddressInput },
            onValueChange = {
                selectedAddress = it
                newAddressInput = it
            },
            label = { Text("Delivery Address") },
            placeholder = { Text("House/Flat, Street, City, PIN") },
            modifier = Modifier.fillMaxWidth()
        )

        Surface(color = MegaGreenSoft, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Subtotal", style = MaterialTheme.typography.bodySmall)
                    Text(formatInr(subtotal), style = MaterialTheme.typography.bodySmall)
                }
                if (vipDiscount > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("VIP ${profile.vipLevel} Discount", style = MaterialTheme.typography.bodySmall, color = MegaGreenDark)
                        Text("-${formatInr(vipDiscount)}", style = MaterialTheme.typography.bodySmall, color = MegaGreenDark)
                    }
                }
                if (couponDiscount > 0) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Coupon (${appliedCoupon?.code})", style = MaterialTheme.typography.bodySmall, color = MegaGreenDark)
                        Text("-${formatInr(couponDiscount)}", style = MaterialTheme.typography.bodySmall, color = MegaGreenDark)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Payable from Wallet", style = MaterialTheme.typography.titleMedium)
                    Text(formatInr(totalPayable), style = MaterialTheme.typography.titleMedium, color = MegaGreenPrimary)
                }
                Text("Estimated VIP Cashback: +${formatInr(cashbackEarned)}", style = MaterialTheme.typography.labelSmall, color = MegaGreenDark)
            }
        }

        if (!hasSufficientWallet) {
            Button(
                onClick = onAddMoney,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MegaGold)
            ) {
                Text("Insufficient Wallet (${formatInr(profile.walletBalance)}) — Add Money", color = Color.Black)
            }
        } else {
            Button(
                onClick = {
                    val addr = selectedAddress.trim()
                    if (addr.length >= 5 && !profile.addresses.contains(addr)) {
                        onSaveAddress(addr)
                    }
                    onConfirmOrder(appliedCoupon, addr)
                },
                enabled = selectedAddress.trim().length >= 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
            ) {
                Text("Pay ${formatInr(totalPayable)} & Place Order")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

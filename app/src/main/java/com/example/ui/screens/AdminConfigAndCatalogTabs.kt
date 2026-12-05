package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.model.AppConfig
import com.example.data.model.Coupon
import com.example.data.model.Notice
import com.example.data.model.Product
import com.example.data.model.VipPlan
import com.example.ui.components.MegaCard
import com.example.ui.components.OfficialQrPreview
import com.example.ui.components.StatusChip
import com.example.ui.components.formatInr
import com.example.ui.theme.MegaError
import com.example.ui.theme.MegaGreenPrimary
import com.example.ui.theme.MegaTextMuted
import com.example.ui.theme.MegaTextSecondary
import java.io.ByteArrayOutputStream

@Composable
fun AdminCatalogTab(
    products: List<Product>,
    coupons: List<Coupon>,
    onSaveProduct: (Product) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveCoupon: (Coupon) -> Unit,
    onDeleteCoupon: (String) -> Unit
) {
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showNewCoupon by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { editingProduct = Product() },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Product")
                }
                OutlinedButton(
                    onClick = { showNewCoupon = true },
                    border = BorderStroke(1.dp, MegaGreenPrimary),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Add Coupon", color = MegaGreenPrimary)
                }
            }
        }

        item { Text("Products (${products.size})", style = MaterialTheme.typography.titleMedium) }
        items(products, key = { it.id.ifBlank { it.name } }) { p ->
            MegaCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall)
                        Text("${p.category} • Stock: ${p.stock}", style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
                        Text("${formatInr(p.discountedPrice)} (Orig: ${formatInr(p.originalPrice)})", style = MaterialTheme.typography.labelMedium, color = MegaGreenPrimary)
                    }
                    IconButton(onClick = { editingProduct = p }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit Product", tint = MegaGreenPrimary)
                    }
                    if (p.id.isNotBlank()) {
                        IconButton(onClick = { onDeleteProduct(p.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Product", tint = MegaError)
                        }
                    }
                }
            }
        }

        item { Text("Coupons (${coupons.size})", style = MaterialTheme.typography.titleMedium) }
        items(coupons, key = { it.code }) { c ->
            MegaCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${c.code} (${c.discountPercent.toInt()}% OFF)", style = MaterialTheme.typography.titleSmall)
                        Text("Min Order: ${formatInr(c.minOrderAmount)} • Max Off: ${formatInr(c.maxDiscount)}", style = MaterialTheme.typography.labelSmall, color = MegaTextSecondary)
                    }
                    IconButton(onClick = { onDeleteCoupon(c.id.ifBlank { c.code }) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Coupon", tint = MegaError)
                    }
                }
            }
        }
    }

    editingProduct?.let { prod ->
        var name by remember { mutableStateOf(prod.name) }
        var desc by remember { mutableStateOf(prod.description) }
        var cat by remember { mutableStateOf(prod.category) }
        var origPrice by remember { mutableStateOf(if (prod.originalPrice > 0) prod.originalPrice.toInt().toString() else "999") }
        var discPrice by remember { mutableStateOf(if (prod.discountedPrice > 0) prod.discountedPrice.toInt().toString() else "599") }
        var stock by remember { mutableStateOf(prod.stock.toString()) }
        var featured by remember { mutableStateOf(prod.featured) }

        AlertDialog(
            onDismissRequest = { editingProduct = null },
            title = { Text(if (prod.id.isBlank()) "Add Product" else "Edit Product") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                    OutlinedTextField(value = cat, onValueChange = { cat = it }, label = { Text("Category") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = origPrice, onValueChange = { origPrice = it }, label = { Text("Original ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = discPrice, onValueChange = { discPrice = it }, label = { Text("Discount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = stock, onValueChange = { stock = it }, label = { Text("Stock") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = featured, onCheckedChange = { featured = it })
                        Text("Featured on Home", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveProduct(
                            prod.copy(
                                name = name,
                                description = desc,
                                category = cat,
                                originalPrice = origPrice.toDoubleOrNull() ?: 999.0,
                                discountedPrice = discPrice.toDoubleOrNull() ?: 599.0,
                                stock = stock.toLongOrNull() ?: 10L,
                                featured = featured,
                                active = true
                            )
                        )
                        editingProduct = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingProduct = null }) { Text("Cancel") } }
        )
    }

    if (showNewCoupon) {
        var code by remember { mutableStateOf("") }
        var pct by remember { mutableStateOf("10") }
        var maxDisc by remember { mutableStateOf("500") }
        var minOrder by remember { mutableStateOf("299") }
        AlertDialog(
            onDismissRequest = { showNewCoupon = false },
            title = { Text("Create Promo Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Code (e.g. SAVE15)") }, singleLine = true)
                    OutlinedTextField(value = pct, onValueChange = { pct = it }, label = { Text("Discount %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = maxDisc, onValueChange = { maxDisc = it }, label = { Text("Max Discount ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    OutlinedTextField(value = minOrder, onValueChange = { minOrder = it }, label = { Text("Min Order ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCoupon(
                            Coupon(
                                code = code,
                                discountPercent = pct.toDoubleOrNull() ?: 10.0,
                                maxDiscount = maxDisc.toDoubleOrNull() ?: 500.0,
                                minOrderAmount = minOrder.toDoubleOrNull() ?: 0.0
                            )
                        )
                        showNewCoupon = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showNewCoupon = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminVipAndNoticesTab(
    vipPlans: List<VipPlan>,
    notices: List<Notice>,
    onSaveVipPlan: (VipPlan) -> Unit,
    onPublishNotice: (String, String, String) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    var editingVip by remember { mutableStateOf<VipPlan?>(null) }
    var noticeTitle by remember { mutableStateOf("") }
    var noticeBody by remember { mutableStateOf("") }
    var noticeCategory by remember { mutableStateOf("ADMIN") }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MegaCard {
                Text("Publish Global Announcement", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(value = noticeTitle, onValueChange = { noticeTitle = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = noticeBody, onValueChange = { noticeBody = it }, label = { Text("Announcement Message") }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(value = noticeCategory, onValueChange = { noticeCategory = it.uppercase() }, label = { Text("Category (ADMIN/PROMO/MEMBERSHIP)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onPublishNotice(noticeTitle, noticeBody, noticeCategory)
                        noticeTitle = ""
                        noticeBody = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Publish Notice") }
            }
        }

        item { Text("Membership Levels (VIP 0 – VIP 8)", style = MaterialTheme.typography.titleMedium) }
        items(vipPlans.sortedBy { it.level }, key = { it.level }) { plan ->
            MegaCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(plan.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Price: ${formatInr(plan.price)} • Disc: ${plan.discountPercent}% • Cashback: ${plan.cashbackPercent}% • ${plan.validityDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = MegaTextSecondary
                        )
                    }
                    IconButton(onClick = { editingVip = plan }) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit VIP", tint = MegaGreenPrimary)
                    }
                }
            }
        }

        item { Text("Published Announcements (${notices.size})", style = MaterialTheme.typography.titleMedium) }
        items(notices, key = { it.id }) { n ->
            MegaCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MegaTextSecondary)
                    }
                    StatusChip(n.category)
                    IconButton(onClick = { onDeleteNotice(n.id) }) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete Notice", tint = MegaError)
                    }
                }
            }
        }
    }

    editingVip?.let { plan ->
        var name by remember { mutableStateOf(plan.name) }
        var price by remember { mutableStateOf(plan.price.toInt().toString()) }
        var disc by remember { mutableStateOf(plan.discountPercent.toString()) }
        var cb by remember { mutableStateOf(plan.cashbackPercent.toString()) }
        var days by remember { mutableStateOf(plan.validityDays.toString()) }

        AlertDialog(
            onDismissRequest = { editingVip = null },
            title = { Text("Edit VIP ${plan.level} Rules") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Membership Price ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = disc, onValueChange = { disc = it }, label = { Text("Discount %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = cb, onValueChange = { cb = it }, label = { Text("Cashback %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = days, onValueChange = { days = it }, label = { Text("Validity Days") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveVipPlan(
                            plan.copy(
                                name = name,
                                price = price.toDoubleOrNull() ?: plan.price,
                                discountPercent = disc.toDoubleOrNull() ?: plan.discountPercent,
                                cashbackPercent = cb.toDoubleOrNull() ?: plan.cashbackPercent,
                                validityDays = days.toLongOrNull() ?: plan.validityDays
                            )
                        )
                        editingVip = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary)
                ) { Text("Save Rules") }
            },
            dismissButton = { TextButton(onClick = { editingVip = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AdminSettingsAndQrTab(
    config: AppConfig,
    onSaveAppConfig: (AppConfig) -> Unit,
    onUpdateAdminPasscode: (String, String) -> Unit,
    onMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember(config) { mutableStateOf(config) }
    var newAdminPass by remember { mutableStateOf("") }
    var confirmAdminPass by remember { mutableStateOf("") }

    val qrPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val dataUri = encodeQrImageToDataUri(context, uri)
            if (dataUri != null) {
                draft = draft.copy(officialQrUrl = dataUri)
                onMessage("QR image loaded! Tap 'Save Platform Settings' to publish.")
            } else {
                onMessage("Could not encode selected image under Firestore size limit.")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MegaCard {
                Text("Official Payment QR & UPI", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OfficialQrPreview(officialQrUrl = draft.officialQrUrl, modifier = Modifier.size(110.dp))
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                qrPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Upload QR")
                        }
                        OutlinedButton(
                            onClick = { draft = draft.copy(officialQrUrl = "") },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Reset Default QR")
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = draft.officialUpiId,
                    onValueChange = { draft = draft.copy(officialUpiId = it) },
                    label = { Text("Official UPI ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            MegaCard {
                Text("Wallet Limits & Reward Rates", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.minTopUp.toInt().toString(),
                        onValueChange = { draft = draft.copy(minTopUp = it.toDoubleOrNull() ?: draft.minTopUp) },
                        label = { Text("Min Top-Up ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.maxTopUp.toInt().toString(),
                        onValueChange = { draft = draft.copy(maxTopUp = it.toDoubleOrNull() ?: draft.maxTopUp) },
                        label = { Text("Max Top-Up ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.minWithdraw.toInt().toString(),
                        onValueChange = { draft = draft.copy(minWithdraw = it.toDoubleOrNull() ?: draft.minWithdraw) },
                        label = { Text("Min Withdraw ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.maxWithdraw.toInt().toString(),
                        onValueChange = { draft = draft.copy(maxWithdraw = it.toDoubleOrNull() ?: draft.maxWithdraw) },
                        label = { Text("Max Withdraw ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.dailyCheckInReward.toInt().toString(),
                        onValueChange = { draft = draft.copy(dailyCheckInReward = it.toDoubleOrNull() ?: draft.dailyCheckInReward) },
                        label = { Text("Check-In ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.referralL1Rate.toString(),
                        onValueChange = { draft = draft.copy(referralL1Rate = it.toDoubleOrNull() ?: draft.referralL1Rate) },
                        label = { Text("L1 Ref %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = draft.referralL2Rate.toString(),
                        onValueChange = { draft = draft.copy(referralL2Rate = it.toDoubleOrNull() ?: draft.referralL2Rate) },
                        label = { Text("L2 Ref %") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            MegaCard {
                Text("Payment Channels & App Controls", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                SettingToggleRow("QR Code Channel", draft.qrEnabled) { draft = draft.copy(qrEnabled = it) }
                SettingToggleRow("UPI Direct Channel", draft.upiEnabled) { draft = draft.copy(upiEnabled = it) }
                SettingToggleRow("BankPay Channel", draft.bankPayEnabled) { draft = draft.copy(bankPayEnabled = it) }
                SettingToggleRow("Gateway Pay Channel", draft.gatewayPayEnabled) { draft = draft.copy(gatewayPayEnabled = it) }
                SettingToggleRow("Maintenance Mode (Customers)", draft.maintenanceMode) { draft = draft.copy(maintenanceMode = it) }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft.telegramUrl,
                    onValueChange = { draft = draft.copy(telegramUrl = it) },
                    label = { Text("Telegram Support URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft.announcementBanner,
                    onValueChange = { draft = draft.copy(announcementBanner = it) },
                    label = { Text("Home Announcement Banner") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = draft.cashbackDisclosure,
                    onValueChange = { draft = draft.copy(cashbackDisclosure = it) },
                    label = { Text("Customer Cashback & Referral Disclosure") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Button(
                onClick = { onSaveAppConfig(draft) },
                colors = ButtonDefaults.buttonColors(containerColor = MegaGreenPrimary),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Text("Save Platform Settings", color = Color.White, style = MaterialTheme.typography.titleMedium)
            }
        }

        item {
            MegaCard {
                Text("Rotate Admin Panel Password", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = newAdminPass,
                    onValueChange = { newAdminPass = it },
                    label = { Text("New Admin Password (6–64 chars)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = confirmAdminPass,
                    onValueChange = { confirmAdminPass = it },
                    label = { Text("Confirm New Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        onUpdateAdminPasscode(newAdminPass, confirmAdminPass)
                        newAdminPass = ""
                        confirmAdminPass = ""
                    },
                    border = BorderStroke(1.dp, MegaGreenPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Update Admin Password", color = MegaGreenPrimary)
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onToggle)
    }
}

private fun encodeQrImageToDataUri(context: Context, uri: Uri): String? {
    return try {
        val original = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
        val maxDim = 480
        val scale = minOf(maxDim.toFloat() / original.width, maxDim.toFloat() / original.height, 1f)
        val w = (original.width * scale).toInt().coerceAtLeast(1)
        val h = (original.height * scale).toInt().coerceAtLeast(1)
        val resized = Bitmap.createScaledBitmap(original, w, h, true)
        val out = ByteArrayOutputStream()
        resized.compress(Bitmap.CompressFormat.JPEG, 80, out)
        var bytes = out.toByteArray()
        if (bytes.size > 135_000) {
            out.reset()
            resized.compress(Bitmap.CompressFormat.JPEG, 55, out)
            bytes = out.toByteArray()
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        if (b64.length > 185_000) null else "data:image/jpeg;base64,$b64"
    } catch (_: Exception) {
        null
    }
}

package com.kanchanscafe.admin.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kanchanscafe.admin.model.AdminCoupon
import com.kanchanscafe.admin.model.AdminPriceHelper
import com.kanchanscafe.admin.model.CouponType
import com.kanchanscafe.admin.model.PaymentLog
import com.kanchanscafe.admin.model.PaymentSettings
import com.kanchanscafe.admin.ui.theme.CoralOffer
import com.kanchanscafe.admin.ui.theme.HairlineGray
import com.kanchanscafe.admin.ui.theme.MutedSlate
import com.kanchanscafe.admin.ui.theme.ObsidianBlack
import com.kanchanscafe.admin.ui.theme.PureWhite
import com.kanchanscafe.admin.ui.theme.VegEmerald

@Composable
fun CouponsAndPaymentsScreen(
    coupons: List<AdminCoupon>,
    paymentSettings: PaymentSettings,
    paymentLogs: List<PaymentLog>,
    isBusy: Boolean,
    onSaveCoupon: (AdminCoupon) -> Unit,
    onToggleCouponActive: (AdminCoupon, Boolean) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSavePaymentSettings: (PaymentSettings, Uri?) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Coupons, 1 = UPI & Logs
    var editingCoupon by remember { mutableStateOf<AdminCoupon?>(null) }

    if (editingCoupon != null) {
        CouponEditorDialog(
            initial = editingCoupon!!,
            onDismiss = { editingCoupon = null },
            onSave = { updated ->
                onSaveCoupon(updated)
                editingCoupon = null
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text("Coupons & UPI Settings", style = MaterialTheme.typography.headlineSmall)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = activeTab == 0,
                    onClick = { activeTab = 0 },
                    label = { Text("Coupons (${coupons.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ObsidianBlack,
                        selectedLabelColor = PureWhite
                    ),
                    modifier = Modifier.weight(1f).height(48.dp)
                )
                FilterChip(
                    selected = activeTab == 1,
                    onClick = { activeTab = 1 },
                    label = { Text("UPI QR & Logs") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ObsidianBlack,
                        selectedLabelColor = PureWhite
                    ),
                    modifier = Modifier.weight(1f).height(48.dp)
                )
            }

            if (activeTab == 0) {
                Button(
                    onClick = { editingCoupon = AdminCoupon() },
                    colors = ButtonDefaults.buttonColors(containerColor = CoralOffer),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Create New Coupon", fontWeight = FontWeight.Bold)
                }

                LazyColumn(
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(coupons, key = { it.id }) { coupon ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = PureWhite),
                            border = BorderStroke(1.dp, HairlineGray)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(coupon.code, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                                    val desc = if (coupon.type == CouponType.PERCENT) {
                                        "${coupon.value}% OFF • Max ${AdminPriceHelper.formatInr(coupon.maxDiscountPaise)}"
                                    } else {
                                        "Flat ${AdminPriceHelper.formatInr(coupon.value)} OFF"
                                    }
                                    Text(
                                        "$desc • Min ${AdminPriceHelper.formatInr(coupon.minOrderPaise)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlate
                                    )
                                    Text(
                                        "Used ${coupon.usedCount}/${coupon.totalUsageLimit} • Per user: ${coupon.perUserLimit}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = VegEmerald
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(
                                        checked = coupon.isActive,
                                        onCheckedChange = { onToggleCouponActive(coupon, it) }
                                    )
                                    IconButton(onClick = { editingCoupon = coupon }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit ${coupon.code}")
                                    }
                                    IconButton(onClick = { onDeleteCoupon(coupon.id) }) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ${coupon.code}", tint = MutedSlate)
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                UpiSettingsAndLogsTab(
                    settings = paymentSettings,
                    logs = paymentLogs,
                    isBusy = isBusy,
                    onSaveSettings = onSavePaymentSettings
                )
            }
        }
    }
}

@Composable
private fun UpiSettingsAndLogsTab(
    settings: PaymentSettings,
    logs: List<PaymentLog>,
    isBusy: Boolean,
    onSaveSettings: (PaymentSettings, Uri?) -> Unit
) {
    var upiId by remember(settings.upiId) { mutableStateOf(settings.upiId) }
    var merchantName by remember(settings.merchantName) { mutableStateOf(settings.merchantName) }
    var isUpiEnabled by remember(settings.isUpiEnabled) { mutableStateOf(settings.isUpiEnabled) }
    var pickedQrUri by remember { mutableStateOf<Uri?>(null) }

    val qrPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) pickedQrUri = uri }
    )

    LazyColumn(
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, HairlineGray)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Merchant UPI & QR Settings", style = MaterialTheme.typography.titleMedium)

                    if (pickedQrUri != null || settings.qrImageUrl.isNotBlank()) {
                        AsyncImage(
                            model = pickedQrUri ?: settings.qrImageUrl,
                            contentDescription = "Merchant UPI QR",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(150.dp)
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            qrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (pickedQrUri != null) "New QR Selected" else "Upload / Replace Merchant UPI QR")
                    }

                    OutlinedTextField(
                        value = upiId,
                        onValueChange = { upiId = it },
                        label = { Text("Merchant UPI ID (VPA)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = merchantName,
                        onValueChange = { merchantName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable UPI Checkout")
                        Switch(checked = isUpiEnabled, onCheckedChange = { isUpiEnabled = it })
                    }

                    Button(
                        onClick = {
                            onSaveSettings(
                                settings.copy(
                                    upiId = upiId,
                                    merchantName = merchantName,
                                    isUpiEnabled = isUpiEnabled
                                ),
                                pickedQrUri
                            )
                        },
                        enabled = !isBusy && upiId.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text("Save UPI Settings", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text("Live Payment Transaction Logs", style = MaterialTheme.typography.titleMedium)
        }

        items(logs, key = { it.id }) { log ->
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, HairlineGray)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Order #${log.orderId.takeLast(6).uppercase()} • ${log.status}", fontWeight = FontWeight.Bold)
                        Text("UPI Txn: ${log.upiTxnId.ifBlank { log.razorpayPaymentId }}", style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    }
                    Text(AdminPriceHelper.formatInr(log.amountPaise), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun CouponEditorDialog(
    initial: AdminCoupon,
    onDismiss: () -> Unit,
    onSave: (AdminCoupon) -> Unit
) {
    var code by remember { mutableStateOf(initial.code) }
    var type by remember { mutableStateOf(initial.type) }
    var valueText by remember {
        mutableStateOf(
            if (initial.type == CouponType.PERCENT) initial.value.toString()
            else (initial.value / 100).toString()
        )
    }
    var minOrderRupees by remember { mutableStateOf((initial.minOrderPaise / 100).toString()) }
    var maxDiscountRupees by remember { mutableStateOf((initial.maxDiscountPaise / 100).toString()) }
    var totalLimitText by remember { mutableStateOf(initial.totalUsageLimit.toString()) }
    var perUserText by remember { mutableStateOf(initial.perUserLimit.toString()) }
    var validDaysText by remember { mutableStateOf("30") }
    var isActive by remember { mutableStateOf(initial.isActive) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id.isBlank()) "Create Coupon" else "Edit Coupon") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().filter { c -> c.isLetterOrDigit() } },
                    label = { Text("Coupon Code (e.g. KANCHANS25)") },
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == CouponType.PERCENT,
                        onClick = { type = CouponType.PERCENT },
                        label = { Text("Percentage %") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                    FilterChip(
                        selected = type == CouponType.FLAT,
                        onClick = { type = CouponType.FLAT },
                        label = { Text("Fixed ₹") },
                        modifier = Modifier.weight(1f).height(48.dp)
                    )
                }
                OutlinedTextField(
                    value = valueText,
                    onValueChange = { valueText = it.filter { c -> c.isDigit() } },
                    label = { Text(if (type == CouponType.PERCENT) "Discount %" else "Discount Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = minOrderRupees,
                    onValueChange = { minOrderRupees = it.filter { c -> c.isDigit() } },
                    label = { Text("Min Order (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                OutlinedTextField(
                    value = maxDiscountRupees,
                    onValueChange = { maxDiscountRupees = it.filter { c -> c.isDigit() } },
                    label = { Text("Max Discount Cap (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = totalLimitText,
                        onValueChange = { totalLimitText = it.filter { c -> c.isDigit() } },
                        label = { Text("Total Limit") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = perUserText,
                        onValueChange = { perUserText = it.filter { c -> c.isDigit() } },
                        label = { Text("Per User") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = validDaysText,
                    onValueChange = { validDaysText = it.filter { c -> c.isDigit() } },
                    label = { Text("Validity (Days from today)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Coupon Active")
                    Switch(checked = isActive, onCheckedChange = { isActive = it })
                }
            }
        },
        confirmButton = {
            Button(
                enabled = code.length >= 3,
                onClick = {
                    val rawVal = valueText.toIntOrNull() ?: 10
                    val valueStored = if (type == CouponType.PERCENT) rawVal.coerceIn(1, 95) else rawVal * 100
                    val days = (validDaysText.toLongOrNull() ?: 30L).coerceAtLeast(1L)
                    onSave(
                        initial.copy(
                            code = code,
                            type = type,
                            value = valueStored,
                            minOrderPaise = (minOrderRupees.toIntOrNull() ?: 0) * 100,
                            maxDiscountPaise = (maxDiscountRupees.toIntOrNull() ?: 0) * 100,
                            expiresAtMillis = System.currentTimeMillis() + days * 24L * 60L * 60L * 1000L,
                            totalUsageLimit = (totalLimitText.toIntOrNull() ?: 100).coerceAtLeast(1),
                            perUserLimit = (perUserText.toIntOrNull() ?: 1).coerceAtLeast(1),
                            isActive = isActive
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack)
            ) {
                Text("Save Coupon")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

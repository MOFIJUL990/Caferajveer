package com.kanchanscafe.customer.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.kanchanscafe.customer.model.BillSummary
import com.kanchanscafe.customer.model.CartItem
import com.kanchanscafe.customer.model.Coupon
import com.kanchanscafe.customer.model.CouponType
import com.kanchanscafe.customer.model.PriceCalculator
import com.kanchanscafe.customer.model.Product
import com.kanchanscafe.customer.model.UserProfile
import com.kanchanscafe.customer.ui.components.VegNonVegBadge
import com.kanchanscafe.customer.ui.theme.CharcoalCard
import com.kanchanscafe.customer.ui.theme.CoralOffer
import com.kanchanscafe.customer.ui.theme.CoralSoftTint
import com.kanchanscafe.customer.ui.theme.HairlineGray
import com.kanchanscafe.customer.ui.theme.MutedSlate
import com.kanchanscafe.customer.ui.theme.ObsidianBlack
import com.kanchanscafe.customer.ui.theme.PureWhite
import com.kanchanscafe.customer.ui.theme.SoftGraySurface
import com.kanchanscafe.customer.ui.theme.VegEmerald
import com.kanchanscafe.customer.ui.theme.VegSoftTint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    cartItems: List<CartItem>,
    availableCoupons: List<Coupon>,
    appliedCoupon: Coupon?,
    couponMessage: String?,
    billSummary: BillSummary,
    currentUser: UserProfile?,
    onBack: () -> Unit,
    onIncrement: (Product) -> Unit,
    onDecrement: (String) -> Unit,
    onRemoveItem: (String) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onRemoveCoupon: () -> Unit,
    onProceedToCheckout: () -> Unit
) {
    var couponInput by remember { mutableStateOf("") }

    Scaffold(
        containerColor = PureWhite,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Takeaway Cart", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "TAKEAWAY ONLY • UPI ONLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralOffer
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("cart_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to menu")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PureWhite)
            )
        }
    ) { padding ->
        if (cartItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = MutedSlate,
                        modifier = Modifier.size(54.dp)
                    )
                    Text("Your takeaway cart is empty", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Add freshly brewed coffee, pizzas, or snacks from Rajveer's Kanchans Cafe.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack)
                    ) {
                        Text("Browse Menu")
                    }
                }
            }
            return@Scaffold
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(cartItems, key = { it.product.id }) { item ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, HairlineGray)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                VegNonVegBadge(isVeg = item.product.isVeg)
                                Column {
                                    Text(item.product.name, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "${PriceCalculator.formatInr(item.product.finalPricePaise)} × ${item.quantity} = ${PriceCalculator.formatInr(item.lineTotalPaise)}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MutedSlate
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = CoralSoftTint,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, CoralOffer)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clickable { onDecrement(item.product.id) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Remove,
                                                contentDescription = "Decrease quantity",
                                                tint = CoralOffer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        Text(
                                            text = item.quantity.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = CoralOffer,
                                            modifier = Modifier.padding(horizontal = 6.dp)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(32.dp)
                                                .clickable { onIncrement(item.product) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Add,
                                                contentDescription = "Increase quantity",
                                                tint = CoralOffer,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = { onRemoveItem(item.product.id) }) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Remove ${item.product.name}",
                                        tint = MutedSlate
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SoftGraySurface)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.LocalOffer,
                                    contentDescription = null,
                                    tint = CoralOffer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Apply Cafe Coupon", style = MaterialTheme.typography.titleMedium)
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = couponInput,
                                    onValueChange = { couponInput = it.uppercase() },
                                    placeholder = { Text("Enter coupon code") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("coupon_input")
                                )
                                Button(
                                    onClick = { onApplyCoupon(couponInput) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack),
                                    modifier = Modifier
                                        .height(52.dp)
                                        .testTag("apply_coupon_button")
                                ) {
                                    Text("Apply")
                                }
                            }

                            if (appliedCoupon != null) {
                                Surface(
                                    color = VegSoftTint,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${appliedCoupon.code} applied • Saving ${PriceCalculator.formatInr(billSummary.couponDiscountPaise)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = VegEmerald
                                        )
                                        TextButton(onClick = onRemoveCoupon) {
                                            Text("Remove", color = CoralOffer)
                                        }
                                    }
                                }
                            } else if (!couponMessage.isNullOrBlank()) {
                                Text(
                                    text = couponMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CoralOffer
                                )
                            }

                            if (availableCoupons.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(availableCoupons, key = { it.id }) { c ->
                                        val offerLabel = if (c.type == CouponType.PERCENT) {
                                            "${c.value}% OFF"
                                        } else {
                                            "${PriceCalculator.formatInr(c.value)} OFF"
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                couponInput = c.code
                                                onApplyCoupon(c.code)
                                            },
                                            border = BorderStroke(1.dp, CharcoalCard),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text(
                                                "${c.code} • $offerLabel (Min ${PriceCalculator.formatInr(c.minOrderPaise)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ObsidianBlack
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, HairlineGray)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Bill Summary (Takeaway)", style = MaterialTheme.typography.titleMedium)
                            BillRow("Item Subtotal", PriceCalculator.formatInr(billSummary.subtotalPaise))
                            if (billSummary.couponDiscountPaise > 0) {
                                BillRow(
                                    "Coupon Discount",
                                    "-${PriceCalculator.formatInr(billSummary.couponDiscountPaise)}",
                                    valueColor = VegEmerald
                                )
                            }
                            BillRow("Packaging Fee", "₹0 (FREE)", valueColor = VegEmerald)
                            BillRow("Platform Fee", "₹0 (FREE)", valueColor = VegEmerald)
                            HorizontalDivider(color = HairlineGray)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Final Payable (UPI)", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    PriceCalculator.formatInr(billSummary.finalPayablePaise),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ObsidianBlack
                                )
                            }
                        }
                    }
                }

                item {
                    val needsVerification = currentUser == null || !currentUser.isVerifiedCustomer
                    Button(
                        onClick = onProceedToCheckout,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CoralOffer,
                            contentColor = PureWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("checkout_button")
                    ) {
                        Text(
                            text = if (needsVerification) {
                                "Login & Verify to Pay ${PriceCalculator.formatInr(billSummary.finalPayablePaise)}"
                            } else {
                                "Proceed to UPI Checkout • ${PriceCalculator.formatInr(billSummary.finalPayablePaise)}"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BillRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = ObsidianBlack
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

package com.kanchanscafe.customer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kanchanscafe.customer.model.Order
import com.kanchanscafe.customer.model.OrderStatus
import com.kanchanscafe.customer.model.PriceCalculator
import com.kanchanscafe.customer.model.UserProfile
import com.kanchanscafe.customer.ui.components.StatusPill
import com.kanchanscafe.customer.ui.theme.CoralOffer
import com.kanchanscafe.customer.ui.theme.HairlineGray
import com.kanchanscafe.customer.ui.theme.MutedSlate
import com.kanchanscafe.customer.ui.theme.NonVegCrimson
import com.kanchanscafe.customer.ui.theme.ObsidianBlack
import com.kanchanscafe.customer.ui.theme.PureWhite
import com.kanchanscafe.customer.ui.theme.SoftGraySurface
import com.kanchanscafe.customer.ui.theme.VegEmerald

@Composable
fun OrdersScreen(
    currentUser: UserProfile?,
    orders: List<Order>,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 660.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text("Live Takeaway Orders", style = MaterialTheme.typography.headlineSmall)
            Text(
                "Real-time kitchen & counter pickup tracker",
                style = MaterialTheme.typography.bodyMedium,
                color = MutedSlate
            )

            if (currentUser == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MutedSlate,
                            modifier = Modifier.size(48.dp)
                        )
                        Text("Sign in to track your takeaway orders", style = MaterialTheme.typography.titleMedium)
                    }
                }
                return@Column
            }

            if (orders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            tint = MutedSlate,
                            modifier = Modifier.size(48.dp)
                        )
                        Text("No takeaway orders yet", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Your paid UPI takeaway orders will appear here with live updates.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                    }
                }
                return@Column
            }

            LazyColumn(
                contentPadding = PaddingValues(vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(orders, key = { it.id }) { order ->
                    OrderTrackerCard(order = order)
                }
            }
        }
    }
}

@Composable
private fun OrderTrackerCard(order: Order) {
    val steps = listOf(
        OrderStatus.PAID,
        OrderStatus.ACCEPTED,
        OrderStatus.PREPARING,
        OrderStatus.READY_FOR_PICKUP,
        OrderStatus.COMPLETED
    )

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, HairlineGray)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Order #${order.id.takeLast(6).uppercase()}",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = "Pickup: ${order.pickupTimeLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CoralOffer
                    )
                }
                StatusPill(status = order.orderStatus)
            }

            if (order.upiTxnId.isNotBlank()) {
                Text(
                    text = "UPI Txn ID: ${order.upiTxnId}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedSlate
                )
            }

            if (order.orderStatus == OrderStatus.REJECTED) {
                Surface(
                    color = SoftGraySurface,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Order rejected (${order.rejectionReason.ifBlank { "Staff unable to fulfill" }}). UPI refund initiated.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = NonVegCrimson,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    steps.forEach { step ->
                        val reached = order.orderStatus.stepIndex >= step.stepIndex
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (reached) VegEmerald else HairlineGray)
                            )
                            Text(
                                text = step.label.split(" ").first(),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reached) ObsidianBlack else MutedSlate,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = HairlineGray)

            order.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${item.quantity} × ${item.name}", style = MaterialTheme.typography.bodyMedium)
                    Text(PriceCalculator.formatInr(item.lineTotalPaise), style = MaterialTheme.typography.bodyMedium)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Paid via UPI", style = MaterialTheme.typography.titleMedium)
                Text(
                    PriceCalculator.formatInr(order.finalPayablePaise),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

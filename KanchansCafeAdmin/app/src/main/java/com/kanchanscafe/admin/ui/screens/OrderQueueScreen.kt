package com.kanchanscafe.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kanchanscafe.admin.model.AdminOrder
import com.kanchanscafe.admin.model.AdminPriceHelper
import com.kanchanscafe.admin.model.OrderStatus
import com.kanchanscafe.admin.ui.theme.CoralOffer
import com.kanchanscafe.admin.ui.theme.HairlineGray
import com.kanchanscafe.admin.ui.theme.MutedSlate
import com.kanchanscafe.admin.ui.theme.NonVegCrimson
import com.kanchanscafe.admin.ui.theme.ObsidianBlack
import com.kanchanscafe.admin.ui.theme.PureWhite
import com.kanchanscafe.admin.ui.theme.SoftGraySurface
import com.kanchanscafe.admin.ui.theme.VegEmerald
import com.kanchanscafe.admin.ui.theme.VegSoftTint

@Composable
fun OrderQueueScreen(
    orders: List<AdminOrder>,
    isBusy: Boolean,
    onUpdateStatus: (String, OrderStatus) -> Unit,
    onRejectAndRefund: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var filterStatus by remember { mutableStateOf<OrderStatus?>(null) }
    var rejectTargetOrder by remember { mutableStateOf<AdminOrder?>(null) }
    var rejectReason by remember { mutableStateOf("Item currently unavailable") }

    if (rejectTargetOrder != null) {
        AlertDialog(
            onDismissRequest = { rejectTargetOrder = null },
            title = { Text("Reject & Initiate UPI Refund?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Order #${rejectTargetOrder!!.id.takeLast(6).uppercase()} • ${AdminPriceHelper.formatInr(rejectTargetOrder!!.finalPayablePaise)}"
                    )
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("Reason for customer") }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRejectAndRefund(rejectTargetOrder!!.id, rejectReason)
                        rejectTargetOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NonVegCrimson)
                ) {
                    Text("Reject & Refund")
                }
            },
            dismissButton = {
                TextButton(onClick = { rejectTargetOrder = null }) { Text("Cancel") }
            }
        )
    }

    val filteredOrders = remember(orders, filterStatus) {
        if (filterStatus == null) orders else orders.filter { it.orderStatus == filterStatus }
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
            Text("Takeaway Order Queue", style = MaterialTheme.typography.headlineSmall)
            Text("Verify UPI Txn ID & advance kitchen stages", style = MaterialTheme.typography.bodyMedium, color = MutedSlate)

            LazyRow(
                modifier = Modifier.padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = filterStatus == null,
                        onClick = { filterStatus = null },
                        label = { Text("All (${orders.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ObsidianBlack,
                            selectedLabelColor = PureWhite
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
                items(
                    listOf(
                        OrderStatus.PAID,
                        OrderStatus.ACCEPTED,
                        OrderStatus.PREPARING,
                        OrderStatus.READY_FOR_PICKUP,
                        OrderStatus.COMPLETED,
                        OrderStatus.REJECTED
                    )
                ) { st ->
                    FilterChip(
                        selected = filterStatus == st,
                        onClick = { filterStatus = st },
                        label = { Text(st.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ObsidianBlack,
                            selectedLabelColor = PureWhite
                        ),
                        modifier = Modifier.height(48.dp)
                    )
                }
            }

            if (filteredOrders.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No orders in this queue", color = MutedSlate)
                }
                return@Column
            }

            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredOrders, key = { it.id }) { order ->
                    AdminOrderCard(
                        order = order,
                        isBusy = isBusy,
                        onAdvance = { next -> onUpdateStatus(order.id, next) },
                        onReject = { rejectTargetOrder = order }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: AdminOrder,
    isBusy: Boolean,
    onAdvance: (OrderStatus) -> Unit,
    onReject: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = PureWhite),
        border = BorderStroke(1.dp, HairlineGray)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Order #${order.id.takeLast(6).uppercase()}", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "${order.customerName} • ${order.customerPhone.ifBlank { order.customerEmail }}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MutedSlate
                    )
                }
                Surface(color = VegSoftTint, shape = RoundedCornerShape(8.dp)) {
                    Text(
                        order.orderStatus.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = VegEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            if (order.upiTxnId.isNotBlank()) {
                Text("UPI Txn: ${order.upiTxnId}", style = MaterialTheme.typography.labelMedium, color = ObsidianBlack)
            }
            if (!order.couponCode.isNullOrBlank()) {
                Text(
                    "Coupon: ${order.couponCode} (-${AdminPriceHelper.formatInr(order.discountPaise)})",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralOffer
                )
            }

            HorizontalDivider(color = HairlineGray)
            order.items.forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("${item.quantity} × ${item.name}", style = MaterialTheme.typography.bodyMedium)
                    Text(AdminPriceHelper.formatInr(item.lineTotalPaise), style = MaterialTheme.typography.bodyMedium)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Total Paid (UPI)", fontWeight = FontWeight.Bold)
                Text(AdminPriceHelper.formatInr(order.finalPayablePaise), fontWeight = FontWeight.Bold)
            }

            val nextStep = when (order.orderStatus) {
                OrderStatus.PAID -> OrderStatus.ACCEPTED to "Accept Order"
                OrderStatus.ACCEPTED -> OrderStatus.PREPARING to "Start Preparing"
                OrderStatus.PREPARING -> OrderStatus.READY_FOR_PICKUP to "Mark Ready for Pickup"
                OrderStatus.READY_FOR_PICKUP -> OrderStatus.COMPLETED to "Mark Completed"
                else -> null
            }

            if (nextStep != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onAdvance(nextStep.first) },
                        enabled = !isBusy,
                        colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(nextStep.second, fontWeight = FontWeight.Bold)
                    }
                    if (order.orderStatus in setOf(OrderStatus.PAID, OrderStatus.ACCEPTED, OrderStatus.PREPARING)) {
                        OutlinedButton(
                            onClick = onReject,
                            enabled = !isBusy,
                            border = BorderStroke(1.dp, NonVegCrimson),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Reject & Refund", color = NonVegCrimson)
                        }
                    }
                }
            }
        }
    }
}

package com.kanchanscafe.customer.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.kanchanscafe.customer.model.BillSummary
import com.kanchanscafe.customer.model.Order
import com.kanchanscafe.customer.model.PaymentSettings
import com.kanchanscafe.customer.model.PaymentStatus
import com.kanchanscafe.customer.model.PriceCalculator
import com.kanchanscafe.customer.ui.theme.AmberSoftTint
import com.kanchanscafe.customer.ui.theme.AmberWarning
import com.kanchanscafe.customer.ui.theme.CharcoalCard
import com.kanchanscafe.customer.ui.theme.CoralOffer
import com.kanchanscafe.customer.ui.theme.CoralSoftTint
import com.kanchanscafe.customer.ui.theme.HairlineGray
import com.kanchanscafe.customer.ui.theme.MutedSlate
import com.kanchanscafe.customer.ui.theme.NonVegCrimson
import com.kanchanscafe.customer.ui.theme.NonVegSoftTint
import com.kanchanscafe.customer.ui.theme.ObsidianBlack
import com.kanchanscafe.customer.ui.theme.PureWhite
import com.kanchanscafe.customer.ui.theme.SoftGraySurface
import com.kanchanscafe.customer.ui.theme.VegEmerald
import com.kanchanscafe.customer.ui.theme.VegSoftTint
import com.kanchanscafe.customer.viewmodel.CheckoutUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UpiCheckoutScreen(
    isLiveFirebase: Boolean,
    billSummary: BillSummary,
    paymentSettings: PaymentSettings,
    checkoutUiState: CheckoutUiState,
    liveOrder: Order?,
    onBack: () -> Unit,
    onSelectPickupTime: (String) -> Unit,
    onCreateOrderSession: () -> Unit,
    onOrderConfirmedNavigate: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val pickupSlots = listOf("ASAP (15-20 mins)", "In 30 mins", "In 45 mins")

    LaunchedEffect(liveOrder?.paymentStatus) {
        if (liveOrder?.paymentStatus == PaymentStatus.PAID) {
            onOrderConfirmedNavigate()
        }
    }

    Scaffold(
        containerColor = PureWhite,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("UPI Takeaway Checkout", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "STRICTLY TAKEAWAY ONLY • UPI ONLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = CoralOffer
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to cart")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = PureWhite)
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    color = CharcoalCard,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Payable via UPI",
                                style = MaterialTheme.typography.labelMedium,
                                color = PureWhite.copy(alpha = 0.75f)
                            )
                            Text(
                                text = PriceCalculator.formatInr(
                                    checkoutUiState.session?.amountPaise ?: billSummary.finalPayablePaise
                                ),
                                style = MaterialTheme.typography.headlineLarge,
                                color = PureWhite
                            )
                        }
                        Surface(color = CoralOffer, shape = RoundedCornerShape(8.dp)) {
                            Text(
                                text = "₹0 EXTRA FEES",
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // Pickup Time Slot
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Takeaway Counter Pickup Time", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pickupSlots.forEach { slot ->
                            val selected = checkoutUiState.pickupTimeLabel == slot
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPickupTime(slot) },
                                label = { Text(slot, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = ObsidianBlack,
                                    selectedLabelColor = PureWhite
                                ),
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }

                if (!checkoutUiState.error.isNullOrBlank()) {
                    Surface(
                        color = NonVegSoftTint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NonVegCrimson.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = checkoutUiState.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NonVegCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                val session = checkoutUiState.session
                if (session == null) {
                    Button(
                        onClick = onCreateOrderSession,
                        enabled = !checkoutUiState.isCreatingOrder && paymentSettings.isUpiEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralOffer),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("create_upi_session_button")
                    ) {
                        if (checkoutUiState.isCreatingOrder) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PureWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = if (paymentSettings.isUpiEnabled) {
                                    "Generate Verified UPI Payment"
                                } else {
                                    "UPI Payments Temporarily Paused"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!isLiveFirebase) {
                        Surface(
                            color = AmberSoftTint,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = "Preview mode: Live UPI orders require Firebase Cloud Functions + Razorpay webhook on project kanchans-cafe-2c0c4.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AmberWarning,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                } else {
                    // Launch UPI Intent + Live Merchant QR
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, HairlineGray)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.VerifiedUser, contentDescription = null, tint = VegEmerald)
                                Text(
                                    "Order #${session.orderId.takeLast(6).uppercase()} Ready for UPI",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(session.upiUri))
                                    val chooser = Intent.createChooser(intent, "Pay with GPay, PhonePe, Paytm or BHIM")
                                    runCatching { context.startActivity(chooser) }.onFailure {
                                        Toast.makeText(
                                            context,
                                            "No UPI app found. Scan the Merchant QR code below.",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = CoralOffer),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("pay_upi_button")
                            ) {
                                Text("Pay via GPay / PhonePe / Paytm / BHIM", fontWeight = FontWeight.Bold)
                            }

                            val qrUrl = session.qrImageUrl.ifBlank { paymentSettings.qrImageUrl }
                            if (qrUrl.isNotBlank()) {
                                AsyncImage(
                                    model = qrUrl,
                                    contentDescription = "Rajveer's Kanchans Cafe Merchant UPI QR Code",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .size(210.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Surface(
                                    color = SoftGraySurface,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(160.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Default.QrCode2,
                                            contentDescription = "Merchant UPI QR",
                                            tint = ObsidianBlack,
                                            modifier = Modifier.size(104.dp)
                                        )
                                    }
                                }
                            }

                            val displayUpi = session.upiId.ifBlank { paymentSettings.upiId }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(displayUpi))
                                    Toast.makeText(context, "Copied UPI ID: $displayUpi", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("${session.merchantName} • $displayUpi")
                            }

                            Surface(
                                color = CoralSoftTint,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (liveOrder?.paymentStatus == PaymentStatus.PAID) {
                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = VegEmerald)
                                        Text(
                                            "Payment confirmed by server! Redirecting to order tracker...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = VegEmerald
                                        )
                                    } else {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = CoralOffer
                                        )
                                        Text(
                                            "Awaiting server-side webhook verification. Order confirms automatically once Razorpay/UPI settles.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CharcoalCard
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

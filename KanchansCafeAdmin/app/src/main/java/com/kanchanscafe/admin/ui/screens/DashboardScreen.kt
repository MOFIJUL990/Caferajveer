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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kanchanscafe.admin.model.AdminPriceHelper
import com.kanchanscafe.admin.model.DashboardKpis
import com.kanchanscafe.admin.ui.theme.AmberSoftTint
import com.kanchanscafe.admin.ui.theme.AmberWarning
import com.kanchanscafe.admin.ui.theme.CharcoalCard
import com.kanchanscafe.admin.ui.theme.CoralOffer
import com.kanchanscafe.admin.ui.theme.CoralSoftTint
import com.kanchanscafe.admin.ui.theme.HairlineGray
import com.kanchanscafe.admin.ui.theme.MutedSlate
import com.kanchanscafe.admin.ui.theme.NonVegCrimson
import com.kanchanscafe.admin.ui.theme.NonVegSoftTint
import com.kanchanscafe.admin.ui.theme.ObsidianBlack
import com.kanchanscafe.admin.ui.theme.PureWhite
import com.kanchanscafe.admin.ui.theme.SoftGraySurface
import com.kanchanscafe.admin.ui.theme.VegEmerald
import com.kanchanscafe.admin.ui.theme.VegSoftTint

@Composable
fun DashboardScreen(
    adminEmail: String,
    kpis: DashboardKpis,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(PureWhite),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("KANCHANS CAFE • ADMIN", style = MaterialTheme.typography.labelLarge, color = CoralOffer)
                        Text("Live Counter Dashboard", style = MaterialTheme.typography.headlineSmall)
                        Text(adminEmail, style = MaterialTheme.typography.labelSmall, color = MutedSlate)
                    }
                    IconButton(onClick = onLogout, modifier = Modifier.testTag("admin_logout_button")) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Log out", tint = ObsidianBlack)
                    }
                }
            }

            item {
                Surface(
                    color = CharcoalCard,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Today's Sales (UPI)", style = MaterialTheme.typography.labelMedium, color = PureWhite.copy(alpha = 0.7f))
                            Text(
                                AdminPriceHelper.formatInr(kpis.todaysSalesPaise),
                                style = MaterialTheme.typography.headlineLarge,
                                color = PureWhite
                            )
                            Text(
                                "${kpis.todaysOrders} takeaway orders today",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF86EFAC)
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Sales", style = MaterialTheme.typography.labelMedium, color = PureWhite.copy(alpha = 0.7f))
                            Text(
                                AdminPriceHelper.formatInr(kpis.totalSalesPaise),
                                style = MaterialTheme.typography.titleLarge,
                                color = CoralOffer
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Pending / Paid",
                        value = kpis.pendingCount.toString(),
                        bg = VegSoftTint,
                        accent = VegEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Preparing",
                        value = kpis.preparingCount.toString(),
                        bg = AmberSoftTint,
                        accent = AmberWarning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Ready for Pickup",
                        value = kpis.readyCount.toString(),
                        bg = CoralSoftTint,
                        accent = CoralOffer,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Completed",
                        value = kpis.completedCount.toString(),
                        bg = SoftGraySurface,
                        accent = ObsidianBlack,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                KpiCard(
                    title = "Failed UPI Payments",
                    value = kpis.failedPaymentsCount.toString(),
                    bg = NonVegSoftTint,
                    accent = NonVegCrimson,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    bg: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = BorderStroke(1.dp, HairlineGray)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MutedSlate)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = accent)
        }
    }
}

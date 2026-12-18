package com.kanchanscafe.customer.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kanchanscafe.customer.model.UserProfile
import com.kanchanscafe.customer.ui.theme.AmberSoftTint
import com.kanchanscafe.customer.ui.theme.AmberWarning
import com.kanchanscafe.customer.ui.theme.CoralOffer
import com.kanchanscafe.customer.ui.theme.HairlineGray
import com.kanchanscafe.customer.ui.theme.MutedSlate
import com.kanchanscafe.customer.ui.theme.ObsidianBlack
import com.kanchanscafe.customer.ui.theme.PureWhite
import com.kanchanscafe.customer.ui.theme.SoftGraySurface
import com.kanchanscafe.customer.ui.theme.VegEmerald
import com.kanchanscafe.customer.ui.theme.VegSoftTint

@Composable
fun AccountScreen(
    currentUser: UserProfile?,
    ordersCount: Int,
    onOpenAuth: () -> Unit,
    onOpenOrders: () -> Unit,
    onUpdateName: (String) -> Unit,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showEditName by remember { mutableStateOf(false) }
    var editedName by remember(currentUser?.fullName) { mutableStateOf(currentUser?.fullName ?: "") }

    if (showEditName) {
        AlertDialog(
            onDismissRequest = { showEditName = false },
            title = { Text("Edit Full Name") },
            text = {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("Full Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editedName.isNotBlank()) {
                            onUpdateName(editedName)
                        }
                        showEditName = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack)
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditName = false }) { Text("Cancel") }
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
                .widthIn(max = 600.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text("My Cafe Account", style = MaterialTheme.typography.headlineSmall)

            if (currentUser == null) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = SoftGraySurface)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Browsing as Guest", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Sign in with Email or +91 Mobile OTP to verify your account, save order history, and checkout via UPI.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSlate
                        )
                        Button(
                            onClick = onOpenAuth,
                            colors = ButtonDefaults.buttonColors(containerColor = CoralOffer),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("account_signin_button")
                        ) {
                            Text("Sign In / Register", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                return@Column
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, HairlineGray)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(ObsidianBlack),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Person, contentDescription = null, tint = PureWhite)
                            }
                            Column {
                                Text(currentUser.fullName, style = MaterialTheme.typography.titleLarge)
                                if (currentUser.email.isNotBlank()) {
                                    Text(currentUser.email, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                                }
                                if (currentUser.phone.isNotBlank()) {
                                    Text(currentUser.phone, style = MaterialTheme.typography.bodyMedium, color = MutedSlate)
                                }
                            }
                        }
                        IconButton(onClick = { showEditName = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit full name")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (currentUser.email.isNotBlank()) {
                            VerificationBadge(
                                label = if (currentUser.emailVerified) "Email Verified" else "Email Pending",
                                verified = currentUser.emailVerified
                            )
                        }
                        if (currentUser.phone.isNotBlank()) {
                            VerificationBadge(
                                label = if (currentUser.phoneVerified) "Mobile Verified" else "Mobile Pending",
                                verified = currentUser.phoneVerified
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = onOpenOrders,
                border = BorderStroke(1.dp, HairlineGray),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = ObsidianBlack)
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    "Takeaway Order History ($ordersCount)",
                    color = ObsidianBlack,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onLogout,
                border = BorderStroke(1.dp, CoralOffer),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CoralOffer)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out", color = CoralOffer, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun VerificationBadge(label: String, verified: Boolean) {
    Surface(
        color = if (verified) VegSoftTint else AmberSoftTint,
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Verified,
                contentDescription = null,
                tint = if (verified) VegEmerald else AmberWarning,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (verified) VegEmerald else AmberWarning
            )
        }
    }
}

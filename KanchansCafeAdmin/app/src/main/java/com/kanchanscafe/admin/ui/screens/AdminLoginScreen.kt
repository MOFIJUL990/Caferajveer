package com.kanchanscafe.admin.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kanchanscafe.admin.ui.theme.AmberSoftTint
import com.kanchanscafe.admin.ui.theme.AmberWarning
import com.kanchanscafe.admin.ui.theme.CoralOffer
import com.kanchanscafe.admin.ui.theme.HairlineGray
import com.kanchanscafe.admin.ui.theme.MutedSlate
import com.kanchanscafe.admin.ui.theme.NonVegCrimson
import com.kanchanscafe.admin.ui.theme.NonVegSoftTint
import com.kanchanscafe.admin.ui.theme.ObsidianBlack
import com.kanchanscafe.admin.ui.theme.PureWhite
import com.kanchanscafe.admin.ui.theme.VegEmerald
import com.kanchanscafe.admin.ui.theme.VegSoftTint
import com.kanchanscafe.admin.viewmodel.AdminAuthState

@Composable
fun AdminLoginScreen(
    isLiveFirebase: Boolean,
    authState: AdminAuthState,
    onSignIn: (String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Staff Password Reset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your authorized admin email address.")
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Admin Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSendPasswordReset(resetEmail)
                        showResetDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack)
                ) {
                    Text("Send Reset Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = ObsidianBlack,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.AdminPanelSettings,
                    contentDescription = "Admin Staff Console",
                    tint = CoralOffer,
                    modifier = Modifier
                        .padding(16.dp)
                        .size(36.dp)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("RAJVEER'S KANCHANS CAFE", style = MaterialTheme.typography.labelLarge, color = CoralOffer)
                Text("Authorized Staff Console", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Email + Password sign-in only. Verified against admins/{uid}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedSlate
                )
            }

            if (!isLiveFirebase) {
                Surface(
                    color = AmberSoftTint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Firebase config missing. Add GOOGLE_SERVICES_ADMIN_JSON for kanchans-cafe-2c0c4 to sign in.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberWarning,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!authState.error.isNullOrBlank()) {
                Surface(
                    color = NonVegSoftTint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, NonVegCrimson.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authState.error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = NonVegCrimson,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!authState.infoMessage.isNullOrBlank()) {
                Surface(
                    color = VegSoftTint,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = authState.infoMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = VegEmerald,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = PureWhite),
                border = BorderStroke(1.dp, HairlineGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Staff Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier.fillMaxWidth().testTag("admin_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = {
                            resetEmail = email
                            showResetDialog = true
                        }) {
                            Text("Forgot Password?", color = MutedSlate)
                        }
                    }

                    Button(
                        onClick = { onSignIn(email, password) },
                        enabled = !authState.isLoading,
                        colors = ButtonDefaults.buttonColors(containerColor = CoralOffer),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("admin_login_button")
                    ) {
                        if (authState.isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = PureWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text("Sign In to Staff Console", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

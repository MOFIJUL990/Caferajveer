package com.kanchanscafe.customer.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.kanchanscafe.customer.model.UserProfile
import com.kanchanscafe.customer.ui.theme.AmberSoftTint
import com.kanchanscafe.customer.ui.theme.AmberWarning
import com.kanchanscafe.customer.ui.theme.CoralOffer
import com.kanchanscafe.customer.ui.theme.HairlineGray
import com.kanchanscafe.customer.ui.theme.MutedSlate
import com.kanchanscafe.customer.ui.theme.NonVegCrimson
import com.kanchanscafe.customer.ui.theme.NonVegSoftTint
import com.kanchanscafe.customer.ui.theme.ObsidianBlack
import com.kanchanscafe.customer.ui.theme.PureWhite
import com.kanchanscafe.customer.ui.theme.SoftGraySurface
import com.kanchanscafe.customer.ui.theme.VegEmerald
import com.kanchanscafe.customer.ui.theme.VegSoftTint
import com.kanchanscafe.customer.viewmodel.AuthUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    isLiveFirebase: Boolean,
    currentUser: UserProfile?,
    authUiState: AuthUiState,
    onBack: () -> Unit,
    onSignInEmail: (String, String) -> Unit,
    onRegisterEmail: (String, String, String) -> Unit,
    onSendPasswordReset: (String) -> Unit,
    onResendVerificationEmail: () -> Unit,
    onRefreshVerificationStatus: () -> Unit,
    onSendPhoneOtp: (Activity, String) -> Unit,
    onVerifyPhoneOtp: (String) -> Unit,
    onVerifiedContinue: () -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Email, 1 = +91 Phone OTP
    var isRegisterMode by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }

    var phoneDigits by remember { mutableStateOf("") }
    var otpDigits by remember { mutableStateOf("") }

    LaunchedEffect(currentUser?.isVerifiedCustomer) {
        if (currentUser?.isVerifiedCustomer == true) {
            onVerifiedContinue()
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your registered email to receive a password reset link.")
                    OutlinedTextField(
                        value = resetEmail,
                        onValueChange = { resetEmail = it },
                        label = { Text("Email Address") },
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
                    Text("Send Link")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = PureWhite,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Customer Sign In", style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = "Verification required before takeaway checkout",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSlate
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("auth_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (!isLiveFirebase) {
                    Surface(
                        color = AmberSoftTint,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = "Firebase config is currently in offline preview mode. Add google-services.json for kanchans-cafe-2c0c4 to enable live Email & +91 SMS OTP verification.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = AmberWarning,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // If signed in with unverified email, show verification gate
                if (currentUser != null && !currentUser.isVerifiedCustomer) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SoftGraySurface),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.MarkEmailRead, contentDescription = null, tint = CoralOffer)
                                Text("Verify Your Email to Continue", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                "We sent a verification link to ${currentUser.email}. Open your inbox, tap the link, then tap Refresh Status below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onRefreshVerificationStatus,
                                    colors = ButtonDefaults.buttonColors(containerColor = ObsidianBlack),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("I've Verified")
                                }
                                OutlinedButton(
                                    onClick = onResendVerificationEmail,
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text("Resend Link")
                                }
                            }
                        }
                    }
                }

                // Two Login Mode Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("Email & Password", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ObsidianBlack,
                            selectedLabelColor = PureWhite,
                            selectedLeadingIconColor = PureWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auth_tab_email")
                    )

                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        leadingIcon = { Icon(Icons.Default.PhoneAndroid, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        label = { Text("+91 Mobile OTP", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ObsidianBlack,
                            selectedLabelColor = PureWhite,
                            selectedLeadingIconColor = PureWhite
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("auth_tab_phone")
                    )
                }

                if (!authUiState.error.isNullOrBlank()) {
                    Surface(
                        color = NonVegSoftTint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, NonVegCrimson.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = authUiState.error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = NonVegCrimson,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (!authUiState.infoMessage.isNullOrBlank()) {
                    Surface(
                        color = VegSoftTint,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, VegEmerald.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = authUiState.infoMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VegEmerald,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (selectedTab == 0) {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, HairlineGray)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isRegisterMode) "Create Cafe Account" else "Sign In with Email",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                TextButton(onClick = { isRegisterMode = !isRegisterMode }) {
                                    Text(
                                        text = if (isRegisterMode) "Already have account?" else "New customer?",
                                        color = CoralOffer
                                    )
                                }
                            }

                            if (isRegisterMode) {
                                OutlinedTextField(
                                    value = fullName,
                                    onValueChange = { fullName = it },
                                    label = { Text("Full Name") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("register_name_input")
                                )
                            }

                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email Address") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                modifier = Modifier.fillMaxWidth().testTag("email_input")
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
                                            contentDescription = "Toggle password visibility"
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().testTag("password_input")
                            )

                            if (!isRegisterMode) {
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
                            }

                            Button(
                                onClick = {
                                    if (isRegisterMode) {
                                        onRegisterEmail(fullName, email, password)
                                    } else {
                                        onSignInEmail(email, password)
                                    }
                                },
                                enabled = !authUiState.isLoading,
                                colors = ButtonDefaults.buttonColors(containerColor = CoralOffer),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("login_submit_button")
                            ) {
                                if (authUiState.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = PureWhite,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = if (isRegisterMode) "Register & Send Verification Link" else "Sign In",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = PureWhite),
                        border = BorderStroke(1.dp, HairlineGray)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Mobile OTP Sign In (+91)", style = MaterialTheme.typography.titleLarge)
                            Text(
                                "Fast 6-digit SMS verification for takeaway pickup alerts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MutedSlate
                            )

                            OutlinedTextField(
                                value = phoneDigits,
                                onValueChange = { input ->
                                    phoneDigits = input.filter { it.isDigit() }.take(10)
                                },
                                label = { Text("10-digit Mobile Number") },
                                prefix = { Text("+91 ", fontWeight = FontWeight.Bold) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier.fillMaxWidth().testTag("phone_input")
                            )

                            if (authUiState.verificationId != null) {
                                OutlinedTextField(
                                    value = otpDigits,
                                    onValueChange = { input ->
                                        otpDigits = input.filter { it.isDigit() }.take(6)
                                    },
                                    label = { Text("6-digit SMS OTP") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    modifier = Modifier.fillMaxWidth().testTag("otp_input")
                                )

                                Button(
                                    onClick = { onVerifyPhoneOtp(otpDigits) },
                                    enabled = !authUiState.isLoading && otpDigits.length == 6,
                                    colors = ButtonDefaults.buttonColors(containerColor = CoralOffer),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("verify_otp_button")
                                ) {
                                    Text("Verify 6-Digit OTP", fontWeight = FontWeight.Bold)
                                }
                            }

                            val canResend = authUiState.resendSecondsRemaining == 0
                            OutlinedButton(
                                onClick = {
                                    val activity = context.findActivity()
                                    if (activity != null) {
                                        onSendPhoneOtp(activity, phoneDigits)
                                    }
                                },
                                enabled = !authUiState.isLoading && (authUiState.verificationId == null || canResend),
                                border = BorderStroke(1.dp, ObsidianBlack),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("send_otp_button")
                            ) {
                                val label = when {
                                    authUiState.verificationId == null -> "Send 6-Digit OTP"
                                    canResend -> "Resend OTP"
                                    else -> "Resend OTP in ${authUiState.resendSecondsRemaining}s"
                                }
                                Text(label, color = ObsidianBlack, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

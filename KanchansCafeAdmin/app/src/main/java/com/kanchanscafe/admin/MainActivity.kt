package com.kanchanscafe.admin

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kanchanscafe.admin.ui.screens.AdminLoginScreen
import com.kanchanscafe.admin.ui.screens.CouponsAndPaymentsScreen
import com.kanchanscafe.admin.ui.screens.DashboardScreen
import com.kanchanscafe.admin.ui.screens.MenuManagementScreen
import com.kanchanscafe.admin.ui.screens.OrderQueueScreen
import com.kanchanscafe.admin.ui.theme.CoralOffer
import com.kanchanscafe.admin.ui.theme.CoralSoftTint
import com.kanchanscafe.admin.ui.theme.KanchansCafeAdminTheme
import com.kanchanscafe.admin.ui.theme.MutedSlate
import com.kanchanscafe.admin.ui.theme.ObsidianBlack
import com.kanchanscafe.admin.ui.theme.PureWhite
import com.kanchanscafe.admin.viewmodel.AdminViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KanchansCafeAdminTheme {
                KanchansAdminApp()
            }
        }
    }
}

@Composable
fun KanchansAdminApp(vm: AdminViewModel = viewModel()) {
    val context = LocalContext.current
    val authState by vm.authState.collectAsStateWithLifecycle()
    val kpis by vm.dashboardKpis.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val coupons by vm.coupons.collectAsStateWithLifecycle()
    val paymentSettings by vm.paymentSettings.collectAsStateWithLifecycle()
    val paymentLogs by vm.paymentLogs.collectAsStateWithLifecycle()
    val actionMessage by vm.actionMessage.collectAsStateWithLifecycle()
    val isBusy by vm.isBusy.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = {}
    )

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(actionMessage) {
        val msg = actionMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearActionMessage()
        }
    }

    if (authState.isCheckingSession) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = CoralOffer)
        }
        return
    }

    val adminEmail = authState.adminEmail
    if (adminEmail == null) {
        AdminLoginScreen(
            isLiveFirebase = vm.isLiveFirebase,
            authState = authState,
            onSignIn = vm::signIn,
            onSendPasswordReset = vm::sendPasswordReset
        )
        return
    }

    Scaffold(
        containerColor = PureWhite,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            NavigationBar(containerColor = PureWhite) {
                val tabs = listOf(
                    "Dashboard" to Icons.Default.Analytics,
                    "Orders" to Icons.Default.ReceiptLong,
                    "Menu" to Icons.Default.RestaurantMenu,
                    "UPI & Promos" to Icons.Default.LocalOffer
                )
                tabs.forEachIndexed { idx, (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CoralOffer,
                            selectedTextColor = ObsidianBlack,
                            indicatorColor = CoralSoftTint,
                            unselectedIconColor = MutedSlate,
                            unselectedTextColor = MutedSlate
                        )
                    )
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> DashboardScreen(
                adminEmail = adminEmail,
                kpis = kpis,
                onLogout = vm::signOut,
                modifier = Modifier.padding(padding)
            )
            1 -> OrderQueueScreen(
                orders = orders,
                isBusy = isBusy,
                onUpdateStatus = vm::updateOrderStatus,
                onRejectAndRefund = vm::rejectAndRefundOrder,
                modifier = Modifier.padding(padding)
            )
            2 -> MenuManagementScreen(
                products = products,
                isBusy = isBusy,
                onSaveProduct = vm::saveProduct,
                onToggleAvailable = vm::toggleProductAvailability,
                onArchiveProduct = vm::archiveProduct,
                modifier = Modifier.padding(padding)
            )
            3 -> CouponsAndPaymentsScreen(
                coupons = coupons,
                paymentSettings = paymentSettings,
                paymentLogs = paymentLogs,
                isBusy = isBusy,
                onSaveCoupon = vm::saveCoupon,
                onToggleCouponActive = vm::toggleCouponActive,
                onDeleteCoupon = vm::deleteCoupon,
                onSavePaymentSettings = vm::savePaymentSettings,
                modifier = Modifier.padding(padding)
            )
        }
    }
}

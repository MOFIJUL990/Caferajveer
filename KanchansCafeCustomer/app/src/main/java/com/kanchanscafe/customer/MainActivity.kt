package com.kanchanscafe.customer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.RestaurantMenu
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.kanchanscafe.customer.ui.screens.AccountScreen
import com.kanchanscafe.customer.ui.screens.AuthScreen
import com.kanchanscafe.customer.ui.screens.CartScreen
import com.kanchanscafe.customer.ui.screens.HomeMenuScreen
import com.kanchanscafe.customer.ui.screens.OrdersScreen
import com.kanchanscafe.customer.ui.screens.UpiCheckoutScreen
import com.kanchanscafe.customer.ui.theme.CoralOffer
import com.kanchanscafe.customer.ui.theme.CoralSoftTint
import com.kanchanscafe.customer.ui.theme.KanchansCafeCustomerTheme
import com.kanchanscafe.customer.ui.theme.MutedSlate
import com.kanchanscafe.customer.ui.theme.ObsidianBlack
import com.kanchanscafe.customer.ui.theme.PureWhite
import com.kanchanscafe.customer.viewmodel.CustomerViewModel

object CustomerRoutes {
    const val HOME = "home"
    const val CART = "cart"
    const val AUTH = "auth"
    const val CHECKOUT = "checkout"
    const val ORDERS = "orders"
    const val ACCOUNT = "account"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KanchansCafeCustomerTheme {
                KanchansCustomerApp()
            }
        }
    }
}

@Composable
fun KanchansCustomerApp(vm: CustomerViewModel = viewModel()) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStack by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStack?.destination?.route ?: CustomerRoutes.HOME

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

    val currentUser by vm.currentUser.collectAsStateWithLifecycle()
    val filteredProducts by vm.filteredProducts.collectAsStateWithLifecycle()
    val cartQuantities by vm.cartQuantities.collectAsStateWithLifecycle()
    val cartItems by vm.cartItems.collectAsStateWithLifecycle()
    val coupons by vm.coupons.collectAsStateWithLifecycle()
    val appliedCoupon by vm.appliedCoupon.collectAsStateWithLifecycle()
    val couponMessage by vm.couponMessage.collectAsStateWithLifecycle()
    val billSummary by vm.billSummary.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by vm.selectedCategory.collectAsStateWithLifecycle()
    val vegOnly by vm.vegOnly.collectAsStateWithLifecycle()
    val authUiState by vm.authUiState.collectAsStateWithLifecycle()
    val checkoutUiState by vm.checkoutUiState.collectAsStateWithLifecycle()
    val paymentSettings by vm.paymentSettings.collectAsStateWithLifecycle()
    val orders by vm.orders.collectAsStateWithLifecycle()
    val liveCheckoutOrder by vm.liveCheckoutOrder.collectAsStateWithLifecycle()

    val showBottomBar = currentRoute in setOf(
        CustomerRoutes.HOME,
        CustomerRoutes.ORDERS,
        CustomerRoutes.ACCOUNT
    )

    Scaffold(
        containerColor = PureWhite,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(containerColor = PureWhite) {
                    val items = listOf(
                        Triple(CustomerRoutes.HOME, "Menu", Icons.Filled.RestaurantMenu to Icons.Outlined.RestaurantMenu),
                        Triple(CustomerRoutes.ORDERS, "Orders", Icons.Filled.ReceiptLong to Icons.Outlined.ReceiptLong),
                        Triple(CustomerRoutes.ACCOUNT, "Account", Icons.Filled.AccountCircle to Icons.Outlined.AccountCircle)
                    )
                    items.forEach { (route, label, icons) ->
                        val selected = currentRoute == route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(route) {
                                    popUpTo(CustomerRoutes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) icons.first else icons.second,
                                    contentDescription = label
                                )
                            },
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
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = CustomerRoutes.HOME,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(CustomerRoutes.HOME) {
                HomeMenuScreen(
                    isLiveFirebase = vm.isLiveFirebase,
                    products = filteredProducts,
                    cartQuantities = cartQuantities,
                    billSummary = billSummary,
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    vegOnly = vegOnly,
                    onSearchQueryChange = vm::onSearchQueryChange,
                    onCategorySelected = vm::onCategorySelected,
                    onToggleVegOnly = vm::onToggleVegOnly,
                    onAddOrIncrement = vm::incrementCartItem,
                    onDecrement = vm::decrementCartItem,
                    onOpenCart = { navController.navigate(CustomerRoutes.CART) }
                )
            }

            composable(CustomerRoutes.CART) {
                CartScreen(
                    cartItems = cartItems,
                    availableCoupons = coupons,
                    appliedCoupon = appliedCoupon,
                    couponMessage = couponMessage,
                    billSummary = billSummary,
                    currentUser = currentUser,
                    onBack = { navController.popBackStack() },
                    onIncrement = vm::incrementCartItem,
                    onDecrement = vm::decrementCartItem,
                    onRemoveItem = vm::removeCartItem,
                    onApplyCoupon = vm::applyCouponCode,
                    onRemoveCoupon = vm::removeCoupon,
                    onProceedToCheckout = {
                        if (currentUser?.isVerifiedCustomer == true) {
                            vm.resetCheckoutSession()
                            navController.navigate(CustomerRoutes.CHECKOUT)
                        } else {
                            vm.clearAuthFeedback()
                            navController.navigate(CustomerRoutes.AUTH)
                        }
                    }
                )
            }

            composable(CustomerRoutes.AUTH) {
                AuthScreen(
                    isLiveFirebase = vm.isLiveFirebase,
                    currentUser = currentUser,
                    authUiState = authUiState,
                    onBack = { navController.popBackStack() },
                    onSignInEmail = vm::signInWithEmail,
                    onRegisterEmail = vm::registerWithEmail,
                    onSendPasswordReset = vm::sendPasswordReset,
                    onResendVerificationEmail = vm::resendVerificationEmail,
                    onRefreshVerificationStatus = vm::refreshEmailVerificationStatus,
                    onSendPhoneOtp = vm::sendPhoneOtp,
                    onVerifyPhoneOtp = vm::verifyPhoneOtp,
                    onVerifiedContinue = {
                        if (cartItems.isNotEmpty()) {
                            vm.resetCheckoutSession()
                            navController.navigate(CustomerRoutes.CHECKOUT) {
                                popUpTo(CustomerRoutes.AUTH) { inclusive = true }
                            }
                        } else {
                            navController.popBackStack()
                        }
                    }
                )
            }

            composable(CustomerRoutes.CHECKOUT) {
                UpiCheckoutScreen(
                    isLiveFirebase = vm.isLiveFirebase,
                    billSummary = billSummary,
                    paymentSettings = paymentSettings,
                    checkoutUiState = checkoutUiState,
                    liveOrder = liveCheckoutOrder,
                    onBack = { navController.popBackStack() },
                    onSelectPickupTime = vm::setPickupTime,
                    onCreateOrderSession = vm::createServerCheckoutSession,
                    onOrderConfirmedNavigate = {
                        vm.clearCart()
                        vm.resetCheckoutSession()
                        navController.navigate(CustomerRoutes.ORDERS) {
                            popUpTo(CustomerRoutes.HOME) { inclusive = false }
                        }
                    }
                )
            }

            composable(CustomerRoutes.ORDERS) {
                OrdersScreen(
                    currentUser = currentUser,
                    orders = orders
                )
            }

            composable(CustomerRoutes.ACCOUNT) {
                AccountScreen(
                    currentUser = currentUser,
                    ordersCount = orders.size,
                    onOpenAuth = {
                        vm.clearAuthFeedback()
                        navController.navigate(CustomerRoutes.AUTH)
                    },
                    onOpenOrders = {
                        navController.navigate(CustomerRoutes.ORDERS)
                    },
                    onUpdateName = vm::updateCustomerName,
                    onLogout = vm::signOut
                )
            }
        }
    }
}

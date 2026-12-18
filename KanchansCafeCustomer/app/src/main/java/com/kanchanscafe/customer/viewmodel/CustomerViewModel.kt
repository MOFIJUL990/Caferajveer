package com.kanchanscafe.customer.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.FirebaseException
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthProvider
import com.kanchanscafe.customer.data.CustomerRepository
import com.kanchanscafe.customer.model.BillSummary
import com.kanchanscafe.customer.model.CafeCategory
import com.kanchanscafe.customer.model.CartItem
import com.kanchanscafe.customer.model.Coupon
import com.kanchanscafe.customer.model.Order
import com.kanchanscafe.customer.model.PaymentSettings
import com.kanchanscafe.customer.model.PriceCalculator
import com.kanchanscafe.customer.model.Product
import com.kanchanscafe.customer.model.TakeawayOrderSession
import com.kanchanscafe.customer.model.UserProfile
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null,
    val verificationId: String? = null,
    val otpPhoneDisplay: String = "",
    val resendSecondsRemaining: Int = 0
)

data class CheckoutUiState(
    val isCreatingOrder: Boolean = false,
    val session: TakeawayOrderSession? = null,
    val error: String? = null,
    val pickupTimeLabel: String = "ASAP (15-20 mins)"
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CustomerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = CustomerRepository(application.applicationContext)

    val isLiveFirebase: Boolean = repository.isLiveFirebase

    val currentUser: StateFlow<UserProfile?> = repository.observeAuthUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val products: StateFlow<List<Product>> = repository.observeProducts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coupons: StateFlow<List<Coupon>> = repository.observeCoupons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentSettings: StateFlow<PaymentSettings> = repository.observePaymentSettings()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaymentSettings())

    val orders: StateFlow<List<Order>> = currentUser
        .flatMapLatest { user ->
            if (user == null) flowOf(emptyList()) else repository.observeOrders(user.uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow(CafeCategory.ALL)
    val selectedCategory: StateFlow<CafeCategory> = _selectedCategory.asStateFlow()

    private val _vegOnly = MutableStateFlow(false)
    val vegOnly: StateFlow<Boolean> = _vegOnly.asStateFlow()

    private val _cartQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cartQuantities: StateFlow<Map<String, Int>> = _cartQuantities.asStateFlow()

    private val _selectedCouponCode = MutableStateFlow<String?>(null)
    val selectedCouponCode: StateFlow<String?> = _selectedCouponCode.asStateFlow()

    private val _couponMessage = MutableStateFlow<String?>(null)
    val couponMessage: StateFlow<String?> = _couponMessage.asStateFlow()

    private val _authUiState = MutableStateFlow(AuthUiState())
    val authUiState: StateFlow<AuthUiState> = _authUiState.asStateFlow()

    private val _checkoutUiState = MutableStateFlow(CheckoutUiState())
    val checkoutUiState: StateFlow<CheckoutUiState> = _checkoutUiState.asStateFlow()

    private var timerJob: Job? = null
    private var resendToken: PhoneAuthProvider.ForceResendingToken? = null

    val filteredProducts: StateFlow<List<Product>> = combine(
        products,
        searchQuery,
        selectedCategory,
        vegOnly
    ) { all, query, cat, veg ->
        val q = query.trim().lowercase()
        all.filter { item ->
            val matchesCat = cat == CafeCategory.ALL || item.category.equals(cat.displayName, ignoreCase = true)
            val matchesVeg = !veg || item.isVeg
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.description.lowercase().contains(q) ||
                item.category.lowercase().contains(q)
            matchesCat && matchesVeg && matchesQuery
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cartItems: StateFlow<List<CartItem>> = combine(products, cartQuantities) { all, qtyMap ->
        qtyMap.mapNotNull { (id, qty) ->
            if (qty <= 0) return@mapNotNull null
            val product = all.firstOrNull { it.id == id } ?: return@mapNotNull null
            CartItem(product = product, quantity = qty)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appliedCoupon: StateFlow<Coupon?> = combine(coupons, selectedCouponCode) { list, code ->
        if (code.isNullOrBlank()) null else list.firstOrNull { it.code.equals(code, ignoreCase = true) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val billSummary: StateFlow<BillSummary> = combine(cartItems, appliedCoupon) { items, coupon ->
        PriceCalculator.calculateBill(items, coupon)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BillSummary())

    val liveCheckoutOrder: StateFlow<Order?> = checkoutUiState
        .flatMapLatest { state ->
            val orderId = state.session?.orderId
            if (orderId.isNullOrBlank()) flowOf(null) else repository.observeSingleOrder(orderId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun onSearchQueryChange(value: String) {
        _searchQuery.value = value
    }

    fun onCategorySelected(category: CafeCategory) {
        _selectedCategory.value = category
    }

    fun onToggleVegOnly() {
        _vegOnly.value = !_vegOnly.value
    }

    fun incrementCartItem(product: Product) {
        if (!product.isOrderable) return
        _cartQuantities.update { current ->
            val next = (current[product.id] ?: 0) + 1
            if (next > product.stock) current else current + (product.id to next)
        }
    }

    fun decrementCartItem(productId: String) {
        _cartQuantities.update { current ->
            val existing = current[productId] ?: 0
            if (existing <= 1) current - productId else current + (productId to existing - 1)
        }
    }

    fun removeCartItem(productId: String) {
        _cartQuantities.update { it - productId }
    }

    fun clearCart() {
        _cartQuantities.value = emptyMap()
        _selectedCouponCode.value = null
        _couponMessage.value = null
    }

    fun applyCouponCode(rawCode: String) {
        val code = rawCode.trim().uppercase()
        if (code.isEmpty()) {
            _couponMessage.value = "Enter a coupon code."
            return
        }
        val coupon = coupons.value.firstOrNull { it.code.equals(code, ignoreCase = true) }
        if (coupon == null) {
            _couponMessage.value = "Coupon $code not found."
            return
        }
        val subtotal = cartItems.value.sumOf { it.lineTotalPaise }
        val validation = PriceCalculator.validateCoupon(coupon, subtotal)
        validation.onSuccess { discount ->
            _selectedCouponCode.value = coupon.code
            _couponMessage.value = "${coupon.code} applied! You save ${PriceCalculator.formatInr(discount)}."
        }.onFailure { err ->
            _couponMessage.value = err.message ?: "Coupon cannot be applied."
        }
    }

    fun removeCoupon() {
        _selectedCouponCode.value = null
        _couponMessage.value = null
    }

    fun setPickupTime(label: String) {
        _checkoutUiState.update { it.copy(pickupTimeLabel = label) }
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            repository.signInWithEmail(email, password)
                .onSuccess { user ->
                    val msg = if (user.isVerifiedCustomer) {
                        "Welcome back, ${user.fullName}!"
                    } else {
                        "Signed in. Please verify your email link before checkout."
                    }
                    _authUiState.update { it.copy(isLoading = false, infoMessage = msg) }
                }
                .onFailure { e ->
                    _authUiState.update { it.copy(isLoading = false, error = e.message ?: "Sign-in failed.") }
                }
        }
    }

    fun registerWithEmail(fullName: String, email: String, password: String) {
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            repository.registerWithEmail(fullName, email, password)
                .onSuccess {
                    _authUiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = "Account created! Verification link sent to $email."
                        )
                    }
                }
                .onFailure { e ->
                    _authUiState.update { it.copy(isLoading = false, error = e.message ?: "Registration failed.") }
                }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            repository.sendPasswordReset(email)
                .onSuccess {
                    _authUiState.update {
                        it.copy(isLoading = false, infoMessage = "Password reset link sent to $email.")
                    }
                }
                .onFailure { e ->
                    _authUiState.update { it.copy(isLoading = false, error = e.message ?: "Could not send reset email.") }
                }
        }
    }

    fun resendVerificationEmail() {
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            repository.sendEmailVerification()
                .onSuccess {
                    _authUiState.update {
                        it.copy(isLoading = false, infoMessage = "Verification link re-sent. Check your inbox.")
                    }
                }
                .onFailure { e ->
                    _authUiState.update { it.copy(isLoading = false, error = e.message ?: "Unable to send email.") }
                }
        }
    }

    fun refreshEmailVerificationStatus() {
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, error = null) }
            repository.refreshCurrentUser()
                .onSuccess { user ->
                    _authUiState.update {
                        it.copy(
                            isLoading = false,
                            infoMessage = if (user.emailVerified) "Email verified!" else "Email still pending verification."
                        )
                    }
                }
                .onFailure { e ->
                    _authUiState.update { it.copy(isLoading = false, error = e.message) }
                }
        }
    }

    fun sendPhoneOtp(activity: Activity, tenDigitIndianNumber: String) {
        val cleaned = tenDigitIndianNumber.filter { it.isDigit() }
        if (cleaned.length != 10) {
            _authUiState.update { it.copy(error = "Enter a valid 10-digit Indian mobile number.") }
            return
        }
        val formatted = "+91$cleaned"
        _authUiState.update { it.copy(isLoading = true, error = null, infoMessage = null) }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                viewModelScope.launch {
                    repository.signInWithPhoneCredential(credential)
                        .onSuccess {
                            _authUiState.update {
                                it.copy(
                                    isLoading = false,
                                    verificationId = null,
                                    infoMessage = "Mobile auto-verified!"
                                )
                            }
                        }
                        .onFailure { e ->
                            _authUiState.update { it.copy(isLoading = false, error = e.message) }
                        }
                }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                _authUiState.update {
                    it.copy(isLoading = false, error = e.message ?: "OTP verification failed.")
                }
            }

            override fun onCodeSent(verificationId: String, token: PhoneAuthProvider.ForceResendingToken) {
                resendToken = token
                _authUiState.update {
                    it.copy(
                        isLoading = false,
                        verificationId = verificationId,
                        otpPhoneDisplay = formatted,
                        infoMessage = "6-digit OTP sent to $formatted"
                    )
                }
                startResendCountdown()
            }
        }

        repository.startPhoneOtpVerification(activity, formatted, callbacks).onFailure { e ->
            _authUiState.update { it.copy(isLoading = false, error = e.message) }
        }
    }

    fun verifyPhoneOtp(otpCode: String) {
        val verId = _authUiState.value.verificationId
        if (verId.isNullOrBlank()) {
            _authUiState.update { it.copy(error = "Request an OTP first.") }
            return
        }
        val code = otpCode.filter { it.isDigit() }
        if (code.length != 6) {
            _authUiState.update { it.copy(error = "Enter the 6-digit SMS OTP.") }
            return
        }
        viewModelScope.launch {
            _authUiState.update { it.copy(isLoading = true, error = null) }
            val credential = PhoneAuthProvider.getCredential(verId, code)
            repository.signInWithPhoneCredential(credential)
                .onSuccess {
                    timerJob?.cancel()
                    _authUiState.update {
                        it.copy(
                            isLoading = false,
                            verificationId = null,
                            resendSecondsRemaining = 0,
                            infoMessage = "Mobile verified & signed in!"
                        )
                    }
                }
                .onFailure { e ->
                    _authUiState.update { it.copy(isLoading = false, error = e.message ?: "Invalid OTP.") }
                }
        }
    }

    private fun startResendCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            for (sec in 60 downTo 0) {
                _authUiState.update { it.copy(resendSecondsRemaining = sec) }
                if (sec > 0) delay(1000L)
            }
        }
    }

    fun updateCustomerName(name: String) {
        viewModelScope.launch {
            repository.updateFullName(name)
        }
    }

    fun clearAuthFeedback() {
        _authUiState.update { it.copy(error = null, infoMessage = null) }
    }

    fun signOut() {
        repository.signOut()
        _authUiState.value = AuthUiState()
        _checkoutUiState.value = CheckoutUiState()
    }

    fun createServerCheckoutSession() {
        val items = cartItems.value
        if (items.isEmpty()) {
            _checkoutUiState.update { it.copy(error = "Your takeaway cart is empty.") }
            return
        }
        viewModelScope.launch {
            _checkoutUiState.update { it.copy(isCreatingOrder = true, error = null) }
            repository.createTakeawayOrder(
                items = items,
                couponCode = appliedCoupon.value?.code,
                pickupTimeLabel = _checkoutUiState.value.pickupTimeLabel
            ).onSuccess { session ->
                _checkoutUiState.update {
                    it.copy(isCreatingOrder = false, session = session, error = null)
                }
            }.onFailure { err ->
                _checkoutUiState.update {
                    it.copy(
                        isCreatingOrder = false,
                        error = err.message ?: "Could not start UPI checkout."
                    )
                }
            }
        }
    }

    fun resetCheckoutSession() {
        _checkoutUiState.update { it.copy(session = null, error = null, isCreatingOrder = false) }
    }
}

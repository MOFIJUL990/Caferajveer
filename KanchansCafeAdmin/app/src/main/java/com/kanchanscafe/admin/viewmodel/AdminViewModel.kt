package com.kanchanscafe.admin.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kanchanscafe.admin.data.AdminRepository
import com.kanchanscafe.admin.model.AdminCoupon
import com.kanchanscafe.admin.model.AdminOrder
import com.kanchanscafe.admin.model.AdminPriceHelper
import com.kanchanscafe.admin.model.AdminProduct
import com.kanchanscafe.admin.model.DashboardKpis
import com.kanchanscafe.admin.model.OrderStatus
import com.kanchanscafe.admin.model.PaymentLog
import com.kanchanscafe.admin.model.PaymentSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

data class AdminAuthState(
    val isCheckingSession: Boolean = true,
    val isLoading: Boolean = false,
    val adminEmail: String? = null,
    val error: String? = null,
    val infoMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AdminRepository(application.applicationContext)
    val isLiveFirebase: Boolean = repository.isLiveFirebase

    private val _authState = MutableStateFlow(AdminAuthState())
    val authState: StateFlow<AdminAuthState> = _authState.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            repository.verifyActiveAdminSession()
                .onSuccess { email ->
                    _authState.update {
                        it.copy(isCheckingSession = false, adminEmail = email, error = null)
                    }
                }
                .onFailure { err ->
                    _authState.update {
                        it.copy(
                            isCheckingSession = false,
                            adminEmail = null,
                            error = err.message ?: "Access Denied: Authorized Staff Only"
                        )
                    }
                }
        }
    }

    val products: StateFlow<List<AdminProduct>> = authState
        .flatMapLatest { state ->
            if (state.adminEmail == null) flowOf(emptyList()) else repository.observeProducts()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<AdminOrder>> = authState
        .flatMapLatest { state ->
            if (state.adminEmail == null) flowOf(emptyList()) else repository.observeOrders()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val coupons: StateFlow<List<AdminCoupon>> = authState
        .flatMapLatest { state ->
            if (state.adminEmail == null) flowOf(emptyList()) else repository.observeCoupons()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paymentSettings: StateFlow<PaymentSettings> = authState
        .flatMapLatest { state ->
            if (state.adminEmail == null) flowOf(PaymentSettings()) else repository.observePaymentSettings()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaymentSettings())

    val paymentLogs: StateFlow<List<PaymentLog>> = authState
        .flatMapLatest { state ->
            if (state.adminEmail == null) flowOf(emptyList()) else repository.observePaymentLogs()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dashboardKpis: StateFlow<DashboardKpis> = combine(orders, paymentLogs) { ord, logs ->
        AdminPriceHelper.computeKpis(ord, logs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardKpis())

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            repository.signInAdmin(email, password)
                .onSuccess { adminEmail ->
                    _authState.update {
                        it.copy(isLoading = false, adminEmail = adminEmail, error = null)
                    }
                }
                .onFailure { err ->
                    _authState.update {
                        it.copy(
                            isLoading = false,
                            adminEmail = null,
                            error = err.message ?: "Access Denied: Authorized Staff Only"
                        )
                    }
                }
        }
    }

    fun sendPasswordReset(email: String) {
        viewModelScope.launch {
            _authState.update { it.copy(isLoading = true, error = null, infoMessage = null) }
            repository.sendPasswordReset(email)
                .onSuccess {
                    _authState.update {
                        it.copy(isLoading = false, infoMessage = "Password reset link sent to $email.")
                    }
                }
                .onFailure { err ->
                    _authState.update {
                        it.copy(isLoading = false, error = err.message ?: "Could not send reset email.")
                    }
                }
        }
    }

    fun signOut() {
        repository.signOut()
        _authState.value = AdminAuthState(isCheckingSession = false, adminEmail = null)
    }

    fun saveProduct(product: AdminProduct, newPhotoUri: Uri?) {
        viewModelScope.launch {
            _isBusy.value = true
            val photoResult = if (newPhotoUri != null) {
                repository.uploadProductImage(newPhotoUri)
            } else {
                Result.success(product.imageUrl)
            }
            photoResult.onSuccess { finalUrl ->
                repository.saveProduct(product.copy(imageUrl = finalUrl))
                    .onSuccess { _actionMessage.value = "Menu item saved & synced." }
                    .onFailure { _actionMessage.value = it.message ?: "Failed to save item." }
            }.onFailure {
                _actionMessage.value = it.message ?: "Photo upload failed."
            }
            _isBusy.value = false
        }
    }

    fun toggleProductAvailability(product: AdminProduct, available: Boolean) {
        viewModelScope.launch {
            repository.saveProduct(product.copy(isAvailable = available))
                .onFailure { _actionMessage.value = it.message }
        }
    }

    fun archiveProduct(productId: String) {
        viewModelScope.launch {
            repository.archiveProduct(productId)
                .onSuccess { _actionMessage.value = "Item archived (past orders preserved)." }
                .onFailure { _actionMessage.value = it.message }
        }
    }

    fun updateOrderStatus(orderId: String, nextStatus: OrderStatus) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateOrderStatus(orderId, nextStatus)
                .onSuccess { _actionMessage.value = "Order moved to ${nextStatus.label}." }
                .onFailure { _actionMessage.value = it.message ?: "Status update failed." }
            _isBusy.value = false
        }
    }

    fun rejectAndRefundOrder(orderId: String, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.rejectAndRefundOrder(orderId, reason)
                .onSuccess { _actionMessage.value = "Order rejected & UPI refund initiated." }
                .onFailure { _actionMessage.value = it.message ?: "Refund failed." }
            _isBusy.value = false
        }
    }

    fun saveCoupon(coupon: AdminCoupon) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.saveCoupon(coupon)
                .onSuccess { _actionMessage.value = "Coupon ${coupon.code} saved." }
                .onFailure { _actionMessage.value = it.message }
            _isBusy.value = false
        }
    }

    fun toggleCouponActive(coupon: AdminCoupon, active: Boolean) {
        viewModelScope.launch {
            repository.saveCoupon(coupon.copy(isActive = active))
                .onFailure { _actionMessage.value = it.message }
        }
    }

    fun deleteCoupon(couponId: String) {
        viewModelScope.launch {
            repository.deleteCoupon(couponId)
                .onSuccess { _actionMessage.value = "Coupon deleted." }
                .onFailure { _actionMessage.value = it.message }
        }
    }

    fun savePaymentSettings(settings: PaymentSettings, newQrUri: Uri?) {
        viewModelScope.launch {
            _isBusy.value = true
            val qrResult = if (newQrUri != null) {
                repository.uploadPaymentQrImage(newQrUri)
            } else {
                Result.success(settings.qrImageUrl)
            }
            qrResult.onSuccess { url ->
                repository.savePaymentSettings(settings.copy(qrImageUrl = url))
                    .onSuccess { _actionMessage.value = "UPI settings & QR updated." }
                    .onFailure { _actionMessage.value = it.message }
            }.onFailure {
                _actionMessage.value = it.message ?: "QR upload failed."
            }
            _isBusy.value = false
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}

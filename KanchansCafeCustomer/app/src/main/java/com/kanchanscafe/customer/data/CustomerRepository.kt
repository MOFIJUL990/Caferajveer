package com.kanchanscafe.customer.data

import android.app.Activity
import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.PhoneAuthCredential
import com.google.firebase.auth.PhoneAuthOptions
import com.google.firebase.auth.PhoneAuthProvider
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import com.kanchanscafe.customer.model.CartItem
import com.kanchanscafe.customer.model.Coupon
import com.kanchanscafe.customer.model.CouponType
import com.kanchanscafe.customer.model.Order
import com.kanchanscafe.customer.model.OrderItemSnapshot
import com.kanchanscafe.customer.model.OrderStatus
import com.kanchanscafe.customer.model.PaymentSettings
import com.kanchanscafe.customer.model.PaymentStatus
import com.kanchanscafe.customer.model.Product
import com.kanchanscafe.customer.model.TakeawayOrderSession
import com.kanchanscafe.customer.model.UserProfile
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class CustomerRepository(private val context: Context) {

    val isLiveFirebase: Boolean = FirebaseGuard.isFirebaseConfigured(context)

    private val auth: FirebaseAuth? by lazy {
        if (isLiveFirebase) FirebaseAuth.getInstance() else null
    }

    private val firestore: FirebaseFirestore? by lazy {
        if (isLiveFirebase) FirebaseFirestore.getInstance() else null
    }

    private val functions: FirebaseFunctions? by lazy {
        if (isLiveFirebase) FirebaseFunctions.getInstance("asia-south1") else null
    }

    fun observeAuthUser(): Flow<UserProfile?> {
        val firebaseAuth = auth ?: return flowOf(null)
        return callbackFlow {
            val listener = FirebaseAuth.AuthStateListener { fa ->
                val u = fa.currentUser
                trySend(u?.toUserProfile())
            }
            firebaseAuth.addAuthStateListener(listener)
            trySend(firebaseAuth.currentUser?.toUserProfile())
            awaitClose { firebaseAuth.removeAuthStateListener(listener) }
        }
    }

    fun observeProducts(): Flow<List<Product>> {
        val db = firestore ?: return flowOf(OfflineSampleCatalog.products)
        return callbackFlow {
            val registration = db.collection("products")
                .whereEqualTo("isArchived", false)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(OfflineSampleCatalog.products)
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        Product(
                            id = doc.id,
                            name = data["name"] as? String ?: "",
                            description = data["description"] as? String ?: "",
                            category = data["category"] as? String ?: "",
                            imageUrl = data["imageUrl"] as? String ?: "",
                            mrpPaise = (data["mrpPaise"] as? Number)?.toInt() ?: 0,
                            discountPercent = (data["discountPercent"] as? Number)?.toInt() ?: 0,
                            finalPricePaise = (data["finalPricePaise"] as? Number)?.toInt() ?: 0,
                            stock = (data["stock"] as? Number)?.toInt() ?: 0,
                            isVeg = data["isVeg"] as? Boolean ?: true,
                            isPopular = data["isPopular"] as? Boolean ?: false,
                            isAvailable = data["isAvailable"] as? Boolean ?: true,
                            isArchived = data["isArchived"] as? Boolean ?: false
                        )
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeCoupons(): Flow<List<Coupon>> {
        val db = firestore ?: return flowOf(OfflineSampleCatalog.coupons)
        return callbackFlow {
            val registration = db.collection("coupons")
                .whereEqualTo("isActive", true)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(OfflineSampleCatalog.coupons)
                        return@addSnapshotListener
                    }
                    val list = snapshot?.documents?.mapNotNull { doc ->
                        val data = doc.data ?: return@mapNotNull null
                        val ts = data["expiresAt"] as? Timestamp
                        Coupon(
                            id = doc.id,
                            code = data["code"] as? String ?: "",
                            type = CouponType.fromRaw(data["type"] as? String ?: "FLAT"),
                            value = (data["value"] as? Number)?.toInt() ?: 0,
                            minOrderPaise = (data["minOrderPaise"] as? Number)?.toInt() ?: 0,
                            maxDiscountPaise = (data["maxDiscountPaise"] as? Number)?.toInt() ?: 0,
                            expiresAtMillis = ts?.toDate()?.time ?: 0L,
                            totalUsageLimit = (data["totalUsageLimit"] as? Number)?.toInt() ?: 100,
                            usedCount = (data["usedCount"] as? Number)?.toInt() ?: 0,
                            perUserLimit = (data["perUserLimit"] as? Number)?.toInt() ?: 1,
                            isActive = data["isActive"] as? Boolean ?: true
                        )
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observePaymentSettings(): Flow<PaymentSettings> {
        val db = firestore ?: return flowOf(OfflineSampleCatalog.paymentSettings)
        return callbackFlow {
            val registration = db.collection("payment_settings")
                .document("upi_config")
                .addSnapshotListener { doc, _ ->
                    val data = doc?.data
                    if (data == null) {
                        trySend(OfflineSampleCatalog.paymentSettings)
                    } else {
                        trySend(
                            PaymentSettings(
                                upiId = data["upiId"] as? String ?: "kanchanscafe@upi",
                                merchantName = data["merchantName"] as? String ?: "Rajveer's Kanchans Cafe",
                                qrImageUrl = data["qrImageUrl"] as? String ?: "",
                                isUpiEnabled = data["isUpiEnabled"] as? Boolean ?: true
                            )
                        )
                    }
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeOrders(userId: String): Flow<List<Order>> {
        val db = firestore ?: return flowOf(emptyList())
        if (userId.isBlank()) return flowOf(emptyList())
        return callbackFlow {
            val registration = db.collection("orders")
                .whereEqualTo("userId", userId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, _ ->
                    val orders = snapshot?.documents?.mapNotNull { doc ->
                        doc.toOrder()
                    } ?: emptyList()
                    trySend(orders)
                }
            awaitClose { registration.remove() }
        }
    }

    fun observeSingleOrder(orderId: String): Flow<Order?> {
        val db = firestore ?: return flowOf(null)
        if (orderId.isBlank()) return flowOf(null)
        return callbackFlow {
            val registration = db.collection("orders")
                .document(orderId)
                .addSnapshotListener { doc, _ ->
                    trySend(doc?.takeIf { it.exists() }?.toOrder())
                }
            awaitClose { registration.remove() }
        }
    }

    suspend fun signInWithEmail(email: String, password: String): Result<UserProfile> = runCatching {
        val fa = auth ?: error("Firebase is not configured yet. Connect kanchans-cafe-2c0c4 to sign in.")
        val result = fa.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Sign-in failed.")
        syncUserProfile(user, user.displayName ?: "Cafe Guest")
        user.toUserProfile()
    }

    suspend fun registerWithEmail(fullName: String, email: String, password: String): Result<UserProfile> = runCatching {
        val fa = auth ?: error("Firebase is not configured yet. Connect kanchans-cafe-2c0c4 to register.")
        val result = fa.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Account creation failed.")
        val profileUpdate = UserProfileChangeRequest.Builder()
            .setDisplayName(fullName.trim())
            .build()
        user.updateProfile(profileUpdate).await()
        user.sendEmailVerification().await()
        syncUserProfile(user, fullName.trim())
        user.toUserProfile()
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        val fa = auth ?: error("Firebase is not configured yet.")
        fa.sendPasswordResetEmail(email.trim()).await()
    }

    suspend fun sendEmailVerification(): Result<Unit> = runCatching {
        val user = auth?.currentUser ?: error("Not signed in.")
        user.sendEmailVerification().await()
    }

    suspend fun refreshCurrentUser(): Result<UserProfile> = runCatching {
        val user = auth?.currentUser ?: error("Not signed in.")
        user.reload().await()
        syncUserProfile(user, user.displayName ?: "Cafe Guest")
        user.toUserProfile()
    }

    fun startPhoneOtpVerification(
        activity: Activity,
        phoneWithCountryCode: String,
        callbacks: PhoneAuthProvider.OnVerificationStateChangedCallbacks
    ): Result<Unit> = runCatching {
        val fa = auth ?: error("Firebase is not configured yet.")
        val options = PhoneAuthOptions.newBuilder(fa)
            .setPhoneNumber(phoneWithCountryCode)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setActivity(activity)
            .setCallbacks(callbacks)
            .build()
        PhoneAuthProvider.verifyPhoneNumber(options)
    }

    suspend fun signInWithPhoneCredential(
        credential: PhoneAuthCredential,
        fallbackName: String = "Cafe Guest"
    ): Result<UserProfile> = runCatching {
        val fa = auth ?: error("Firebase is not configured yet.")
        val result = fa.signInWithCredential(credential).await()
        val user = result.user ?: error("Phone verification failed.")
        syncUserProfile(user, user.displayName?.takeIf { it.isNotBlank() } ?: fallbackName)
        user.toUserProfile()
    }

    suspend fun updateFullName(fullName: String): Result<UserProfile> = runCatching {
        val fa = auth ?: error("Firebase is not configured yet.")
        val user = fa.currentUser ?: error("Not signed in.")
        val trimmed = fullName.trim()
        require(trimmed.isNotEmpty()) { "Name cannot be empty." }
        user.updateProfile(UserProfileChangeRequest.Builder().setDisplayName(trimmed).build()).await()
        syncUserProfile(user, trimmed)
        user.toUserProfile()
    }

    suspend fun createTakeawayOrder(
        items: List<CartItem>,
        couponCode: String?,
        pickupTimeLabel: String
    ): Result<TakeawayOrderSession> = runCatching {
        val fn = functions ?: error("Live UPI checkout requires Firebase project kanchans-cafe-2c0c4.")
        val payload = hashMapOf(
            "items" to items.map {
                hashMapOf("productId" to it.product.id, "quantity" to it.quantity)
            },
            "couponCode" to couponCode,
            "pickupTimeLabel" to pickupTimeLabel
        )
        val result = fn.getHttpsCallable("createTakeawayOrder").call(payload).await()
        @Suppress("UNCHECKED_CAST")
        val data = result.getData() as? Map<String, Any?> ?: error("Invalid checkout response.")
        TakeawayOrderSession(
            orderId = data["orderId"] as? String ?: "",
            razorpayOrderId = data["razorpayOrderId"] as? String ?: "",
            amountPaise = (data["amountPaise"] as? Number)?.toInt() ?: 0,
            upiUri = data["upiUri"] as? String ?: "",
            upiId = data["upiId"] as? String ?: "",
            merchantName = data["merchantName"] as? String ?: "Rajveer's Kanchans Cafe",
            qrImageUrl = data["qrImageUrl"] as? String ?: ""
        )
    }

    fun signOut() {
        auth?.signOut()
    }

    private suspend fun syncUserProfile(user: FirebaseUser, preferredName: String) {
        val db = firestore ?: return
        val fcmToken = runCatching { FirebaseMessaging.getInstance().token.await() }.getOrNull()
        val docRef = db.collection("users").document(user.uid)
        val existing = runCatching { docRef.get().await() }.getOrNull()
        val payload = mutableMapOf<String, Any>(
            "uid" to user.uid,
            "fullName" to preferredName.ifBlank { "Cafe Guest" },
            "email" to (user.email ?: ""),
            "phone" to (user.phoneNumber ?: ""),
            "emailVerified" to user.isEmailVerified,
            "phoneVerified" to !user.phoneNumber.isNullOrBlank(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!fcmToken.isNullOrBlank()) {
            payload["fcmToken"] = fcmToken
        }
        if (existing == null || !existing.exists()) {
            payload["createdAt"] = FieldValue.serverTimestamp()
        }
        docRef.set(payload, SetOptions.merge()).await()
    }

    private fun FirebaseUser.toUserProfile(): UserProfile = UserProfile(
        uid = uid,
        fullName = displayName?.takeIf { it.isNotBlank() } ?: "Cafe Guest",
        email = email ?: "",
        phone = phoneNumber ?: "",
        emailVerified = isEmailVerified,
        phoneVerified = !phoneNumber.isNullOrBlank()
    )

    private fun com.google.firebase.firestore.DocumentSnapshot.toOrder(): Order? {
        val data = data ?: return null
        @Suppress("UNCHECKED_CAST")
        val rawItems = data["items"] as? List<Map<String, Any?>> ?: emptyList()
        val parsedItems = rawItems.map { m ->
            OrderItemSnapshot(
                productId = m["productId"] as? String ?: "",
                name = m["name"] as? String ?: "",
                imageUrl = m["imageUrl"] as? String ?: "",
                isVeg = m["isVeg"] as? Boolean ?: true,
                unitPricePaise = (m["unitPricePaise"] as? Number)?.toInt() ?: 0,
                quantity = (m["quantity"] as? Number)?.toInt() ?: 0,
                lineTotalPaise = (m["lineTotalPaise"] as? Number)?.toInt() ?: 0
            )
        }
        val ts = data["createdAt"] as? Timestamp
        return Order(
            id = id,
            userId = data["userId"] as? String ?: "",
            customerName = data["customerName"] as? String ?: "",
            customerPhone = data["customerPhone"] as? String ?: "",
            customerEmail = data["customerEmail"] as? String ?: "",
            items = parsedItems,
            subtotalPaise = (data["subtotalPaise"] as? Number)?.toInt() ?: 0,
            discountPaise = (data["discountPaise"] as? Number)?.toInt() ?: 0,
            finalPayablePaise = (data["finalPayablePaise"] as? Number)?.toInt() ?: 0,
            couponCode = data["couponCode"] as? String,
            orderType = data["orderType"] as? String ?: "TAKEAWAY",
            paymentMethod = data["paymentMethod"] as? String ?: "UPI",
            paymentStatus = PaymentStatus.fromRaw(data["paymentStatus"] as? String ?: "PENDING"),
            orderStatus = OrderStatus.fromRaw(data["orderStatus"] as? String ?: "PENDING_PAYMENT"),
            razorpayOrderId = data["razorpayOrderId"] as? String ?: "",
            upiTxnId = data["upiTxnId"] as? String ?: "",
            pickupTimeLabel = data["pickupTimeLabel"] as? String ?: "15-20 mins (Takeaway Counter)",
            rejectionReason = data["rejectionReason"] as? String ?: "",
            createdAtMillis = ts?.toDate()?.time ?: 0L
        )
    }
}

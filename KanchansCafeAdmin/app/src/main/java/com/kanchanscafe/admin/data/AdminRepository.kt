package com.kanchanscafe.admin.data

import android.content.Context
import android.net.Uri
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.storage.FirebaseStorage
import com.kanchanscafe.admin.model.AdminCoupon
import com.kanchanscafe.admin.model.AdminOrder
import com.kanchanscafe.admin.model.AdminProduct
import com.kanchanscafe.admin.model.CouponType
import com.kanchanscafe.admin.model.OrderItemSnapshot
import com.kanchanscafe.admin.model.OrderStatus
import com.kanchanscafe.admin.model.PaymentLog
import com.kanchanscafe.admin.model.PaymentSettings
import com.kanchanscafe.admin.model.PaymentStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

class AdminRepository(private val context: Context) {

    val isLiveFirebase: Boolean = FirebaseGuard.isFirebaseConfigured(context)

    private val auth: FirebaseAuth? by lazy {
        if (isLiveFirebase) FirebaseAuth.getInstance() else null
    }

    private val firestore: FirebaseFirestore? by lazy {
        if (isLiveFirebase) FirebaseFirestore.getInstance() else null
    }

    private val storage: FirebaseStorage? by lazy {
        if (isLiveFirebase) FirebaseStorage.getInstance() else null
    }

    private val functions: FirebaseFunctions? by lazy {
        if (isLiveFirebase) FirebaseFunctions.getInstance("asia-south1") else null
    }

    suspend fun verifyActiveAdminSession(): Result<String?> = runCatching {
        val fa = auth ?: return@runCatching null
        val user = fa.currentUser ?: return@runCatching null
        val db = firestore ?: return@runCatching null
        val adminDoc = db.collection("admins").document(user.uid).get().await()
        val isActive = adminDoc.getBoolean("isActive") == true
        val role = adminDoc.getString("role")
        if (!adminDoc.exists() || !isActive || role != "ADMIN") {
            fa.signOut()
            throw SecurityException("Access Denied: Authorized Staff Only")
        }
        runCatching { FirebaseMessaging.getInstance().subscribeToTopic("admin_orders").await() }
        user.email ?: user.uid
    }

    suspend fun signInAdmin(email: String, password: String): Result<String> = runCatching {
        val fa = auth ?: error("Firebase is not configured. Add google-services.json for kanchans-cafe-2c0c4.")
        val db = firestore ?: error("Firestore unavailable.")
        val result = fa.signInWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Sign-in failed.")

        val adminDoc = db.collection("admins").document(user.uid).get().await()
        val isActive = adminDoc.getBoolean("isActive") == true
        val role = adminDoc.getString("role")

        if (!adminDoc.exists() || !isActive || role != "ADMIN") {
            fa.signOut()
            throw SecurityException("Access Denied: Authorized Staff Only")
        }

        runCatching { FirebaseMessaging.getInstance().subscribeToTopic("admin_orders").await() }
        user.email ?: user.uid
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        val fa = auth ?: error("Firebase is not configured.")
        fa.sendPasswordResetEmail(email.trim()).await()
    }

    fun signOut() {
        runCatching { FirebaseMessaging.getInstance().unsubscribeFromTopic("admin_orders") }
        auth?.signOut()
    }

    fun observeProducts(): Flow<List<AdminProduct>> {
        val db = firestore ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = db.collection("products")
                .whereEqualTo("isArchived", false)
                .addSnapshotListener { snap, _ ->
                    val list = snap?.documents?.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        AdminProduct(
                            id = doc.id,
                            name = d["name"] as? String ?: "",
                            description = d["description"] as? String ?: "",
                            category = d["category"] as? String ?: "Pizza",
                            imageUrl = d["imageUrl"] as? String ?: "",
                            mrpPaise = (d["mrpPaise"] as? Number)?.toInt() ?: 0,
                            discountPercent = (d["discountPercent"] as? Number)?.toInt() ?: 0,
                            finalPricePaise = (d["finalPricePaise"] as? Number)?.toInt() ?: 0,
                            stock = (d["stock"] as? Number)?.toInt() ?: 0,
                            isVeg = d["isVeg"] as? Boolean ?: true,
                            isPopular = d["isPopular"] as? Boolean ?: false,
                            isAvailable = d["isAvailable"] as? Boolean ?: true,
                            isArchived = d["isArchived"] as? Boolean ?: false
                        )
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeOrders(): Flow<List<AdminOrder>> {
        val db = firestore ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = db.collection("orders")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snap, _ ->
                    val list = snap?.documents?.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        @Suppress("UNCHECKED_CAST")
                        val rawItems = d["items"] as? List<Map<String, Any?>> ?: emptyList()
                        val items = rawItems.map { m ->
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
                        val ts = d["createdAt"] as? Timestamp
                        AdminOrder(
                            id = doc.id,
                            userId = d["userId"] as? String ?: "",
                            customerName = d["customerName"] as? String ?: "",
                            customerPhone = d["customerPhone"] as? String ?: "",
                            customerEmail = d["customerEmail"] as? String ?: "",
                            items = items,
                            subtotalPaise = (d["subtotalPaise"] as? Number)?.toInt() ?: 0,
                            discountPaise = (d["discountPaise"] as? Number)?.toInt() ?: 0,
                            finalPayablePaise = (d["finalPayablePaise"] as? Number)?.toInt() ?: 0,
                            couponCode = d["couponCode"] as? String,
                            paymentStatus = PaymentStatus.fromRaw(d["paymentStatus"] as? String ?: "PENDING"),
                            orderStatus = OrderStatus.fromRaw(d["orderStatus"] as? String ?: "PENDING_PAYMENT"),
                            upiTxnId = d["upiTxnId"] as? String ?: "",
                            pickupTimeLabel = d["pickupTimeLabel"] as? String ?: "",
                            createdAtMillis = ts?.toDate()?.time ?: 0L
                        )
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeCoupons(): Flow<List<AdminCoupon>> {
        val db = firestore ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = db.collection("coupons").addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { doc ->
                    val d = doc.data ?: return@mapNotNull null
                    val ts = d["expiresAt"] as? Timestamp
                    AdminCoupon(
                        id = doc.id,
                        code = d["code"] as? String ?: "",
                        type = CouponType.fromRaw(d["type"] as? String ?: "FLAT"),
                        value = (d["value"] as? Number)?.toInt() ?: 0,
                        minOrderPaise = (d["minOrderPaise"] as? Number)?.toInt() ?: 0,
                        maxDiscountPaise = (d["maxDiscountPaise"] as? Number)?.toInt() ?: 0,
                        expiresAtMillis = ts?.toDate()?.time ?: 0L,
                        totalUsageLimit = (d["totalUsageLimit"] as? Number)?.toInt() ?: 100,
                        usedCount = (d["usedCount"] as? Number)?.toInt() ?: 0,
                        perUserLimit = (d["perUserLimit"] as? Number)?.toInt() ?: 1,
                        isActive = d["isActive"] as? Boolean ?: true
                    )
                } ?: emptyList()
                trySend(list)
            }
            awaitClose { reg.remove() }
        }
    }

    fun observePaymentSettings(): Flow<PaymentSettings> {
        val db = firestore ?: return flowOf(PaymentSettings())
        return callbackFlow {
            val reg = db.collection("payment_settings")
                .document("upi_config")
                .addSnapshotListener { doc, _ ->
                    val d = doc?.data
                    if (d != null) {
                        trySend(
                            PaymentSettings(
                                upiId = d["upiId"] as? String ?: "kanchanscafe@upi",
                                merchantName = d["merchantName"] as? String ?: "Rajveer's Kanchans Cafe",
                                qrImageUrl = d["qrImageUrl"] as? String ?: "",
                                isUpiEnabled = d["isUpiEnabled"] as? Boolean ?: true
                            )
                        )
                    } else {
                        trySend(PaymentSettings())
                    }
                }
            awaitClose { reg.remove() }
        }
    }

    fun observePaymentLogs(): Flow<List<PaymentLog>> {
        val db = firestore ?: return flowOf(emptyList())
        return callbackFlow {
            val reg = db.collection("payment_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snap, _ ->
                    val logs = snap?.documents?.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        val ts = d["createdAt"] as? Timestamp
                        PaymentLog(
                            id = doc.id,
                            orderId = d["orderId"] as? String ?: "",
                            razorpayPaymentId = d["razorpayPaymentId"] as? String ?: "",
                            upiTxnId = d["upiTxnId"] as? String ?: "",
                            amountPaise = (d["amountPaise"] as? Number)?.toInt() ?: 0,
                            status = d["status"] as? String ?: "",
                            eventType = d["eventType"] as? String ?: "",
                            createdAtMillis = ts?.toDate()?.time ?: 0L
                        )
                    } ?: emptyList()
                    trySend(logs)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun uploadProductImage(uri: Uri): Result<String> = runCatching {
        val st = storage ?: error("Firebase Storage unavailable.")
        val ref = st.reference.child("products/${UUID.randomUUID()}.jpg")
        ref.putFile(uri).await()
        ref.downloadUrl.await().toString()
    }

    suspend fun saveProduct(product: AdminProduct): Result<Unit> = runCatching {
        val db = firestore ?: error("Firestore unavailable.")
        val docRef = if (product.id.isBlank()) {
            db.collection("products").document()
        } else {
            db.collection("products").document(product.id)
        }
        val payload = hashMapOf(
            "name" to product.name.trim(),
            "description" to product.description.trim(),
            "category" to product.category.trim(),
            "imageUrl" to product.imageUrl.trim(),
            "mrpPaise" to product.mrpPaise,
            "discountPercent" to product.discountPercent,
            "finalPricePaise" to product.finalPricePaise,
            "stock" to product.stock,
            "isVeg" to product.isVeg,
            "isPopular" to product.isPopular,
            "isAvailable" to product.isAvailable,
            "isArchived" to false,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload, SetOptions.merge()).await()
    }

    suspend fun archiveProduct(productId: String): Result<Unit> = runCatching {
        val db = firestore ?: error("Firestore unavailable.")
        db.collection("products").document(productId)
            .update(
                mapOf(
                    "isArchived" to true,
                    "isAvailable" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
    }

    suspend fun updateOrderStatus(orderId: String, nextStatus: OrderStatus): Result<Unit> = runCatching {
        val fn = functions ?: error("Cloud Functions unavailable.")
        fn.getHttpsCallable("updateOrderStatus")
            .call(hashMapOf("orderId" to orderId, "nextStatus" to nextStatus.name))
            .await()
    }

    suspend fun rejectAndRefundOrder(orderId: String, reason: String): Result<Unit> = runCatching {
        val fn = functions ?: error("Cloud Functions unavailable.")
        fn.getHttpsCallable("rejectAndRefundOrder")
            .call(hashMapOf("orderId" to orderId, "reason" to reason))
            .await()
    }

    suspend fun saveCoupon(coupon: AdminCoupon): Result<Unit> = runCatching {
        val db = firestore ?: error("Firestore unavailable.")
        val docRef = if (coupon.id.isBlank()) {
            db.collection("coupons").document()
        } else {
            db.collection("coupons").document(coupon.id)
        }
        val payload = hashMapOf(
            "code" to coupon.code.trim().uppercase(),
            "type" to coupon.type.name,
            "value" to coupon.value,
            "minOrderPaise" to coupon.minOrderPaise,
            "maxDiscountPaise" to coupon.maxDiscountPaise,
            "expiresAt" to Timestamp(Date(coupon.expiresAtMillis)),
            "totalUsageLimit" to coupon.totalUsageLimit,
            "usedCount" to coupon.usedCount,
            "perUserLimit" to coupon.perUserLimit,
            "isActive" to coupon.isActive,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        docRef.set(payload, SetOptions.merge()).await()
    }

    suspend fun deleteCoupon(couponId: String): Result<Unit> = runCatching {
        val db = firestore ?: error("Firestore unavailable.")
        db.collection("coupons").document(couponId).delete().await()
    }

    suspend fun uploadPaymentQrImage(uri: Uri): Result<String> = runCatching {
        val st = storage ?: error("Firebase Storage unavailable.")
        val ref = st.reference.child("payment_qr/merchant_qr_${System.currentTimeMillis()}.jpg")
        ref.putFile(uri).await()
        ref.downloadUrl.await().toString()
    }

    suspend fun savePaymentSettings(settings: PaymentSettings): Result<Unit> = runCatching {
        val db = firestore ?: error("Firestore unavailable.")
        db.collection("payment_settings")
            .document("upi_config")
            .set(
                hashMapOf(
                    "upiId" to settings.upiId.trim(),
                    "merchantName" to settings.merchantName.trim(),
                    "qrImageUrl" to settings.qrImageUrl.trim(),
                    "isUpiEnabled" to settings.isUpiEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                SetOptions.merge()
            )
            .await()
    }
}

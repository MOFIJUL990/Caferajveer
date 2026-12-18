package com.kanchanscafe.customer.model

import java.text.NumberFormat
import java.util.Locale

enum class CafeCategory(val displayName: String) {
    ALL("All"),
    PIZZA("Pizza"),
    BURGER("Burger"),
    SANDWICH("Sandwich"),
    PASTA("Pasta"),
    MOMOS("Momos"),
    SNACKS("Snacks"),
    FRENCH_FRIES("French Fries"),
    COFFEE("Coffee"),
    TEA("Tea"),
    COLD_DRINKS("Cold Drinks"),
    SHAKES("Shakes"),
    DESSERTS("Desserts")
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PENDING_PAYMENT("Awaiting UPI", 0),
    PAID("Paid", 1),
    ACCEPTED("Accepted", 2),
    PREPARING("Preparing", 3),
    READY_FOR_PICKUP("Ready for Pickup", 4),
    COMPLETED("Completed", 5),
    REJECTED("Rejected & Refunded", -1);

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING_PAYMENT
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    PAID("Paid"),
    FAILED("Failed"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class CouponType {
    PERCENT,
    FLAT;

    companion object {
        fun fromRaw(raw: String): CouponType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FLAT
    }
}

data class Product(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "",
    val imageUrl: String = "",
    val mrpPaise: Int = 0,
    val discountPercent: Int = 0,
    val finalPricePaise: Int = 0,
    val stock: Int = 0,
    val isVeg: Boolean = true,
    val isPopular: Boolean = false,
    val isAvailable: Boolean = true,
    val isArchived: Boolean = false
) {
    val isOrderable: Boolean get() = isAvailable && !isArchived && stock > 0
}

data class CartItem(
    val product: Product,
    val quantity: Int
) {
    val lineTotalPaise: Int get() = product.finalPricePaise * quantity
    val lineMrpPaise: Int get() = product.mrpPaise * quantity
}

data class Coupon(
    val id: String = "",
    val code: String = "",
    val type: CouponType = CouponType.FLAT,
    val value: Int = 0,
    val minOrderPaise: Int = 0,
    val maxDiscountPaise: Int = 0,
    val expiresAtMillis: Long = 0L,
    val totalUsageLimit: Int = 100,
    val usedCount: Int = 0,
    val perUserLimit: Int = 1,
    val isActive: Boolean = true
)

data class BillSummary(
    val itemCount: Int = 0,
    val mrpTotalPaise: Int = 0,
    val subtotalPaise: Int = 0,
    val itemDiscountPaise: Int = 0,
    val couponDiscountPaise: Int = 0,
    val packagingFeePaise: Int = 0,
    val platformFeePaise: Int = 0,
    val finalPayablePaise: Int = 0
) {
    val totalSavingsPaise: Int get() = itemDiscountPaise + couponDiscountPaise
}

data class OrderItemSnapshot(
    val productId: String = "",
    val name: String = "",
    val imageUrl: String = "",
    val isVeg: Boolean = true,
    val unitPricePaise: Int = 0,
    val quantity: Int = 0,
    val lineTotalPaise: Int = 0
)

data class Order(
    val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val items: List<OrderItemSnapshot> = emptyList(),
    val subtotalPaise: Int = 0,
    val discountPaise: Int = 0,
    val finalPayablePaise: Int = 0,
    val couponCode: String? = null,
    val orderType: String = "TAKEAWAY",
    val paymentMethod: String = "UPI",
    val paymentStatus: PaymentStatus = PaymentStatus.PENDING,
    val orderStatus: OrderStatus = OrderStatus.PENDING_PAYMENT,
    val razorpayOrderId: String = "",
    val upiTxnId: String = "",
    val pickupTimeLabel: String = "15-20 mins (Takeaway Counter)",
    val rejectionReason: String = "",
    val createdAtMillis: Long = 0L
)

data class PaymentSettings(
    val upiId: String = "kanchanscafe@upi",
    val merchantName: String = "Rajveer's Kanchans Cafe",
    val qrImageUrl: String = "",
    val isUpiEnabled: Boolean = true
)

data class UserProfile(
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val emailVerified: Boolean = false,
    val phoneVerified: Boolean = false
) {
    val isVerifiedCustomer: Boolean get() = emailVerified || phoneVerified
}

data class TakeawayOrderSession(
    val orderId: String,
    val razorpayOrderId: String,
    val amountPaise: Int,
    val upiUri: String,
    val upiId: String,
    val merchantName: String,
    val qrImageUrl: String
)

object PriceCalculator {
    private val indianLocale = Locale("en", "IN")

    fun formatInr(paise: Int): String {
        val rupees = paise / 100
        val remainder = paise % 100
        val formatter = NumberFormat.getIntegerInstance(indianLocale)
        return if (remainder == 0) {
            "₹${formatter.format(rupees)}"
        } else {
            val decimal = String.format(Locale.US, "%.2f", paise / 100.0)
            "₹$decimal"
        }
    }

    fun calculateFinalPricePaise(mrpPaise: Int, discountPercent: Int): Int {
        val clampedPct = discountPercent.coerceIn(0, 95)
        val discounted = mrpPaise - (mrpPaise * clampedPct) / 100
        return discounted.coerceAtLeast(100)
    }

    fun validateCoupon(
        coupon: Coupon,
        subtotalPaise: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<Int> {
        if (!coupon.isActive) {
            return Result.failure(IllegalArgumentException("Coupon ${coupon.code} is inactive."))
        }
        if (coupon.expiresAtMillis in 1 until nowMillis) {
            return Result.failure(IllegalArgumentException("Coupon ${coupon.code} has expired."))
        }
        if (coupon.usedCount >= coupon.totalUsageLimit) {
            return Result.failure(IllegalArgumentException("Coupon ${coupon.code} usage limit reached."))
        }
        if (subtotalPaise < coupon.minOrderPaise) {
            return Result.failure(
                IllegalArgumentException("Add items worth ${formatInr(coupon.minOrderPaise)} or more to use ${coupon.code}.")
            )
        }
        val rawDiscount = when (coupon.type) {
            CouponType.PERCENT -> {
                val pct = coupon.value.coerceIn(0, 95)
                val calculated = (subtotalPaise * pct) / 100
                if (coupon.maxDiscountPaise > 0) minOf(calculated, coupon.maxDiscountPaise) else calculated
            }
            CouponType.FLAT -> coupon.value.coerceAtLeast(0)
        }
        val cappedDiscount = rawDiscount.coerceIn(0, (subtotalPaise - 100).coerceAtLeast(0))
        return Result.success(cappedDiscount)
    }

    fun calculateBill(
        items: List<CartItem>,
        coupon: Coupon?,
        nowMillis: Long = System.currentTimeMillis()
    ): BillSummary {
        if (items.isEmpty()) return BillSummary()
        val itemCount = items.sumOf { it.quantity }
        val mrpTotal = items.sumOf { it.lineMrpPaise }
        val subtotal = items.sumOf { it.lineTotalPaise }
        val itemDiscount = (mrpTotal - subtotal).coerceAtLeast(0)
        val couponDiscount = if (coupon != null) {
            validateCoupon(coupon, subtotal, nowMillis).getOrDefault(0)
        } else {
            0
        }
        val finalPayable = (subtotal - couponDiscount).coerceAtLeast(100)
        return BillSummary(
            itemCount = itemCount,
            mrpTotalPaise = mrpTotal,
            subtotalPaise = subtotal,
            itemDiscountPaise = itemDiscount,
            couponDiscountPaise = couponDiscount,
            packagingFeePaise = 0,
            platformFeePaise = 0,
            finalPayablePaise = finalPayable
        )
    }
}

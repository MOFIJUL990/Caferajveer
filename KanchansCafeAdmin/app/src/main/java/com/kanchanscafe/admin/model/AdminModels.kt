package com.kanchanscafe.admin.model

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

enum class CafeItemCategory(val displayName: String) {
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

enum class OrderStatus(val label: String) {
    PENDING_PAYMENT("Awaiting UPI"),
    PAID("Paid"),
    ACCEPTED("Accepted"),
    PREPARING("Preparing"),
    READY_FOR_PICKUP("Ready for Pickup"),
    COMPLETED("Completed"),
    REJECTED("Rejected & Refunded");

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

data class AdminProduct(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = CafeItemCategory.PIZZA.displayName,
    val imageUrl: String = "",
    val mrpPaise: Int = 0,
    val discountPercent: Int = 0,
    val finalPricePaise: Int = 0,
    val stock: Int = 0,
    val isVeg: Boolean = true,
    val isPopular: Boolean = false,
    val isAvailable: Boolean = true,
    val isArchived: Boolean = false
)

data class AdminCoupon(
    val id: String = "",
    val code: String = "",
    val type: CouponType = CouponType.PERCENT,
    val value: Int = 25,
    val minOrderPaise: Int = 19900,
    val maxDiscountPaise: Int = 10000,
    val expiresAtMillis: Long = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000,
    val totalUsageLimit: Int = 500,
    val usedCount: Int = 0,
    val perUserLimit: Int = 2,
    val isActive: Boolean = true
)

data class OrderItemSnapshot(
    val productId: String = "",
    val name: String = "",
    val imageUrl: String = "",
    val isVeg: Boolean = true,
    val unitPricePaise: Int = 0,
    val quantity: Int = 0,
    val lineTotalPaise: Int = 0
)

data class AdminOrder(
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
    val paymentStatus: PaymentStatus = PaymentStatus.PENDING,
    val orderStatus: OrderStatus = OrderStatus.PENDING_PAYMENT,
    val upiTxnId: String = "",
    val pickupTimeLabel: String = "",
    val createdAtMillis: Long = 0L
)

data class PaymentSettings(
    val upiId: String = "kanchanscafe@upi",
    val merchantName: String = "Rajveer's Kanchans Cafe",
    val qrImageUrl: String = "",
    val isUpiEnabled: Boolean = true
)

data class PaymentLog(
    val id: String = "",
    val orderId: String = "",
    val razorpayPaymentId: String = "",
    val upiTxnId: String = "",
    val amountPaise: Int = 0,
    val status: String = "",
    val eventType: String = "",
    val createdAtMillis: Long = 0L
)

data class DashboardKpis(
    val todaysOrders: Int = 0,
    val todaysSalesPaise: Int = 0,
    val totalSalesPaise: Int = 0,
    val pendingCount: Int = 0,
    val preparingCount: Int = 0,
    val readyCount: Int = 0,
    val completedCount: Int = 0,
    val failedPaymentsCount: Int = 0
)

object AdminPriceHelper {
    private val indianLocale = Locale("en", "IN")

    fun formatInr(paise: Int): String {
        val rupees = paise / 100
        val remainder = paise % 100
        val formatter = NumberFormat.getIntegerInstance(indianLocale)
        return if (remainder == 0) {
            "₹${formatter.format(rupees)}"
        } else {
            "₹${String.format(Locale.US, "%.2f", paise / 100.0)}"
        }
    }

    fun calculateFinalPricePaise(mrpPaise: Int, discountPercent: Int): Int {
        val clamped = discountPercent.coerceIn(0, 95)
        val result = mrpPaise - (mrpPaise * clamped) / 100
        return result.coerceAtLeast(100)
    }

    fun computeKpis(
        orders: List<AdminOrder>,
        paymentLogs: List<PaymentLog>,
        nowMillis: Long = System.currentTimeMillis()
    ): DashboardKpis {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis

        val paidOrActiveOrders = orders.filter {
            it.paymentStatus == PaymentStatus.PAID && it.orderStatus != OrderStatus.REJECTED
        }
        val todaysPaid = paidOrActiveOrders.filter { it.createdAtMillis >= startOfDay }
        val failedFromOrders = orders.count { it.paymentStatus == PaymentStatus.FAILED }
        val failedFromLogs = paymentLogs.count { it.status.equals("FAILED", ignoreCase = true) }

        return DashboardKpis(
            todaysOrders = todaysPaid.size,
            todaysSalesPaise = todaysPaid.sumOf { it.finalPayablePaise },
            totalSalesPaise = paidOrActiveOrders.sumOf { it.finalPayablePaise },
            pendingCount = orders.count { it.orderStatus == OrderStatus.PAID || it.orderStatus == OrderStatus.ACCEPTED },
            preparingCount = orders.count { it.orderStatus == OrderStatus.PREPARING },
            readyCount = orders.count { it.orderStatus == OrderStatus.READY_FOR_PICKUP },
            completedCount = orders.count { it.orderStatus == OrderStatus.COMPLETED },
            failedPaymentsCount = maxOf(failedFromOrders, failedFromLogs)
        )
    }
}

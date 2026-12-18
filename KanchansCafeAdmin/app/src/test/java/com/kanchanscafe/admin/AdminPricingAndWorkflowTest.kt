package com.kanchanscafe.admin

import com.kanchanscafe.admin.model.AdminOrder
import com.kanchanscafe.admin.model.AdminPriceHelper
import com.kanchanscafe.admin.model.OrderStatus
import com.kanchanscafe.admin.model.PaymentLog
import com.kanchanscafe.admin.model.PaymentStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class AdminPricingAndWorkflowTest {

    @Test
    fun calculateFinalPricePaise_computesExactDiscountedPaise() {
        assertEquals(14925, AdminPriceHelper.calculateFinalPricePaise(mrpPaise = 19900, discountPercent = 25))
        assertEquals(100, AdminPriceHelper.calculateFinalPricePaise(mrpPaise = 100, discountPercent = 95))
    }

    @Test
    fun computeKpis_aggregatesSalesAndStatusesCorrectly() {
        val now = System.currentTimeMillis()
        val orders = listOf(
            AdminOrder(
                id = "o1",
                finalPayablePaise = 24700,
                paymentStatus = PaymentStatus.PAID,
                orderStatus = OrderStatus.PAID,
                createdAtMillis = now
            ),
            AdminOrder(
                id = "o2",
                finalPayablePaise = 14900,
                paymentStatus = PaymentStatus.PAID,
                orderStatus = OrderStatus.PREPARING,
                createdAtMillis = now
            ),
            AdminOrder(
                id = "o3",
                finalPayablePaise = 19900,
                paymentStatus = PaymentStatus.FAILED,
                orderStatus = OrderStatus.PENDING_PAYMENT,
                createdAtMillis = now
            )
        )
        val logs = listOf(
            PaymentLog(id = "l1", status = "FAILED", amountPaise = 19900)
        )

        val kpis = AdminPriceHelper.computeKpis(orders, logs, nowMillis = now)
        assertEquals(2, kpis.todaysOrders)
        assertEquals(39600, kpis.todaysSalesPaise)
        assertEquals(1, kpis.pendingCount)
        assertEquals(1, kpis.preparingCount)
        assertEquals(1, kpis.failedPaymentsCount)
    }
}

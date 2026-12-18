package com.kanchanscafe.customer

import com.kanchanscafe.customer.model.CartItem
import com.kanchanscafe.customer.model.Coupon
import com.kanchanscafe.customer.model.CouponType
import com.kanchanscafe.customer.model.PriceCalculator
import com.kanchanscafe.customer.model.Product
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CafePricingAndValidationTest {

    @Test
    fun calculateFinalPricePaise_appliesFlatDiscountCorrectly() {
        val price = PriceCalculator.calculateFinalPricePaise(mrpPaise = 20000, discountPercent = 25)
        assertEquals(15000, price)
    }

    @Test
    fun validateCoupon_respectsPercentageMaxCapAndMinimum() {
        val coupon = Coupon(
            id = "c1",
            code = "KANCHANS25",
            type = CouponType.PERCENT,
            value = 25,
            minOrderPaise = 19900,
            maxDiscountPaise = 10000,
            expiresAtMillis = System.currentTimeMillis() + 100000L,
            totalUsageLimit = 50,
            usedCount = 2,
            perUserLimit = 1,
            isActive = true
        )

        val tooLow = PriceCalculator.validateCoupon(coupon, subtotalPaise = 15000)
        assertTrue(tooLow.isFailure)

        val capped = PriceCalculator.validateCoupon(coupon, subtotalPaise = 100000)
        assertEquals(10000, capped.getOrThrow())
    }

    @Test
    fun calculateBill_hasZeroPackagingAndPlatformFees() {
        val product = Product(
            id = "p1",
            name = "Tandoori Paneer Pizza",
            mrpPaise = 32900,
            discountPercent = 25,
            finalPricePaise = 24700,
            stock = 10
        )
        val coupon = Coupon(
            id = "c2",
            code = "CAFE50",
            type = CouponType.FLAT,
            value = 5000,
            minOrderPaise = 20000,
            isActive = true
        )
        val bill = PriceCalculator.calculateBill(
            items = listOf(CartItem(product = product, quantity = 1)),
            coupon = coupon
        )
        assertEquals(0, bill.packagingFeePaise)
        assertEquals(0, bill.platformFeePaise)
        assertEquals(24700, bill.subtotalPaise)
        assertEquals(5000, bill.couponDiscountPaise)
        assertEquals(19700, bill.finalPayablePaise)
    }
}

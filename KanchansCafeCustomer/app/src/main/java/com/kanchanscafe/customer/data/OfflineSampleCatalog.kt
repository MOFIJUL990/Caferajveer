package com.kanchanscafe.customer.data

import com.kanchanscafe.customer.model.Coupon
import com.kanchanscafe.customer.model.CouponType
import com.kanchanscafe.customer.model.PaymentSettings
import com.kanchanscafe.customer.model.Product

object OfflineSampleCatalog {
    val products = listOf(
        Product(
            id = "p1",
            name = "Tandoori Paneer Makhani Pizza (8\")",
            description = "Charred paneer cubes, rich makhani gravy, mozzarella & fresh basil.",
            category = "Pizza",
            imageUrl = "local:pizza",
            mrpPaise = 32900,
            discountPercent = 25,
            finalPricePaise = 24700,
            stock = 18,
            isVeg = true,
            isPopular = true
        ),
        Product(
            id = "p2",
            name = "Double Cheese Peri-Peri Crunch Burger",
            description = "Crispy herb patty, molten cheddar, jalapenos & house garlic mayo.",
            category = "Burger",
            imageUrl = "local:hero",
            mrpPaise = 19900,
            discountPercent = 25,
            finalPricePaise = 14900,
            stock = 24,
            isVeg = true,
            isPopular = true
        ),
        Product(
            id = "p3",
            name = "Smoked Chicken Tikka Smash Burger",
            description = "Juicy grilled chicken tikka patty, caramelized onions & mint aioli.",
            category = "Burger",
            imageUrl = "local:hero",
            mrpPaise = 23900,
            discountPercent = 25,
            finalPricePaise = 17900,
            stock = 14,
            isVeg = false,
            isPopular = true
        ),
        Product(
            id = "p4",
            name = "Bombay Masala Grilled Sandwich",
            description = "Triple-layer sourdough toast with spiced potato, cheese & green chutney.",
            category = "Sandwich",
            imageUrl = "local:hero",
            mrpPaise = 15900,
            discountPercent = 25,
            finalPricePaise = 11900,
            stock = 20,
            isVeg = true
        ),
        Product(
            id = "p5",
            name = "Creamy Alfredo Penne Pasta",
            description = "Silky parmesan garlic cream sauce with olives, broccoli & garlic bread.",
            category = "Pasta",
            imageUrl = "local:pizza",
            mrpPaise = 26900,
            discountPercent = 25,
            finalPricePaise = 20200,
            stock = 12,
            isVeg = true
        ),
        Product(
            id = "p6",
            name = "Kurkure Paneer Cheese Momos (8 Pcs)",
            description = "Crunchy golden-fried dumplings stuffed with spiced paneer & herbs.",
            category = "Momos",
            imageUrl = "local:coffee",
            mrpPaise = 18900,
            discountPercent = 25,
            finalPricePaise = 14200,
            stock = 22,
            isVeg = true,
            isPopular = true
        ),
        Product(
            id = "p7",
            name = "Crispy Cheese Corn Nuggets",
            description = "Bite-sized golden nuggets served with spicy chipotle dip.",
            category = "Snacks",
            imageUrl = "local:coffee",
            mrpPaise = 13900,
            discountPercent = 25,
            finalPricePaise = 10400,
            stock = 30,
            isVeg = true
        ),
        Product(
            id = "p8",
            name = "Peri-Peri Loaded French Fries",
            description = "Double-cooked skin-on fries tossed in fiery peri-peri & cheddar drizzle.",
            category = "French Fries",
            imageUrl = "local:coffee",
            mrpPaise = 14900,
            discountPercent = 25,
            finalPricePaise = 11200,
            stock = 28,
            isVeg = true,
            isPopular = true
        ),
        Product(
            id = "p9",
            name = "Hazelnut Iced Cold Coffee",
            description = "Double-shot Arabica espresso blended with roasted hazelnut & cream.",
            category = "Coffee",
            imageUrl = "local:coffee",
            mrpPaise = 16900,
            discountPercent = 25,
            finalPricePaise = 12700,
            stock = 35,
            isVeg = true,
            isPopular = true
        ),
        Product(
            id = "p10",
            name = "Rajveer's Special Kulhad Adrak Chai",
            description = "Slow-brewed Assam tea infused with crushed ginger & green cardamom.",
            category = "Tea",
            imageUrl = "local:coffee",
            mrpPaise = 6900,
            discountPercent = 20,
            finalPricePaise = 5500,
            stock = 50,
            isVeg = true
        ),
        Product(
            id = "p11",
            name = "Fresh Mint Virgin Mojito Cooler",
            description = "Sparkling lime refresher with muddled garden mint & crushed ice.",
            category = "Cold Drinks",
            imageUrl = "local:coffee",
            mrpPaise = 11900,
            discountPercent = 25,
            finalPricePaise = 8900,
            stock = 40,
            isVeg = true
        ),
        Product(
            id = "p12",
            name = "Belgian Dark Chocolate Thick Shake",
            description = "Rich cocoa gelato spun thick with dark chocolate chunks.",
            category = "Shakes",
            imageUrl = "local:coffee",
            mrpPaise = 19900,
            discountPercent = 25,
            finalPricePaise = 14900,
            stock = 16,
            isVeg = true
        ),
        Product(
            id = "p13",
            name = "Warm Walnut Choco Brownie",
            description = "Fudgy dark chocolate brownie topped with roasted walnuts.",
            category = "Desserts",
            imageUrl = "local:hero",
            mrpPaise = 12900,
            discountPercent = 25,
            finalPricePaise = 9700,
            stock = 15,
            isVeg = true
        )
    )

    val coupons = listOf(
        Coupon(
            id = "c1",
            code = "KANCHANS25",
            type = CouponType.PERCENT,
            value = 25,
            minOrderPaise = 19900,
            maxDiscountPaise = 10000,
            expiresAtMillis = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000,
            totalUsageLimit = 1000,
            usedCount = 12,
            perUserLimit = 5,
            isActive = true
        ),
        Coupon(
            id = "c2",
            code = "CAFE50",
            type = CouponType.FLAT,
            value = 5000,
            minOrderPaise = 24900,
            maxDiscountPaise = 5000,
            expiresAtMillis = System.currentTimeMillis() + 90L * 24 * 60 * 60 * 1000,
            totalUsageLimit = 500,
            usedCount = 5,
            perUserLimit = 3,
            isActive = true
        )
    )

    val paymentSettings = PaymentSettings(
        upiId = "kanchanscafe@upi",
        merchantName = "Rajveer's Kanchans Cafe",
        qrImageUrl = "",
        isUpiEnabled = true
    )
}

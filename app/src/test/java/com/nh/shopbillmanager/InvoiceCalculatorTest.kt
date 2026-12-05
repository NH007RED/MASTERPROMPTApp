package com.nh.shopbillmanager

import com.nh.shopbillmanager.domain.model.DraftLineItem
import com.nh.shopbillmanager.domain.model.PaymentStatus
import com.nh.shopbillmanager.domain.usecase.InvoiceCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InvoiceCalculatorTest {

    @Test
    fun `calculates subtotal, discounts, tax, grand total and due accurately`() {
        val items = listOf(
            DraftLineItem(
                productId = 1L,
                productName = "Rice 5kg",
                sku = "R01",
                unit = "bag",
                purchasePricePaise = 20000L, // ₹200.00
                unitPricePaise = 25000L,     // ₹250.00
                quantityMillis = 2000L,      // 2.000
                discountPaise = 1000L        // ₹10.00
            ),
            DraftLineItem(
                productId = 2L,
                productName = "Cooking Oil",
                sku = "O01",
                unit = "ltr",
                purchasePricePaise = 12000L, // ₹120.00
                unitPricePaise = 15000L,     // ₹150.00
                quantityMillis = 1500L,      // 1.500
                discountPaise = 0L
            )
        )

        // Line 1 gross: 2 * 250 = 500.00, net: 490.00
        // Line 2 gross: 1.5 * 150 = 225.00, net: 225.00
        // Subtotal = 725.00 (72500 paise)
        // Item disc = 10.00 (1000 paise)
        // Overall disc = 15.00 (1500 paise)
        // Taxable = 725 - 10 - 15 = 700.00 (70000 paise)
        // Tax @ 18% (1800 bps) = 126.00 (12600 paise)
        // Grand total = 826.00 (82600 paise)
        // Paid = 500.00 (50000 paise), Due = 326.00 (32600 paise)

        val result = InvoiceCalculator.calculate(
            items = items,
            overallDiscountPaise = 1500L,
            taxEnabled = true,
            taxRateBps = 1800,
            amountReceivedPaise = 50000L
        )

        assertNull(result.validationError)
        assertEquals(72500L, result.subtotalPaise)
        assertEquals(1000L, result.itemDiscountTotalPaise)
        assertEquals(1500L, result.overallDiscountPaise)
        assertEquals(70000L, result.taxableAmountPaise)
        assertEquals(12600L, result.taxPaise)
        assertEquals(82600L, result.grandTotalPaise)
        assertEquals(50000L, result.paidAmountPaise)
        assertEquals(32600L, result.dueAmountPaise)
        assertEquals(PaymentStatus.PARTIAL, result.paymentStatus)
    }

    @Test
    fun `rejects payment exceeding grand total`() {
        val items = listOf(
            DraftLineItem(
                productId = 1L,
                productName = "Pen",
                sku = "P01",
                unit = "pcs",
                purchasePricePaise = 500L,
                unitPricePaise = 1000L,
                quantityMillis = 1000L
            )
        )
        val result = InvoiceCalculator.calculate(
            items = items,
            overallDiscountPaise = 0L,
            taxEnabled = false,
            taxRateBps = 0,
            amountReceivedPaise = 1500L
        )
        assertNotNull(result.validationError)
    }

    @Test
    fun `marks fully paid invoice as PAID`() {
        val items = listOf(
            DraftLineItem(
                productId = 1L,
                productName = "Notebook",
                sku = "N01",
                unit = "pcs",
                purchasePricePaise = 3000L,
                unitPricePaise = 5000L,
                quantityMillis = 2000L
            )
        )
        val result = InvoiceCalculator.calculate(
            items = items,
            overallDiscountPaise = 0L,
            taxEnabled = false,
            taxRateBps = 0,
            amountReceivedPaise = 10000L
        )
        assertNull(result.validationError)
        assertEquals(0L, result.dueAmountPaise)
        assertEquals(PaymentStatus.PAID, result.paymentStatus)
    }
}

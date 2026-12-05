package com.nh.shopbillmanager.domain.usecase

import com.nh.shopbillmanager.domain.model.CalculatedLineItem
import com.nh.shopbillmanager.domain.model.DraftLineItem
import com.nh.shopbillmanager.domain.model.InvoiceCalculationResult
import com.nh.shopbillmanager.domain.model.PaymentStatus
import java.math.BigDecimal
import java.math.RoundingMode

object InvoiceCalculator {
    private val HUNDRED = BigDecimal(100)
    private val THOUSAND = BigDecimal(1000)
    private val TEN_THOUSAND = BigDecimal(10000)

    fun calculate(
        items: List<DraftLineItem>,
        overallDiscountPaise: Long,
        taxEnabled: Boolean,
        taxRateBps: Int,
        amountReceivedPaise: Long
    ): InvoiceCalculationResult {
        if (overallDiscountPaise < 0L) {
            return emptyError("Overall discount cannot be negative")
        }
        if (amountReceivedPaise < 0L) {
            return emptyError("Amount received cannot be negative")
        }
        if (taxRateBps < 0) {
            return emptyError("Tax rate cannot be negative")
        }

        val calculatedLines = mutableListOf<CalculatedLineItem>()
        var subtotalBd = BigDecimal.ZERO
        var itemDiscountBd = BigDecimal.ZERO
        var estimatedCostBd = BigDecimal.ZERO

        for (line in items) {
            if (line.quantityMillis <= 0L) {
                return emptyError("Quantity for ${line.productName} must be greater than zero")
            }
            if (line.unitPricePaise < 0L) {
                return emptyError("Price for ${line.productName} cannot be negative")
            }
            if (line.discountPaise < 0L) {
                return emptyError("Discount for ${line.productName} cannot be negative")
            }

            val qty = BigDecimal.valueOf(line.quantityMillis).divide(THOUSAND, 3, RoundingMode.HALF_UP)
            val unitPrice = BigDecimal.valueOf(line.unitPricePaise).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            val purchasePrice = BigDecimal.valueOf(line.purchasePricePaise).divide(HUNDRED, 2, RoundingMode.HALF_UP)
            val itemDisc = BigDecimal.valueOf(line.discountPaise).divide(HUNDRED, 2, RoundingMode.HALF_UP)

            val lineGrossBd = qty.multiply(unitPrice).setScale(2, RoundingMode.HALF_UP)
            if (itemDisc > lineGrossBd) {
                return emptyError("Discount for ${line.productName} cannot exceed line total")
            }

            val lineNetBd = lineGrossBd.subtract(itemDisc).setScale(2, RoundingMode.HALF_UP)
            val lineCostBd = qty.multiply(purchasePrice).setScale(2, RoundingMode.HALF_UP)

            subtotalBd = subtotalBd.add(lineGrossBd)
            itemDiscountBd = itemDiscountBd.add(itemDisc)
            estimatedCostBd = estimatedCostBd.add(lineCostBd)

            calculatedLines += CalculatedLineItem(
                item = line,
                grossPaise = toPaise(lineGrossBd),
                netPaise = toPaise(lineNetBd)
            )
        }

        val afterItemDiscountBd = subtotalBd.subtract(itemDiscountBd).max(BigDecimal.ZERO)
        val overallDiscountBd = BigDecimal.valueOf(overallDiscountPaise).divide(HUNDRED, 2, RoundingMode.HALF_UP)

        if (overallDiscountBd > afterItemDiscountBd && items.isNotEmpty()) {
            return emptyError("Overall discount cannot exceed subtotal after item discounts")
        }

        val taxableBd = afterItemDiscountBd.subtract(overallDiscountBd).max(BigDecimal.ZERO)
        val taxBd = if (taxEnabled && taxRateBps > 0) {
            taxableBd
                .multiply(BigDecimal.valueOf(taxRateBps.toLong()))
                .divide(TEN_THOUSAND, 2, RoundingMode.HALF_UP)
        } else {
            BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
        }

        val grandTotalBd = taxableBd.add(taxBd).setScale(2, RoundingMode.HALF_UP)
        val paidBd = BigDecimal.valueOf(amountReceivedPaise).divide(HUNDRED, 2, RoundingMode.HALF_UP)

        if (paidBd > grandTotalBd && items.isNotEmpty()) {
            return emptyError("Amount received cannot exceed grand total")
        }

        val dueBd = grandTotalBd.subtract(paidBd).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
        val grandTotalPaise = toPaise(grandTotalBd)
        val paidPaise = toPaise(paidBd)
        val duePaise = toPaise(dueBd)

        val paymentStatus = when {
            grandTotalPaise == 0L || duePaise == 0L -> PaymentStatus.PAID
            paidPaise > 0L -> PaymentStatus.PARTIAL
            else -> PaymentStatus.PENDING
        }

        return InvoiceCalculationResult(
            lines = calculatedLines,
            subtotalPaise = toPaise(subtotalBd),
            itemDiscountTotalPaise = toPaise(itemDiscountBd),
            overallDiscountPaise = overallDiscountPaise,
            taxableAmountPaise = toPaise(taxableBd),
            taxPaise = toPaise(taxBd),
            grandTotalPaise = grandTotalPaise,
            paidAmountPaise = paidPaise,
            dueAmountPaise = duePaise,
            estimatedCostPaise = toPaise(estimatedCostBd),
            paymentStatus = paymentStatus,
            validationError = null
        )
    }

    private fun toPaise(bd: BigDecimal): Long =
        bd.multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).longValueExact()

    private fun emptyError(message: String): InvoiceCalculationResult = InvoiceCalculationResult(
        lines = emptyList(),
        subtotalPaise = 0L,
        itemDiscountTotalPaise = 0L,
        overallDiscountPaise = 0L,
        taxableAmountPaise = 0L,
        taxPaise = 0L,
        grandTotalPaise = 0L,
        paidAmountPaise = 0L,
        dueAmountPaise = 0L,
        estimatedCostPaise = 0L,
        paymentStatus = PaymentStatus.PENDING,
        validationError = message
    )
}

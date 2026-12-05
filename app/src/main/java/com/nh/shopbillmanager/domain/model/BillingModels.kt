package com.nh.shopbillmanager.domain.model

enum class InvoiceStatus(val value: String, val label: String) {
    DRAFT("DRAFT", "Draft"),
    FINALIZED("FINALIZED", "Finalized"),
    CANCELLED("CANCELLED", "Cancelled");

    companion object {
        fun fromValue(value: String): InvoiceStatus =
            entries.firstOrNull { it.value == value } ?: DRAFT
    }
}

enum class PaymentStatus(val value: String, val label: String) {
    PAID("PAID", "Paid"),
    PARTIAL("PARTIAL", "Partial"),
    PENDING("PENDING", "Pending");

    companion object {
        fun fromValue(value: String): PaymentStatus =
            entries.firstOrNull { it.value == value } ?: PENDING
    }
}

enum class PaymentMethod(val value: String, val label: String) {
    CASH("CASH", "Cash"),
    UPI("UPI", "UPI"),
    BANK_TRANSFER("BANK_TRANSFER", "Bank Transfer"),
    OTHER("OTHER", "Other");

    companion object {
        fun fromValue(value: String): PaymentMethod =
            entries.firstOrNull { it.value == value } ?: CASH
    }
}

enum class PaperSize(val value: String, val label: String) {
    A4("A4", "A4 Invoice"),
    RECEIPT_58("RECEIPT_58", "58mm Receipt"),
    RECEIPT_80("RECEIPT_80", "80mm Receipt");

    companion object {
        fun fromValue(value: String): PaperSize =
            entries.firstOrNull { it.value == value } ?: A4
    }
}

enum class ThemeMode(val value: String, val label: String) {
    SYSTEM("SYSTEM", "System Default"),
    LIGHT("LIGHT", "Light Mode"),
    DARK("DARK", "Dark Mode");

    companion object {
        fun fromValue(value: String): ThemeMode =
            entries.firstOrNull { it.value == value } ?: SYSTEM
    }
}

enum class ReportPeriod(val label: String) {
    DAILY("Today"),
    WEEKLY("This Week"),
    MONTHLY("This Month"),
    YEARLY("This Year"),
    CUSTOM("Custom Range")
}

data class DraftLineItem(
    val productId: Long,
    val productName: String,
    val sku: String,
    val unit: String,
    val purchasePricePaise: Long,
    val unitPricePaise: Long,
    val quantityMillis: Long,
    val discountPaise: Long = 0L,
    val availableStockMillis: Long = 0L
)

data class CalculatedLineItem(
    val item: DraftLineItem,
    val grossPaise: Long,
    val netPaise: Long
)

data class InvoiceCalculationResult(
    val lines: List<CalculatedLineItem>,
    val subtotalPaise: Long,
    val itemDiscountTotalPaise: Long,
    val overallDiscountPaise: Long,
    val taxableAmountPaise: Long,
    val taxPaise: Long,
    val grandTotalPaise: Long,
    val paidAmountPaise: Long,
    val dueAmountPaise: Long,
    val estimatedCostPaise: Long,
    val paymentStatus: PaymentStatus,
    val validationError: String? = null
)

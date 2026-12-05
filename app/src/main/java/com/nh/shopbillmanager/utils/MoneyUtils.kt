package com.nh.shopbillmanager.utils

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object MoneyUtils {
    private val HUNDRED = BigDecimal(100)
    private val THOUSAND = BigDecimal(1000)

    private val indianSymbols = DecimalFormatSymbols(Locale("en", "IN"))

    fun fromPaise(paise: Long): BigDecimal =
        BigDecimal.valueOf(paise).divide(HUNDRED, 2, RoundingMode.HALF_UP)

    fun toPaise(amount: BigDecimal): Long =
        amount.multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).longValueExact()

    fun parseAmountToPaise(input: String): Long? {
        val trimmed = input.trim().replace(",", "")
        if (trimmed.isEmpty()) return 0L
        return try {
            val bd = BigDecimal(trimmed)
            if (bd < BigDecimal.ZERO) null else toPaise(bd)
        } catch (_: Exception) {
            null
        }
    }

    fun parseBigDecimal(input: String): BigDecimal? {
        val trimmed = input.trim().replace(",", "")
        if (trimmed.isEmpty()) return BigDecimal.ZERO
        return try {
            BigDecimal(trimmed)
        } catch (_: Exception) {
            null
        }
    }

    fun formatPaise(paise: Long, currencySymbol: String = "₹"): String {
        val bd = fromPaise(paise)
        val df = DecimalFormat("#,##,##0.00", indianSymbols)
        return "$currencySymbol${df.format(bd)}"
    }

    fun formatPaisePlain(paise: Long): String {
        return fromPaise(paise).toPlainString()
    }

    fun millisToQty(millis: Long): BigDecimal =
        BigDecimal.valueOf(millis).divide(THOUSAND, 3, RoundingMode.HALF_UP)

    fun qtyToMillis(qty: BigDecimal): Long =
        qty.multiply(THOUSAND).setScale(0, RoundingMode.HALF_UP).longValueExact()

    fun parseQtyToMillis(input: String): Long? {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return null
        return try {
            val bd = BigDecimal(trimmed)
            if (bd <= BigDecimal.ZERO) null else qtyToMillis(bd)
        } catch (_: Exception) {
            null
        }
    }

    fun formatQty(millis: Long): String {
        val bd = millisToQty(millis).stripTrailingZeros()
        return if (bd.scale() <= 0) bd.toPlainString() else bd.toPlainString()
    }

    fun bpsToPercentString(bps: Int): String {
        val bd = BigDecimal.valueOf(bps.toLong()).divide(HUNDRED, 2, RoundingMode.HALF_UP).stripTrailingZeros()
        return "${bd.toPlainString()}%"
    }
}

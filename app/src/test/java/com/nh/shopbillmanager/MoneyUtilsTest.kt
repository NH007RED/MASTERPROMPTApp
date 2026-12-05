package com.nh.shopbillmanager

import com.nh.shopbillmanager.utils.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.math.BigDecimal

class MoneyUtilsTest {

    @Test
    fun `parses and formats Indian rupee amounts accurately`() {
        val paise = MoneyUtils.parseAmountToPaise("1250.75")
        assertEquals(125075L, paise)
        assertEquals("₹1,250.75", MoneyUtils.formatPaise(paise!!))
    }

    @Test
    fun `rejects negative amounts`() {
        assertNull(MoneyUtils.parseAmountToPaise("-10.00"))
    }

    @Test
    fun `converts quantities cleanly`() {
        val millis = MoneyUtils.qtyToMillis(BigDecimal("2.5"))
        assertEquals(2500L, millis)
        assertEquals("2.5", MoneyUtils.formatQty(millis))
    }
}

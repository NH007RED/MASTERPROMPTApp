package com.nh.shopbillmanager.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shop_settings")
data class ShopSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val shopName: String = "NH Shop",
    val ownerName: String = "",
    val address: String = "",
    val mobile: String = "",
    val email: String = "",
    val gstin: String = "",
    val logoPath: String = "",
    val invoicePrefix: String = "INV-",
    val nextInvoiceNumber: Int = 1001,
    val invoiceFooter: String = "Thank you for your business!",
    val currencySymbol: String = "₹",
    val defaultTaxEnabled: Boolean = false,
    val defaultTaxRateBps: Int = 1800,
    val defaultPaperSize: String = "A4", // A4, RECEIPT_58, RECEIPT_80
    val allowPriceOverrideInBilling: Boolean = true,
    val themeMode: String = "SYSTEM" // SYSTEM, LIGHT, DARK
)

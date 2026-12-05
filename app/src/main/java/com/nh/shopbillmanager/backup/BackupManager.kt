package com.nh.shopbillmanager.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.nh.shopbillmanager.data.database.AppDatabase
import com.nh.shopbillmanager.data.entity.CategoryEntity
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.InvoiceItemEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import org.json.JSONArray
import org.json.JSONObject

data class BackupSummary(
    val customersCount: Int,
    val productsCount: Int,
    val invoicesCount: Int,
    val paymentsCount: Int,
    val exportedAt: Long
)

class BackupManager(
    private val database: AppDatabase
) {
    companion object {
        private const val BACKUP_FORMAT_VERSION = 1
        private const val APP_SIGNATURE = "NH_SHOP_BILL_MANAGER_BACKUP"
    }

    suspend fun exportToUri(context: Context, uri: Uri): Result<BackupSummary> {
        return try {
            val customers = database.customerDao().getAllSnapshot()
            val categories = database.categoryDao().getAllSnapshot()
            val products = database.productDao().getAllSnapshot()
            val invoices = database.invoiceDao().getAllInvoicesSnapshot()
            val invoiceItems = database.invoiceDao().getAllInvoiceItemsSnapshot()
            val payments = database.paymentDao().getAllSnapshot()
            val stockMovements = database.stockMovementDao().getAllSnapshot()
            val settings = database.shopSettingsDao().get() ?: ShopSettingsEntity()
            val now = System.currentTimeMillis()

            val root = JSONObject().apply {
                put("signature", APP_SIGNATURE)
                put("version", BACKUP_FORMAT_VERSION)
                put("exportedAt", now)
                put("shopSettings", JSONObject().apply {
                    put("id", settings.id)
                    put("shopName", settings.shopName)
                    put("ownerName", settings.ownerName)
                    put("address", settings.address)
                    put("mobile", settings.mobile)
                    put("email", settings.email)
                    put("gstin", settings.gstin)
                    put("logoPath", settings.logoPath)
                    put("invoicePrefix", settings.invoicePrefix)
                    put("nextInvoiceNumber", settings.nextInvoiceNumber)
                    put("invoiceFooter", settings.invoiceFooter)
                    put("currencySymbol", settings.currencySymbol)
                    put("defaultTaxEnabled", settings.defaultTaxEnabled)
                    put("defaultTaxRateBps", settings.defaultTaxRateBps)
                    put("defaultPaperSize", settings.defaultPaperSize)
                    put("allowPriceOverrideInBilling", settings.allowPriceOverrideInBilling)
                    put("themeMode", settings.themeMode)
                })
                put("categories", JSONArray().apply {
                    categories.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("description", c.description)
                            put("createdAt", c.createdAt)
                        })
                    }
                })
                put("customers", JSONArray().apply {
                    customers.forEach { c ->
                        put(JSONObject().apply {
                            put("id", c.id)
                            put("name", c.name)
                            put("mobile", c.mobile)
                            put("address", c.address)
                            put("email", c.email)
                            put("createdAt", c.createdAt)
                            put("updatedAt", c.updatedAt)
                        })
                    }
                })
                put("products", JSONArray().apply {
                    products.forEach { p ->
                        put(JSONObject().apply {
                            put("id", p.id)
                            put("name", p.name)
                            put("sku", p.sku)
                            if (p.categoryId != null) put("categoryId", p.categoryId) else put("categoryId", JSONObject.NULL)
                            put("categoryName", p.categoryName)
                            put("purchasePricePaise", p.purchasePricePaise)
                            put("sellingPricePaise", p.sellingPricePaise)
                            put("stockQtyMillis", p.stockQtyMillis)
                            put("lowStockThresholdMillis", p.lowStockThresholdMillis)
                            put("unit", p.unit)
                            put("createdAt", p.createdAt)
                            put("updatedAt", p.updatedAt)
                        })
                    }
                })
                put("invoices", JSONArray().apply {
                    invoices.forEach { inv ->
                        put(JSONObject().apply {
                            put("id", inv.id)
                            put("invoiceNumber", inv.invoiceNumber)
                            if (inv.customerId != null) put("customerId", inv.customerId) else put("customerId", JSONObject.NULL)
                            put("customerNameSnapshot", inv.customerNameSnapshot)
                            put("customerMobileSnapshot", inv.customerMobileSnapshot)
                            put("customerAddressSnapshot", inv.customerAddressSnapshot)
                            put("status", inv.status)
                            put("subtotalPaise", inv.subtotalPaise)
                            put("itemDiscountTotalPaise", inv.itemDiscountTotalPaise)
                            put("overallDiscountPaise", inv.overallDiscountPaise)
                            put("taxEnabled", inv.taxEnabled)
                            put("taxRateBps", inv.taxRateBps)
                            put("taxPaise", inv.taxPaise)
                            put("grandTotalPaise", inv.grandTotalPaise)
                            put("paidAmountPaise", inv.paidAmountPaise)
                            put("dueAmountPaise", inv.dueAmountPaise)
                            put("paymentStatus", inv.paymentStatus)
                            put("estimatedCostPaise", inv.estimatedCostPaise)
                            put("notes", inv.notes)
                            put("invoiceDate", inv.invoiceDate)
                            put("createdAt", inv.createdAt)
                            put("updatedAt", inv.updatedAt)
                        })
                    }
                })
                put("invoiceItems", JSONArray().apply {
                    invoiceItems.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id)
                            put("invoiceId", item.invoiceId)
                            if (item.productId != null) put("productId", item.productId) else put("productId", JSONObject.NULL)
                            put("productNameSnapshot", item.productNameSnapshot)
                            put("skuSnapshot", item.skuSnapshot)
                            put("unitSnapshot", item.unitSnapshot)
                            put("purchasePricePaiseSnapshot", item.purchasePricePaiseSnapshot)
                            put("unitPricePaise", item.unitPricePaise)
                            put("quantityMillis", item.quantityMillis)
                            put("discountPaise", item.discountPaise)
                            put("lineTotalPaise", item.lineTotalPaise)
                        })
                    }
                })
                put("payments", JSONArray().apply {
                    payments.forEach { pay ->
                        put(JSONObject().apply {
                            put("id", pay.id)
                            put("invoiceId", pay.invoiceId)
                            if (pay.customerId != null) put("customerId", pay.customerId) else put("customerId", JSONObject.NULL)
                            put("amountPaise", pay.amountPaise)
                            put("method", pay.method)
                            put("referenceNumber", pay.referenceNumber)
                            put("notes", pay.notes)
                            put("paymentDate", pay.paymentDate)
                            put("createdAt", pay.createdAt)
                        })
                    }
                })
                put("stockMovements", JSONArray().apply {
                    stockMovements.forEach { sm ->
                        put(JSONObject().apply {
                            put("id", sm.id)
                            put("productId", sm.productId)
                            if (sm.invoiceId != null) put("invoiceId", sm.invoiceId) else put("invoiceId", JSONObject.NULL)
                            put("movementType", sm.movementType)
                            put("quantityDeltaMillis", sm.quantityDeltaMillis)
                            put("balanceAfterMillis", sm.balanceAfterMillis)
                            put("notes", sm.notes)
                            put("createdAt", sm.createdAt)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return Result.failure(IllegalStateException("Unable to open backup destination"))

            Result.success(
                BackupSummary(
                    customersCount = customers.size,
                    productsCount = products.size,
                    invoicesCount = invoices.size,
                    paymentsCount = payments.size,
                    exportedAt = now
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun validateBackupFromUri(context: Context, uri: Uri): Result<Pair<JSONObject, BackupSummary>> {
        return try {
            val content = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: return Result.failure(IllegalArgumentException("Unable to read backup file"))

            val json = JSONObject(content)
            if (json.optString("signature") != APP_SIGNATURE) {
                return Result.failure(IllegalArgumentException("Invalid backup file format"))
            }
            val version = json.optInt("version", -1)
            if (version < 1 || version > BACKUP_FORMAT_VERSION) {
                return Result.failure(IllegalArgumentException("Unsupported backup version: $version"))
            }
            val requiredArrays = listOf("categories", "customers", "products", "invoices", "invoiceItems", "payments")
            for (key in requiredArrays) {
                if (!json.has(key) || json.optJSONArray(key) == null) {
                    return Result.failure(IllegalArgumentException("Backup file is missing '$key' data"))
                }
            }

            val summary = BackupSummary(
                customersCount = json.getJSONArray("customers").length(),
                productsCount = json.getJSONArray("products").length(),
                invoicesCount = json.getJSONArray("invoices").length(),
                paymentsCount = json.getJSONArray("payments").length(),
                exportedAt = json.optLong("exportedAt", 0L)
            )
            Result.success(json to summary)
        } catch (e: Exception) {
            Result.failure(IllegalArgumentException("Corrupted or invalid backup file: ${e.message}"))
        }
    }

    suspend fun restoreFromValidatedJson(json: JSONObject): Result<BackupSummary> {
        return try {
            val sObj = json.optJSONObject("shopSettings")
            val settings = if (sObj != null) {
                ShopSettingsEntity(
                    id = 1,
                    shopName = sObj.optString("shopName", "NH Shop"),
                    ownerName = sObj.optString("ownerName", ""),
                    address = sObj.optString("address", ""),
                    mobile = sObj.optString("mobile", ""),
                    email = sObj.optString("email", ""),
                    gstin = sObj.optString("gstin", ""),
                    logoPath = sObj.optString("logoPath", ""),
                    invoicePrefix = sObj.optString("invoicePrefix", "INV-"),
                    nextInvoiceNumber = sObj.optInt("nextInvoiceNumber", 1001),
                    invoiceFooter = sObj.optString("invoiceFooter", "Thank you for your business!"),
                    currencySymbol = sObj.optString("currencySymbol", "₹"),
                    defaultTaxEnabled = sObj.optBoolean("defaultTaxEnabled", false),
                    defaultTaxRateBps = sObj.optInt("defaultTaxRateBps", 1800),
                    defaultPaperSize = sObj.optString("defaultPaperSize", "A4"),
                    allowPriceOverrideInBilling = sObj.optBoolean("allowPriceOverrideInBilling", true),
                    themeMode = sObj.optString("themeMode", "SYSTEM")
                )
            } else ShopSettingsEntity()

            val categories = parseArray(json.getJSONArray("categories")) { o ->
                CategoryEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    description = o.optString("description", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
            val customers = parseArray(json.getJSONArray("customers")) { o ->
                CustomerEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    mobile = o.optString("mobile", ""),
                    address = o.optString("address", ""),
                    email = o.optString("email", ""),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
            val products = parseArray(json.getJSONArray("products")) { o ->
                ProductEntity(
                    id = o.getLong("id"),
                    name = o.getString("name"),
                    sku = o.optString("sku", ""),
                    categoryId = if (o.isNull("categoryId")) null else o.getLong("categoryId"),
                    categoryName = o.optString("categoryName", "General"),
                    purchasePricePaise = o.optLong("purchasePricePaise", 0L),
                    sellingPricePaise = o.optLong("sellingPricePaise", 0L),
                    stockQtyMillis = o.optLong("stockQtyMillis", 0L),
                    lowStockThresholdMillis = o.optLong("lowStockThresholdMillis", 5000L),
                    unit = o.optString("unit", "pcs"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
            val invoices = parseArray(json.getJSONArray("invoices")) { o ->
                InvoiceEntity(
                    id = o.getLong("id"),
                    invoiceNumber = o.getString("invoiceNumber"),
                    customerId = if (o.isNull("customerId")) null else o.getLong("customerId"),
                    customerNameSnapshot = o.getString("customerNameSnapshot"),
                    customerMobileSnapshot = o.optString("customerMobileSnapshot", ""),
                    customerAddressSnapshot = o.optString("customerAddressSnapshot", ""),
                    status = o.getString("status"),
                    subtotalPaise = o.getLong("subtotalPaise"),
                    itemDiscountTotalPaise = o.optLong("itemDiscountTotalPaise", 0L),
                    overallDiscountPaise = o.optLong("overallDiscountPaise", 0L),
                    taxEnabled = o.optBoolean("taxEnabled", false),
                    taxRateBps = o.optInt("taxRateBps", 0),
                    taxPaise = o.optLong("taxPaise", 0L),
                    grandTotalPaise = o.getLong("grandTotalPaise"),
                    paidAmountPaise = o.optLong("paidAmountPaise", 0L),
                    dueAmountPaise = o.optLong("dueAmountPaise", 0L),
                    paymentStatus = o.optString("paymentStatus", "PENDING"),
                    estimatedCostPaise = o.optLong("estimatedCostPaise", 0L),
                    notes = o.optString("notes", ""),
                    invoiceDate = o.getLong("invoiceDate"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
                )
            }
            val invoiceItems = parseArray(json.getJSONArray("invoiceItems")) { o ->
                InvoiceItemEntity(
                    id = o.getLong("id"),
                    invoiceId = o.getLong("invoiceId"),
                    productId = if (o.isNull("productId")) null else o.getLong("productId"),
                    productNameSnapshot = o.getString("productNameSnapshot"),
                    skuSnapshot = o.optString("skuSnapshot", ""),
                    unitSnapshot = o.optString("unitSnapshot", "pcs"),
                    purchasePricePaiseSnapshot = o.optLong("purchasePricePaiseSnapshot", 0L),
                    unitPricePaise = o.getLong("unitPricePaise"),
                    quantityMillis = o.getLong("quantityMillis"),
                    discountPaise = o.optLong("discountPaise", 0L),
                    lineTotalPaise = o.getLong("lineTotalPaise")
                )
            }
            val payments = parseArray(json.getJSONArray("payments")) { o ->
                PaymentEntity(
                    id = o.getLong("id"),
                    invoiceId = o.getLong("invoiceId"),
                    customerId = if (o.isNull("customerId")) null else o.getLong("customerId"),
                    amountPaise = o.getLong("amountPaise"),
                    method = o.optString("method", "CASH"),
                    referenceNumber = o.optString("referenceNumber", ""),
                    notes = o.optString("notes", ""),
                    paymentDate = o.getLong("paymentDate"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }
            val stockMovements = if (json.has("stockMovements")) {
                parseArray(json.getJSONArray("stockMovements")) { o ->
                    StockMovementEntity(
                        id = o.getLong("id"),
                        productId = o.getLong("productId"),
                        invoiceId = if (o.isNull("invoiceId")) null else o.getLong("invoiceId"),
                        movementType = o.getString("movementType"),
                        quantityDeltaMillis = o.getLong("quantityDeltaMillis"),
                        balanceAfterMillis = o.getLong("balanceAfterMillis"),
                        notes = o.optString("notes", ""),
                        createdAt = o.getLong("createdAt", System.currentTimeMillis())
                    )
                }
            } else emptyList()

            database.withTransaction {
                database.stockMovementDao().deleteAll()
                database.paymentDao().deleteAll()
                database.invoiceDao().deleteAllInvoices()
                database.productDao().deleteAll()
                database.customerDao().deleteAll()
                database.categoryDao().deleteAll()

                database.shopSettingsDao().upsert(settings)
                database.categoryDao().insertAll(categories)
                database.customerDao().insertAll(customers)
                database.productDao().insertAll(products)
                database.invoiceDao().insertInvoices(invoices)
                database.invoiceDao().insertItems(invoiceItems)
                database.paymentDao().insertAll(payments)
                database.stockMovementDao().insertAll(stockMovements)
            }

            Result.success(
                BackupSummary(
                    customersCount = customers.size,
                    productsCount = products.size,
                    invoicesCount = invoices.size,
                    paymentsCount = payments.size,
                    exportedAt = json.optLong("exportedAt", System.currentTimeMillis())
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private inline fun <T> parseArray(arr: JSONArray, mapper: (JSONObject) -> T): List<T> {
        val list = ArrayList<T>(arr.length())
        for (i in 0 until arr.length()) {
            list.add(mapper(arr.getJSONObject(i)))
        }
        return list
    }
}

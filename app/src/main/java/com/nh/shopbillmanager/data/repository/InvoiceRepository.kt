package com.nh.shopbillmanager.data.repository

import androidx.room.withTransaction
import com.nh.shopbillmanager.data.dao.InvoiceDao
import com.nh.shopbillmanager.data.dao.InvoiceWithDetails
import com.nh.shopbillmanager.data.dao.PaymentDao
import com.nh.shopbillmanager.data.dao.ProductDao
import com.nh.shopbillmanager.data.dao.ShopSettingsDao
import com.nh.shopbillmanager.data.dao.StockMovementDao
import com.nh.shopbillmanager.data.database.AppDatabase
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.InvoiceItemEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import com.nh.shopbillmanager.domain.model.DraftLineItem
import com.nh.shopbillmanager.domain.model.InvoiceStatus
import com.nh.shopbillmanager.domain.model.PaymentMethod
import com.nh.shopbillmanager.domain.model.PaymentStatus
import com.nh.shopbillmanager.domain.usecase.InvoiceCalculator
import kotlinx.coroutines.flow.Flow

class InvoiceRepository(
    private val database: AppDatabase,
    private val invoiceDao: InvoiceDao,
    private val productDao: ProductDao,
    private val paymentDao: PaymentDao,
    private val settingsDao: ShopSettingsDao,
    private val stockMovementDao: StockMovementDao
) {
    fun observeAll(): Flow<List<InvoiceEntity>> = invoiceDao.observeAll()

    fun observeRecent(limit: Int = 5): Flow<List<InvoiceEntity>> = invoiceDao.observeRecent(limit)

    fun observeByCustomer(customerId: Long): Flow<List<InvoiceEntity>> =
        invoiceDao.observeByCustomer(customerId)

    fun observeWithDetails(invoiceId: Long): Flow<InvoiceWithDetails?> =
        invoiceDao.observeWithDetails(invoiceId)

    suspend fun getWithDetails(invoiceId: Long): InvoiceWithDetails? =
        invoiceDao.getWithDetails(invoiceId)

    suspend fun generateNextInvoiceNumber(): String {
        val settings = settingsDao.get() ?: ShopSettingsEntity()
        var num = settings.nextInvoiceNumber
        var candidate = "${settings.invoicePrefix}$num"
        while (invoiceDao.findByInvoiceNumber(candidate) != null) {
            num++
            candidate = "${settings.invoicePrefix}$num"
        }
        return candidate
    }

    suspend fun saveInvoice(
        existingInvoiceId: Long? = null,
        invoiceNumber: String,
        customer: CustomerEntity?,
        walkInName: String,
        walkInMobile: String,
        items: List<DraftLineItem>,
        overallDiscountPaise: Long,
        taxEnabled: Boolean,
        taxRateBps: Int,
        amountReceivedPaise: Long,
        paymentMethod: PaymentMethod,
        paymentReference: String,
        notes: String,
        finalize: Boolean
    ): Result<Long> {
        if (items.isEmpty()) {
            return Result.failure(IllegalArgumentException("Add at least one product to the bill"))
        }
        val cleanNumber = invoiceNumber.trim()
        if (cleanNumber.isEmpty()) {
            return Result.failure(IllegalArgumentException("Invoice number is required"))
        }

        val calc = InvoiceCalculator.calculate(
            items = items,
            overallDiscountPaise = overallDiscountPaise,
            taxEnabled = taxEnabled,
            taxRateBps = taxRateBps,
            amountReceivedPaise = amountReceivedPaise
        )
        if (calc.validationError != null) {
            return Result.failure(IllegalArgumentException(calc.validationError))
        }

        val customerName = customer?.name ?: walkInName.trim().ifBlank { "Walk-in Customer" }
        val customerMobile = customer?.mobile ?: walkInMobile.trim()
        val customerAddress = customer?.address ?: ""

        return database.withTransaction {
            val duplicate = invoiceDao.findByInvoiceNumber(cleanNumber)
            if (duplicate != null && duplicate.id != existingInvoiceId) {
                return@withTransaction Result.failure(
                    IllegalArgumentException("Invoice number $cleanNumber already exists")
                )
            }

            val now = System.currentTimeMillis()

            if (existingInvoiceId != null) {
                val oldInvoice = invoiceDao.getById(existingInvoiceId)
                    ?: return@withTransaction Result.failure(IllegalArgumentException("Invoice not found"))
                if (oldInvoice.status != InvoiceStatus.DRAFT.value) {
                    return@withTransaction Result.failure(
                        IllegalArgumentException("Only draft invoices can be edited directly")
                    )
                }
            }

            if (finalize) {
                for (line in calc.lines) {
                    val product = productDao.getById(line.item.productId)
                        ?: return@withTransaction Result.failure(
                            IllegalArgumentException("Product '${line.item.productName}' no longer exists")
                        )
                    if (product.stockQtyMillis < line.item.quantityMillis) {
                        return@withTransaction Result.failure(
                            IllegalArgumentException("Insufficient stock for '${product.name}'")
                        )
                    }
                }
            }

            val status = if (finalize) InvoiceStatus.FINALIZED.value else InvoiceStatus.DRAFT.value
            val invoiceEntity = InvoiceEntity(
                id = existingInvoiceId ?: 0L,
                invoiceNumber = cleanNumber,
                customerId = customer?.id,
                customerNameSnapshot = customerName,
                customerMobileSnapshot = customerMobile,
                customerAddressSnapshot = customerAddress,
                status = status,
                subtotalPaise = calc.subtotalPaise,
                itemDiscountTotalPaise = calc.itemDiscountTotalPaise,
                overallDiscountPaise = calc.overallDiscountPaise,
                taxEnabled = taxEnabled,
                taxRateBps = if (taxEnabled) taxRateBps else 0,
                taxPaise = calc.taxPaise,
                grandTotalPaise = calc.grandTotalPaise,
                paidAmountPaise = calc.paidAmountPaise,
                dueAmountPaise = calc.dueAmountPaise,
                paymentStatus = calc.paymentStatus.value,
                estimatedCostPaise = calc.estimatedCostPaise,
                notes = notes.trim(),
                invoiceDate = now,
                createdAt = now,
                updatedAt = now
            )

            val savedId = if (existingInvoiceId == null) {
                invoiceDao.insertInvoice(invoiceEntity)
            } else {
                invoiceDao.updateInvoice(invoiceEntity)
                invoiceDao.deleteItemsByInvoiceId(existingInvoiceId)
                existingInvoiceId
            }

            val itemEntities = calc.lines.map { line ->
                InvoiceItemEntity(
                    invoiceId = savedId,
                    productId = line.item.productId,
                    productNameSnapshot = line.item.productName,
                    skuSnapshot = line.item.sku,
                    unitSnapshot = line.item.unit,
                    purchasePricePaiseSnapshot = line.item.purchasePricePaise,
                    unitPricePaise = line.item.unitPricePaise,
                    quantityMillis = line.item.quantityMillis,
                    discountPaise = line.item.discountPaise,
                    lineTotalPaise = line.netPaise
                )
            }
            invoiceDao.insertItems(itemEntities)

            if (finalize) {
                for (line in calc.lines) {
                    val product = productDao.getById(line.item.productId)!!
                    val newStock = product.stockQtyMillis - line.item.quantityMillis
                    productDao.updateStock(product.id, newStock, now)
                    stockMovementDao.insert(
                        StockMovementEntity(
                            productId = product.id,
                            invoiceId = savedId,
                            movementType = "SALE_DEDUCT",
                            quantityDeltaMillis = -line.item.quantityMillis,
                            balanceAfterMillis = newStock,
                            notes = "Sold in $cleanNumber",
                            createdAt = now
                        )
                    )
                }

                if (calc.paidAmountPaise > 0L) {
                    paymentDao.insert(
                        PaymentEntity(
                            invoiceId = savedId,
                            customerId = customer?.id,
                            amountPaise = calc.paidAmountPaise,
                            method = paymentMethod.value,
                            referenceNumber = paymentReference.trim(),
                            notes = "Initial payment for $cleanNumber",
                            paymentDate = now,
                            createdAt = now
                        )
                    )
                }

                val settings = settingsDao.get() ?: ShopSettingsEntity()
                val expectedPrefixNum = "${settings.invoicePrefix}${settings.nextInvoiceNumber}"
                if (cleanNumber == expectedPrefixNum) {
                    settingsDao.upsert(settings.copy(nextInvoiceNumber = settings.nextInvoiceNumber + 1))
                }
            }

            Result.success(savedId)
        }
    }

    suspend fun cancelInvoice(invoiceId: Long): Result<Unit> {
        return database.withTransaction {
            val invoice = invoiceDao.getById(invoiceId)
                ?: return@withTransaction Result.failure(IllegalArgumentException("Invoice not found"))
            if (invoice.status == InvoiceStatus.CANCELLED.value) {
                return@withTransaction Result.failure(IllegalArgumentException("Invoice is already cancelled"))
            }
            val now = System.currentTimeMillis()
            if (invoice.status == InvoiceStatus.FINALIZED.value) {
                val items = invoiceDao.getItemsByInvoiceId(invoiceId)
                for (item in items) {
                    val pid = item.productId ?: continue
                    val product = productDao.getById(pid) ?: continue
                    val restored = product.stockQtyMillis + item.quantityMillis
                    productDao.updateStock(pid, restored, now)
                    stockMovementDao.insert(
                        StockMovementEntity(
                            productId = pid,
                            invoiceId = invoiceId,
                            movementType = "CANCEL_RESTORE",
                            quantityDeltaMillis = item.quantityMillis,
                            balanceAfterMillis = restored,
                            notes = "Restored from cancelled ${invoice.invoiceNumber}",
                            createdAt = now
                        )
                    )
                }
            }
            invoiceDao.updateInvoice(
                invoice.copy(
                    status = InvoiceStatus.CANCELLED.value,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        }
    }

    suspend fun deleteDraftInvoice(invoiceId: Long): Result<Unit> {
        return database.withTransaction {
            val invoice = invoiceDao.getById(invoiceId)
                ?: return@withTransaction Result.failure(IllegalArgumentException("Invoice not found"))
            if (invoice.status != InvoiceStatus.DRAFT.value) {
                return@withTransaction Result.failure(
                    IllegalArgumentException("Finalized or cancelled invoices cannot be deleted. Cancel instead.")
                )
            }
            invoiceDao.deleteInvoice(invoice)
            Result.success(Unit)
        }
    }

    suspend fun recordPayment(
        invoiceId: Long,
        amountPaise: Long,
        method: PaymentMethod,
        referenceNumber: String,
        notes: String
    ): Result<Unit> {
        if (amountPaise <= 0L) {
            return Result.failure(IllegalArgumentException("Payment amount must be greater than zero"))
        }
        return database.withTransaction {
            val invoice = invoiceDao.getById(invoiceId)
                ?: return@withTransaction Result.failure(IllegalArgumentException("Invoice not found"))
            if (invoice.status != InvoiceStatus.FINALIZED.value) {
                return@withTransaction Result.failure(
                    IllegalArgumentException("Payments can only be recorded on finalized invoices")
                )
            }
            if (amountPaise > invoice.dueAmountPaise) {
                return@withTransaction Result.failure(
                    IllegalArgumentException("Payment amount cannot exceed due balance")
                )
            }
            val now = System.currentTimeMillis()
            paymentDao.insert(
                PaymentEntity(
                    invoiceId = invoiceId,
                    customerId = invoice.customerId,
                    amountPaise = amountPaise,
                    method = method.value,
                    referenceNumber = referenceNumber.trim(),
                    notes = notes.trim(),
                    paymentDate = now,
                    createdAt = now
                )
            )
            val newPaid = invoice.paidAmountPaise + amountPaise
            val newDue = (invoice.grandTotalPaise - newPaid).coerceAtLeast(0L)
            val newStatus = when {
                newDue == 0L -> PaymentStatus.PAID.value
                newPaid > 0L -> PaymentStatus.PARTIAL.value
                else -> PaymentStatus.PENDING.value
            }
            invoiceDao.updateInvoice(
                invoice.copy(
                    paidAmountPaise = newPaid,
                    dueAmountPaise = newDue,
                    paymentStatus = newStatus,
                    updatedAt = now
                )
            )
            Result.success(Unit)
        }
    }
}

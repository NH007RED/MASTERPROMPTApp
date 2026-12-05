package com.nh.shopbillmanager.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Update
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.InvoiceItemEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

data class InvoiceWithDetails(
    @Embedded val invoice: InvoiceEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val items: List<InvoiceItemEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "invoiceId"
    )
    val payments: List<PaymentEntity>
)

data class SalesSummaryRow(
    val totalSalesPaise: Long,
    val totalPaidPaise: Long,
    val totalDuePaise: Long,
    val totalDiscountsPaise: Long,
    val totalTaxPaise: Long,
    val totalCostPaise: Long,
    val billCount: Int
)

data class DailySalesRow(
    val dayEpochMillis: Long,
    val salesPaise: Long
)

data class TopSellingProductRow(
    val productName: String,
    val unit: String,
    val totalQuantityMillis: Long,
    val totalRevenuePaise: Long
)

@Dao
interface InvoiceDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertInvoice(invoice: InvoiceEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoices(invoices: List<InvoiceEntity>)

    @Update
    suspend fun updateInvoice(invoice: InvoiceEntity)

    @Delete
    suspend fun deleteInvoice(invoice: InvoiceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItems(items: List<InvoiceItemEntity>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsByInvoiceId(invoiceId: Long)

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId ORDER BY id ASC")
    suspend fun getItemsByInvoiceId(invoiceId: Long): List<InvoiceItemEntity>

    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getById(id: Long): InvoiceEntity?

    @Query("SELECT * FROM invoices WHERE invoiceNumber = :invoiceNumber LIMIT 1")
    suspend fun findByInvoiceNumber(invoiceNumber: String): InvoiceEntity?

    @androidx.room.Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    fun observeWithDetails(id: Long): Flow<InvoiceWithDetails?>

    @androidx.room.Transaction
    @Query("SELECT * FROM invoices WHERE id = :id")
    suspend fun getWithDetails(id: Long): InvoiceWithDetails?

    @Query("SELECT * FROM invoices ORDER BY invoiceDate DESC, id DESC")
    fun observeAll(): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices WHERE customerId = :customerId ORDER BY invoiceDate DESC, id DESC")
    fun observeByCustomer(customerId: Long): Flow<List<InvoiceEntity>>

    @Query("SELECT * FROM invoices ORDER BY invoiceDate DESC, id DESC LIMIT :limit")
    fun observeRecent(limit: Int = 5): Flow<List<InvoiceEntity>>

    @Query(
        """
        SELECT
            COALESCE(SUM(grandTotalPaise), 0) AS totalSalesPaise,
            COALESCE(SUM(paidAmountPaise), 0) AS totalPaidPaise,
            COALESCE(SUM(dueAmountPaise), 0) AS totalDuePaise,
            COALESCE(SUM(itemDiscountTotalPaise + overallDiscountPaise), 0) AS totalDiscountsPaise,
            COALESCE(SUM(taxPaise), 0) AS totalTaxPaise,
            COALESCE(SUM(estimatedCostPaise), 0) AS totalCostPaise,
            COUNT(*) AS billCount
        FROM invoices
        WHERE status = 'FINALIZED' AND invoiceDate >= :startMillis AND invoiceDate <= :endMillis
        """
    )
    fun observeSalesSummaryInRange(startMillis: Long, endMillis: Long): Flow<SalesSummaryRow>

    @Query(
        """
        SELECT
            COALESCE(SUM(grandTotalPaise), 0) AS totalSalesPaise,
            COALESCE(SUM(paidAmountPaise), 0) AS totalPaidPaise,
            COALESCE(SUM(dueAmountPaise), 0) AS totalDuePaise,
            COALESCE(SUM(itemDiscountTotalPaise + overallDiscountPaise), 0) AS totalDiscountsPaise,
            COALESCE(SUM(taxPaise), 0) AS totalTaxPaise,
            COALESCE(SUM(estimatedCostPaise), 0) AS totalCostPaise,
            COUNT(*) AS billCount
        FROM invoices
        WHERE status = 'FINALIZED'
        """
    )
    fun observeOverallSalesSummary(): Flow<SalesSummaryRow>

    @Query(
        """
        SELECT
            (invoiceDate / 86400000) * 86400000 AS dayEpochMillis,
            COALESCE(SUM(grandTotalPaise), 0) AS salesPaise
        FROM invoices
        WHERE status = 'FINALIZED' AND invoiceDate >= :startMillis AND invoiceDate <= :endMillis
        GROUP BY invoiceDate / 86400000
        ORDER BY dayEpochMillis ASC
        """
    )
    fun observeDailySalesInRange(startMillis: Long, endMillis: Long): Flow<List<DailySalesRow>>

    @Query(
        """
        SELECT
            ii.productNameSnapshot AS productName,
            ii.unitSnapshot AS unit,
            COALESCE(SUM(ii.quantityMillis), 0) AS totalQuantityMillis,
            COALESCE(SUM(ii.lineTotalPaise), 0) AS totalRevenuePaise
        FROM invoice_items ii
        INNER JOIN invoices i ON ii.invoiceId = i.id
        WHERE i.status = 'FINALIZED' AND i.invoiceDate >= :startMillis AND i.invoiceDate <= :endMillis
        GROUP BY ii.productNameSnapshot, ii.unitSnapshot
        ORDER BY totalRevenuePaise DESC
        LIMIT :limit
        """
    )
    fun observeTopSellingProducts(
        startMillis: Long,
        endMillis: Long,
        limit: Int = 10
    ): Flow<List<TopSellingProductRow>>

    @Query("SELECT * FROM invoices ORDER BY id ASC")
    suspend fun getAllInvoicesSnapshot(): List<InvoiceEntity>

    @Query("SELECT * FROM invoice_items ORDER BY id ASC")
    suspend fun getAllInvoiceItemsSnapshot(): List<InvoiceItemEntity>

    @Query("DELETE FROM invoices")
    suspend fun deleteAllInvoices()
}

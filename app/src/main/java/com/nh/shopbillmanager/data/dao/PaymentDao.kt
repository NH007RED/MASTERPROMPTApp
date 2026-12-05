package com.nh.shopbillmanager.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.nh.shopbillmanager.data.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

data class PaymentHistoryRow(
    val id: Long,
    val invoiceId: Long,
    val invoiceNumber: String,
    val customerId: Long?,
    val customerName: String,
    val amountPaise: Long,
    val method: String,
    val referenceNumber: String,
    val notes: String,
    val paymentDate: Long
)

@Dao
interface PaymentDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(payment: PaymentEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(payments: List<PaymentEntity>)

    @Query("SELECT * FROM payments WHERE invoiceId = :invoiceId ORDER BY paymentDate DESC, id DESC")
    fun observeByInvoice(invoiceId: Long): Flow<List<PaymentEntity>>

    @Query(
        """
        SELECT p.id, p.invoiceId, i.invoiceNumber, p.customerId, i.customerNameSnapshot AS customerName,
               p.amountPaise, p.method, p.referenceNumber, p.notes, p.paymentDate
        FROM payments p
        INNER JOIN invoices i ON p.invoiceId = i.id
        ORDER BY p.paymentDate DESC, p.id DESC
        """
    )
    fun observeAllHistory(): Flow<List<PaymentHistoryRow>>

    @Query(
        """
        SELECT COALESCE(SUM(p.amountPaise), 0)
        FROM payments p
        INNER JOIN invoices i ON p.invoiceId = i.id
        WHERE i.status = 'FINALIZED' AND p.paymentDate >= :startMillis AND p.paymentDate <= :endMillis
        """
    )
    fun observePaymentsTotalInRange(startMillis: Long, endMillis: Long): Flow<Long>

    @Query("SELECT * FROM payments ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<PaymentEntity>

    @Query("DELETE FROM payments")
    suspend fun deleteAll()
}

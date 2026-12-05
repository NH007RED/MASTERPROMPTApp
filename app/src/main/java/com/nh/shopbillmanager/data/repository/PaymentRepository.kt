package com.nh.shopbillmanager.data.repository

import com.nh.shopbillmanager.data.dao.PaymentDao
import com.nh.shopbillmanager.data.dao.PaymentHistoryRow
import com.nh.shopbillmanager.data.entity.PaymentEntity
import kotlinx.coroutines.flow.Flow

class PaymentRepository(
    private val paymentDao: PaymentDao
) {
    fun observeAllHistory(): Flow<List<PaymentHistoryRow>> = paymentDao.observeAllHistory()

    fun observeByInvoice(invoiceId: Long): Flow<List<PaymentEntity>> =
        paymentDao.observeByInvoice(invoiceId)
}

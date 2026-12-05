package com.nh.shopbillmanager.data.repository

import com.nh.shopbillmanager.data.dao.DailySalesRow
import com.nh.shopbillmanager.data.dao.InvoiceDao
import com.nh.shopbillmanager.data.dao.PaymentDao
import com.nh.shopbillmanager.data.dao.SalesSummaryRow
import com.nh.shopbillmanager.data.dao.TopSellingProductRow
import kotlinx.coroutines.flow.Flow

class ReportRepository(
    private val invoiceDao: InvoiceDao,
    private val paymentDao: PaymentDao
) {
    fun observeSalesSummaryInRange(startMillis: Long, endMillis: Long): Flow<SalesSummaryRow> =
        invoiceDao.observeSalesSummaryInRange(startMillis, endMillis)

    fun observeOverallSalesSummary(): Flow<SalesSummaryRow> =
        invoiceDao.observeOverallSalesSummary()

    fun observeDailySalesInRange(startMillis: Long, endMillis: Long): Flow<List<DailySalesRow>> =
        invoiceDao.observeDailySalesInRange(startMillis, endMillis)

    fun observeTopSellingProducts(
        startMillis: Long,
        endMillis: Long,
        limit: Int = 10
    ): Flow<List<TopSellingProductRow>> =
        invoiceDao.observeTopSellingProducts(startMillis, endMillis, limit)

    fun observePaymentsTotalInRange(startMillis: Long, endMillis: Long): Flow<Long> =
        paymentDao.observePaymentsTotalInRange(startMillis, endMillis)
}

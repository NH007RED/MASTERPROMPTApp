package com.nh.shopbillmanager

import android.content.Context
import com.nh.shopbillmanager.backup.BackupManager
import com.nh.shopbillmanager.data.database.AppDatabase
import com.nh.shopbillmanager.data.repository.CustomerRepository
import com.nh.shopbillmanager.data.repository.InvoiceRepository
import com.nh.shopbillmanager.data.repository.PaymentRepository
import com.nh.shopbillmanager.data.repository.ProductRepository
import com.nh.shopbillmanager.data.repository.ReportRepository
import com.nh.shopbillmanager.data.repository.SettingsRepository

class AppContainer(context: Context) {
    val database: AppDatabase by lazy { AppDatabase.getInstance(context) }

    val customerRepository: CustomerRepository by lazy {
        CustomerRepository(database.customerDao())
    }

    val productRepository: ProductRepository by lazy {
        ProductRepository(
            database = database,
            productDao = database.productDao(),
            categoryDao = database.categoryDao(),
            stockMovementDao = database.stockMovementDao()
        )
    }

    val invoiceRepository: InvoiceRepository by lazy {
        InvoiceRepository(
            database = database,
            invoiceDao = database.invoiceDao(),
            productDao = database.productDao(),
            paymentDao = database.paymentDao(),
            settingsDao = database.shopSettingsDao(),
            stockMovementDao = database.stockMovementDao()
        )
    }

    val paymentRepository: PaymentRepository by lazy {
        PaymentRepository(database.paymentDao())
    }

    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(database.shopSettingsDao())
    }

    val reportRepository: ReportRepository by lazy {
        ReportRepository(database.invoiceDao(), database.paymentDao())
    }

    val backupManager: BackupManager by lazy {
        BackupManager(database)
    }
}

package com.nh.shopbillmanager.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.nh.shopbillmanager.data.dao.CategoryDao
import com.nh.shopbillmanager.data.dao.CustomerDao
import com.nh.shopbillmanager.data.dao.InvoiceDao
import com.nh.shopbillmanager.data.dao.PaymentDao
import com.nh.shopbillmanager.data.dao.ProductDao
import com.nh.shopbillmanager.data.dao.ShopSettingsDao
import com.nh.shopbillmanager.data.dao.StockMovementDao
import com.nh.shopbillmanager.data.entity.CategoryEntity
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.InvoiceItemEntity
import com.nh.shopbillmanager.data.entity.PaymentEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity

@Database(
    entities = [
        CustomerEntity::class,
        CategoryEntity::class,
        ProductEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        PaymentEntity::class,
        ShopSettingsEntity::class,
        StockMovementEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun customerDao(): CustomerDao
    abstract fun categoryDao(): CategoryDao
    abstract fun productDao(): ProductDao
    abstract fun invoiceDao(): InvoiceDao
    abstract fun paymentDao(): PaymentDao
    abstract fun shopSettingsDao(): ShopSettingsDao
    abstract fun stockMovementDao(): StockMovementDao

    companion object {
        private const val DB_NAME = "nh_shop_bill_manager.db"

        /**
         * Example non-destructive migration scaffold for future schema upgrades.
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Future schema changes will be applied here without dropping user data.
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DB_NAME
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            val now = System.currentTimeMillis()
                            db.execSQL(
                                """
                                INSERT OR IGNORE INTO shop_settings (
                                    id, shopName, ownerName, address, mobile, email, gstin, logoPath,
                                    invoicePrefix, nextInvoiceNumber, invoiceFooter, currencySymbol,
                                    defaultTaxEnabled, defaultTaxRateBps, defaultPaperSize,
                                    allowPriceOverrideInBilling, themeMode
                                ) VALUES (
                                    1, 'NH Shop', '', '', '', '', '', '',
                                    'INV-', 1001, 'Thank you for your business!', '₹',
                                    0, 1800, 'A4', 1, 'SYSTEM'
                                )
                                """.trimIndent()
                            )
                            val defaultCategories = listOf("General", "Groceries", "Electronics", "Stationery")
                            defaultCategories.forEach { cat ->
                                db.execSQL(
                                    "INSERT OR IGNORE INTO categories (name, description, createdAt) VALUES (?, '', ?)",
                                    arrayOf<Any>(cat, now)
                                )
                            }
                        }
                    })
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

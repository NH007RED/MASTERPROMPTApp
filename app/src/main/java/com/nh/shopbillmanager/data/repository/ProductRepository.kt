package com.nh.shopbillmanager.data.repository

import androidx.room.withTransaction
import com.nh.shopbillmanager.data.dao.CategoryDao
import com.nh.shopbillmanager.data.dao.ProductDao
import com.nh.shopbillmanager.data.dao.StockMovementDao
import com.nh.shopbillmanager.data.database.AppDatabase
import com.nh.shopbillmanager.data.entity.CategoryEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import kotlinx.coroutines.flow.Flow

class ProductRepository(
    private val database: AppDatabase,
    private val productDao: ProductDao,
    private val categoryDao: CategoryDao,
    private val stockMovementDao: StockMovementDao
) {
    fun observeAllProducts(): Flow<List<ProductEntity>> = productDao.observeAll()

    fun observeLowStockProducts(): Flow<List<ProductEntity>> = productDao.observeLowStock()

    fun observeProductCount(): Flow<Int> = productDao.observeCount()

    fun observeLowStockCount(): Flow<Int> = productDao.observeLowStockCount()

    fun observeProductById(id: Long): Flow<ProductEntity?> = productDao.observeById(id)

    fun observeStockMovements(productId: Long): Flow<List<StockMovementEntity>> =
        stockMovementDao.observeByProduct(productId)

    fun observeAllCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    suspend fun getProductById(id: Long): ProductEntity? = productDao.getById(id)

    suspend fun saveProduct(
        id: Long = 0L,
        name: String,
        sku: String,
        categoryId: Long?,
        categoryName: String,
        purchasePricePaise: Long,
        sellingPricePaise: Long,
        stockQtyMillis: Long,
        lowStockThresholdMillis: Long,
        unit: String
    ): Result<Long> {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Product name is required"))
        }
        if (purchasePricePaise < 0L || sellingPricePaise < 0L) {
            return Result.failure(IllegalArgumentException("Prices cannot be negative"))
        }
        if (stockQtyMillis < 0L || lowStockThresholdMillis < 0L) {
            return Result.failure(IllegalArgumentException("Stock quantities cannot be negative"))
        }

        val now = System.currentTimeMillis()
        return database.withTransaction {
            if (id == 0L) {
                val newId = productDao.insert(
                    ProductEntity(
                        name = cleanName,
                        sku = sku.trim(),
                        categoryId = categoryId,
                        categoryName = categoryName.ifBlank { "General" },
                        purchasePricePaise = purchasePricePaise,
                        sellingPricePaise = sellingPricePaise,
                        stockQtyMillis = stockQtyMillis,
                        lowStockThresholdMillis = lowStockThresholdMillis,
                        unit = unit.trim().ifBlank { "pcs" },
                        createdAt = now,
                        updatedAt = now
                    )
                )
                if (stockQtyMillis > 0L) {
                    stockMovementDao.insert(
                        StockMovementEntity(
                            productId = newId,
                            movementType = "INITIAL",
                            quantityDeltaMillis = stockQtyMillis,
                            balanceAfterMillis = stockQtyMillis,
                            notes = "Initial stock",
                            createdAt = now
                        )
                    )
                }
                Result.success(newId)
            } else {
                val existing = productDao.getById(id)
                    ?: return@withTransaction Result.failure(IllegalArgumentException("Product not found"))
                productDao.update(
                    existing.copy(
                        name = cleanName,
                        sku = sku.trim(),
                        categoryId = categoryId,
                        categoryName = categoryName.ifBlank { "General" },
                        purchasePricePaise = purchasePricePaise,
                        sellingPricePaise = sellingPricePaise,
                        stockQtyMillis = stockQtyMillis,
                        lowStockThresholdMillis = lowStockThresholdMillis,
                        unit = unit.trim().ifBlank { "pcs" },
                        updatedAt = now
                    )
                )
                val delta = stockQtyMillis - existing.stockQtyMillis
                if (delta != 0L) {
                    stockMovementDao.insert(
                        StockMovementEntity(
                            productId = id,
                            movementType = "MANUAL_ADJUST",
                            quantityDeltaMillis = delta,
                            balanceAfterMillis = stockQtyMillis,
                            notes = "Stock adjusted during product edit",
                            createdAt = now
                        )
                    )
                }
                Result.success(id)
            }
        }
    }

    suspend fun adjustStock(productId: Long, deltaMillis: Long, notes: String): Result<Unit> {
        if (deltaMillis == 0L) return Result.success(Unit)
        return database.withTransaction {
            val product = productDao.getById(productId)
                ?: return@withTransaction Result.failure(IllegalArgumentException("Product not found"))
            val newQty = product.stockQtyMillis + deltaMillis
            if (newQty < 0L) {
                return@withTransaction Result.failure(IllegalArgumentException("Stock cannot become negative"))
            }
            val now = System.currentTimeMillis()
            productDao.updateStock(productId, newQty, now)
            stockMovementDao.insert(
                StockMovementEntity(
                    productId = productId,
                    movementType = "MANUAL_ADJUST",
                    quantityDeltaMillis = deltaMillis,
                    balanceAfterMillis = newQty,
                    notes = notes.ifBlank { "Manual stock adjustment" },
                    createdAt = now
                )
            )
            Result.success(Unit)
        }
    }

    suspend fun deleteProduct(product: ProductEntity): Result<Unit> {
        return try {
            productDao.delete(product)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addCategory(name: String, description: String = ""): Result<Long> {
        val clean = name.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Category name is required"))
        val existing = categoryDao.findByName(clean)
        if (existing != null) {
            return Result.failure(IllegalArgumentException("Category '$clean' already exists"))
        }
        return Result.success(categoryDao.insert(CategoryEntity(name = clean, description = description.trim())))
    }

    suspend fun updateCategory(category: CategoryEntity, newName: String, newDesc: String): Result<Unit> {
        val clean = newName.trim()
        if (clean.isEmpty()) return Result.failure(IllegalArgumentException("Category name is required"))
        val existing = categoryDao.findByName(clean)
        if (existing != null && existing.id != category.id) {
            return Result.failure(IllegalArgumentException("Category '$clean' already exists"))
        }
        database.withTransaction {
            categoryDao.update(category.copy(name = clean, description = newDesc.trim()))
            productDao.syncCategoryName(category.id, clean)
        }
        return Result.success(Unit)
    }

    suspend fun deleteCategory(category: CategoryEntity): Result<Unit> {
        return try {
            categoryDao.delete(category)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

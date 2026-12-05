package com.nh.shopbillmanager.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.nh.shopbillmanager.data.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProductDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(product: ProductEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(products: List<ProductEntity>)

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("SELECT * FROM products ORDER BY name ASC")
    fun observeAll(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getById(id: Long): ProductEntity?

    @Query("SELECT * FROM products WHERE id = :id")
    fun observeById(id: Long): Flow<ProductEntity?>

    @Query("SELECT * FROM products WHERE stockQtyMillis <= lowStockThresholdMillis ORDER BY stockQtyMillis ASC")
    fun observeLowStock(): Flow<List<ProductEntity>>

    @Query("SELECT COUNT(*) FROM products")
    fun observeCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM products WHERE stockQtyMillis <= lowStockThresholdMillis")
    fun observeLowStockCount(): Flow<Int>

    @Query("UPDATE products SET stockQtyMillis = :newQtyMillis, updatedAt = :updatedAt WHERE id = :productId")
    suspend fun updateStock(productId: Long, newQtyMillis: Long, updatedAt: Long)

    @Query("UPDATE products SET categoryName = :categoryName WHERE categoryId = :categoryId")
    suspend fun syncCategoryName(categoryId: Long, categoryName: String)

    @Query("SELECT * FROM products ORDER BY id ASC")
    suspend fun getAllSnapshot(): List<ProductEntity>

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}

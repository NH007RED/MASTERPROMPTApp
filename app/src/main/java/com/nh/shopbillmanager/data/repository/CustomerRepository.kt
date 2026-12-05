package com.nh.shopbillmanager.data.repository

import com.nh.shopbillmanager.data.dao.CustomerDao
import com.nh.shopbillmanager.data.dao.CustomerWithStats
import com.nh.shopbillmanager.data.entity.CustomerEntity
import kotlinx.coroutines.flow.Flow

class CustomerRepository(
    private val customerDao: CustomerDao
) {
    fun observeAllWithStats(): Flow<List<CustomerWithStats>> = customerDao.observeAllWithStats()

    fun observeCustomerWithStats(customerId: Long): Flow<CustomerWithStats?> =
        customerDao.observeCustomerWithStats(customerId)

    fun observeRecent(limit: Int = 5): Flow<List<CustomerEntity>> = customerDao.observeRecent(limit)

    fun observeCount(): Flow<Int> = customerDao.observeCount()

    suspend fun getById(id: Long): CustomerEntity? = customerDao.getById(id)

    suspend fun saveCustomer(
        id: Long = 0L,
        name: String,
        mobile: String,
        address: String,
        email: String
    ): Result<Long> {
        val cleanName = name.trim()
        val cleanMobile = mobile.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Customer name is required"))
        }
        if (cleanMobile.length < 10) {
            return Result.failure(IllegalArgumentException("Valid 10-digit mobile number is required"))
        }
        val existingByMobile = customerDao.findByMobile(cleanMobile)
        if (existingByMobile != null && existingByMobile.id != id) {
            return Result.failure(
                IllegalArgumentException("A customer with mobile $cleanMobile already exists (${existingByMobile.name})")
            )
        }
        val now = System.currentTimeMillis()
        return if (id == 0L) {
            val newId = customerDao.insert(
                CustomerEntity(
                    name = cleanName,
                    mobile = cleanMobile,
                    address = address.trim(),
                    email = email.trim(),
                    createdAt = now,
                    updatedAt = now
                )
            )
            Result.success(newId)
        } else {
            val existing = customerDao.getById(id)
                ?: return Result.failure(IllegalArgumentException("Customer not found"))
            customerDao.update(
                existing.copy(
                    name = cleanName,
                    mobile = cleanMobile,
                    address = address.trim(),
                    email = email.trim(),
                    updatedAt = now
                )
            )
            Result.success(id)
        }
    }

    suspend fun deleteCustomer(customer: CustomerEntity): Result<Unit> {
        return try {
            customerDao.delete(customer)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

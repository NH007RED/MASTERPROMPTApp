package com.nh.shopbillmanager.data.repository

import com.nh.shopbillmanager.data.dao.ShopSettingsDao
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SettingsRepository(
    private val shopSettingsDao: ShopSettingsDao
) {
    fun observeSettings(): Flow<ShopSettingsEntity> =
        shopSettingsDao.observe().map { it ?: ShopSettingsEntity() }

    suspend fun getSettings(): ShopSettingsEntity =
        shopSettingsDao.get() ?: ShopSettingsEntity()

    suspend fun saveSettings(settings: ShopSettingsEntity) {
        shopSettingsDao.upsert(settings.copy(id = 1))
    }
}

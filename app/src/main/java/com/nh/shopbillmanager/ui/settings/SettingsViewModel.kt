package com.nh.shopbillmanager.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.backup.BackupSummary
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    val settingsFlow: StateFlow<ShopSettingsEntity> =
        container.settingsRepository.observeSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettingsEntity())

    private val _pendingRestore = MutableStateFlow<Pair<JSONObject, BackupSummary>?>(null)
    val pendingRestore: StateFlow<Pair<JSONObject, BackupSummary>?> = _pendingRestore

    fun saveSettings(settings: ShopSettingsEntity, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            container.settingsRepository.saveSettings(settings)
            onDone()
        }
    }

    fun saveShopLogoFromUri(context: Context, uri: Uri, onSaved: (String) -> Unit) {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) {
                val dir = File(context.filesDir, "logos").apply { mkdirs() }
                val dest = File(dir, "shop_logo.png")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                dest.absolutePath
            }
            onSaved(path)
        }
    }

    fun exportBackup(context: Context, uri: Uri, onResult: (Result<BackupSummary>) -> Unit) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                container.backupManager.exportToUri(context, uri)
            }
            onResult(res)
        }
    }

    fun validateBackupFile(context: Context, uri: Uri, onError: (String) -> Unit) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                container.backupManager.validateBackupFromUri(context, uri)
            }
            res.onSuccess { pair -> _pendingRestore.value = pair }
                .onFailure { err -> onError(err.message ?: "Invalid backup file") }
        }
    }

    fun confirmRestore(onResult: (Result<BackupSummary>) -> Unit) {
        val pending = _pendingRestore.value ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                container.backupManager.restoreFromValidatedJson(pending.first)
            }
            _pendingRestore.value = null
            onResult(res)
        }
    }

    fun clearPendingRestore() {
        _pendingRestore.value = null
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = SettingsViewModel(container) as T
    }
}

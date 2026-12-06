package com.nh.typemotion.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.nh.typemotion.model.AppSettings
import com.nh.typemotion.model.ExportResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "typemotion_settings")

class SettingsStore(private val context: Context) {

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val resName = prefs[KEY_DEFAULT_RES] ?: ExportResolution.RES_720P.name
        val res = runCatching { ExportResolution.valueOf(resName) }.getOrDefault(ExportResolution.RES_720P)
        AppSettings(
            onboardingCompleted = prefs[KEY_ONBOARDING] ?: false,
            defaultFps = prefs[KEY_DEFAULT_FPS] ?: 30,
            defaultResolution = res,
            autoSaveIntervalSec = prefs[KEY_AUTOSAVE_SEC] ?: 10,
            snapToMarkers = prefs[KEY_SNAP_MARKERS] ?: true,
            showSafeAreaGuides = prefs[KEY_SAFE_AREA] ?: true
        )
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING] = done }
    }

    suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        context.dataStore.edit { prefs ->
            val currentRes = runCatching {
                ExportResolution.valueOf(prefs[KEY_DEFAULT_RES] ?: ExportResolution.RES_720P.name)
            }.getOrDefault(ExportResolution.RES_720P)
            val current = AppSettings(
                onboardingCompleted = prefs[KEY_ONBOARDING] ?: false,
                defaultFps = prefs[KEY_DEFAULT_FPS] ?: 30,
                defaultResolution = currentRes,
                autoSaveIntervalSec = prefs[KEY_AUTOSAVE_SEC] ?: 10,
                snapToMarkers = prefs[KEY_SNAP_MARKERS] ?: true,
                showSafeAreaGuides = prefs[KEY_SAFE_AREA] ?: true
            )
            val updated = transform(current)
            prefs[KEY_ONBOARDING] = updated.onboardingCompleted
            prefs[KEY_DEFAULT_FPS] = updated.defaultFps
            prefs[KEY_DEFAULT_RES] = updated.defaultResolution.name
            prefs[KEY_AUTOSAVE_SEC] = updated.autoSaveIntervalSec
            prefs[KEY_SNAP_MARKERS] = updated.snapToMarkers
            prefs[KEY_SAFE_AREA] = updated.showSafeAreaGuides
        }
    }

    companion object {
        private val KEY_ONBOARDING = booleanPreferencesKey("onboarding_completed")
        private val KEY_DEFAULT_FPS = intPreferencesKey("default_fps")
        private val KEY_DEFAULT_RES = stringPreferencesKey("default_res")
        private val KEY_AUTOSAVE_SEC = intPreferencesKey("autosave_sec")
        private val KEY_SNAP_MARKERS = booleanPreferencesKey("snap_markers")
        private val KEY_SAFE_AREA = booleanPreferencesKey("safe_area")
    }
}

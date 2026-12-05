package com.nh.shopbillmanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.domain.model.ThemeMode
import com.nh.shopbillmanager.navigation.AppNavHost
import com.nh.shopbillmanager.ui.theme.NHShopTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ShopBillApplication).container
        setContent {
            val settings by container.settingsRepository
                .observeSettings()
                .collectAsStateWithLifecycle(initialValue = ShopSettingsEntity())
            NHShopTheme(themeMode = ThemeMode.fromValue(settings.themeMode)) {
                AppNavHost(container = container)
            }
        }
    }
}

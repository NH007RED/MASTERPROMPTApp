package com.nh.shopbillmanager.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nh.shopbillmanager.navigation.Routes
import com.nh.shopbillmanager.ui.components.ShopCard

private data class MoreMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreScreen(onNavigate: (String) -> Unit) {
    val items = listOf(
        MoreMenuItem("Sales Reports", "Daily, weekly, monthly, yearly & PDF export", Icons.Default.Assessment, Routes.REPORTS),
        MoreMenuItem("Payment Management", "Collect pending & partial bill dues", Icons.Default.Payments, Routes.PAYMENTS),
        MoreMenuItem("Payment History", "All Cash, UPI & Bank payments", Icons.Default.History, Routes.PAYMENT_HISTORY),
        MoreMenuItem("Category Management", "Organize product categories", Icons.Default.Category, Routes.CATEGORIES),
        MoreMenuItem("Shop Settings", "Shop name, address, GSTIN & logo", Icons.Default.Store, Routes.SHOP_SETTINGS),
        MoreMenuItem("Invoice Settings", "Prefix, footer, tax & receipt size", Icons.Default.Receipt, Routes.INVOICE_SETTINGS),
        MoreMenuItem("Backup & Restore", "Offline database export & import", Icons.Default.Backup, Routes.BACKUP_RESTORE),
        MoreMenuItem("App Settings", "Light / Dark theme preferences", Icons.Default.DarkMode, Routes.APP_SETTINGS),
        MoreMenuItem("About Application", "Version & offline privacy info", Icons.Default.Info, Routes.ABOUT)
    )

    Scaffold(
        topBar = { TopAppBar(title = { Text("More") }) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(items) { item ->
                ShopCard(onClick = { onNavigate(item.route) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold)
                            Text(
                                item.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null)
                    }
                }
            }
        }
    }
}

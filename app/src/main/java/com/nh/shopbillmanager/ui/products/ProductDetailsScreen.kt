package com.nh.shopbillmanager.ui.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.ui.components.ConfirmDialog
import com.nh.shopbillmanager.ui.components.LoadingStateView
import com.nh.shopbillmanager.ui.components.ShopCard
import com.nh.shopbillmanager.ui.theme.ErrorRed
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailsScreen(
    productId: Long,
    viewModel: ProductsViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit
) {
    val product by viewModel.observeProduct(productId).collectAsStateWithLifecycle(initialValue = null)
    val movements by viewModel.observeMovements(productId).collectAsStateWithLifecycle(initialValue = emptyList())
    val listState by viewModel.uiState.collectAsStateWithLifecycle()
    val cur = listState.currencySymbol

    var showDelete by remember { mutableStateOf(false) }
    var showAdjust by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(product?.name ?: "Product Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(productId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit")
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val p = product
        if (p == null) {
            LoadingStateView(modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ShopCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(p.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Category: ${p.categoryName}")
                        if (p.sku.isNotBlank()) Text("SKU: ${p.sku}")
                        Text("Purchase Price: ${MoneyUtils.formatPaise(p.purchasePricePaise, cur)}")
                        Text("Selling Price: ${MoneyUtils.formatPaise(p.sellingPricePaise, cur)}", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Current Stock: ${MoneyUtils.formatQty(p.stockQtyMillis)} ${p.unit}",
                            fontWeight = FontWeight.Bold,
                            color = if (p.stockQtyMillis <= p.lowStockThresholdMillis) ErrorRed else SuccessGreen
                        )
                        Text("Low Stock Threshold: ${MoneyUtils.formatQty(p.lowStockThresholdMillis)} ${p.unit}")
                    }
                }
            }

            item {
                Button(
                    onClick = { showAdjust = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Adjust Stock (+/-)")
                }
            }

            item {
                Text("Stock Movement History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(movements, key = { it.id }) { m ->
                ShopCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.movementType, fontWeight = FontWeight.SemiBold)
                            if (m.notes.isNotBlank()) Text(m.notes, style = MaterialTheme.typography.bodySmall)
                            Text(DateUtils.formatDateTime(m.createdAt), style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            val sign = if (m.quantityDeltaMillis >= 0) "+" else ""
                            Text(
                                "$sign${MoneyUtils.formatQty(m.quantityDeltaMillis)} ${p.unit}",
                                fontWeight = FontWeight.Bold,
                                color = if (m.quantityDeltaMillis >= 0) SuccessGreen else ErrorRed
                            )
                            Text("Bal: ${MoneyUtils.formatQty(m.balanceAfterMillis)}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        if (showDelete) {
            ConfirmDialog(
                title = "Delete Product?",
                message = "Delete ${p.name}? Past invoices will keep their historical snapshot.",
                confirmText = "Delete",
                isDestructive = true,
                onConfirm = {
                    showDelete = false
                    viewModel.deleteProduct(p) { if (it.isSuccess) onBack() }
                },
                onDismiss = { showDelete = false }
            )
        }

        if (showAdjust) {
            var deltaText by remember { mutableStateOf("") }
            var notes by remember { mutableStateOf("") }
            var err by remember { mutableStateOf<String?>(null) }
            AlertDialog(
                onDismissRequest = { showAdjust = false },
                title = { Text("Adjust Stock") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Enter positive (e.g. 10) to add or negative (e.g. -2) to deduct.")
                        OutlinedTextField(
                            value = deltaText,
                            onValueChange = { deltaText = it; err = null },
                            label = { Text("Quantity Change (${p.unit})") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Reason / Notes") },
                            singleLine = true
                        )
                        if (err != null) Text(err!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        val bd = MoneyUtils.parseBigDecimal(deltaText)
                        if (bd == null || bd.compareTo(java.math.BigDecimal.ZERO) == 0) {
                            err = "Enter non-zero quantity"
                            return@TextButton
                        }
                        val deltaMillis = MoneyUtils.qtyToMillis(bd)
                        viewModel.adjustStock(p.id, deltaMillis, notes) { res ->
                            res.onSuccess {
                                showAdjust = false
                                scope.launch { snackbarHostState.showSnackbar("Stock updated") }
                            }.onFailure { err = it.message }
                        }
                    }) { Text("Apply") }
                },
                dismissButton = { TextButton(onClick = { showAdjust = false }) { Text("Cancel") } }
            )
        }
    }
}

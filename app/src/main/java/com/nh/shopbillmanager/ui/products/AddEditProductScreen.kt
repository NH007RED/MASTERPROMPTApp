package com.nh.shopbillmanager.ui.products

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.ui.theme.ErrorRed
import com.nh.shopbillmanager.utils.MoneyUtils
import java.math.BigDecimal

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEditProductScreen(
    productId: Long?,
    viewModel: ProductsViewModel,
    onBack: () -> Unit
) {
    val categories by viewModel.categoriesFlow.collectAsStateWithLifecycle()

    var name by remember { mutableStateOf("") }
    var sku by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<Long?>(null) }
    var selectedCategoryName by remember { mutableStateOf("General") }
    var purchasePrice by remember { mutableStateOf("") }
    var sellingPrice by remember { mutableStateOf("") }
    var stockQty by remember { mutableStateOf("0") }
    var lowStockThreshold by remember { mutableStateOf("5") }
    var unit by remember { mutableStateOf("pcs") }
    var catExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(productId) {
        if (productId != null) {
            viewModel.getProductById(productId)?.let { p ->
                name = p.name
                sku = p.sku
                selectedCategoryId = p.categoryId
                selectedCategoryName = p.categoryName
                purchasePrice = MoneyUtils.formatPaisePlain(p.purchasePricePaise)
                sellingPrice = MoneyUtils.formatPaisePlain(p.sellingPricePaise)
                stockQty = MoneyUtils.formatQty(p.stockQtyMillis)
                lowStockThreshold = MoneyUtils.formatQty(p.lowStockThresholdMillis)
                unit = p.unit
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (productId == null) "Add Product" else "Edit Product") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
                .imePadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; error = null },
                label = { Text("Product Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = sku,
                onValueChange = { sku = it },
                label = { Text("SKU / Barcode (Optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            ExposedDropdownMenuBox(
                expanded = catExpanded,
                onExpandedChange = { catExpanded = !catExpanded }
            ) {
                OutlinedTextField(
                    value = selectedCategoryName,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Category") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = catExpanded,
                    onDismissRequest = { catExpanded = false }
                ) {
                    categories.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.name) },
                            onClick = {
                                selectedCategoryId = cat.id
                                selectedCategoryName = cat.name
                                catExpanded = false
                            }
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = purchasePrice,
                    onValueChange = { purchasePrice = it; error = null },
                    label = { Text("Purchase Price") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sellingPrice,
                    onValueChange = { sellingPrice = it; error = null },
                    label = { Text("Selling Price *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = stockQty,
                    onValueChange = { stockQty = it; error = null },
                    label = { Text("Stock Qty") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit (pcs, kg)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            OutlinedTextField(
                value = lowStockThreshold,
                onValueChange = { lowStockThreshold = it; error = null },
                label = { Text("Low Stock Alert Threshold") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (error != null) {
                Text(error!!, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
            }
            Button(
                onClick = {
                    val pPrice = MoneyUtils.parseAmountToPaise(purchasePrice)
                    val sPrice = MoneyUtils.parseAmountToPaise(sellingPrice)
                    val sQtyBd = MoneyUtils.parseBigDecimal(stockQty)
                    val lowBd = MoneyUtils.parseBigDecimal(lowStockThreshold)
                    if (pPrice == null || sPrice == null) {
                        error = "Enter valid prices"
                        return@Button
                    }
                    if (sQtyBd == null || sQtyBd < BigDecimal.ZERO || lowBd == null || lowBd < BigDecimal.ZERO) {
                        error = "Enter valid non-negative stock quantities"
                        return@Button
                    }
                    viewModel.saveProduct(
                        id = productId ?: 0L,
                        name = name,
                        sku = sku,
                        categoryId = selectedCategoryId,
                        categoryName = selectedCategoryName,
                        purchasePricePaise = pPrice,
                        sellingPricePaise = sPrice,
                        stockQtyMillis = MoneyUtils.qtyToMillis(sQtyBd),
                        lowStockThresholdMillis = MoneyUtils.qtyToMillis(lowBd),
                        unit = unit
                    ) { res ->
                        res.onSuccess { onBack() }
                            .onFailure { error = it.message ?: "Failed to save product" }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (productId == null) "Save Product" else "Update Product")
            }
        }
    }
}

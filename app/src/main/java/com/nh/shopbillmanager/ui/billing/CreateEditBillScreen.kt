package com.nh.shopbillmanager.ui.billing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.domain.model.DraftLineItem
import com.nh.shopbillmanager.domain.model.PaymentMethod
import com.nh.shopbillmanager.ui.components.SearchBarField
import com.nh.shopbillmanager.ui.components.ShopCard
import com.nh.shopbillmanager.ui.theme.ErrorRed
import com.nh.shopbillmanager.utils.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateEditBillScreen(
    editingInvoiceId: Long?,
    viewModel: BillingViewModel,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit
) {
    LaunchedEffect(editingInvoiceId) {
        if (editingInvoiceId == null) {
            viewModel.initNewBill()
        } else {
            viewModel.initEditDraft(editingInvoiceId)
        }
    }

    val state by viewModel.editorState.collectAsStateWithLifecycle()
    val customers by viewModel.allCustomers.collectAsStateWithLifecycle()
    val products by viewModel.allProducts.collectAsStateWithLifecycle()
    val cur = state.settings.currencySymbol.ifBlank { "₹" }

    var showCustomerPicker by remember { mutableStateOf(false) }
    var showQuickAddCustomer by remember { mutableStateOf(false) }
    var showProductPicker by remember { mutableStateOf(false) }
    var editingLineIndex by remember { mutableStateOf<Int?>(null) }
    var methodExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (editingInvoiceId == null) "Create Bill" else "Edit Draft Bill")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ShopCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Invoice #: ${state.invoiceNumber}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showCustomerPicker = true },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(state.selectedCustomer?.name ?: "Select Customer")
                            }
                            IconButton(onClick = { showQuickAddCustomer = true }) {
                                Icon(Icons.Default.PersonAdd, contentDescription = "Add Customer")
                            }
                        }
                        if (state.selectedCustomer == null) {
                            OutlinedTextField(
                                value = state.walkInName,
                                onValueChange = { viewModel.updateWalkIn(it, state.walkInMobile) },
                                label = { Text("Walk-in Customer Name (Optional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            Text(
                                "Mobile: ${state.selectedCustomer?.mobile}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Bill Items (${state.items.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Button(onClick = { showProductPicker = true }) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Product")
                    }
                }
            }

            itemsIndexed(state.items) { idx, item ->
                val calcLine = state.calculation.lines.getOrNull(idx)
                ShopCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productName, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${MoneyUtils.formatQty(item.quantityMillis)} ${item.unit} × ${MoneyUtils.formatPaise(item.unitPricePaise, cur)}" +
                                    if (item.discountPaise > 0L) " - Disc ${MoneyUtils.formatPaise(item.discountPaise, cur)}" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "Line Total: ${MoneyUtils.formatPaise(calcLine?.netPaise ?: 0L, cur)}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row {
                            IconButton(onClick = { editingLineIndex = idx }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Item")
                            }
                            IconButton(onClick = { viewModel.removeLineItem(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove Item", tint = ErrorRed)
                            }
                        }
                    }
                }
            }

            item {
                ShopCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = state.overallDiscountText,
                            onValueChange = viewModel::updateOverallDiscount,
                            label = { Text("Overall Discount ($cur)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Enable Tax (GST)")
                            Switch(
                                checked = state.taxEnabled,
                                onCheckedChange = { viewModel.updateTax(it, state.taxRatePercentText) }
                            )
                        }
                        if (state.taxEnabled) {
                            OutlinedTextField(
                                value = state.taxRatePercentText,
                                onValueChange = { viewModel.updateTax(true, it) },
                                label = { Text("Tax Rate (%)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = state.amountReceivedText,
                                onValueChange = { viewModel.updatePaymentInput(it, state.paymentMethod, state.paymentReference) },
                                label = { Text("Amount Received ($cur)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::fillFullPayment) {
                                Text("Full")
                            }
                        }
                        ExposedDropdownMenuBox(
                            expanded = methodExpanded,
                            onExpandedChange = { methodExpanded = !methodExpanded }
                        ) {
                            OutlinedTextField(
                                value = state.paymentMethod.label,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Payment Method") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodExpanded) },
                                modifier = Modifier
                                    .menuAnchor()
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = methodExpanded,
                                onDismissRequest = { methodExpanded = false }
                            ) {
                                PaymentMethod.entries.forEach { m ->
                                    DropdownMenuItem(
                                        text = { Text(m.label) },
                                        onClick = {
                                            viewModel.updatePaymentInput(state.amountReceivedText, m, state.paymentReference)
                                            methodExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = state.notes,
                            onValueChange = viewModel::updateNotes,
                            label = { Text("Notes (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            item {
                val calc = state.calculation
                ShopCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Subtotal")
                            Text(MoneyUtils.formatPaise(calc.subtotalPaise, cur))
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Total Discount")
                            Text("-${MoneyUtils.formatPaise(calc.itemDiscountTotalPaise + calc.overallDiscountPaise, cur)}")
                        }
                        if (state.taxEnabled) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Tax")
                                Text(MoneyUtils.formatPaise(calc.taxPaise, cur))
                            }
                        }
                        HorizontalDivider()
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Grand Total", fontWeight = FontWeight.Bold)
                            Text(MoneyUtils.formatPaise(calc.grandTotalPaise, cur), fontWeight = FontWeight.Bold)
                        }
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Due Amount", fontWeight = FontWeight.Bold)
                            Text(MoneyUtils.formatPaise(calc.dueAmountPaise, cur), fontWeight = FontWeight.Bold, color = ErrorRed)
                        }
                    }
                }
            }

            val err = state.errorMessage ?: state.calculation.validationError
            if (err != null) {
                item {
                    Text(err, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { viewModel.saveBill(finalize = false, onSuccess = onSaved) },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Draft")
                    }
                    Button(
                        onClick = { viewModel.saveBill(finalize = true, onSuccess = onSaved) },
                        enabled = !state.isSaving,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Finalize Bill")
                    }
                }
            }
        }
    }

    if (showCustomerPicker) {
        var q by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCustomerPicker = false },
            title = { Text("Select Customer") },
            text = {
                Column {
                    SearchBarField(q, { q = it }, "Search name or mobile...")
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(260.dp)) {
                        item {
                            TextButton(onClick = {
                                viewModel.selectCustomer(null)
                                showCustomerPicker = false
                            }) { Text("Walk-in Customer") }
                        }
                        items(customers.filter {
                            q.isBlank() || it.name.contains(q, true) || it.mobile.contains(q, true)
                        }) { cust ->
                            TextButton(
                                onClick = {
                                    viewModel.selectCustomer(cust)
                                    showCustomerPicker = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(cust.name)
                                    Text(cust.mobile, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCustomerPicker = false }) { Text("Close") }
            }
        )
    }

    if (showQuickAddCustomer) {
        var name by remember { mutableStateOf("") }
        var mobile by remember { mutableStateOf("") }
        var address by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showQuickAddCustomer = false },
            title = { Text("Quick Add Customer") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Name *") }, singleLine = true)
                    OutlinedTextField(
                        mobile, { mobile = it },
                        label = { Text("Mobile *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true
                    )
                    OutlinedTextField(address, { address = it }, label = { Text("Address") }, singleLine = true)
                    if (err != null) Text(err!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.quickAddCustomerDuringBilling(name, mobile, address) { res ->
                        res.onSuccess { showQuickAddCustomer = false }
                            .onFailure { err = it.message }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showQuickAddCustomer = false }) { Text("Cancel") }
            }
        )
    }

    if (showProductPicker) {
        var q by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showProductPicker = false },
            title = { Text("Add Product") },
            text = {
                Column {
                    SearchBarField(q, { q = it }, "Search product or SKU...")
                    Spacer(Modifier.height(8.dp))
                    LazyColumn(modifier = Modifier.height(280.dp)) {
                        items(products.filter {
                            q.isBlank() || it.name.contains(q, true) || it.sku.contains(q, true)
                        }) { prod ->
                            TextButton(
                                onClick = {
                                    viewModel.addProductToBill(prod)
                                    showProductPicker = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text(prod.name, fontWeight = FontWeight.Medium)
                                        Text(
                                            "Stock: ${MoneyUtils.formatQty(prod.stockQtyMillis)} ${prod.unit}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(MoneyUtils.formatPaise(prod.sellingPricePaise, cur))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showProductPicker = false }) { Text("Close") }
            }
        )
    }

    val idx = editingLineIndex
    if (idx != null && idx in state.items.indices) {
        EditLineItemDialog(
            item = state.items[idx],
            allowPriceOverride = state.settings.allowPriceOverrideInBilling,
            currencySymbol = cur,
            onDismiss = { editingLineIndex = null },
            onSave = { qtyMillis, pricePaise, discPaise ->
                viewModel.updateLineItem(idx, qtyMillis, pricePaise, discPaise)
                editingLineIndex = null
            }
        )
    }
}

@Composable
private fun EditLineItemDialog(
    item: DraftLineItem,
    allowPriceOverride: Boolean,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long) -> Unit
) {
    var qtyText by remember { mutableStateOf(MoneyUtils.formatQty(item.quantityMillis)) }
    var priceText by remember { mutableStateOf(MoneyUtils.formatPaisePlain(item.unitPricePaise)) }
    var discText by remember { mutableStateOf(if (item.discountPaise > 0L) MoneyUtils.formatPaisePlain(item.discountPaise) else "") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.productName) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = qtyText,
                    onValueChange = { qtyText = it; err = null },
                    label = { Text("Quantity (${item.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it; err = null },
                    enabled = allowPriceOverride,
                    label = { Text("Unit Price ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = discText,
                    onValueChange = { discText = it; err = null },
                    label = { Text("Item Discount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                if (err != null) Text(err!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val q = MoneyUtils.parseQtyToMillis(qtyText)
                val p = MoneyUtils.parseAmountToPaise(priceText)
                val d = MoneyUtils.parseAmountToPaise(discText)
                if (q == null || q <= 0L) {
                    err = "Enter valid positive quantity"
                } else if (p == null || p < 0L) {
                    err = "Enter valid price"
                } else if (d == null || d < 0L) {
                    err = "Enter valid discount"
                } else {
                    onSave(q, p, d)
                }
            }) { Text("Update") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

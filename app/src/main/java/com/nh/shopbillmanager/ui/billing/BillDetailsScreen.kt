package com.nh.shopbillmanager.ui.billing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.domain.model.InvoiceStatus
import com.nh.shopbillmanager.domain.model.PaymentMethod
import com.nh.shopbillmanager.ui.components.ConfirmDialog
import com.nh.shopbillmanager.ui.components.LoadingStateView
import com.nh.shopbillmanager.ui.components.ShopCard
import com.nh.shopbillmanager.ui.components.StatusBadge
import com.nh.shopbillmanager.ui.components.invoiceStatusColor
import com.nh.shopbillmanager.ui.components.paymentStatusColor
import com.nh.shopbillmanager.ui.theme.ErrorRed
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillDetailsScreen(
    invoiceId: Long,
    viewModel: BillingViewModel,
    onBack: () -> Unit,
    onEditDraft: (Long) -> Unit,
    onPreviewPdf: (Long) -> Unit
) {
    val details by viewModel.observeInvoiceDetails(invoiceId).collectAsStateWithLifecycle(initialValue = null)
    val settings by viewModel.settingsFlow.collectAsStateWithLifecycle()
    val cur = settings.currencySymbol.ifBlank { "₹" }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showCancelDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(details?.invoice?.invoiceNumber ?: "Bill Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (details?.invoice?.status == InvoiceStatus.DRAFT.value) {
                        IconButton(onClick = { onEditDraft(invoiceId) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Draft")
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Draft")
                        }
                    }
                    IconButton(onClick = { onPreviewPdf(invoiceId) }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Preview PDF")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        val data = details
        if (data == null) {
            LoadingStateView(modifier = Modifier.padding(innerPadding))
            return@Scaffold
        }
        val inv = data.invoice

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ShopCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(inv.invoiceNumber, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    DateUtils.formatDateTime(inv.invoiceDate),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusBadge(inv.status, invoiceStatusColor(inv.status))
                                if (inv.status == InvoiceStatus.FINALIZED.value) {
                                    StatusBadge(inv.paymentStatus, paymentStatusColor(inv.paymentStatus))
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(Modifier.height(10.dp))
                        Text("Customer", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(inv.customerNameSnapshot, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        if (inv.customerMobileSnapshot.isNotBlank()) {
                            Text("Mobile: ${inv.customerMobileSnapshot}", style = MaterialTheme.typography.bodySmall)
                        }
                        if (inv.customerAddressSnapshot.isNotBlank()) {
                            Text(inv.customerAddressSnapshot, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            item {
                Text("Items (${data.items.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(data.items) { item ->
                ShopCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.productNameSnapshot, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${MoneyUtils.formatQty(item.quantityMillis)} ${item.unitSnapshot} × ${MoneyUtils.formatPaise(item.unitPricePaise, cur)}" +
                                    if (item.discountPaise > 0L) " (Disc: ${MoneyUtils.formatPaise(item.discountPaise, cur)})" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            MoneyUtils.formatPaise(item.lineTotalPaise, cur),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                ShopCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        SummaryRow("Subtotal", MoneyUtils.formatPaise(inv.subtotalPaise, cur))
                        val totalDisc = inv.itemDiscountTotalPaise + inv.overallDiscountPaise
                        if (totalDisc > 0L) {
                            SummaryRow("Discount", "-${MoneyUtils.formatPaise(totalDisc, cur)}")
                        }
                        if (inv.taxEnabled && inv.taxPaise > 0L) {
                            SummaryRow("Tax (${MoneyUtils.bpsToPercentString(inv.taxRateBps)})", MoneyUtils.formatPaise(inv.taxPaise, cur))
                        }
                        HorizontalDivider()
                        SummaryRow("Grand Total", MoneyUtils.formatPaise(inv.grandTotalPaise, cur), bold = true)
                        SummaryRow("Paid Amount", MoneyUtils.formatPaise(inv.paidAmountPaise, cur))
                        SummaryRow("Due Amount", MoneyUtils.formatPaise(inv.dueAmountPaise, cur), bold = true)
                    }
                }
            }

            if (data.payments.isNotEmpty()) {
                item {
                    Text("Payment Records", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(data.payments) { pay ->
                    ShopCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(pay.method, fontWeight = FontWeight.SemiBold)
                                Text(DateUtils.formatDateTime(pay.paymentDate), style = MaterialTheme.typography.bodySmall)
                                if (pay.referenceNumber.isNotBlank()) {
                                    Text("Ref: ${pay.referenceNumber}", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(MoneyUtils.formatPaise(pay.amountPaise, cur), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onPreviewPdf(invoiceId) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Preview / Print / Share PDF")
                    }

                    if (inv.status == InvoiceStatus.FINALIZED.value && inv.dueAmountPaise > 0L) {
                        Button(
                            onClick = { showPaymentDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Payments, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Record Additional Payment")
                        }
                    }

                    if (inv.status == InvoiceStatus.FINALIZED.value) {
                        OutlinedButton(
                            onClick = { showCancelDialog = true },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ErrorRed)
                        ) {
                            Icon(Icons.Default.Cancel, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Cancel Invoice & Restore Stock")
                        }
                    }
                }
            }
        }

        if (showCancelDialog) {
            ConfirmDialog(
                title = "Cancel Invoice?",
                message = "Cancelling ${inv.invoiceNumber} will restore deducted product stock and mark the invoice as CANCELLED.",
                confirmText = "Cancel Invoice",
                isDestructive = true,
                onConfirm = {
                    showCancelDialog = false
                    viewModel.cancelInvoice(inv.id) { res ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                res.fold(
                                    onSuccess = { "Invoice cancelled and stock restored" },
                                    onFailure = { it.message ?: "Failed to cancel" }
                                )
                            )
                        }
                    }
                },
                onDismiss = { showCancelDialog = false }
            )
        }

        if (showDeleteDialog) {
            ConfirmDialog(
                title = "Delete Draft?",
                message = "Delete draft ${inv.invoiceNumber}? This cannot be undone.",
                confirmText = "Delete",
                isDestructive = true,
                onConfirm = {
                    showDeleteDialog = false
                    viewModel.deleteDraft(inv.id) { res ->
                        if (res.isSuccess) onBack()
                    }
                },
                onDismiss = { showDeleteDialog = false }
            )
        }

        if (showPaymentDialog) {
            RecordPaymentDialog(
                dueAmountPaise = inv.dueAmountPaise,
                currencySymbol = cur,
                onDismiss = { showPaymentDialog = false },
                onSubmit = { amountPaise, method, ref, notes ->
                    showPaymentDialog = false
                    viewModel.recordPayment(inv.id, amountPaise, method, ref, notes) { res ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                res.fold(
                                    onSuccess = { "Payment recorded successfully" },
                                    onFailure = { it.message ?: "Failed to record payment" }
                                )
                            )
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
    dueAmountPaise: Long,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSubmit: (Long, PaymentMethod, String, String) -> Unit
) {
    var amountText by remember { mutableStateOf(MoneyUtils.formatPaisePlain(dueAmountPaise)) }
    var method by remember { mutableStateOf(PaymentMethod.CASH) }
    var reference by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var methodExpanded by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Record Payment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Remaining Due: ${MoneyUtils.formatPaise(dueAmountPaise, currencySymbol)}")
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it; error = null },
                    label = { Text("Amount ($currencySymbol)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = methodExpanded,
                    onExpandedChange = { methodExpanded = !methodExpanded }
                ) {
                    OutlinedTextField(
                        value = method.label,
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
                                onClick = { method = m; methodExpanded = false }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reference,
                    onValueChange = { reference = it },
                    label = { Text("Reference / UTR (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val paise = MoneyUtils.parseAmountToPaise(amountText)
                    if (paise == null || paise <= 0L) {
                        error = "Enter a valid positive amount"
                    } else if (paise > dueAmountPaise) {
                        error = "Amount cannot exceed due balance"
                    } else {
                        onSubmit(paise, method, reference, notes)
                    }
                }
            ) { Text("Save Payment") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

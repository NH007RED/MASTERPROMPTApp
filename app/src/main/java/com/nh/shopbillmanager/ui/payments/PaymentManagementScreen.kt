package com.nh.shopbillmanager.ui.payments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.ui.billing.RecordPaymentDialog
import com.nh.shopbillmanager.ui.components.EmptyStateView
import com.nh.shopbillmanager.ui.components.ShopCard
import com.nh.shopbillmanager.ui.components.StatusBadge
import com.nh.shopbillmanager.ui.components.paymentStatusColor
import com.nh.shopbillmanager.ui.theme.ErrorRed
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentManagementScreen(
    viewModel: PaymentsViewModel,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenInvoice: (Long) -> Unit
) {
    val state by viewModel.managementUiState.collectAsStateWithLifecycle()
    val cur = state.currencySymbol
    var selectedInvoice by remember { mutableStateOf<InvoiceEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Payment Management") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Default.History, contentDescription = "Payment History")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ShopCard {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Total Outstanding Due", style = MaterialTheme.typography.bodySmall)
                    Text(
                        MoneyUtils.formatPaise(state.totalDuePaise, cur),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = ErrorRed
                    )
                }
            }

            if (state.dueInvoices.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.CheckCircle,
                    title = "All Bills Paid",
                    message = "There are no pending or partial invoices."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(state.dueInvoices, key = { it.id }) { inv ->
                        ShopCard(onClick = { onOpenInvoice(inv.id) }) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(inv.invoiceNumber, fontWeight = FontWeight.Bold)
                                        Text(inv.customerNameSnapshot, style = MaterialTheme.typography.bodyMedium)
                                        Text(DateUtils.formatDate(inv.invoiceDate), style = MaterialTheme.typography.bodySmall)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            "Due: ${MoneyUtils.formatPaise(inv.dueAmountPaise, cur)}",
                                            fontWeight = FontWeight.Bold,
                                            color = ErrorRed
                                        )
                                        StatusBadge(inv.paymentStatus, paymentStatusColor(inv.paymentStatus))
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    onClick = { selectedInvoice = inv },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Collect Payment")
                                }
                            }
                        }
                    }
                }
            }
        }

        val inv = selectedInvoice
        if (inv != null) {
            RecordPaymentDialog(
                dueAmountPaise = inv.dueAmountPaise,
                currencySymbol = cur,
                onDismiss = { selectedInvoice = null },
                onSubmit = { amountPaise, method, ref, notes ->
                    selectedInvoice = null
                    viewModel.recordPayment(inv.id, amountPaise, method, ref, notes) { res ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                res.fold(
                                    onSuccess = { "Payment recorded" },
                                    onFailure = { it.message ?: "Failed" }
                                )
                            )
                        }
                    }
                }
            )
        }
    }
}

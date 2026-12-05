package com.nh.shopbillmanager.ui.customers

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.ui.components.ConfirmDialog
import com.nh.shopbillmanager.ui.components.LoadingStateView
import com.nh.shopbillmanager.ui.components.ShopCard
import com.nh.shopbillmanager.ui.components.StatusBadge
import com.nh.shopbillmanager.ui.components.paymentStatusColor
import com.nh.shopbillmanager.ui.theme.ErrorRed
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailsScreen(
    customerId: Long,
    viewModel: CustomersViewModel,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpenInvoice: (Long) -> Unit
) {
    val customerStats by viewModel.observeCustomerWithStats(customerId).collectAsStateWithLifecycle(initialValue = null)
    val invoices by viewModel.observeCustomerInvoices(customerId).collectAsStateWithLifecycle(initialValue = emptyList())
    val listState by viewModel.uiState.collectAsStateWithLifecycle()
    val cur = listState.currencySymbol
    var showDeleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(customerStats?.name ?: "Customer Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { onEdit(customerId) }) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Customer")
                    }
                    IconButton(onClick = { showDeleteDialog = true }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete Customer")
                    }
                }
            )
        }
    ) { innerPadding ->
        val c = customerStats
        if (c == null) {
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
                        Text(c.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text("Mobile: ${c.mobile}")
                        if (c.address.isNotBlank()) Text("Address: ${c.address}")
                        if (c.email.isNotBlank()) Text("Email: ${c.email}")
                        Text("Added: ${DateUtils.formatDate(c.createdAt)}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ShopCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Total Purchase", style = MaterialTheme.typography.bodySmall)
                            Text(
                                MoneyUtils.formatPaise(c.totalPurchasePaise, cur),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    ShopCard(modifier = Modifier.weight(1f)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Outstanding Due", style = MaterialTheme.typography.bodySmall)
                            Text(
                                MoneyUtils.formatPaise(c.totalDuePaise, cur),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (c.totalDuePaise > 0L) ErrorRed else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                Text("Purchase History (${invoices.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            items(invoices, key = { it.id }) { inv ->
                ShopCard(onClick = { onOpenInvoice(inv.id) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(inv.invoiceNumber, fontWeight = FontWeight.Bold)
                            Text(DateUtils.formatDate(inv.invoiceDate), style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            Text(MoneyUtils.formatPaise(inv.grandTotalPaise, cur), fontWeight = FontWeight.Bold)
                            StatusBadge(inv.paymentStatus, paymentStatusColor(inv.paymentStatus))
                        }
                    }
                }
            }
        }

        if (showDeleteDialog) {
            ConfirmDialog(
                title = "Delete Customer?",
                message = "Delete ${c.name}? Existing invoices will keep their customer snapshot.",
                confirmText = "Delete",
                isDestructive = true,
                onConfirm = {
                    showDeleteDialog = false
                    viewModel.deleteCustomer(
                        CustomerEntity(
                            id = c.id,
                            name = c.name,
                            mobile = c.mobile,
                            address = c.address,
                            email = c.email,
                            createdAt = c.createdAt,
                            updatedAt = c.updatedAt
                        )
                    ) { res ->
                        if (res.isSuccess) onBack()
                    }
                },
                onDismiss = { showDeleteDialog = false }
            )
        }
    }
}

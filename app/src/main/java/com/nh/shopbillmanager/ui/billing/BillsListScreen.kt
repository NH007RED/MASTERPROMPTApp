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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.ui.components.EmptyStateView
import com.nh.shopbillmanager.ui.components.SearchBarField
import com.nh.shopbillmanager.ui.components.ShopCard
import com.nh.shopbillmanager.ui.components.StatusBadge
import com.nh.shopbillmanager.ui.components.invoiceStatusColor
import com.nh.shopbillmanager.ui.components.paymentStatusColor
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillsListScreen(
    viewModel: BillingViewModel,
    onCreateBill: () -> Unit,
    onOpenBill: (Long) -> Unit
) {
    val state by viewModel.billsUiState.collectAsStateWithLifecycle()
    val filters = listOf("ALL", "FINALIZED", "DRAFT", "CANCELLED")

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("All Bills (${state.totalCount})") })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateBill) {
                Icon(Icons.Default.Add, contentDescription = "Create Bill")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            SearchBarField(
                query = state.searchQuery,
                onQueryChange = viewModel::setSearchQuery,
                placeholder = "Search invoice # or customer..."
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(filters) { f ->
                    FilterChip(
                        selected = state.statusFilter == f,
                        onClick = { viewModel.setStatusFilter(f) },
                        label = { Text(f) }
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            if (state.bills.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Default.ReceiptLong,
                    title = "No Bills Found",
                    message = "Tap + to create a new customer invoice."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 84.dp)
                ) {
                    items(state.bills, key = { it.id }) { inv ->
                        ShopCard(onClick = { onOpenBill(inv.id) }) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = inv.invoiceNumber,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = MoneyUtils.formatPaise(inv.grandTotalPaise, state.currencySymbol),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = inv.customerNameSnapshot,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = DateUtils.formatDateTime(inv.invoiceDate),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        StatusBadge(inv.status, invoiceStatusColor(inv.status))
                                        if (inv.status == "FINALIZED") {
                                            StatusBadge(inv.paymentStatus, paymentStatusColor(inv.paymentStatus))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (state.bills.size < state.totalCount) {
                        item {
                            OutlinedButton(
                                onClick = viewModel::loadMoreBills,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Load More (${state.totalCount - state.bills.size} remaining)")
                            }
                        }
                    }
                }
            }
        }
    }
}

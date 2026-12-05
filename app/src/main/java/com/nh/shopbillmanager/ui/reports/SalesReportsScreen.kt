package com.nh.shopbillmanager.ui.reports

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nh.shopbillmanager.domain.model.ReportPeriod
import com.nh.shopbillmanager.pdf.InvoicePdfGenerator
import com.nh.shopbillmanager.ui.components.ChartBarPoint
import com.nh.shopbillmanager.ui.components.SalesBarChart
import com.nh.shopbillmanager.ui.components.ShopCard
import com.nh.shopbillmanager.ui.theme.ErrorRed
import com.nh.shopbillmanager.ui.theme.PrimaryBlue
import com.nh.shopbillmanager.ui.theme.SuccessGreen
import com.nh.shopbillmanager.utils.DateUtils
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SalesReportsScreen(
    viewModel: ReportsViewModel,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cur = state.settings.currencySymbol.ifBlank { "₹" }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showDatePicker by remember { mutableStateOf(false) }
    var pendingExportFile by remember { mutableStateOf<File?>(null) }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        val file = pendingExportFile
        if (uri != null && file != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    InvoicePdfGenerator.savePdfToUri(context, file, uri)
                }
                snackbarHostState.showSnackbar(
                    res.fold(
                        onSuccess = { "Report PDF exported" },
                        onFailure = { it.message ?: "Export failed" }
                    )
                )
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sales Reports") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = {
                        scope.launch {
                            val title = "${state.period.label} (${DateUtils.formatDate(state.startMillis)} - ${DateUtils.formatDate(state.endMillis)})"
                            val file = withContext(Dispatchers.IO) {
                                InvoicePdfGenerator.generateSalesReportPdf(
                                    context = context,
                                    periodTitle = title,
                                    summary = state.summary,
                                    paymentsTotalPaise = state.paymentsTotalPaise,
                                    topProducts = state.topProducts,
                                    settings = state.settings
                                )
                            }
                            pendingExportFile = file
                            savePdfLauncher.launch("Sales_Report_${state.period.name}.pdf")
                        }
                    }) {
                        Icon(Icons.Default.PictureAsPdf, contentDescription = "Export PDF")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportPeriod.entries) { p ->
                        FilterChip(
                            selected = state.period == p,
                            onClick = {
                                if (p == ReportPeriod.CUSTOM) showDatePicker = true
                                else viewModel.selectPeriod(p)
                            },
                            label = { Text(p.label) }
                        )
                    }
                }
            }

            item {
                Text(
                    "${DateUtils.formatDate(state.startMillis)} – ${DateUtils.formatDate(state.endMillis)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            item {
                val s = state.summary
                val grossProfit = s.totalSalesPaise - s.totalCostPaise - s.totalTaxPaise
                ShopCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReportMetricRow("Total Bills", s.billCount.toString())
                        ReportMetricRow("Total Sales", MoneyUtils.formatPaise(s.totalSalesPaise, cur), PrimaryBlue)
                        ReportMetricRow("Payments Received", MoneyUtils.formatPaise(state.paymentsTotalPaise, cur), SuccessGreen)
                        ReportMetricRow("Outstanding Due", MoneyUtils.formatPaise(s.totalDuePaise, cur), ErrorRed)
                        ReportMetricRow("Total Discounts", MoneyUtils.formatPaise(s.totalDiscountsPaise, cur))
                        ReportMetricRow("Total Tax", MoneyUtils.formatPaise(s.totalTaxPaise, cur))
                        ReportMetricRow("Est. Gross Profit", MoneyUtils.formatPaise(grossProfit, cur), SuccessGreen)
                    }
                }
            }

            item {
                ShopCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Sales Trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        SalesBarChart(
                            points = state.dailySales.takeLast(10).map {
                                ChartBarPoint(DateUtils.formatShortDate(it.dayEpochMillis), it.salesPaise)
                            }
                        )
                    }
                }
            }

            item {
                Text("Best-Selling Products", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            if (state.topProducts.isEmpty()) {
                item {
                    Text(
                        "No finalized sales in this period.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(state.topProducts) { prod ->
                    ShopCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(prod.productName, fontWeight = FontWeight.Bold)
                                Text(
                                    "Sold: ${MoneyUtils.formatQty(prod.totalQuantityMillis)} ${prod.unit}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            Text(
                                MoneyUtils.formatPaise(prod.totalRevenuePaise, cur),
                                fontWeight = FontWeight.Bold,
                                color = PrimaryBlue
                            )
                        }
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDateRangePickerState()
        AlertDialog(
            onDismissRequest = { showDatePicker = false },
            title = { Text("Select Date Range") },
            text = {
                DateRangePicker(state = pickerState, modifier = Modifier.height(360.dp))
            },
            confirmButton = {
                TextButton(onClick = {
                    val startMs = pickerState.selectedStartDateMillis
                    val endMs = pickerState.selectedEndDateMillis
                    if (startMs != null && endMs != null) {
                        val zone = ZoneId.systemDefault()
                        val startD = Instant.ofEpochMilli(startMs).atZone(zone).toLocalDate()
                        val endD = Instant.ofEpochMilli(endMs).atZone(zone).toLocalDate()
                        viewModel.setCustomRange(startD, endD)
                    }
                    showDatePicker = false
                }) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReportMetricRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Bold, color = valueColor)
    }
}

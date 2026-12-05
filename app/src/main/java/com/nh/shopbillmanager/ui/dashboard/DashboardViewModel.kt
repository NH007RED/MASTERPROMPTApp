package com.nh.shopbillmanager.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.data.dao.DailySalesRow
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.utils.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DashboardUiState(
    val todaySalesPaise: Long = 0L,
    val monthlySalesPaise: Long = 0L,
    val totalBills: Int = 0,
    val totalCustomers: Int = 0,
    val totalProducts: Int = 0,
    val totalPaidPaise: Long = 0L,
    val totalDuePaise: Long = 0L,
    val estimatedProfitPaise: Long = 0L,
    val lowStockProducts: List<ProductEntity> = emptyList(),
    val recentInvoices: List<InvoiceEntity> = emptyList(),
    val recentCustomers: List<CustomerEntity> = emptyList(),
    val dailySales7Days: List<DailySalesRow> = emptyList(),
    val settings: ShopSettingsEntity = ShopSettingsEntity(),
    val isLoading: Boolean = true
)

class DashboardViewModel(container: AppContainer) : ViewModel() {
    private val todayStart = DateUtils.startOfTodayMillis()
    private val todayEnd = DateUtils.endOfTodayMillis()
    private val monthStart = DateUtils.startOfMonthMillis()
    private val weekChartStart = DateUtils.daysAgoStartMillis(6)

    private val coreFlows = combine(
        container.reportRepository.observeSalesSummaryInRange(todayStart, todayEnd),
        container.reportRepository.observeSalesSummaryInRange(monthStart, todayEnd),
        container.reportRepository.observeOverallSalesSummary(),
        container.customerRepository.observeCount(),
        container.productRepository.observeProductCount()
    ) { todaySummary, monthSummary, overallSummary, customerCount, productCount ->
        CoreDashboardTuple(todaySummary, monthSummary, overallSummary, customerCount, productCount)
    }

    private val listFlows = combine(
        container.productRepository.observeLowStockProducts(),
        container.invoiceRepository.observeRecent(5),
        container.customerRepository.observeRecent(5),
        container.reportRepository.observeDailySalesInRange(weekChartStart, todayEnd),
        container.settingsRepository.observeSettings()
    ) { lowStock, recentInv, recentCust, dailySales, settings ->
        ListDashboardTuple(lowStock, recentInv, recentCust, dailySales, settings)
    }

    val uiState: StateFlow<DashboardUiState> = combine(coreFlows, listFlows) { core, lists ->
        val profit = core.overallSummary.totalSalesPaise -
            core.overallSummary.totalCostPaise -
            core.overallSummary.totalTaxPaise
        DashboardUiState(
            todaySalesPaise = core.todaySummary.totalSalesPaise,
            monthlySalesPaise = core.monthSummary.totalSalesPaise,
            totalBills = core.overallSummary.billCount,
            totalCustomers = core.customerCount,
            totalProducts = core.productCount,
            totalPaidPaise = core.overallSummary.totalPaidPaise,
            totalDuePaise = core.overallSummary.totalDuePaise,
            estimatedProfitPaise = profit,
            lowStockProducts = lists.lowStock,
            recentInvoices = lists.recentInv,
            recentCustomers = lists.recentCust,
            dailySales7Days = lists.dailySales,
            settings = lists.settings,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DashboardUiState()
    )

    private data class CoreDashboardTuple(
        val todaySummary: com.nh.shopbillmanager.data.dao.SalesSummaryRow,
        val monthSummary: com.nh.shopbillmanager.data.dao.SalesSummaryRow,
        val overallSummary: com.nh.shopbillmanager.data.dao.SalesSummaryRow,
        val customerCount: Int,
        val productCount: Int
    )

    private data class ListDashboardTuple(
        val lowStock: List<ProductEntity>,
        val recentInv: List<InvoiceEntity>,
        val recentCust: List<CustomerEntity>,
        val dailySales: List<DailySalesRow>,
        val settings: ShopSettingsEntity
    )

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = DashboardViewModel(container) as T
    }
}

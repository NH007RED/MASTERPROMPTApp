package com.nh.shopbillmanager.ui.reports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.data.dao.DailySalesRow
import com.nh.shopbillmanager.data.dao.SalesSummaryRow
import com.nh.shopbillmanager.data.dao.TopSellingProductRow
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.domain.model.ReportPeriod
import com.nh.shopbillmanager.utils.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

data class ReportsUiState(
    val period: ReportPeriod = ReportPeriod.MONTHLY,
    val startMillis: Long = DateUtils.startOfMonthMillis(),
    val endMillis: Long = DateUtils.endOfTodayMillis(),
    val summary: SalesSummaryRow = SalesSummaryRow(0L, 0L, 0L, 0L, 0L, 0L, 0),
    val paymentsTotalPaise: Long = 0L,
    val dailySales: List<DailySalesRow> = emptyList(),
    val topProducts: List<TopSellingProductRow> = emptyList(),
    val settings: ShopSettingsEntity = ShopSettingsEntity()
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModel(private val container: AppContainer) : ViewModel() {
    private val selectedPeriod = MutableStateFlow(ReportPeriod.MONTHLY)
    private val customRange = MutableStateFlow(
        DateUtils.startOfMonthMillis() to DateUtils.endOfTodayMillis()
    )

    private val rangeFlow = combine(selectedPeriod, customRange) { period, custom ->
        val end = DateUtils.endOfTodayMillis()
        when (period) {
            ReportPeriod.DAILY -> DateUtils.startOfTodayMillis() to end
            ReportPeriod.WEEKLY -> DateUtils.startOfWeekMillis() to end
            ReportPeriod.MONTHLY -> DateUtils.startOfMonthMillis() to end
            ReportPeriod.YEARLY -> DateUtils.startOfYearMillis() to end
            ReportPeriod.CUSTOM -> custom
        }
    }

    val uiState: StateFlow<ReportsUiState> = rangeFlow.flatMapLatest { (start, end) ->
        combine(
            selectedPeriod,
            container.reportRepository.observeSalesSummaryInRange(start, end),
            container.reportRepository.observePaymentsTotalInRange(start, end),
            container.reportRepository.observeDailySalesInRange(start, end),
            container.reportRepository.observeTopSellingProducts(start, end),
            container.settingsRepository.observeSettings()
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            ReportsUiState(
                period = values[0] as ReportPeriod,
                startMillis = start,
                endMillis = end,
                summary = values[1] as SalesSummaryRow,
                paymentsTotalPaise = values[2] as Long,
                dailySales = values[3] as List<DailySalesRow>,
                topProducts = values[4] as List<TopSellingProductRow>,
                settings = values[5] as ShopSettingsEntity
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReportsUiState())

    fun selectPeriod(period: ReportPeriod) {
        selectedPeriod.value = period
    }

    fun setCustomRange(startDate: LocalDate, endDate: LocalDate) {
        val s = DateUtils.dateToStartMillis(minOf(startDate, endDate))
        val e = DateUtils.dateToEndMillis(maxOf(startDate, endDate))
        customRange.value = s to e
        selectedPeriod.value = ReportPeriod.CUSTOM
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ReportsViewModel(container) as T
    }
}

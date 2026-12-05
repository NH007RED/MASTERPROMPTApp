package com.nh.shopbillmanager.ui.payments

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.data.dao.PaymentHistoryRow
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.domain.model.InvoiceStatus
import com.nh.shopbillmanager.domain.model.PaymentMethod
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PaymentsManagementUiState(
    val dueInvoices: List<InvoiceEntity> = emptyList(),
    val totalDuePaise: Long = 0L,
    val currencySymbol: String = "₹"
)

data class PaymentHistoryUiState(
    val payments: List<PaymentHistoryRow> = emptyList(),
    val methodFilter: String = "ALL",
    val currencySymbol: String = "₹"
)

class PaymentsViewModel(private val container: AppContainer) : ViewModel() {
    private val methodFilter = MutableStateFlow("ALL")

    val managementUiState: StateFlow<PaymentsManagementUiState> = combine(
        container.invoiceRepository.observeAll(),
        container.settingsRepository.observeSettings()
    ) { invoices, settings ->
        val dueList = invoices.filter {
            it.status == InvoiceStatus.FINALIZED.value && it.dueAmountPaise > 0L
        }
        PaymentsManagementUiState(
            dueInvoices = dueList,
            totalDuePaise = dueList.sumOf { it.dueAmountPaise },
            currencySymbol = settings.currencySymbol.ifBlank { "₹" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaymentsManagementUiState())

    val historyUiState: StateFlow<PaymentHistoryUiState> = combine(
        container.paymentRepository.observeAllHistory(),
        methodFilter,
        container.settingsRepository.observeSettings()
    ) { history, filter, settings ->
        val filtered = if (filter == "ALL") history else history.filter { it.method == filter }
        PaymentHistoryUiState(
            payments = filtered,
            methodFilter = filter,
            currencySymbol = settings.currencySymbol.ifBlank { "₹" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), PaymentHistoryUiState())

    fun setMethodFilter(method: String) {
        methodFilter.value = method
    }

    fun recordPayment(
        invoiceId: Long,
        amountPaise: Long,
        method: PaymentMethod,
        reference: String,
        notes: String,
        onResult: (Result<Unit>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(container.invoiceRepository.recordPayment(invoiceId, amountPaise, method, reference, notes))
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PaymentsViewModel(container) as T
    }
}

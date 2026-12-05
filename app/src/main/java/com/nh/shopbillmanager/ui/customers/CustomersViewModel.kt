package com.nh.shopbillmanager.ui.customers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.data.dao.CustomerWithStats
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CustomerListUiState(
    val customers: List<CustomerWithStats> = emptyList(),
    val searchQuery: String = "",
    val visibleLimit: Int = 30,
    val totalCount: Int = 0,
    val currencySymbol: String = "₹"
)

class CustomersViewModel(private val container: AppContainer) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val visibleLimit = MutableStateFlow(30)

    val uiState: StateFlow<CustomerListUiState> = combine(
        container.customerRepository.observeAllWithStats(),
        searchQuery,
        visibleLimit,
        container.settingsRepository.observeSettings()
    ) { all, query, limit, settings ->
        val q = query.trim().lowercase()
        val filtered = if (q.isEmpty()) all else {
            all.filter {
                it.name.lowercase().contains(q) ||
                    it.mobile.lowercase().contains(q) ||
                    it.address.lowercase().contains(q)
            }
        }
        CustomerListUiState(
            customers = filtered.take(limit),
            searchQuery = query,
            visibleLimit = limit,
            totalCount = filtered.size,
            currencySymbol = settings.currencySymbol.ifBlank { "₹" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CustomerListUiState())

    fun setSearchQuery(q: String) {
        searchQuery.value = q
    }

    fun loadMore() {
        visibleLimit.value += 30
    }

    fun observeCustomerWithStats(id: Long): Flow<CustomerWithStats?> =
        container.customerRepository.observeCustomerWithStats(id)

    fun observeCustomerInvoices(customerId: Long): Flow<List<InvoiceEntity>> =
        container.invoiceRepository.observeByCustomer(customerId)

    suspend fun getCustomerById(id: Long): CustomerEntity? =
        container.customerRepository.getById(id)

    fun saveCustomer(
        id: Long,
        name: String,
        mobile: String,
        address: String,
        email: String,
        onResult: (Result<Long>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(container.customerRepository.saveCustomer(id, name, mobile, address, email))
        }
    }

    fun deleteCustomer(customer: CustomerEntity, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(container.customerRepository.deleteCustomer(customer))
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CustomersViewModel(container) as T
    }
}

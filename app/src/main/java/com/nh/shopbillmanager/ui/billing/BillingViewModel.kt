package com.nh.shopbillmanager.ui.billing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.data.dao.InvoiceWithDetails
import com.nh.shopbillmanager.data.entity.CustomerEntity
import com.nh.shopbillmanager.data.entity.InvoiceEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.ShopSettingsEntity
import com.nh.shopbillmanager.domain.model.DraftLineItem
import com.nh.shopbillmanager.domain.model.InvoiceCalculationResult
import com.nh.shopbillmanager.domain.model.PaymentMethod
import com.nh.shopbillmanager.domain.usecase.InvoiceCalculator
import com.nh.shopbillmanager.utils.MoneyUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class BillsListUiState(
    val bills: List<InvoiceEntity> = emptyList(),
    val searchQuery: String = "",
    val statusFilter: String = "ALL",
    val visibleLimit: Int = 30,
    val totalCount: Int = 0,
    val currencySymbol: String = "₹"
)

data class BillEditorUiState(
    val editingInvoiceId: Long? = null,
    val invoiceNumber: String = "",
    val selectedCustomer: CustomerEntity? = null,
    val walkInName: String = "",
    val walkInMobile: String = "",
    val items: List<DraftLineItem> = emptyList(),
    val overallDiscountText: String = "",
    val taxEnabled: Boolean = false,
    val taxRatePercentText: String = "18",
    val amountReceivedText: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val paymentReference: String = "",
    val notes: String = "",
    val calculation: InvoiceCalculationResult = InvoiceCalculator.calculate(emptyList(), 0L, false, 0, 0L),
    val settings: ShopSettingsEntity = ShopSettingsEntity(),
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class BillingViewModel(private val container: AppContainer) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val statusFilter = MutableStateFlow("ALL")
    private val visibleLimit = MutableStateFlow(30)

    val billsUiState: StateFlow<BillsListUiState> = combine(
        container.invoiceRepository.observeAll(),
        searchQuery,
        statusFilter,
        visibleLimit,
        container.settingsRepository.observeSettings()
    ) { allBills, query, filter, limit, settings ->
        val filtered = allBills.filter { inv ->
            val matchesFilter = filter == "ALL" || inv.status == filter
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                inv.invoiceNumber.lowercase().contains(q) ||
                inv.customerNameSnapshot.lowercase().contains(q) ||
                inv.customerMobileSnapshot.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
        BillsListUiState(
            bills = filtered.take(limit),
            searchQuery = query,
            statusFilter = filter,
            visibleLimit = limit,
            totalCount = filtered.size,
            currencySymbol = settings.currencySymbol.ifBlank { "₹" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BillsListUiState())

    val allCustomers: StateFlow<List<CustomerEntity>> =
        container.customerRepository.observeAllWithStats()
            .map { list ->
                list.map {
                    CustomerEntity(
                        id = it.id,
                        name = it.name,
                        mobile = it.mobile,
                        address = it.address,
                        email = it.email,
                        createdAt = it.createdAt,
                        updatedAt = it.updatedAt
                    )
                }
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allProducts: StateFlow<List<ProductEntity>> =
        container.productRepository.observeAllProducts()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settingsFlow: StateFlow<ShopSettingsEntity> =
        container.settingsRepository.observeSettings()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ShopSettingsEntity())

    private val _editorState = MutableStateFlow(BillEditorUiState())
    val editorState: StateFlow<BillEditorUiState> = _editorState

    fun setSearchQuery(q: String) {
        searchQuery.value = q
    }

    fun setStatusFilter(filter: String) {
        statusFilter.value = filter
    }

    fun loadMoreBills() {
        visibleLimit.value += 30
    }

    fun observeInvoiceDetails(invoiceId: Long): Flow<InvoiceWithDetails?> =
        container.invoiceRepository.observeWithDetails(invoiceId)

    fun initNewBill() {
        viewModelScope.launch {
            val settings = container.settingsRepository.getSettings()
            val nextNum = container.invoiceRepository.generateNextInvoiceNumber()
            val taxPct = MoneyUtils.fromPaise(settings.defaultTaxRateBps.toLong()).stripTrailingZeros().toPlainString()
            _editorState.value = recalculate(
                BillEditorUiState(
                    invoiceNumber = nextNum,
                    taxEnabled = settings.defaultTaxEnabled,
                    taxRatePercentText = taxPct,
                    settings = settings
                )
            )
        }
    }

    fun initEditDraft(invoiceId: Long) {
        viewModelScope.launch {
            val details = container.invoiceRepository.getWithDetails(invoiceId) ?: return@launch
            val settings = container.settingsRepository.getSettings()
            val inv = details.invoice
            val customer = inv.customerId?.let { container.customerRepository.getById(it) }
            val productsMap = allProducts.value.associateBy { it.id }

            val draftItems = details.items.map { item ->
                val prod = item.productId?.let { productsMap[it] ?: container.productRepository.getProductById(it) }
                DraftLineItem(
                    productId = item.productId ?: 0L,
                    productName = item.productNameSnapshot,
                    sku = item.skuSnapshot,
                    unit = item.unitSnapshot,
                    purchasePricePaise = item.purchasePricePaiseSnapshot,
                    unitPricePaise = item.unitPricePaise,
                    quantityMillis = item.quantityMillis,
                    discountPaise = item.discountPaise,
                    availableStockMillis = prod?.stockQtyMillis ?: 0L
                )
            }

            _editorState.value = recalculate(
                BillEditorUiState(
                    editingInvoiceId = inv.id,
                    invoiceNumber = inv.invoiceNumber,
                    selectedCustomer = customer,
                    walkInName = if (customer == null) inv.customerNameSnapshot else "",
                    walkInMobile = if (customer == null) inv.customerMobileSnapshot else "",
                    items = draftItems,
                    overallDiscountText = if (inv.overallDiscountPaise > 0L) MoneyUtils.formatPaisePlain(inv.overallDiscountPaise) else "",
                    taxEnabled = inv.taxEnabled,
                    taxRatePercentText = MoneyUtils.fromPaise(inv.taxRateBps.toLong()).stripTrailingZeros().toPlainString(),
                    amountReceivedText = if (inv.paidAmountPaise > 0L) MoneyUtils.formatPaisePlain(inv.paidAmountPaise) else "",
                    notes = inv.notes,
                    settings = settings
                )
            )
        }
    }

    fun selectCustomer(customer: CustomerEntity?) {
        _editorState.value = _editorState.value.copy(
            selectedCustomer = customer,
            walkInName = if (customer != null) "" else _editorState.value.walkInName,
            walkInMobile = if (customer != null) "" else _editorState.value.walkInMobile,
            errorMessage = null
        )
    }

    fun updateWalkIn(name: String, mobile: String) {
        _editorState.value = _editorState.value.copy(
            selectedCustomer = null,
            walkInName = name,
            walkInMobile = mobile
        )
    }

    fun quickAddCustomerDuringBilling(
        name: String,
        mobile: String,
        address: String,
        onResult: (Result<Long>) -> Unit
    ) {
        viewModelScope.launch {
            val res = container.customerRepository.saveCustomer(0L, name, mobile, address, "")
            res.onSuccess { newId ->
                val created = container.customerRepository.getById(newId)
                if (created != null) {
                    selectCustomer(created)
                }
            }
            onResult(res)
        }
    }

    fun addProductToBill(product: ProductEntity) {
        val current = _editorState.value.items.toMutableList()
        val idx = current.indexOfFirst { it.productId == product.id }
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = existing.copy(quantityMillis = existing.quantityMillis + 1000L)
        } else {
            current.add(
                DraftLineItem(
                    productId = product.id,
                    productName = product.name,
                    sku = product.sku,
                    unit = product.unit,
                    purchasePricePaise = product.purchasePricePaise,
                    unitPricePaise = product.sellingPricePaise,
                    quantityMillis = 1000L,
                    discountPaise = 0L,
                    availableStockMillis = product.stockQtyMillis
                )
            )
        }
        _editorState.value = recalculate(_editorState.value.copy(items = current, errorMessage = null))
    }

    fun updateLineItem(index: Int, quantityMillis: Long, unitPricePaise: Long, discountPaise: Long) {
        val current = _editorState.value.items.toMutableList()
        if (index !in current.indices) return
        current[index] = current[index].copy(
            quantityMillis = quantityMillis,
            unitPricePaise = unitPricePaise,
            discountPaise = discountPaise
        )
        _editorState.value = recalculate(_editorState.value.copy(items = current, errorMessage = null))
    }

    fun removeLineItem(index: Int) {
        val current = _editorState.value.items.toMutableList()
        if (index !in current.indices) return
        current.removeAt(index)
        _editorState.value = recalculate(_editorState.value.copy(items = current, errorMessage = null))
    }

    fun updateOverallDiscount(text: String) {
        _editorState.value = recalculate(_editorState.value.copy(overallDiscountText = text, errorMessage = null))
    }

    fun updateTax(enabled: Boolean, rateText: String) {
        _editorState.value = recalculate(
            _editorState.value.copy(taxEnabled = enabled, taxRatePercentText = rateText, errorMessage = null)
        )
    }

    fun updatePaymentInput(amountText: String, method: PaymentMethod, reference: String) {
        _editorState.value = recalculate(
            _editorState.value.copy(
                amountReceivedText = amountText,
                paymentMethod = method,
                paymentReference = reference,
                errorMessage = null
            )
        )
    }

    fun updateNotes(notes: String) {
        _editorState.value = _editorState.value.copy(notes = notes)
    }

    fun fillFullPayment() {
        val total = _editorState.value.calculation.grandTotalPaise
        _editorState.value = recalculate(
            _editorState.value.copy(
                amountReceivedText = MoneyUtils.formatPaisePlain(total),
                errorMessage = null
            )
        )
    }

    private fun recalculate(state: BillEditorUiState): BillEditorUiState {
        val overallDisc = MoneyUtils.parseAmountToPaise(state.overallDiscountText) ?: -1L
        val taxRateBps = (MoneyUtils.parseAmountToPaise(state.taxRatePercentText) ?: -1L).toInt()
        val amountRec = MoneyUtils.parseAmountToPaise(state.amountReceivedText) ?: -1L
        val calc = InvoiceCalculator.calculate(
            items = state.items,
            overallDiscountPaise = overallDisc,
            taxEnabled = state.taxEnabled,
            taxRateBps = taxRateBps,
            amountReceivedPaise = amountRec
        )
        return state.copy(calculation = calc)
    }

    fun saveBill(finalize: Boolean, onSuccess: (Long) -> Unit) {
        val s = _editorState.value
        val overallDisc = MoneyUtils.parseAmountToPaise(s.overallDiscountText)
        val taxRateBps = MoneyUtils.parseAmountToPaise(s.taxRatePercentText)?.toInt()
        val amountRec = MoneyUtils.parseAmountToPaise(s.amountReceivedText)

        if (overallDisc == null || taxRateBps == null || amountRec == null) {
            _editorState.value = s.copy(errorMessage = "Enter valid non-negative numbers")
            return
        }

        viewModelScope.launch {
            _editorState.value = s.copy(isSaving = true, errorMessage = null)
            val res = container.invoiceRepository.saveInvoice(
                existingInvoiceId = s.editingInvoiceId,
                invoiceNumber = s.invoiceNumber,
                customer = s.selectedCustomer,
                walkInName = s.walkInName,
                walkInMobile = s.walkInMobile,
                items = s.items,
                overallDiscountPaise = overallDisc,
                taxEnabled = s.taxEnabled,
                taxRateBps = taxRateBps,
                amountReceivedPaise = amountRec,
                paymentMethod = s.paymentMethod,
                paymentReference = s.paymentReference,
                notes = s.notes,
                finalize = finalize
            )
            res.onSuccess { id ->
                _editorState.value = _editorState.value.copy(isSaving = false)
                onSuccess(id)
            }.onFailure { err ->
                _editorState.value = _editorState.value.copy(
                    isSaving = false,
                    errorMessage = err.message ?: "Failed to save invoice"
                )
            }
        }
    }

    fun cancelInvoice(invoiceId: Long, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(container.invoiceRepository.cancelInvoice(invoiceId))
        }
    }

    fun deleteDraft(invoiceId: Long, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(container.invoiceRepository.deleteDraftInvoice(invoiceId))
        }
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
        override fun <T : ViewModel> create(modelClass: Class<T>): T = BillingViewModel(container) as T
    }
}

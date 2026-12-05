package com.nh.shopbillmanager.ui.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.nh.shopbillmanager.AppContainer
import com.nh.shopbillmanager.data.entity.CategoryEntity
import com.nh.shopbillmanager.data.entity.ProductEntity
import com.nh.shopbillmanager.data.entity.StockMovementEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ProductListUiState(
    val products: List<ProductEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val searchQuery: String = "",
    val selectedCategory: String = "ALL",
    val lowStockOnly: Boolean = false,
    val currencySymbol: String = "₹"
)

class ProductsViewModel(private val container: AppContainer) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val selectedCategory = MutableStateFlow("ALL")
    private val lowStockOnly = MutableStateFlow(false)

    val uiState: StateFlow<ProductListUiState> = combine(
        container.productRepository.observeAllProducts(),
        container.productRepository.observeAllCategories(),
        searchQuery,
        selectedCategory,
        lowStockOnly,
        container.settingsRepository.observeSettings()
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val products = values[0] as List<ProductEntity>
        @Suppress("UNCHECKED_CAST")
        val categories = values[1] as List<CategoryEntity>
        val query = values[2] as String
        val cat = values[3] as String
        val lowOnly = values[4] as Boolean
        val settings = values[5] as com.nh.shopbillmanager.data.entity.ShopSettingsEntity

        val q = query.trim().lowercase()
        val filtered = products.filter { p ->
            val matchQ = q.isEmpty() || p.name.lowercase().contains(q) || p.sku.lowercase().contains(q)
            val matchCat = cat == "ALL" || p.categoryName == cat
            val matchLow = !lowOnly || p.stockQtyMillis <= p.lowStockThresholdMillis
            matchQ && matchCat && matchLow
        }

        ProductListUiState(
            products = filtered,
            categories = categories,
            searchQuery = query,
            selectedCategory = cat,
            lowStockOnly = lowOnly,
            currencySymbol = settings.currencySymbol.ifBlank { "₹" }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ProductListUiState())

    val categoriesFlow: StateFlow<List<CategoryEntity>> =
        container.productRepository.observeAllCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setSearchQuery(q: String) { searchQuery.value = q }
    fun setCategoryFilter(cat: String) { selectedCategory.value = cat }
    fun toggleLowStockOnly() { lowStockOnly.value = !lowStockOnly.value }

    fun observeProduct(id: Long): Flow<ProductEntity?> =
        container.productRepository.observeProductById(id)

    fun observeMovements(productId: Long): Flow<List<StockMovementEntity>> =
        container.productRepository.observeStockMovements(productId)

    suspend fun getProductById(id: Long): ProductEntity? =
        container.productRepository.getProductById(id)

    fun saveProduct(
        id: Long,
        name: String,
        sku: String,
        categoryId: Long?,
        categoryName: String,
        purchasePricePaise: Long,
        sellingPricePaise: Long,
        stockQtyMillis: Long,
        lowStockThresholdMillis: Long,
        unit: String,
        onResult: (Result<Long>) -> Unit
    ) {
        viewModelScope.launch {
            onResult(
                container.productRepository.saveProduct(
                    id = id,
                    name = name,
                    sku = sku,
                    categoryId = categoryId,
                    categoryName = categoryName,
                    purchasePricePaise = purchasePricePaise,
                    sellingPricePaise = sellingPricePaise,
                    stockQtyMillis = stockQtyMillis,
                    lowStockThresholdMillis = lowStockThresholdMillis,
                    unit = unit
                )
            )
        }
    }

    fun adjustStock(productId: Long, deltaMillis: Long, notes: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(container.productRepository.adjustStock(productId, deltaMillis, notes))
        }
    }

    fun deleteProduct(product: ProductEntity, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(container.productRepository.deleteProduct(product))
        }
    }

    fun addCategory(name: String, desc: String, onResult: (Result<Long>) -> Unit) {
        viewModelScope.launch {
            onResult(container.productRepository.addCategory(name, desc))
        }
    }

    fun updateCategory(category: CategoryEntity, newName: String, newDesc: String, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(container.productRepository.updateCategory(category, newName, newDesc))
        }
    }

    fun deleteCategory(category: CategoryEntity, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            onResult(container.productRepository.deleteCategory(category))
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ProductsViewModel(container) as T
    }
}

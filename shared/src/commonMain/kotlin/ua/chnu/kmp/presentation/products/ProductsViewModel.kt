package ua.chnu.kmp.presentation.products

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import ua.chnu.kmp.domain.cart.CartRepository
import ua.chnu.kmp.domain.products.GetProductsPageUseCase
import ua.chnu.kmp.domain.products.model.CatalogProduct
import kotlin.math.roundToInt

sealed interface ProductsEvent {
    data class AddedToCart(val productName: String) : ProductsEvent
}

class ProductsViewModel internal constructor(
    private val getProductsPage: GetProductsPageUseCase,
    private val cartRepository: CartRepository,
) : ViewModel() {

    val products: Flow<PagingData<CatalogProduct>> = Pager(
        config = PagingConfig(
            pageSize = PAGE_SIZE,
            initialLoadSize = PAGE_SIZE,
            prefetchDistance = PREFETCH_DISTANCE,
            enablePlaceholders = false,
        ),
        pagingSourceFactory = { ProductsPagingSource(getProductsPage, PAGE_SIZE) },
    ).flow.cachedIn(viewModelScope)

    private val _selected = MutableStateFlow<CatalogProduct?>(null)
    val selected: StateFlow<CatalogProduct?> = _selected.asStateFlow()

    private val _events = Channel<ProductsEvent>(capacity = Channel.BUFFERED)
    val events: Flow<ProductsEvent> = _events.receiveAsFlow()

    fun onAddToCart(product: CatalogProduct) {
        cartRepository.add(title = product.name, priceUah = product.basePrice.roundToInt())
        _events.trySend(ProductsEvent.AddedToCart(product.name))
    }

    fun onSelect(product: CatalogProduct) {
        _selected.value = product
    }

    fun onClearSelection() {
        _selected.value = null
    }

    private companion object {
        const val PAGE_SIZE = 20
        const val PREFETCH_DISTANCE = 5
    }
}

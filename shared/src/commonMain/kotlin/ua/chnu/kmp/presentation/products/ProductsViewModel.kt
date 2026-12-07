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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.chnu.kmp.domain.cart.CartRepository
import ua.chnu.kmp.domain.products.GetProductsPageUseCase
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.saved.ObserveSavedIdsUseCase
import ua.chnu.kmp.domain.saved.ToggleSavedProductUseCase
import kotlin.math.roundToInt

sealed interface ProductsEvent {
    data class AddedToCart(val productName: String) : ProductsEvent
    data class SavedChanged(val productName: String, val saved: Boolean) : ProductsEvent
}

class ProductsViewModel internal constructor(
    private val getProductsPage: GetProductsPageUseCase,
    private val cartRepository: CartRepository,
    observeSavedIds: ObserveSavedIdsUseCase,
    private val toggleSavedProduct: ToggleSavedProductUseCase,
) : ViewModel() {

    /** Id товарів, що вже є в локальній БД — для правильного стану іконки (контурна / заповнена). */
    val savedIds: StateFlow<Set<Long>> = observeSavedIds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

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

    fun onToggleSaved(product: CatalogProduct) {
        viewModelScope.launch {
            val saved = toggleSavedProduct(product)
            _events.trySend(ProductsEvent.SavedChanged(product.name, saved))
        }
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

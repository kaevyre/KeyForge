package ua.chnu.kmp.presentation.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import ua.chnu.kmp.domain.saved.ObserveSavedBrandsUseCase
import ua.chnu.kmp.domain.saved.ObserveSavedProductsUseCase
import ua.chnu.kmp.domain.saved.RemoveSavedProductUseCase
import ua.chnu.kmp.domain.saved.UpdateProductNoteUseCase
import ua.chnu.kmp.domain.saved.model.SavedBrand
import ua.chnu.kmp.domain.saved.model.SavedProduct

data class SavedUiState(
    val isLoading: Boolean = true,
    val products: List<SavedProduct> = emptyList(),
    val brands: List<SavedBrand> = emptyList(),
    val selectedBrand: String? = null,
    val editingNote: SavedProduct? = null,
) {
    val visibleProducts: List<SavedProduct>
        get() = selectedBrand?.let { brand -> products.filter { it.brandName == brand } } ?: products
}

class SavedViewModel internal constructor(
    observeSavedProducts: ObserveSavedProductsUseCase,
    observeSavedBrands: ObserveSavedBrandsUseCase,
    private val removeSavedProduct: RemoveSavedProductUseCase,
    private val updateProductNote: UpdateProductNoteUseCase,
) : ViewModel() {

    private val selectedBrand = MutableStateFlow<String?>(null)
    private val editingNote = MutableStateFlow<SavedProduct?>(null)

    /** Стан екрана будується лише з результатів SQL-запитів до Room (без мережі). */
    val state: StateFlow<SavedUiState> = combine(
        observeSavedProducts(),
        observeSavedBrands(),
        selectedBrand,
        editingNote,
    ) { products, brands, brand, editing ->
        SavedUiState(
            isLoading = false,
            products = products,
            brands = brands,
            selectedBrand = brand?.takeIf { name -> brands.any { it.name == name } },
            editingNote = editing,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedUiState())

    fun onBrandClick(brand: SavedBrand) {
        selectedBrand.value = if (selectedBrand.value == brand.name) null else brand.name
    }

    fun onShowAll() {
        selectedBrand.value = null
    }

    fun onRemove(product: SavedProduct) {
        viewModelScope.launch { removeSavedProduct(product.id) }
    }

    fun onEditNote(product: SavedProduct) {
        editingNote.value = product
    }

    fun onDismissNote() {
        editingNote.value = null
    }

    fun onSaveNote(text: String) {
        val product = editingNote.value ?: return
        editingNote.value = null
        viewModelScope.launch { updateProductNote(product.id, text) }
    }
}

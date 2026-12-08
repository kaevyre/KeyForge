package ua.chnu.kmp.presentation.products

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import ua.chnu.kmp.data.cart.InMemoryCartRepository
import ua.chnu.kmp.domain.products.GetProductsPageUseCase
import ua.chnu.kmp.domain.saved.ObserveSavedIdsUseCase
import ua.chnu.kmp.domain.saved.ToggleSavedProductUseCase
import ua.chnu.kmp.testutil.FakeProductsRepository
import ua.chnu.kmp.testutil.FakeSavedProductsRepository
import ua.chnu.kmp.testutil.MainDispatcherTest
import ua.chnu.kmp.testutil.catalogProduct
import ua.chnu.kmp.testutil.savedProduct

@OptIn(ExperimentalCoroutinesApi::class)
class ProductsViewModelTest : MainDispatcherTest() {

    private val cart = InMemoryCartRepository()
    private val saved = FakeSavedProductsRepository(listOf(savedProduct(id = 5)))

    private fun viewModel() = ProductsViewModel(
        getProductsPage = GetProductsPageUseCase(FakeProductsRepository()),
        cartRepository = cart,
        observeSavedIds = ObserveSavedIdsUseCase(saved),
        toggleSavedProduct = ToggleSavedProductUseCase(saved),
    )

    @Test
    fun addToCart_addsItemWithRoundedPrice_andEmitsEvent() = runTest {
        val vm = viewModel()
        val events = mutableListOf<ProductsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }

        vm.onAddToCart(catalogProduct(id = 1, name = "Keychron Q1", basePrice = 7999.6))

        assertEquals("Keychron Q1", cart.items.value.single().title)
        assertEquals(8000, cart.items.value.single().priceUah)
        assertEquals(listOf<ProductsEvent>(ProductsEvent.AddedToCart("Keychron Q1")), events)
    }

    @Test
    fun savedIds_comeFromLocalDatabase() = runTest {
        val vm = viewModel()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.savedIds.collect() }

        assertEquals(setOf(5L), vm.savedIds.value)
    }

    @Test
    fun toggleSaved_savesThenRemoves_andReportsEachChange() = runTest {
        val vm = viewModel()
        val events = mutableListOf<ProductsEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.savedIds.collect() }
        val product = catalogProduct(id = 7, name = "Razer Viper")

        vm.onToggleSaved(product)
        assertEquals(setOf(5L, 7L), vm.savedIds.value)

        vm.onToggleSaved(product)
        assertEquals(setOf(5L), vm.savedIds.value)

        assertEquals(
            listOf<ProductsEvent>(
                ProductsEvent.SavedChanged("Razer Viper", saved = true),
                ProductsEvent.SavedChanged("Razer Viper", saved = false),
            ),
            events,
        )
    }

    @Test
    fun selectAndClearSelection() {
        val vm = viewModel()
        val product = catalogProduct(id = 3)

        vm.onSelect(product)
        assertEquals(product, vm.selected.value)

        vm.onClearSelection()
        assertNull(vm.selected.value)
    }
}

package ua.chnu.kmp.presentation.cart

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import ua.chnu.kmp.data.cart.InMemoryCartRepository
import ua.chnu.kmp.domain.catalog.model.Product
import ua.chnu.kmp.domain.catalog.model.ProductCategory
import ua.chnu.kmp.testutil.FakeProductRepository
import ua.chnu.kmp.testutil.MainDispatcherTest

@OptIn(ExperimentalCoroutinesApi::class)
class CartViewModelTest : MainDispatcherTest() {

    private val cart = InMemoryCartRepository()
    private val catalog = FakeProductRepository(
        listOf(
            Product(id = 1, name = "Q1", category = ProductCategory.KEYBOARDS, priceUah = 8000, tag = ""),
            Product(id = 2, name = "Viper", category = ProductCategory.MICE, priceUah = 3000, tag = ""),
        )
    )

    private fun viewModel() = CartViewModel(cart, catalog)

    @Test
    fun state_mapsItemsToLinesWithCategory_andCountsTotal() {
        cart.add(title = "Q1", priceUah = 8000, productId = 1)
        cart.add(title = "Custom keyboard", priceUah = 5500)
        val vm = viewModel()

        val lines = vm.state.value.lines
        assertEquals(listOf("Q1", "Custom keyboard"), lines.map { it.item.title })
        assertEquals(ProductCategory.KEYBOARDS, lines[0].category)
        assertNull(lines[1].category)
        assertEquals(13_500, vm.state.value.totalUah)
    }

    @Test
    fun remove_deletesLine() {
        cart.add(title = "Q1", priceUah = 8000, productId = 1)
        cart.add(title = "Viper", priceUah = 3000, productId = 2)
        val vm = viewModel()

        vm.onRemove(vm.state.value.lines.first().item.id)

        assertEquals(listOf("Viper"), vm.state.value.lines.map { it.item.title })
        assertEquals(3000, vm.state.value.totalUah)
    }

    @Test
    fun checkout_clearsCart_andEmitsOrderPlaced() = runTest {
        cart.add(title = "Q1", priceUah = 8000, productId = 1)
        val vm = viewModel()
        val events = mutableListOf<CartEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }

        vm.onCheckout()

        assertTrue(vm.state.value.lines.isEmpty())
        assertEquals(listOf<CartEvent>(CartEvent.OrderPlaced), events)
    }

    @Test
    fun checkout_onEmptyCart_doesNothing() = runTest {
        val vm = viewModel()
        val events = mutableListOf<CartEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }

        vm.onCheckout()

        assertTrue(events.isEmpty())
    }
}

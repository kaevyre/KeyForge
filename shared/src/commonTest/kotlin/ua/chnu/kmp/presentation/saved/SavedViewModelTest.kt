package ua.chnu.kmp.presentation.saved

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import ua.chnu.kmp.domain.saved.ObserveSavedBrandsUseCase
import ua.chnu.kmp.domain.saved.ObserveSavedProductsUseCase
import ua.chnu.kmp.domain.saved.RemoveSavedProductUseCase
import ua.chnu.kmp.domain.saved.UpdateProductNoteUseCase
import ua.chnu.kmp.testutil.FakeSavedProductsRepository
import ua.chnu.kmp.testutil.MainDispatcherTest
import ua.chnu.kmp.testutil.savedProduct

@OptIn(ExperimentalCoroutinesApi::class)
class SavedViewModelTest : MainDispatcherTest() {

    private val repository = FakeSavedProductsRepository(
        listOf(
            savedProduct(id = 1, name = "Q1", brandName = "Keychron"),
            savedProduct(id = 2, name = "K2", brandName = "Keychron"),
            savedProduct(id = 3, name = "Viper", brandName = "Razer"),
        )
    )

    private fun viewModel() = SavedViewModel(
        observeSavedProducts = ObserveSavedProductsUseCase(repository),
        observeSavedBrands = ObserveSavedBrandsUseCase(repository),
        removeSavedProduct = RemoveSavedProductUseCase(repository),
        updateProductNote = UpdateProductNoteUseCase(repository),
    )

    /** state має SharingStarted.WhileSubscribed — потрібен підписник, як у Compose. */
    private fun TestScope.subscribed(vm: SavedViewModel) = vm.also {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect() }
    }

    @Test
    fun initialState_isLoading() {
        assertTrue(viewModel().state.value.isLoading)
    }

    @Test
    fun state_showsProductsAndBrandsFromDatabase() = runTest {
        val vm = subscribed(viewModel())

        with(vm.state.value) {
            assertFalse(isLoading)
            assertEquals(listOf("Q1", "K2", "Viper"), products.map { it.name })
            assertEquals(mapOf("Keychron" to 2, "Razer" to 1), brands.associate { it.name to it.productCount })
            assertEquals(products, visibleProducts)
        }
    }

    @Test
    fun brandClick_filtersList_secondClickShowsAll() = runTest {
        val vm = subscribed(viewModel())
        val razer = vm.state.value.brands.first { it.name == "Razer" }

        vm.onBrandClick(razer)
        assertEquals(listOf("Viper"), vm.state.value.visibleProducts.map { it.name })

        vm.onBrandClick(razer)
        assertNull(vm.state.value.selectedBrand)
        assertEquals(3, vm.state.value.visibleProducts.size)
    }

    @Test
    fun selectedBrand_isReset_whenItsLastProductIsRemoved() = runTest {
        val vm = subscribed(viewModel())
        vm.onBrandClick(vm.state.value.brands.first { it.name == "Razer" })

        vm.onRemove(vm.state.value.products.first { it.name == "Viper" })

        assertEquals(listOf(3L), repository.removed)
        assertNull(vm.state.value.selectedBrand)
        assertEquals(listOf("Q1", "K2"), vm.state.value.visibleProducts.map { it.name })
    }

    @Test
    fun editAndSaveNote_passesTextToRepository_andClosesDialog() = runTest {
        val vm = subscribed(viewModel())
        val product = vm.state.value.products.first()

        vm.onEditNote(product)
        assertEquals(product, vm.state.value.editingNote)

        vm.onSaveNote("Подарунок\nдо п'ятниці")

        assertEquals(listOf(product.id to "Подарунок\nдо п'ятниці"), repository.notes)
        assertNull(vm.state.value.editingNote)
    }

    @Test
    fun dismissNote_closesDialogWithoutSaving() = runTest {
        val vm = subscribed(viewModel())

        vm.onEditNote(vm.state.value.products.first())
        vm.onDismissNote()
        vm.onSaveNote("ignored")

        assertNull(vm.state.value.editingNote)
        assertTrue(repository.notes.isEmpty())
    }
}

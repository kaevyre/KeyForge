package ua.chnu.kmp.testutil

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import ua.chnu.kmp.domain.auth.AuthRepository
import ua.chnu.kmp.domain.catalog.ProductRepository
import ua.chnu.kmp.domain.catalog.model.Product
import ua.chnu.kmp.domain.products.ProductsRepository
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.domain.products.model.ProductsPage
import ua.chnu.kmp.domain.saved.SavedProductsRepository
import ua.chnu.kmp.domain.saved.model.SavedBrand
import ua.chnu.kmp.domain.saved.model.SavedProduct
import ua.chnu.kmp.domain.settings.PreferencesRepository
import ua.chnu.kmp.domain.settings.model.AppLanguage
import ua.chnu.kmp.domain.settings.model.ThemeMode
import ua.chnu.kmp.domain.settings.model.UserPreferences

fun catalogProduct(
    id: Long = 1,
    name: String = "Product $id",
    brandId: Long = 1,
    brandName: String? = "Keychron",
    basePrice: Double = 100.0,
    stock: Int = 1,
    isActive: Boolean = true,
) = CatalogProduct(
    id = id,
    sku = "SKU-$id",
    name = name,
    productType = "keyboard",
    brandId = brandId,
    brandName = brandName,
    basePrice = basePrice,
    stock = stock,
    isCustomizable = false,
    isActive = isActive,
)

fun savedProduct(
    id: Long = 1,
    name: String = "Product $id",
    brandName: String = "Keychron",
    noteTitle: String? = null,
) = SavedProduct(
    id = id,
    sku = "SKU-$id",
    name = name,
    productType = "keyboard",
    brandName = brandName,
    basePrice = 100.0,
    stock = 1,
    isCustomizable = false,
    isActive = true,
    savedAt = id,
    noteTitle = noteTitle,
    noteBody = null,
)

class FakeAuthRepository(
    var signInResult: Result<Unit> = Result.success(Unit),
    var registerResult: Result<Unit> = Result.success(Unit),
) : AuthRepository {
    val signInCalls = mutableListOf<Pair<String, String>>()
    val registerCalls = mutableListOf<Triple<String, String, String>>()
    var signOutCalls = 0
    var signedIn = false

    override val sessionExpired: Flow<Unit> = MutableSharedFlow()

    override suspend fun signIn(usernameOrEmail: String, password: String): Result<Unit> {
        signInCalls += usernameOrEmail to password
        return signInResult.onSuccess { signedIn = true }
    }

    override suspend fun register(username: String, email: String, password: String): Result<Unit> {
        registerCalls += Triple(username, email, password)
        return registerResult
    }

    override fun isSignedIn(): Boolean = signedIn

    override suspend fun signOut() {
        signOutCalls++
        signedIn = false
    }
}

class FakePreferencesRepository(initial: UserPreferences = UserPreferences()) : PreferencesRepository {
    private val _preferences = MutableStateFlow(initial)
    override val preferences: StateFlow<UserPreferences> = _preferences.asStateFlow()

    override fun setLanguage(language: AppLanguage) = _preferences.update { it.copy(language = language) }
    override fun setThemeMode(mode: ThemeMode) = _preferences.update { it.copy(themeMode = mode) }
    override fun setNotificationsEnabled(enabled: Boolean) = _preferences.update { it.copy(notificationsEnabled = enabled) }
    override fun setOnboardingCompleted(completed: Boolean) = _preferences.update { it.copy(onboardingCompleted = completed) }
}

class FakeProductRepository(private val products: List<Product>) : ProductRepository {
    override fun getProducts(): List<Product> = products
}

class FakeProductsRepository(var result: Result<ProductsPage> = Result.success(ProductsPage(emptyList(), 0, 1, false))) :
    ProductsRepository {
    override suspend fun getProductsPage(page: Int, pageSize: Int): Result<ProductsPage> = result
}

/** Сховище збережених товарів у пам'яті — замість Room. */
class FakeSavedProductsRepository(products: List<SavedProduct> = emptyList()) : SavedProductsRepository {
    val products = MutableStateFlow(products)
    val removed = mutableListOf<Long>()
    val notes = mutableListOf<Pair<Long, String>>()

    override fun observeSavedIds(): Flow<Set<Long>> = products.map { list -> list.map { it.id }.toSet() }

    override fun observeSavedProducts(): Flow<List<SavedProduct>> = products

    override fun observeBrands(): Flow<List<SavedBrand>> = products.map { list ->
        list.groupBy { it.brandName }.entries.mapIndexed { index, (name, items) ->
            SavedBrand(id = index.toLong() + 1, name = name, productCount = items.size)
        }
    }

    override suspend fun toggle(product: CatalogProduct): Boolean {
        val exists = products.value.any { it.id == product.id }
        products.update { list ->
            if (exists) list.filterNot { it.id == product.id }
            else list + savedProduct(id = product.id, name = product.name, brandName = product.brandName ?: "—")
        }
        return !exists
    }

    override suspend fun remove(productId: Long) {
        removed += productId
        products.update { list -> list.filterNot { it.id == productId } }
    }

    override suspend fun updateNote(productId: Long, text: String) {
        notes += productId to text
    }
}

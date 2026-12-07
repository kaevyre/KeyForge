package ua.chnu.kmp.presentation.products

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.rememberResourceEnvironment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ua.chnu.kmp.domain.catalog.model.ProductCategory
import ua.chnu.kmp.domain.common.ApiException
import ua.chnu.kmp.domain.products.model.CatalogProduct
import ua.chnu.kmp.presentation.main.CountBadge
import ua.chnu.kmp.presentation.theme.RetroTheme
import ua.chnu.kmp.presentation.ui.ObserveEvents
import ua.chnu.kmp.presentation.ui.components.Keycap
import ua.chnu.kmp.presentation.ui.formatUah
import ua.chnu.kmp.presentation.ui.icon
import ua.chnu.kmp.presentation.ui.tileColors
import ua.chnu.kmp.presentation.ui.isTwoPaneLayout
import ua.chnu.kmp.resources.Res
import ua.chnu.kmp.resources.builder_add
import ua.chnu.kmp.resources.catalog_added
import ua.chnu.kmp.resources.cd_back
import ua.chnu.kmp.resources.cd_open_cart
import ua.chnu.kmp.resources.detail_active
import ua.chnu.kmp.resources.detail_brand
import ua.chnu.kmp.resources.detail_customizable
import ua.chnu.kmp.resources.detail_inactive
import ua.chnu.kmp.resources.detail_no
import ua.chnu.kmp.resources.detail_price
import ua.chnu.kmp.resources.detail_sku
import ua.chnu.kmp.resources.detail_status
import ua.chnu.kmp.resources.detail_stock
import ua.chnu.kmp.resources.detail_type
import ua.chnu.kmp.resources.detail_yes
import ua.chnu.kmp.resources.home_empty
import ua.chnu.kmp.resources.home_error
import ua.chnu.kmp.resources.home_load_more_error
import ua.chnu.kmp.resources.home_refresh
import ua.chnu.kmp.resources.home_retry
import ua.chnu.kmp.resources.home_select_hint
import ua.chnu.kmp.resources.home_sign_in_again
import ua.chnu.kmp.resources.home_subtitle
import ua.chnu.kmp.resources.home_title
import ua.chnu.kmp.resources.ic_back
import ua.chnu.kmp.resources.ic_cart
import ua.chnu.kmp.resources.ic_package
import ua.chnu.kmp.resources.ic_bookmark
import ua.chnu.kmp.resources.ic_bookmark_filled
import ua.chnu.kmp.resources.cd_save
import ua.chnu.kmp.resources.cd_unsave
import ua.chnu.kmp.resources.saved_added
import ua.chnu.kmp.resources.saved_removed
import ua.chnu.kmp.resources.saved_save_action
import ua.chnu.kmp.resources.saved_remove_action

@Composable
fun ProductsScreen(
    snackbarHostState: SnackbarHostState,
    cartCount: Int,
    onOpenCart: () -> Unit,
    onNavigateToLogin: () -> Unit,
    viewModel: ProductsViewModel = koinViewModel(),
) {
    val scope = rememberCoroutineScope()
    val environment = rememberResourceEnvironment()
    ObserveEvents(viewModel.events) { event ->
        when (event) {
            is ProductsEvent.AddedToCart -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(getString(environment, Res.string.catalog_added, event.productName))
            }
            is ProductsEvent.SavedChanged -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val message = if (event.saved) Res.string.saved_added else Res.string.saved_removed
                snackbarHostState.showSnackbar(getString(environment, message, event.productName))
            }
        }
    }
    val lazyItems = viewModel.products.collectAsLazyPagingItems()
    val selected by viewModel.selected.collectAsStateWithLifecycle()
    val savedIds by viewModel.savedIds.collectAsStateWithLifecycle()
    val twoPane = isTwoPaneLayout()
    Column(Modifier.fillMaxSize()) {
        Header(cartCount = cartCount, onOpenCart = onOpenCart, onRefresh = { lazyItems.refresh() })
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (twoPane) {
                Row(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(0.42f).fillMaxHeight()) {
                        ProductList(lazyItems, selected?.id, savedIds, viewModel::onSelect, viewModel::onToggleSaved, onNavigateToLogin)
                    }
                    Box(Modifier.weight(0.58f).fillMaxHeight()) {
                        ProductDetails(
                            product = selected,
                            isSaved = selected?.let { it.id in savedIds } == true,
                            showBack = false,
                            onBack = viewModel::onClearSelection,
                            onAddToCart = viewModel::onAddToCart,
                            onToggleSaved = viewModel::onToggleSaved,
                        )
                    }
                }
            } else {
                val current = selected
                if (current == null) {
                    ProductList(lazyItems, null, savedIds, viewModel::onSelect, viewModel::onToggleSaved, onNavigateToLogin)
                } else {
                    ProductDetails(
                        product = current,
                        isSaved = current.id in savedIds,
                        showBack = true,
                        onBack = viewModel::onClearSelection,
                        onAddToCart = viewModel::onAddToCart,
                        onToggleSaved = viewModel::onToggleSaved,
                    )
                }
            }
        }
    }
}

@Composable
private fun Header(cartCount: Int, onOpenCart: () -> Unit, onRefresh: () -> Unit) {
    val cartLabel = stringResource(Res.string.cd_open_cart, cartCount)
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.home_subtitle), style = MaterialTheme.typography.bodySmall, color = RetroTheme.colors.muted)
            Text(stringResource(Res.string.home_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        }
        ActionKey(text = stringResource(Res.string.home_refresh), onClick = onRefresh)
        Box {
            Keycap(
                modifier = Modifier.size(width = 48.dp, height = 44.dp).semantics { contentDescription = cartLabel },
                onClick = onOpenCart,
                depth = 4.dp,
            ) {
                Icon(painterResource(Res.drawable.ic_cart), contentDescription = null, modifier = Modifier.size(22.dp))
            }
            if (cartCount > 0) {
                CountBadge(cartCount, Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp))
            }
        }
    }
}

@Composable
private fun ProductList(
    lazyItems: LazyPagingItems<CatalogProduct>,
    selectedId: Long?,
    savedIds: Set<Long>,
    onSelect: (CatalogProduct) -> Unit,
    onToggleSaved: (CatalogProduct) -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    val refresh = lazyItems.loadState.refresh
    val append = lazyItems.loadState.append

    when {
        refresh is LoadState.Loading && lazyItems.itemCount == 0 -> CenteredBox { CircularProgressIndicator(color = RetroTheme.colors.rust) }

        refresh is LoadState.Error && lazyItems.itemCount == 0 -> ErrorBlock(
            error = refresh.error,
            title = Res.string.home_error,
            onRetry = { lazyItems.retry() },
            onNavigateToLogin = onNavigateToLogin,
        )

        refresh is LoadState.NotLoading && lazyItems.itemCount == 0 -> CenteredBox {
            Text(stringResource(Res.string.home_empty), style = MaterialTheme.typography.bodyLarge, color = RetroTheme.colors.muted)
        }

        else -> Column(Modifier.fillMaxSize()) {
            if (refresh is LoadState.Loading) {
                LinearProgressIndicator(Modifier.fillMaxWidth(), color = RetroTheme.colors.rust)
            }
            if (refresh is LoadState.Error) {
                InlineError(Res.string.home_error, refresh.error, onRetry = { lazyItems.retry() })
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(
                    count = lazyItems.itemCount,
                    key = lazyItems.itemKey { it.id },
                ) { index ->
                    lazyItems[index]?.let { product ->
                        ProductRow(
                            product = product,
                            selected = product.id == selectedId,
                            saved = product.id in savedIds,
                            onClick = { onSelect(product) },
                            onToggleSaved = { onToggleSaved(product) },
                        )
                    }
                }
                when (append) {
                    is LoadState.Loading -> item {
                        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = RetroTheme.colors.rust)
                        }
                    }
                    is LoadState.Error -> item {
                        InlineError(Res.string.home_load_more_error, append.error, onRetry = { lazyItems.retry() })
                    }
                    is LoadState.NotLoading -> Unit
                }
            }
        }
    }
}

@Composable
private fun ProductRow(
    product: CatalogProduct,
    selected: Boolean,
    saved: Boolean,
    onClick: () -> Unit,
    onToggleSaved: () -> Unit,
) {
    val colors = RetroTheme.colors
    Keycap(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        selected = selected,
        shape = RoundedCornerShape(16.dp),
        depth = 4.dp,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ProductTile(product, Modifier.size(52.dp), iconSize = 26.dp)
            Column(Modifier.weight(1f)) {
                Text(product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                Text(
                    text = listOfNotNull(product.brandName, product.sku.ifBlank { null }).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                    maxLines = 1,
                )
            }
            Text(formatUah(product.basePrice.roundToInt()), style = MaterialTheme.typography.labelLarge)
            SaveToggle(saved = saved, onToggle = onToggleSaved)
        }
    }
}

/** Іконка збереження у БД: контурна — не збережено, заповнена — збережено. */
@Composable
private fun SaveToggle(saved: Boolean, onToggle: () -> Unit) {
    val label = stringResource(if (saved) Res.string.cd_unsave else Res.string.cd_save)
    IconButton(
        onClick = onToggle,
        modifier = Modifier.size(40.dp).semantics { contentDescription = label },
    ) {
        Icon(
            painter = painterResource(if (saved) Res.drawable.ic_bookmark_filled else Res.drawable.ic_bookmark),
            contentDescription = null,
            tint = if (saved) RetroTheme.colors.rust else RetroTheme.colors.muted,
            modifier = Modifier.size(24.dp),
        )
    }
}

@Composable
private fun ProductDetails(
    product: CatalogProduct?,
    isSaved: Boolean,
    showBack: Boolean,
    onBack: () -> Unit,
    onAddToCart: (CatalogProduct) -> Unit,
    onToggleSaved: (CatalogProduct) -> Unit,
) {
    val colors = RetroTheme.colors
    if (product == null) {
        CenteredBox {
            Text(
                text = stringResource(Res.string.home_select_hint),
                style = MaterialTheme.typography.bodyLarge,
                color = colors.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(24.dp),
            )
        }
        return
    }
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (showBack) {
            val backLabel = stringResource(Res.string.cd_back)
            Keycap(
                modifier = Modifier.size(width = 48.dp, height = 48.dp).semantics { contentDescription = backLabel },
                onClick = onBack,
                depth = 4.dp,
            ) {
                Icon(painterResource(Res.drawable.ic_back), contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }
        ProductTile(product, Modifier.fillMaxWidth().height(160.dp), iconSize = 72.dp)
        Text(product.name, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Text(formatUah(product.basePrice.roundToInt()), style = MaterialTheme.typography.headlineSmall, color = colors.rust)
        Keycap(
            modifier = Modifier.fillMaxWidth().height(56.dp),
            onClick = { onAddToCart(product) },
            color = colors.rust,
            contentColor = colors.onRust,
            depth = 5.dp,
        ) {
            Text(stringResource(Res.string.builder_add), style = MaterialTheme.typography.titleMedium)
        }
        Keycap(
            modifier = Modifier.fillMaxWidth().height(52.dp),
            onClick = { onToggleSaved(product) },
            selected = isSaved,
            depth = 4.dp,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    painter = painterResource(if (isSaved) Res.drawable.ic_bookmark_filled else Res.drawable.ic_bookmark),
                    contentDescription = null,
                    tint = if (isSaved) colors.rust else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    stringResource(if (isSaved) Res.string.saved_remove_action else Res.string.saved_save_action),
                    style = MaterialTheme.typography.titleSmall,
                )
            }
        }
        Keycap(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), depth = 4.dp) {
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DetailRow(Res.string.detail_sku, product.sku)
                DetailRow(Res.string.detail_brand, product.brandName ?: "—")
                DetailRow(Res.string.detail_type, product.productType.ifBlank { "—" })
                DetailRow(Res.string.detail_price, formatUah(product.basePrice.roundToInt()))
                DetailRow(Res.string.detail_stock, product.stock.toString())
                DetailRow(
                    Res.string.detail_customizable,
                    stringResource(if (product.isCustomizable) Res.string.detail_yes else Res.string.detail_no),
                )
                DetailRow(
                    Res.string.detail_status,
                    stringResource(if (product.isActive) Res.string.detail_active else Res.string.detail_inactive),
                )
            }
        }
    }
}

@Composable
private fun ProductTile(product: CatalogProduct, modifier: Modifier, iconSize: Dp) {
    val category = product.productType.toCategory()
    val (bg, fg) = category.tileColors()
    val icon = category?.icon ?: Res.drawable.ic_package
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(2.dp, RetroTheme.colors.outline, shape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = product.name, tint = fg, modifier = Modifier.size(iconSize))
    }
}

private fun String.toCategory(): ProductCategory? = when (lowercase()) {
    "keyboard" -> ProductCategory.KEYBOARDS
    "mouse" -> ProductCategory.MICE
    "headphones", "speakers" -> ProductCategory.HEADSETS
    "mousepad" -> ProductCategory.MATS
    else -> null
}

@Composable
private fun DetailRow(label: StringResource, value: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = RetroTheme.colors.muted, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.End)
    }
}

@Composable
private fun ErrorBlock(
    error: Throwable,
    title: StringResource,
    onRetry: () -> Unit,
    onNavigateToLogin: () -> Unit,
) {
    CenteredBox {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            error.message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = RetroTheme.colors.muted, textAlign = TextAlign.Center, maxLines = 4)
            }
            ActionKey(text = stringResource(Res.string.home_retry), onClick = onRetry)
            if ((error as? ApiException)?.isUnauthorized == true) {
                ActionKey(text = stringResource(Res.string.home_sign_in_again), onClick = onNavigateToLogin, accent = false)
            }
        }
    }
}

@Composable
private fun InlineError(title: StringResource, error: Throwable, onRetry: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(title), style = MaterialTheme.typography.bodyMedium, color = RetroTheme.colors.rust)
            error.message?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = RetroTheme.colors.muted, maxLines = 2) }
        }
        ActionKey(text = stringResource(Res.string.home_retry), onClick = onRetry)
    }
}

@Composable
private fun ActionKey(text: String, onClick: () -> Unit, accent: Boolean = true) {
    val colors = RetroTheme.colors
    Keycap(
        modifier = Modifier,
        onClick = onClick,
        color = if (accent) colors.rust else MaterialTheme.colorScheme.surface,
        contentColor = if (accent) colors.onRust else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(10.dp),
        depth = 3.dp,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp))
    }
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

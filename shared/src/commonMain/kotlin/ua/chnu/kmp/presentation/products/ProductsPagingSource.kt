package ua.chnu.kmp.presentation.products

import androidx.paging.PagingSource
import androidx.paging.PagingState
import ua.chnu.kmp.domain.products.GetProductsPageUseCase
import ua.chnu.kmp.domain.products.model.CatalogProduct

internal class ProductsPagingSource(
    private val getProductsPage: GetProductsPageUseCase,
    private val pageSize: Int,
) : PagingSource<Int, CatalogProduct>() {

    override suspend fun load(params: LoadParams<Int>): LoadResult<Int, CatalogProduct> {
        val page = params.key ?: FIRST_PAGE
        return getProductsPage(page, pageSize).fold(
            onSuccess = { result ->
                LoadResult.Page(
                    data = result.items,
                    prevKey = null,
                    nextKey = if (result.hasNext && result.items.isNotEmpty()) page + 1 else null,
                )
            },
            onFailure = { error -> LoadResult.Error(error) },
        )
    }

    override fun getRefreshKey(state: PagingState<Int, CatalogProduct>): Int? = null

    companion object {
        const val FIRST_PAGE = 1
    }
}

package ua.chnu.kmp.presentation.saved

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import ua.chnu.kmp.domain.saved.model.SavedBrand
import ua.chnu.kmp.domain.saved.model.SavedProduct
import ua.chnu.kmp.presentation.theme.RetroTheme
import ua.chnu.kmp.presentation.ui.components.Keycap
import ua.chnu.kmp.presentation.ui.formatUah
import ua.chnu.kmp.resources.Res
import ua.chnu.kmp.resources.cd_unsave
import ua.chnu.kmp.resources.detail_inactive
import ua.chnu.kmp.resources.ic_bookmark_filled
import ua.chnu.kmp.resources.saved_all
import ua.chnu.kmp.resources.saved_count
import ua.chnu.kmp.resources.saved_empty
import ua.chnu.kmp.resources.saved_note_add
import ua.chnu.kmp.resources.saved_note_cancel
import ua.chnu.kmp.resources.saved_note_edit
import ua.chnu.kmp.resources.saved_note_hint
import ua.chnu.kmp.resources.saved_note_save
import ua.chnu.kmp.resources.saved_note_title
import ua.chnu.kmp.resources.saved_subtitle
import ua.chnu.kmp.resources.saved_title

@Composable
fun SavedScreen(viewModel: SavedViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        Header(count = state.products.size)

        when {
            state.isLoading -> CenteredBox { CircularProgressIndicator(color = RetroTheme.colors.rust) }

            state.products.isEmpty() -> CenteredBox {
                Text(
                    text = stringResource(Res.string.saved_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = RetroTheme.colors.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(24.dp),
                )
            }

            else -> {
                BrandFilter(
                    state = state,
                    onBrandClick = viewModel::onBrandClick,
                    onShowAll = viewModel::onShowAll,
                )
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, top = 8.dp, end = 20.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.visibleProducts, key = { it.id }) { product ->
                        SavedRow(
                            product = product,
                            onEditNote = { viewModel.onEditNote(product) },
                            onRemove = { viewModel.onRemove(product) },
                        )
                    }
                }
            }
        }
    }

    state.editingNote?.let { product ->
        NoteDialog(
            product = product,
            onDismiss = viewModel::onDismissNote,
            onSave = viewModel::onSaveNote,
        )
    }
}

@Composable
private fun Header(count: Int) {
    Column(Modifier.fillMaxWidth().padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 8.dp)) {
        Text(stringResource(Res.string.saved_subtitle), style = MaterialTheme.typography.bodySmall, color = RetroTheme.colors.muted)
        Text(stringResource(Res.string.saved_title), style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
        Text(stringResource(Res.string.saved_count, count), style = MaterialTheme.typography.bodySmall, color = RetroTheme.colors.muted)
    }
}

/** Фільтр за брендами — результат 1:N запиту (бренд + його збережені товари). */
@Composable
private fun BrandFilter(
    state: SavedUiState,
    onBrandClick: (SavedBrand) -> Unit,
    onShowAll: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Chip(text = stringResource(Res.string.saved_all, state.products.size), selected = state.selectedBrand == null, onClick = onShowAll)
        }
        items(state.brands, key = { it.id }) { brand ->
            Chip(
                text = "${brand.name} · ${brand.productCount}",
                selected = state.selectedBrand == brand.name,
                onClick = { onBrandClick(brand) },
            )
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = RetroTheme.colors
    Keycap(
        onClick = onClick,
        selected = selected,
        color = if (selected) colors.rust else MaterialTheme.colorScheme.surface,
        contentColor = if (selected) colors.onRust else MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(10.dp),
        depth = 3.dp,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp))
    }
}

@Composable
private fun SavedRow(product: SavedProduct, onEditNote: () -> Unit, onRemove: () -> Unit) {
    val colors = RetroTheme.colors
    val removeLabel = stringResource(Res.string.cd_unsave)
    Keycap(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        depth = 4.dp,
        contentAlignment = Alignment.TopStart,
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f)) {
                    Text(product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                    Text(
                        text = listOf(product.brandName, product.sku, product.productType)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        maxLines = 1,
                    )
                    // Lab 10 (v2): стовпець is_active
                    if (!product.isActive) {
                        Text(
                            text = stringResource(Res.string.detail_inactive),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.rust,
                        )
                    }
                }
                Text(formatUah(product.basePrice.roundToInt()), style = MaterialTheme.typography.labelLarge)
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(40.dp).semantics { contentDescription = removeLabel },
                ) {
                    Icon(
                        painter = painterResource(Res.drawable.ic_bookmark_filled),
                        contentDescription = null,
                        tint = colors.rust,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            product.noteTitle?.let { title ->
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.body,
                )
            }
            product.noteBody?.let { body ->
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                    color = colors.body,
                )
            }
            TextButton(onClick = onEditNote) {
                Text(
                    stringResource(if (product.note == null) Res.string.saved_note_add else Res.string.saved_note_edit),
                    color = colors.rust,
                )
            }
        }
    }
}

@Composable
private fun NoteDialog(product: SavedProduct, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember(product.id) { mutableStateOf(product.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.saved_note_title, product.name)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(Res.string.saved_note_hint)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }) { Text(stringResource(Res.string.saved_note_save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.saved_note_cancel)) }
        },
    )
}

@Composable
private fun CenteredBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { content() }
}

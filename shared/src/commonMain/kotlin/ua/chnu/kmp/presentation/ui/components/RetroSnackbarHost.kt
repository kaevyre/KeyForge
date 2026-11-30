package ua.chnu.kmp.presentation.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import ua.chnu.kmp.presentation.theme.RetroTheme

@Composable
fun RetroSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        Keycap(
            modifier = Modifier.padding(horizontal = 20.dp).fillMaxWidth(),
            color = RetroTheme.colors.inverse,
            contentColor = RetroTheme.colors.onInverse,
            depth = 4.dp,
        ) {
            Text(
                text = data.visuals.message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
        }
    }
}

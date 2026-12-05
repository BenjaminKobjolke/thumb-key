package com.dessalines.thumbkey.ui.components.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dessalines.thumbkey.R
import com.dessalines.thumbkey.db.ClipboardItem

/** The clipboard items whose text contains every word of `query`, ignoring case. */
fun searchClipboardItems(
    items: List<ClipboardItem>,
    query: String,
): List<ClipboardItem> {
    val words = queryWords(query)
    return items.filter { item -> words.all { item.text.contains(it, ignoreCase = true) } }
}

internal data class ClipboardSearchInput(
    val state: KeyboardSearchState,
    val clipboardItems: List<ClipboardItem>,
    val height: Dp,
    val actions: ClipboardHistoryActions,
    val style: ClipboardHistoryStyle,
    val onEnter: () -> Unit,
    val onClose: () -> Unit,
)

/** Searches clipboard history with pinned items shown first. */
@Composable
internal fun ClipboardSearch(input: ClipboardSearchInput) {
    val field = rememberRedirectedField(input.state, input.onEnter)
    val results =
        remember(input.clipboardItems, input.state.query) {
            searchClipboardItems(input.clipboardItems, input.state.query).sortedByDescending { it.isPinned }
        }
    val listState = rememberLazyListState()
    LaunchedEffect(input.state.query) { listState.scrollToItem(0) }

    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Box(modifier = Modifier.height(input.height)) {
            if (results.isEmpty()) {
                NoMatches(stringResource(R.string.clipboard_search_no_matches))
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.padding(horizontal = input.style.keyPadding.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                ) {
                    items(results, key = { it.id }) { item ->
                        ClipboardItemRow(item = item, actions = input.actions, style = input.style)
                    }
                }
            }
        }
        SearchBar(
            field = field,
            query = input.state.query,
            hint = stringResource(R.string.clipboard_search_hint),
            onClose = input.onClose,
        )
    }
}

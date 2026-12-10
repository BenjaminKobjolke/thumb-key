package com.dessalines.thumbkey.ui.components.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.dessalines.thumbkey.R
import com.dessalines.thumbkey.db.ClipboardItem

val spacing = 16.dp

internal data class ClipboardHistoryActions(
    val onItemClick: (ClipboardItem) -> Unit,
    val onItemPaste: (ClipboardItem) -> Unit,
    val onItemDelete: (ClipboardItem) -> Unit,
    val onItemTogglePin: (ClipboardItem) -> Unit,
    val onBack: () -> Unit,
    val onClearAll: () -> Unit,
    val onGoToClipboardSettings: () -> Unit,
)

internal data class ClipboardHistoryStyle(
    val keyHeight: Float,
    val keyPadding: Int,
    val cornerRadius: Float,
    val vibrateOnTap: Boolean,
)

internal data class ClipboardHistorySearch(
    val query: String,
    val onSearch: () -> Unit,
)

internal data class ClipboardHistoryScreenData(
    val clipboardItems: List<ClipboardItem>,
    val title: String,
    val emptyText: String,
    val isEnabled: Boolean,
    val actions: ClipboardHistoryActions,
    val style: ClipboardHistoryStyle,
    val search: ClipboardHistorySearch,
)

private data class ClipboardHistoryBodyData(
    val clipboardItems: List<ClipboardItem>,
    val actions: ClipboardHistoryActions,
    val style: ClipboardHistoryStyle,
    val search: ClipboardHistorySearch,
)

@Composable
internal fun ClipboardHistoryScreen(data: ClipboardHistoryScreenData) {
    val headerHeight = (data.style.keyHeight * 0.6f).dp
    val backdropColor = MaterialTheme.colorScheme.surfaceContainerLow

    Column(
        modifier = Modifier.fillMaxSize().background(backdropColor),
    ) {
        ClipboardHeader(
            state =
                ClipboardHeaderState(
                    title = data.title,
                    showClearAll = data.isEnabled,
                    height = headerHeight,
                    keyPadding = data.style.keyPadding,
                    cornerRadius = data.style.cornerRadius,
                ),
            actions = ClipboardHeaderActions(data.actions.onBack, data.actions.onClearAll),
        )

        ClipboardHistoryBody(
            emptyText = data.emptyText,
            isEnabled = data.isEnabled,
            data = ClipboardHistoryBodyData(data.clipboardItems, data.actions, data.style, data.search),
        )
    }
}

@Composable
private fun ClipboardHistoryBody(
    emptyText: String,
    isEnabled: Boolean,
    data: ClipboardHistoryBodyData,
) {
    when {
        !isEnabled -> ClipboardDisabledView(data.actions.onGoToClipboardSettings, data.style.cornerRadius)
        data.clipboardItems.isEmpty() && data.search.query.isEmpty() -> ClipboardHistoryEmpty(emptyText)
        else -> ClipboardHistoryResults(data)
    }
}

@Composable
private fun ClipboardHistoryEmpty(emptyText: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(spacing),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = emptyText,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ClipboardHistoryResults(data: ClipboardHistoryBodyData) {
    SearchEntryField(
        content =
            SearchFieldContent(
                text = data.search.query,
                hint = stringResource(R.string.clipboard_search_hint),
            ),
        onClick = data.search.onSearch,
    )
    val shownItems = remember(data.clipboardItems, data.search.query) { searchClipboardItems(data.clipboardItems, data.search.query) }
    if (shownItems.isEmpty()) NoMatches(stringResource(R.string.clipboard_search_no_matches))
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = data.style.keyPadding.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(shownItems.filter { it.isPinned }, key = { it.id }) { item ->
            ClipboardItemRow(item = item, actions = data.actions, style = data.style)
        }
        items(shownItems.filterNot { it.isPinned }, key = { it.id }) { item ->
            ClipboardItemRow(item = item, actions = data.actions, style = data.style)
        }
    }
}

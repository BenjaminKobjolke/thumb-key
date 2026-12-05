package com.dessalines.thumbkey.ui.components.keyboard

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.dessalines.thumbkey.R
import com.dessalines.thumbkey.db.Abbreviation
import com.dessalines.thumbkey.db.WordPairDao
import com.dessalines.thumbkey.db.WordUsage
import com.dessalines.thumbkey.db.WordUsageDao
import com.dessalines.thumbkey.utils.MIN_PHRASE_PAIR_USES
import com.dessalines.thumbkey.utils.MIN_SUGGEST_USES
import com.dessalines.thumbkey.utils.SUGGESTION_LIMIT
import com.dessalines.thumbkey.utils.escapeLike
import com.dessalines.thumbkey.utils.expansionResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

internal data class SuggestedWordsQuery(
    val dao: WordUsageDao,
    val wordPairDao: WordPairDao,
    val prefix: String,
    val previousKey: String?,
    val combinationsEnabled: Boolean,
    val lastWordKey: String?,
)

@OptIn(ExperimentalCoroutinesApi::class)
internal fun observeSuggestedWords(query: SuggestedWordsQuery): Flow<List<Suggestion?>> {
    val (dao, wordPairDao, prefix, previousKey, combinationsEnabled, lastWordKey) = query
    val normalWords =
        if (prefix.isEmpty()) {
            flowOf(emptyList<WordUsage>())
        } else {
            dao.suggest(escapeLike(prefix.lowercase()), MIN_SUGGEST_USES, SUGGESTION_LIMIT)
        }
    val pairWords =
        if (combinationsEnabled && previousKey != null) {
            wordPairDao.nextWords(
                previousKey,
                escapeLike(prefix.lowercase()),
                MIN_SUGGEST_USES,
                MIN_SUGGEST_USES,
                SUGGESTION_LIMIT,
            )
        } else {
            flowOf(emptyList<WordUsage>())
        }

    return combine(pairWords, normalWords) { pairs, normal ->
        // The word just typed is the least likely next word.
        rankSuggestions(prefix, normal, pairs, lastWordKey)
    }.flatMapLatest { ranked ->
        val best = ranked.firstOrNull()?.first
        val phraseNext =
            if (combinationsEnabled && best != null) {
                wordPairDao
                    .nextWords(
                        best.wordKey,
                        "",
                        MIN_SUGGEST_USES,
                        MIN_PHRASE_PAIR_USES,
                        SUGGESTION_LIMIT,
                    ).map { it.firstOrNull() }
            } else {
                flowOf(null)
            }
        phraseNext.map { next -> buildSuggestions(ranked, next) }
    }
}

@Composable
internal fun SuggestionBarEditField(
    height: Dp,
    text: String,
    onSave: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().height(height),
    ) {
        SearchField(
            content = SearchFieldContent(text, stringResource(R.string.word_suggestion_edit_hint)),
            cursor = true,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onSave) {
            Icon(Icons.Outlined.Check, contentDescription = stringResource(R.string.save))
        }
        IconButton(onClick = onCancel) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cancel))
        }
    }
}

@Composable
internal fun AbbreviationSuggestionItem(
    abbreviation: Abbreviation,
    prefixLength: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .clickable(onClick = onClick)
                .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = expansionResult(abbreviation.expansion, prefixLength).expandedText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun WordSuggestionItem(
    suggestion: Suggestion,
    prefix: String,
    bold: Boolean,
    actions: WordSuggestionActions,
) {
    var menuExpanded by remember(suggestion.first.id) { mutableStateOf(false) }
    Box(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .combinedClickable(
                        onClick = actions.onSelect,
                        onLongClick = { menuExpanded = true },
                    ).padding(horizontal = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = suggestion.text(prefix),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            )
        }
        WordSuggestionMenu(
            expanded = menuExpanded,
            onDismiss = { menuExpanded = false },
            actions = actions,
        )
    }
}

@Composable
private fun WordSuggestionMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    actions: WordSuggestionActions,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.edit_word_suggestion)) },
            leadingIcon = { Icon(Icons.Outlined.Edit, contentDescription = null) },
            onClick = {
                onDismiss()
                actions.onEdit()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.word_suggestion_ignore)) },
            leadingIcon = { Icon(Icons.Outlined.Block, contentDescription = null) },
            onClick = {
                onDismiss()
                actions.onIgnore()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.delete_word_suggestion)) },
            leadingIcon = { Icon(Icons.Outlined.Delete, contentDescription = null) },
            onClick = {
                onDismiss()
                actions.onDelete()
            },
        )
    }
}

internal data class WordSuggestionActions(
    val onSelect: () -> Unit,
    val onEdit: () -> Unit,
    val onIgnore: () -> Unit,
    val onDelete: () -> Unit,
)

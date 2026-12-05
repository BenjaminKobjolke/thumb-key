package com.dessalines.thumbkey.ui.components.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dessalines.thumbkey.IMEService
import com.dessalines.thumbkey.R
import com.dessalines.thumbkey.utils.KeyboardFieldConnection

/** What the keyboard's own search field, typed with the layout's keys, is searching. */
enum class KeyboardSearchTarget {
    EMOJI,
    CLIPBOARD,

    // Sketch mode's open list
    SKETCH,
}

/**
 * The emoji, clipboard and sketch mode searches. While `target` is set, the layout's letter
 * keys show under that search and type into it.
 */
@Stable
class KeyboardSearchState {
    // The open search, or null for none
    var target by mutableStateOf<KeyboardSearchTarget?>(null)

    // Each search keeps its own query, also while it's closed
    private val queries = mutableStateMapOf<KeyboardSearchTarget, String>()

    // The open search's query
    var query: String
        get() = target?.let { queries[it] }.orEmpty()
        set(value) {
            target?.let { queries[it] = value }
        }

    // A search's query, open or not
    fun queryOf(target: KeyboardSearchTarget) = queries[target].orEmpty()

    fun clearQuery(target: KeyboardSearchTarget) {
        queries.remove(target)
    }

    // Clears every query except `kept`'s
    fun clearQueriesExcept(kept: KeyboardSearchTarget?) {
        queries.keys.retainAll(listOfNotNull(kept))
    }
}

/**
 * The open search's field, which the keys type into while it's shown instead of the app's text
 * field. Enter calls `onEnter`.
 */
@Composable
internal fun rememberRedirectedField(
    state: KeyboardSearchState,
    onEnter: () -> Unit,
): KeyboardFieldConnection {
    val ime = LocalContext.current as IMEService
    val view = LocalView.current
    val field =
        remember {
            KeyboardFieldConnection(view, state.query, onEnter = { onEnter() }) { state.query = it }
        }
    DisposableEffect(field) {
        ime.setInputRedirect(field)
        onDispose { ime.setInputRedirect(null) }
    }
    return field
}

/** The words of a search query. */
internal fun queryWords(query: String) = query.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }

/**
 * A search's bar, under its results and just above the keys, in thumb's reach: back, then
 * the field the keys type into, then clear once there's a query or, while there's none, back
 * again on the right.
 */
@Composable
internal fun SearchBar(
    field: KeyboardFieldConnection,
    query: String,
    hint: String,
    onClose: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 4.dp),
    ) {
        IconButton(onClick = onClose) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.search_back),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        SearchField(
            content = SearchFieldContent(query, hint),
            selection = field.selection,
            modifier = Modifier.weight(1f),
        )
        if (query.isNotEmpty()) {
            IconButton(onClick = { field.clear() }) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.sketch_clear_search),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = stringResource(R.string.search_back),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun NoMatches(text: String) {
    Text(
        text = text,
        fontSize = 13.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(16.dp),
    )
}

/**
 * The search field shown at the top of the emoji picker and the clipboard history. It only
 * looks like a field: tapping it opens the search, which the keyboard's own keys type into.
 */
@Composable
fun SearchEntryField(
    hint: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    text: String = "",
) {
    SearchField(
        content = SearchFieldContent(text, hint),
        modifier = modifier.clickable(onClick = onClick),
    )
}

/** About how tall a [SearchEntryField] is, to leave room for it. */
val SEARCH_ENTRY_FIELD_HEIGHT = 52.dp

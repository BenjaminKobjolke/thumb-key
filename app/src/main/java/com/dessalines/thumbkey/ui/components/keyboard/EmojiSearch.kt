package com.dessalines.thumbkey.ui.components.keyboard

import android.graphics.Paint
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dessalines.thumbkey.R
import com.dessalines.thumbkey.utils.TAG
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.kodein.emoji.Emoji
import org.kodein.emoji.all

/** One indexed emoji, with its display name, shortcodes and emoticons. */
class EmojiSearchEntry(
    val emoji: String,
    val name: String,
    shortcodes: List<String>,
    private val emoticons: List<String>,
) {
    private val nameWords = searchWords(name)
    private val shortcodeWords = shortcodes.flatMap { searchWords(it) } + shortcodes

    fun rank(
        query: String,
        words: List<String>,
    ): Int? {
        if (query in emoticons) return 0
        var rank = 0
        for (word in words) {
            when {
                nameWords.any { it.startsWith(word, ignoreCase = true) } -> Unit
                shortcodeWords.any { it.startsWith(word, ignoreCase = true) } -> rank = 1
                else -> return null
            }
        }
        return rank
    }

    private companion object {
        fun searchWords(text: String) = text.split(Regex("[^\\p{L}\\p{N}’']+")).filter { it.isNotEmpty() }
    }
}

/** The emoji index from Kodein's data, filtered to glyphs the current font can draw. */
object EmojiSearchIndex {
    private val mutex = Mutex()
    private var entries: List<EmojiSearchEntry>? = null

    suspend fun get(): List<EmojiSearchEntry> =
        mutex.withLock {
            entries ?: withContext(Dispatchers.Default) { load() }.also { entries = it }
        }

    private fun load(): List<EmojiSearchEntry> {
        val paint = Paint()
        return Emoji
            .all()
            .map { it.details }
            .filter { paint.hasGlyph(it.string) }
            .map { EmojiSearchEntry(it.string, it.description, it.aliases, it.emoticons) }
    }

    fun search(
        entries: List<EmojiSearchEntry>,
        query: String,
    ): List<EmojiSearchEntry> {
        val words = queryWords(query)
        if (words.isEmpty()) return entries
        return entries
            .mapNotNull { entry -> entry.rank(query.trim(), words)?.let { entry to it } }
            .sortedBy { it.second }
            .map { it.first }
    }
}

internal data class EmojiSearchInput(
    val state: KeyboardSearchState,
    val height: Dp,
    val vibrateOnTap: Boolean,
    val soundOnTap: Boolean,
    val onPick: (emoji: String) -> Unit,
    val onEnter: () -> Unit,
    val onClose: () -> Unit,
)

@Composable
fun EmojiSearchResults(
    query: String,
    height: Dp,
    vibrateOnTap: Boolean,
    soundOnTap: Boolean,
    onPick: (emoji: String) -> Unit,
) {
    val feedback = rememberSketchFeedback(vibrateOnTap, soundOnTap)
    val index =
        produceState<List<EmojiSearchEntry>?>(null) {
            value =
                runCatching { EmojiSearchIndex.get() }
                    .onFailure { Log.e(TAG, "Couldn't load the emoji search index", it) }
                    .getOrDefault(emptyList())
        }.value
    val results = remember(index, query) { index?.let { EmojiSearchIndex.search(it, query) }.orEmpty() }
    val gridState = rememberLazyGridState()
    LaunchedEffect(results) { gridState.scrollToItem(0) }

    Box(modifier = Modifier.fillMaxWidth().height(height)) {
        when {
            index == null -> Unit
            results.isEmpty() -> NoMatches(stringResource(R.string.emoji_search_no_matches))
            else -> EmojiSearchGrid(results, gridState, feedback, onPick)
        }
    }
}

@Composable
private fun EmojiSearchGrid(
    results: List<EmojiSearchEntry>,
    gridState: androidx.compose.foundation.lazy.grid.LazyGridState,
    feedback: () -> Unit,
    onPick: (emoji: String) -> Unit,
) {
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 48.dp),
        contentPadding = PaddingValues(4.dp),
    ) {
        items(results, key = { it.emoji }) { entry ->
            Text(
                text = entry.emoji,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier
                        .clickable {
                            feedback()
                            onPick(entry.emoji)
                        }.padding(vertical = 6.dp)
                        .semantics { contentDescription = entry.name },
            )
        }
    }
}

@Composable
internal fun EmojiSearch(input: EmojiSearchInput) {
    val field = rememberRedirectedField(input.state, input.onEnter)
    Column(modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface)) {
        EmojiSearchResults(
            input.state.query,
            input.height,
            input.vibrateOnTap,
            input.soundOnTap,
            input.onPick,
        )
        SearchBar(
            field = field,
            query = input.state.query,
            hint = stringResource(R.string.emoji_search_hint),
            onClose = input.onClose,
        )
    }
}

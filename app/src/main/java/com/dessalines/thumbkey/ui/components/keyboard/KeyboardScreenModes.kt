package com.dessalines.thumbkey.ui.components.keyboard

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.unit.dp
import com.dessalines.thumbkey.db.ClipboardItem
import com.dessalines.thumbkey.summera.DictationState
import com.dessalines.thumbkey.utils.KeyboardMode
import kotlinx.coroutines.launch

internal data class KeyboardScreenModeContentData(
    val screen: KeyboardScreenContentData,
    val dictationState: DictationState,
    val dictationActive: Boolean,
    val onSwitchLanguage: () -> Unit,
    val onGoToClipboardSettings: () -> Unit,
)

@Composable
internal fun KeyboardScreenModeContent(input: KeyboardScreenModeContentData) {
    val data = input.screen
    val mode = data.modeState.mode
    if (data.ime.searchState.target != null) {
        KeyboardSearchModeContent(input)
        return
    }
    when {
        mode == KeyboardMode.EMOJI && !input.dictationActive -> {
            EmojiKeyboard(data.ime, data.keyboardDefinition, data.environment, input.onSwitchLanguage)
        }

        input.dictationActive || mode == KeyboardMode.CLIPBOARD || mode == KeyboardMode.TRANSCRIPTS -> {
            ClipboardKeyboardForMode(input)
        }

        mode == KeyboardMode.SKETCH -> {
            SketchKeyboard(
                SketchKeyboardData(
                    ime = data.ime,
                    state = data.sketch,
                    rowCount = data.keyboardDefinition.modes.main.arr.size,
                    modeState = data.modeState,
                    onModeStateChange = data.onModeStateChange,
                ),
                data.environment,
            )
        }

        else -> {
            LetterKeyboard(
                LetterKeyboardData(
                    ime = data.ime,
                    keyboardDefinition = data.keyboardDefinition,
                    modeState = data.modeState,
                    sketch = data.sketch,
                    onModeStateChange = data.onModeStateChange,
                ),
                data.environment,
            )
        }
    }
}

@Composable
private fun KeyboardSearchModeContent(input: KeyboardScreenModeContentData) {
    val data = input.screen
    val state = data.ime.searchState
    val scope = rememberCoroutineScope()
    val target = state.target
    val keyboardHeight = data.environment.keyHeight * 2
    val closeSearch = {
        target?.let(state::clearQuery)
        state.target = null
        data.onModeStateChange { it.copy(mode = KeyboardMode.MAIN) }
    }
    DisposableEffect(data.ime) {
        data.ime.backFromSearch = closeSearch
        data.ime.setBackLeavesSearch(true)
        onDispose {
            data.ime.backFromSearch = null
            data.ime.setBackLeavesSearch(false)
        }
    }
    Column {
        when (target) {
            KeyboardSearchTarget.EMOJI -> {
                EmojiSearch(
                    EmojiSearchInput(
                        state = state,
                        height = keyboardHeight.dp,
                        vibrateOnTap = data.environment.config.vibrateOnTap,
                        soundOnTap = data.environment.config.soundOnTap,
                        onPick = { emoji -> data.ime.appInputConnection.commitText(emoji, 1) },
                        onEnter = { state.target = null },
                        onClose = closeSearch,
                    ),
                )
            }

            KeyboardSearchTarget.CLIPBOARD -> {
                ClipboardSearch(
                    ClipboardSearchInput(
                        state = state,
                        clipboardItems = data.clipboardItems,
                        height = keyboardHeight.dp,
                        actions = clipboardSearchActions(input, state, scope, closeSearch),
                        style =
                            ClipboardHistoryStyle(
                                keyHeight = data.environment.keyHeight,
                                keyPadding = data.environment.config.keyPadding,
                                cornerRadius = data.environment.keyRadius,
                                vibrateOnTap = data.environment.config.vibrateOnTap,
                            ),
                        onEnter = { state.target = null },
                        onClose = closeSearch,
                    ),
                )
            }

            else -> {
                return
            }
        }
        LetterKeyboard(
            LetterKeyboardData(
                ime = data.ime,
                keyboardDefinition = data.keyboardDefinition,
                modeState = data.modeState.copy(mode = KeyboardMode.MAIN),
                sketch = data.sketch,
                onModeStateChange = data.onModeStateChange,
            ),
            data.environment,
        )
    }
}

private fun clipboardSearchActions(
    input: KeyboardScreenModeContentData,
    state: KeyboardSearchState,
    scope: kotlinx.coroutines.CoroutineScope,
    closeSearch: () -> Unit,
): ClipboardHistoryActions {
    val data = input.screen

    fun commitAndUpdateTimestamp(item: ClipboardItem) {
        data.ime.appInputConnection.commitText(item.text, 1)
        scope.launch { data.clipboardRepository.updateTimestampToNow(item) }
    }

    return ClipboardHistoryActions(
        onItemClick = { item ->
            commitAndUpdateTimestamp(item)
            state.target = null
            data.onModeStateChange { it.copy(mode = KeyboardMode.MAIN) }
        },
        onItemPaste = ::commitAndUpdateTimestamp,
        onItemDelete = { item -> scope.launch { data.clipboardRepository.deleteItem(item) } },
        onItemTogglePin = { item -> scope.launch { data.clipboardRepository.togglePin(item) } },
        onBack = closeSearch,
        onClearAll = {},
        onGoToClipboardSettings = input.onGoToClipboardSettings,
    )
}

@Composable
private fun ClipboardKeyboardForMode(input: KeyboardScreenModeContentData) {
    val data = input.screen
    ClipboardKeyboard(
        data =
            ClipboardScreenData(
                ime = data.ime,
                repository = data.clipboardRepository,
                mode = data.modeState.mode,
                dictationState = input.dictationState,
                dictationActive = input.dictationActive,
                clipboardItems = data.clipboardItems,
                transcripts = data.transcripts,
                keyboardRowCount = data.keyboardDefinition.modes.main.arr.size,
                onReturnToKeyboard = { data.onModeStateChange { it.copy(mode = KeyboardMode.MAIN) } },
            ),
        environment = data.environment,
        onGoToClipboardSettings = input.onGoToClipboardSettings,
    )
}

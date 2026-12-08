package com.dessalines.thumbkey

import android.content.pm.PackageManager
import android.text.InputType
import android.view.inputmethod.EditorInfo
import com.dessalines.thumbkey.db.DEFAULT_DISABLE_FULLSCREEN_EDITOR
import com.dessalines.thumbkey.utils.toBool

/** Applies the watch-specific fullscreen editor policy. */
internal class WatchTextEditor(
    private val ime: IMEService,
) {
    val isWatch: Boolean by lazy { ime.packageManager.hasSystemFeature(PackageManager.FEATURE_WATCH) }

    // Wear's text input screen leaves typed text to the keyboard, so show the extract view there.
    private fun showTypedText(editorInfo: EditorInfo?): Boolean =
        isWatch && editorInfo != null && editorInfo.inputType != InputType.TYPE_NULL && !fullscreenEditorDisabled()

    private fun fullscreenEditorDisabled(): Boolean {
        val settings = (ime.application as ThumbkeyApplication).appSettingsRepository.appSettings.value
        return (settings?.disableFullscreenEditor ?: DEFAULT_DISABLE_FULLSCREEN_EDITOR).toBool()
    }

    fun evaluateFullscreenMode(frameworkResult: Boolean): Boolean =
        if (isWatch) showTypedText(ime.currentInputEditorInfo) else frameworkResult

    fun updateExtractingVisibility(editorInfo: EditorInfo): Boolean {
        if (showTypedText(editorInfo)) {
            ime.setExtractViewShown(true)
            return true
        }
        if (fullscreenEditorDisabled()) {
            editorInfo.imeOptions =
                editorInfo.imeOptions or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_FLAG_NO_FULLSCREEN
        }
        return false
    }

    fun updateExtractingViews(
        editorInfo: EditorInfo,
        isScreenRound: Boolean,
    ) {
        if (isWatch && isScreenRound && (editorInfo.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0) {
            editorInfo.imeOptions = editorInfo.imeOptions or EditorInfo.IME_FLAG_NO_ACCESSORY_ACTION
        }
    }
}

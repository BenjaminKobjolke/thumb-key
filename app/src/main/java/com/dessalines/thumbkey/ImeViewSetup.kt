package com.dessalines.thumbkey

import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.dessalines.thumbkey.utils.KeyboardLayout
import com.dessalines.thumbkey.utils.resolveKeyboardDefinition

internal fun IMEService.setupComposeKeyboardView(): ComposeKeyboardView {
    val app = application as ThumbkeyApplication
    val settingsRepo = app.appSettingsRepository
    val appSettings = settingsRepo.appSettings.value
    val layoutIndex = appSettings?.keyboardLayout
    if (layoutIndex != null) {
        currentKeyboardDefinition =
            resolveKeyboardDefinition(KeyboardLayout.entries[layoutIndex], appSettings.keyModifications)
    }
    val view = ComposeKeyboardView(this, settingsRepo, app.clipboardRepository)
    window?.window?.decorView?.let { decorView ->
        decorView.setViewTreeLifecycleOwner(this)
        decorView.setViewTreeViewModelStoreOwner(this)
        decorView.setViewTreeSavedStateRegistryOwner(this)
    }
    view.setViewTreeLifecycleOwner(this)
    view.setViewTreeViewModelStoreOwner(this)
    view.setViewTreeSavedStateRegistryOwner(this)
    return view
}

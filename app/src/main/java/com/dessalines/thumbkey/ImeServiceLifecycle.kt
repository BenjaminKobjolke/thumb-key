package com.dessalines.thumbkey

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController

/** Owns the lifecycle and saved-state objects exposed by the input method service. */
internal class ImeServiceLifecycle(
    owner: IMEService,
) {
    private val lifecycleRegistry = LifecycleRegistry(owner)
    private val savedStateRegistryController = SavedStateRegistryController.create(owner)

    val lifecycle: Lifecycle = lifecycleRegistry
    val viewModelStore = ViewModelStore()
    val savedStateRegistry: SavedStateRegistry = savedStateRegistryController.savedStateRegistry

    fun onCreate() {
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
    }

    fun onDestroy() {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }
}

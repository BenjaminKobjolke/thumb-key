package com.dessalines.thumbkey

import android.os.Build
import android.view.KeyEvent
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

/** Routes back events to the keyboard's search UI while it is open. */
internal class SearchBackHandler(
    private val ime: IMEService,
) {
    var backFromSearch: (() -> Unit)? = null
    private var backLeavesSearch = false
    private val callback by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) OnBackInvokedCallback { backFromSearch?.invoke() } else null
    }

    fun setBackLeavesSearch(searchOpen: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val dispatcher = ime.window?.window?.onBackInvokedDispatcher ?: return
        val backCallback = callback as OnBackInvokedCallback
        if (searchOpen) {
            dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, backCallback)
        } else {
            dispatcher.unregisterOnBackInvokedCallback(backCallback)
        }
    }

    fun onKeyDown(keyCode: Int): Boolean? {
        if (keyCode == KeyEvent.KEYCODE_BACK && ime.searchState.target != null && backFromSearch != null) {
            backLeavesSearch = true
            return true
        }
        return null
    }

    fun onKeyUp(
        keyCode: Int,
        event: KeyEvent,
    ): Boolean? {
        if (keyCode == KeyEvent.KEYCODE_BACK && backLeavesSearch) {
            backLeavesSearch = false
            if (!event.isCanceled) backFromSearch?.invoke()
            return true
        }
        return null
    }
}

package com.dessalines.thumbkey.ui.components.keyboard

import android.view.inputmethod.InputConnection

/**
 * Shared boundary for keyboard cursor-update requests. The framework may report no active input
 * connection, so a missing connection returns false instead of crashing; otherwise the result is
 * whether the connection accepted [mode].
 */
internal fun requestKeyboardCursorUpdates(
    connection: InputConnection?,
    mode: Int,
): Boolean = connection?.requestCursorUpdates(mode) == true

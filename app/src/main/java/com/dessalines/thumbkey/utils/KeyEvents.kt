package com.dessalines.thumbkey.utils

import android.os.SystemClock
import android.view.KeyCharacterMap
import android.view.KeyEvent
import android.view.inputmethod.InputConnection

// Pair key events so emulators and remote clients don't auto-repeat held keys.
fun sendDownUpKeyEvent(
    ic: InputConnection,
    event: KeyEvent,
) {
    if (event.action == KeyEvent.ACTION_DOWN) {
        sendDownUpKeyEvent(ic, event.keyCode, event.metaState, event.flags)
    } else {
        ic.sendKeyEvent(event)
    }
}

fun sendDownUpKeyEvent(
    ic: InputConnection,
    keyCode: Int,
    metaState: Int = 0,
    extraFlags: Int = 0,
) {
    val now = SystemClock.uptimeMillis()
    val flags = extraFlags or KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
    ic.sendKeyEvent(
        KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags),
    )
    ic.sendKeyEvent(
        KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState, KeyCharacterMap.VIRTUAL_KEYBOARD, 0, flags),
    )
}

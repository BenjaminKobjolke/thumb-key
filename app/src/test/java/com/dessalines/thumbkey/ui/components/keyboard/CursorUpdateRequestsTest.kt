package com.dessalines.thumbkey.ui.components.keyboard

import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnection.CURSOR_UPDATE_MONITOR
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class CursorUpdateRequestsTest {
    @Test
    fun missingConnectionReturnsFalseForBothModes() {
        assertFalse(requestKeyboardCursorUpdates(null, 0))
        assertFalse(requestKeyboardCursorUpdates(null, CURSOR_UPDATE_MONITOR))
    }

    @Test
    fun acceptedRequestForwardsModeExactlyOnce() {
        var callCount = 0
        var requestedMode = -1
        val connection =
            recordingConnection(accepted = true) { mode ->
                callCount++
                requestedMode = mode
            }

        assertTrue(requestKeyboardCursorUpdates(connection, CURSOR_UPDATE_MONITOR))
        assertEquals(1, callCount)
        assertEquals(CURSOR_UPDATE_MONITOR, requestedMode)
    }

    @Test
    fun rejectedRequestReturnsFalseAndForwardsModeExactlyOnce() {
        var callCount = 0
        var requestedMode = -1
        val connection =
            recordingConnection(accepted = false) { mode ->
                callCount++
                requestedMode = mode
            }

        assertFalse(requestKeyboardCursorUpdates(connection, 0))
        assertEquals(1, callCount)
        assertEquals(0, requestedMode)
    }

    private fun recordingConnection(
        accepted: Boolean,
        onRequest: (Int) -> Unit,
    ): InputConnection =
        Proxy.newProxyInstance(
            InputConnection::class.java.classLoader,
            arrayOf(InputConnection::class.java),
        ) { _, method, arguments ->
            if (method.name == "requestCursorUpdates") {
                onRequest(arguments!![0] as Int)
                accepted
            } else {
                null
            }
        } as InputConnection
}

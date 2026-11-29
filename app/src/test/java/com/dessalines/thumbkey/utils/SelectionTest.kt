package com.dessalines.thumbkey.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class SelectionTest {
    @Test
    fun leftClampsToStartOfText() {
        val selection = Selection(start = 2, end = 2, active = true, maxLength = 5)

        selection.left(5)

        assertEquals(0, selection.end)
    }

    @Test
    fun rightClampsToEndOfText() {
        val selection = Selection(start = 2, end = 4, active = true, maxLength = 5)

        selection.right(10)

        assertEquals(5, selection.end)
    }

    @Test
    fun selectionBoundsAreOrderedWhenEndPrecedesStart() {
        val selection = Selection(start = 4, end = 1, active = true, maxLength = 5)

        assertEquals(1, selection.selectionStart)
        assertEquals(4, selection.selectionEnd)
    }

    @Test
    fun noArgumentSelectionHasZeroLengthBounds() {
        val selection = Selection()

        assertEquals(0, selection.maxLength)
        selection.right(5)
        assertEquals(0, selection.end)
    }
}

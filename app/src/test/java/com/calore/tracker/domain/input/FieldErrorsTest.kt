package com.calore.tracker.domain.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldErrorsTest {

    @Test
    fun noErrorShowsNothing() {
        for (focused in listOf(false, true)) for (typing in listOf(false, true)) for (shown in listOf(false, true)) {
            assertFalse(FieldErrors.visible(hasError = false, focused = focused, typing = typing, shownBefore = shown))
        }
    }

    @Test
    fun aFieldTheUserIsNotInShowsItsErrorAtOnce() {
        assertTrue(FieldErrors.visible(hasError = true, focused = false, typing = false, shownBefore = false))
        // Leaving the field in the middle of a number shows the error too.
        assertTrue(FieldErrors.visible(hasError = true, focused = false, typing = true, shownBefore = false))
    }

    @Test
    fun aNewErrorWaitsWhileTheUserTypes() {
        assertFalse(FieldErrors.visible(hasError = true, focused = true, typing = true, shownBefore = false))
    }

    @Test
    fun theErrorComesWhenTheUserStops() {
        assertTrue(FieldErrors.visible(hasError = true, focused = true, typing = false, shownBefore = false))
    }

    @Test
    fun anErrorOnTheScreenStaysWhileTheUserCorrectsIt() {
        assertTrue(FieldErrors.visible(hasError = true, focused = true, typing = true, shownBefore = true))
    }

    /** Typing "180" into the height field without a pause: the line never shows, so nothing moves. */
    @Test
    fun typingAHeightWithoutAPauseNeverShowsTheLine() {
        var shown = false
        val seen = listOf("1", "18", "180").map { text ->
            val hasError = text.toInt() !in 100..250
            shown = FieldErrors.visible(hasError, focused = true, typing = true, shownBefore = shown)
            shown
        }
        assertEquals(listOf(false, false, false), seen)
    }

    /** A pause after "1" shows the line; it then stays for "18" and goes away at "180": one move each way. */
    @Test
    fun aPauseShowsTheLineOnceAndItGoesWhenTheValueIsRight() {
        var shown = FieldErrors.visible(hasError = true, focused = true, typing = false, shownBefore = false)
        assertTrue(shown)
        shown = FieldErrors.visible(hasError = true, focused = true, typing = true, shownBefore = shown)
        assertTrue(shown)
        shown = FieldErrors.visible(hasError = false, focused = true, typing = true, shownBefore = shown)
        assertFalse(shown)
    }
}

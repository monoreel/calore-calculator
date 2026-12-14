package com.calore.tracker.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.calore.tracker.domain.input.FieldErrors
import com.calore.tracker.ui.theme.CaloreTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The error line under a number field must not come and go with every key: it pushed the rest of
 * the screen down and up while the user typed ("1" is no height, "180" is).
 */
@RunWith(AndroidJUnit4::class)
class NumberFieldErrorTest {

    @get:Rule
    val compose = createComposeRule()

    private val error = "Enter 100 to 250 cm"

    private fun showFields(first: String = "") {
        compose.setContent {
            CaloreTheme {
                Column {
                    var height by remember { mutableStateOf(first) }
                    var other by remember { mutableStateOf("") }
                    NumberField(
                        value = height,
                        onValueChange = { height = it },
                        label = "Height",
                        errorText = if (height.isNotEmpty() && height.toIntOrNull() !in 100..250) error else null,
                    )
                    NumberField(value = other, onValueChange = { other = it }, label = "Weight")
                }
            }
        }
    }

    private fun errors() = compose.onAllNodesWithText(error).fetchSemanticsNodes().size

    @Test
    fun typingWithoutAPauseShowsNoErrorLine() {
        showFields()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Height").performClick()
        compose.mainClock.advanceTimeBy(100)
        for (digit in listOf("1", "8", "0")) {
            compose.onNodeWithText("Height").performTextInput(digit)
            compose.mainClock.advanceTimeBy(300)
            assertEquals("after \"$digit\"", 0, errors())
        }
    }

    @Test
    fun theErrorComesAfterAPauseAndGoesWhenTheValueIsRight() {
        showFields()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Height").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Height").performTextInput("1")
        compose.mainClock.advanceTimeBy(300)
        assertEquals(0, errors())

        compose.mainClock.advanceTimeBy(FieldErrors.PAUSE_MS + 100)
        assertEquals(1, errors())

        // Shown once, it stays while the user goes on typing a wrong value...
        compose.onNodeWithText("Height").performTextInput("8")
        compose.mainClock.advanceTimeBy(300)
        assertEquals(1, errors())

        // ...and goes when the value is right.
        compose.onNodeWithText("Height").performTextInput("0")
        compose.mainClock.advanceTimeBy(300)
        assertEquals(0, errors())
    }

    @Test
    fun leavingTheFieldShowsTheErrorAtOnce() {
        showFields()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Height").performClick()
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Height").performTextInput("1")
        compose.mainClock.advanceTimeBy(300)
        assertEquals(0, errors())

        compose.onNodeWithText("Weight").performClick()
        compose.mainClock.advanceTimeBy(300)
        assertEquals(1, errors())
    }

    @Test
    fun aFieldTheUserIsNotInShowsItsErrorAtOnce() {
        showFields(first = "1")
        compose.waitForIdle()
        assertEquals(1, errors())
    }
}

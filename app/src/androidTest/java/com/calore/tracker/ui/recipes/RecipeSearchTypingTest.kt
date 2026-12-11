package com.calore.tracker.ui.recipes

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.calore.tracker.CaloreApp
import com.calore.tracker.MainActivity
import com.calore.tracker.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M3.3: the recipe search keeps every letter the user types. Found in the user test of December 2026:
 * typing "kureci" left "ri" on an emulator and "urecik" on a phone, because the field waited for the list
 * of about 1,000 recipes before it showed a letter.
 */
@RunWith(AndroidJUnit4::class)
class RecipeSearchTypingTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private fun text(id: Int) = context.getString(id)

    @Before
    fun launchWithTheBundledRecipes() {
        runBlocking {
            val container = (context.applicationContext as CaloreApp).container
            container.memberRepository.ensureMe()
            container.appPrefs.setFirstRunDone(true)
            // The week plan's first-time question (M5.2) is not part of this test.
            container.appPrefs.setCookingAsked()
            // The bundled recipes are imported in the background on the first start: the search needs all of them.
            withTimeout(120_000) { container.appPrefs.settings.first { it.packRecipesVersion > 0 } }
        }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        val tabs = listOf(R.string.nav_today, R.string.nav_plan, R.string.nav_kitchen, R.string.nav_shop, R.string.nav_me)
        compose.waitUntil(10_000) { tabs.all { compose.onAllNodesWithText(text(it)).fetchSemanticsNodes().isNotEmpty() } }
    }

    @After
    fun close() {
        scenario.close()
    }

    private fun tab(id: Int) = compose.onNode(hasText(text(id)) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    private fun searchText(): String =
        compose.onNode(hasSetTextAction()).fetchSemanticsNode().config.getOrNull(SemanticsProperties.EditableText)?.text.orEmpty()

    @Test
    fun everyTypedLetterStaysInTheSearchField() {
        tab(R.string.nav_plan).performClick()
        compose.onNodeWithText(text(R.string.recipes_title)).performClick()

        // One letter at a time, as a person types.
        "kureci".forEach { letter -> compose.onNode(hasSetTextAction()).performTextInput(letter.toString()) }

        compose.waitUntil(10_000) { searchText() == "kureci" }
        compose.waitForIdle()
        assertEquals("kureci", searchText())
    }
}

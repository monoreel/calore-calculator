package com.calore.tracker.ui.navigation

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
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
import com.calore.tracker.domain.Nutrients
import com.calore.tracker.domain.Recipe
import com.calore.tracker.domain.RecipeIngredient
import com.calore.tracker.domain.newId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M4.4: a cook fills its boxes once. Found in the user test of December 2026: after "Fill the boxes"
 * the finished cook stayed under the Plan tab, and filling it again made every box a second time.
 */
@RunWith(AndroidJUnit4::class)
class CookFinishTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var scenario: ActivityScenario<MainActivity>

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val container get() = (context.applicationContext as CaloreApp).container
    private fun text(id: Int) = context.getString(id)

    // Sorted by name, it is first in the recipe list (the search field is not part of this test).
    private val recipeName = "000 Cook once ${newId().take(6)}"

    @Before
    fun launchWithARecipe() {
        runBlocking {
            container.memberRepository.ensureMe()
            container.appPrefs.setFirstRunDone(true)
            // The week plan's first-time question (M5.2) is not part of this test.
            container.appPrefs.setCookingAsked()
            // About 1,000 bundled recipes are imported in the background on the first start; the recipe
            // list keeps changing until then.
            withTimeout(120_000) { container.appPrefs.settings.first { it.packRecipesVersion > 0 } }
            val foodId = container.foodRepository.saveCustom(null, "Stew for the test", null, Nutrients(kcal = 100.0), null)
            val food = container.foodRepository.getFood(foodId)!!
            container.recipeRepository.save(
                Recipe(id = "", name = recipeName, shortCode = "Q", servings = 2),
                listOf(RecipeIngredient(id = newId(), recipeId = "", position = 0, foodUuid = food.uuid, grams = 500.0)),
                emptyList(),
            )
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

    private fun boxes(): Int = runBlocking { container.cookingRepository.activeBoxes().first().size }

    /** The cook screen's title for a step, for example "Cook · Weigh". */
    private fun title(step: Int) = text(R.string.cook_title) + " · " + text(step)

    private fun waitFor(text: String) {
        compose.waitUntil(10_000) { compose.onAllNodes(hasText(text, substring = true)).fetchSemanticsNodes().isNotEmpty() }
    }

    @Test
    fun aFilledCookIsNotShownAgainAndCantFillTheBoxesTwice() {
        val before = boxes()

        // Plan → Recipes → the recipe → Cook.
        tab(R.string.nav_plan).performClick()
        compose.onNodeWithText(text(R.string.recipes_title)).performClick()
        compose.waitUntil(10_000) { compose.onAllNodesWithText(recipeName).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(recipeName).performClick()
        waitFor(text(R.string.cook_button))
        compose.onNodeWithText(text(R.string.cook_button)).performClick()

        // How much (the recipe loads a moment later) → ingredients → cooking → weigh 500 g → four equal boxes.
        compose.waitUntil(10_000) { compose.onAllNodes(hasSetTextAction() and hasText("2")).fetchSemanticsNodes().isNotEmpty() }
        for (step in listOf(R.string.recipe_ingredients, R.string.cook_step_cook, R.string.cook_step_weigh)) {
            compose.onNodeWithText(text(R.string.cook_next)).performClick()
            waitFor(title(step))
        }
        compose.onNode(hasSetTextAction()).performTextInput("500")
        compose.onNodeWithText(text(R.string.cook_next)).performClick()
        waitFor(title(R.string.cook_step_fill))
        compose.onNodeWithText(text(R.string.fill_mode_equal)).performClick()
        compose.onNodeWithText(text(R.string.fill_save)).performClick()

        // The boxes are in the kitchen.
        compose.waitUntil(10_000) { boxes() == before + 4 }
        waitFor(text(R.string.kitchen_filter_mine))

        // Back on the Plan tab, the finished cook is gone: there is nothing to fill again.
        tab(R.string.nav_plan).performClick()
        compose.waitForIdle()
        assertTrue(
            "the finished cook is shown again",
            compose.onAllNodesWithText(text(R.string.fill_save)).fetchSemanticsNodes().isEmpty(),
        )
        assertEquals(before + 4, boxes())
    }
}

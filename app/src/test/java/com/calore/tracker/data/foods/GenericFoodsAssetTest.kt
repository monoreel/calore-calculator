package com.calore.tracker.data.foods

import com.calore.tracker.data.db.JsonColumns
import com.calore.tracker.data.foods.GenericFoodImporter.Companion.toEntity
import com.calore.tracker.domain.Allergen
import com.calore.tracker.domain.AnimalFlag
import com.calore.tracker.domain.ShopSection
import com.calore.tracker.domain.Storage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** M2.2: the bundled basic foods file is complete and consistent. */
class GenericFoodsAssetTest {

    private val file = File("src/main/assets/foods/generic-cz.json").inputStream().use { GenericFoodImporter.parse(it) }

    @Test
    fun aboutThreeHundredFoodsWithUniqueKeys() {
        assertTrue("${file.foods.size} foods", file.foods.size in 250..350)
        assertEquals(file.foods.size, file.foods.map { it.key }.toSet().size)
        assertTrue(file.foods.all { it.key.startsWith("generic:") })
        assertTrue(file.datasetVersion >= 1)
        assertEquals("CZ", file.country)
    }

    @Test
    fun everyFoodHasNamesSourceAndMacros() {
        for (food in file.foods) {
            assertTrue(food.key, food.nameCs.isNotBlank() && food.nameEn.isNotBlank())
            assertTrue(food.key, food.sourceRef.startsWith("usda:") || food.sourceRef.startsWith("off:"))
            val n = food.per100g
            assertTrue(food.key, n.kcal in 0.0..1000.0)
            assertNotNull(food.key, n.protein)
            assertNotNull(food.key, n.carbs)
            assertNotNull(food.key, n.fat)
            assertTrue(food.key, n.protein!! + n.carbs!! + n.fat!! <= 101.0)
        }
    }

    @Test
    fun enumValuesAreKnown() {
        for (food in file.foods) {
            assertNotNull(food.key, JsonColumns.enumByName<ShopSection>(food.section))
            food.allergens.forEach { assertNotNull(food.key, JsonColumns.enumByName<Allergen>(it)) }
            food.animalFlags.forEach { assertNotNull(food.key, JsonColumns.enumByName<AnimalFlag>(it)) }
            food.storage?.let { assertNotNull(food.key, JsonColumns.enumByName<Storage>(it)) }
        }
    }

    @Test
    fun everyShopSectionIsCovered() {
        val sections = file.foods.map { it.section }.toSet()
        val expected = ShopSection.entries.map { it.name }.toSet()
        assertEquals(expected, sections)
    }

    @Test
    fun knownFoodsHaveTheirCzechNamesAndMicronutrients() {
        val chicken = file.foods.single { it.key == "generic:chicken_breast_raw" }
        assertTrue(chicken.nameCs.startsWith("Kuřecí prsa"))
        assertTrue(chicken.nameEn.startsWith("Chicken breast"))
        assertEquals(120.0, chicken.per100g.kcal, 0.0)
        assertNotNull("iron for the cycle tips", chicken.per100g.ironMg)

        val tvaroh = file.foods.single { it.key == "generic:tvaroh_semi" }
        assertTrue(tvaroh.sourceRef.startsWith("off:"))
        assertEquals(listOf("MILK"), tvaroh.allergens)
    }

    /**
     * Dataset version 2: carbohydrate is counted the EU label way, without fibre, like the
     * products from Open Food Facts and the foods typed in from a label.
     */
    @Test
    fun carbohydrateDoesNotIncludeFibre() {
        assertTrue(file.datasetVersion >= 2)
        val oats = file.foods.single { it.key == "generic:oats" }
        // USDA: 67.7 g "by difference", of which 10.1 g fibre.
        assertEquals(57.6, oats.per100g.carbs!!, 0.001)
        assertEquals(10.1, oats.per100g.fiber!!, 0.001)
        assertEquals(379.0, oats.per100g.kcal, 0.0)
        for (food in file.foods) {
            val n = food.per100g
            assertTrue(food.key, n.carbs!! >= 0.0)
            assertTrue("${food.key}: sugars are part of carbohydrate", (n.sugar ?: 0.0) <= n.carbs + 1e-9)
        }
    }

    /**
     * The EU energy factors (4 kcal per gram of protein and carbohydrate, 9 for fat, 2 for fibre)
     * give the stated energy only when fibre is not also counted inside carbohydrate. With fibre
     * inside, a quarter of the foods are more than 15 % off.
     */
    @Test
    fun energyMatchesTheMacrosForAlmostEveryFood() {
        val foods = file.foods.filter { it.sourceRef.startsWith("usda:") && it.per100g.kcal > 40.0 }
        val close = foods.count { food ->
            val n = food.per100g
            val calculated = 4 * n.protein!! + 4 * n.carbs!! + 9 * n.fat!! + 2 * (n.fiber ?: 0.0)
            kotlin.math.abs(calculated - n.kcal) <= 0.15 * n.kcal
        }
        assertTrue("$close of ${foods.size}", close >= foods.size * 0.95)
    }

    @Test
    fun rowsAreMarkedAsBasicFoods() {
        val entity = file.foods.first().toEntity(datasetVersion = 7, now = 1)
        assertTrue(entity.isGeneric)
        assertEquals(7, entity.datasetVersion)
        assertEquals(0, entity.lastUsedAt)
    }
}

package com.calore.tracker.data.sync

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.calore.tracker.data.db.CaloreDatabase
import com.calore.tracker.domain.sync.TakeConflict
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

/** M11.3: local writes to shared tables become ops; ops apply on another phone; private data never becomes an op. */
@RunWith(AndroidJUnit4::class)
class SyncStoreTest {

    private lateinit var phoneA: CaloreDatabase
    private lateinit var phoneB: CaloreDatabase
    private lateinit var a: SyncStore
    private lateinit var b: SyncStore
    private val clock = Clock.fixed(Instant.parse("2026-11-07T10:00:00Z"), ZoneOffset.UTC)

    private fun open(): CaloreDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return Room.inMemoryDatabaseBuilder(context, CaloreDatabase::class.java).addCallback(CaloreDatabase.SyncCallback).build()
    }

    private fun CaloreDatabase.sql(sql: String, vararg args: Any?) = openHelper.writableDatabase.execSQL(sql, args)

    private fun CaloreDatabase.text(sql: String, vararg args: Any?): String? =
        openHelper.writableDatabase.query(sql, args).use { if (it.moveToFirst() && !it.isNull(0)) it.getString(0) else null }

    private fun CaloreDatabase.addStore(id: String, name: String) =
        sql("INSERT INTO stores (id, name, sectionOrder, favorite, defaultForSections, createdAt, updatedAt) VALUES (?, ?, '', 0, '', 1, 1)", id, name)

    private fun CaloreDatabase.addRecipe(id: String, key: String?, name: String) = sql(
        "INSERT INTO recipes (id, `key`, name, shortCode, servings, mealTypes, tags, equipment, createdAt, updatedAt) " +
            "VALUES (?, ?, ?, 'R', 2, '[]', '[]', '[]', 1, 1)",
        id, key, name,
    )

    /** What the recipe packs and the shop seed put on every phone, written unrecorded as the app does. */
    private suspend fun SyncStore.addBundled(phone: CaloreDatabase) = unrecorded {
        phone.addRecipe("r-pack", "pack-1", "Špagety aglio e olio")
        phone.sql("INSERT INTO recipe_ingredients (id, recipeId, position, foodUuid, grams) VALUES ('ri-pack', 'r-pack', 0, 'f-pasta', 100)")
        phone.sql("INSERT INTO recipe_steps (id, recipeId, position, text) VALUES ('rs-pack', 'r-pack', 0, 'Uvařte těstoviny.')")
        phone.addRecipe("r-goulash", "pack-2", "Guláš")
        phone.sql(
            "INSERT INTO stores (id, `key`, name, sectionOrder, favorite, defaultForSections, createdAt, updatedAt) " +
                "VALUES ('st-albert', 'albert', 'Albert', '[]', 0, '[]', 1, 1), ('st-lidl', 'lidl', 'Lidl', '[]', 0, '[]', 1, 1)",
        )
        phone.sql(
            "INSERT INTO store_products (id, `key`, storeId, name, packAmount, packUnit, preferred, source, createdAt, updatedAt) " +
                "VALUES ('sp-milk', 'off-milk', 'st-albert', 'Mléko', 1, 'L', 1, 'OFF', 1, 1)",
        )
        phone.sql(
            "INSERT INTO prices (id, storeProductId, priceHalers, currency, date, source, createdAt, updatedAt) " +
                "VALUES ('p-seed', 'sp-milk', 2490, 'CZK', '2026-11-01', 'SEED', 1, 1)",
        )
    }

    @Before
    fun setUp() = runBlocking {
        phoneA = open()
        phoneB = open()
        a = SyncStore(phoneA, clock)
        b = SyncStore(phoneB, clock)
        a.setRecording(true)
        b.setRecording(true)
    }

    @After
    fun tearDown() {
        phoneA.close()
        phoneB.close()
    }

    @Test
    fun aNewSharedRowReachesTheOtherPhoneOnceAndIsNotSentBack() = runBlocking {
        phoneA.addStore("s1", "Albert")
        assertEquals(1, a.flush("A"))
        val ops = a.opsFor(emptyMap())
        assertEquals(1, ops.size)

        val outcome = b.apply("B", ops)
        assertEquals(1, outcome.applied)
        assertEquals("Albert", phoneB.text("SELECT name FROM stores WHERE id = 's1'"))
        assertEquals(0, b.flush("B"))
        assertEquals(mapOf("A" to 1L), b.versionVector())

        // The same ops again change nothing.
        assertEquals(0, b.apply("B", ops).applied)
        assertEquals(emptyList<Any>(), a.opsFor(b.versionVector()))
    }

    @Test
    fun bundledDataWrittenUnrecordedNeverBecomesAnOp() = runBlocking {
        // The recipe packs are the same on every phone (0.14): imported without recording them.
        a.unrecorded { phoneA.addStore("bundled", "Same everywhere") }
        assertEquals(0, a.flush("A"))
        assertEquals("1", phoneA.text("SELECT mode FROM sync_state WHERE id = 1"))
        // Recording goes on afterwards.
        phoneA.addStore("s1", "Albert")
        assertEquals(1, a.flush("A"))
    }

    @Test
    fun privateDataNeverBecomesAnOp() = runBlocking {
        phoneA.sql("INSERT INTO weight_entries (date, kg, uuid) VALUES ('2026-11-07', 80.5, 'w1')")
        phoneA.sql("INSERT INTO diary_entries (date, meal, name, grams, kcal, createdAt, uuid) VALUES ('2026-11-07', 'LUNCH', 'x', 1, 1, 1, 'd1')")
        assertEquals(0, a.flush("A"))
        assertEquals(emptyList<Any>(), a.opsFor(emptyMap()))
    }

    @Test
    fun onlyTheChangedColumnIsSent() = runBlocking {
        phoneA.addStore("s1", "Albert")
        a.flush("A")
        b.apply("B", a.opsFor(emptyMap()))
        phoneA.sql("UPDATE stores SET favorite = 1 WHERE id = 's1'")
        assertEquals(1, a.flush("A"))
        val update = a.opsFor(mapOf("A" to 1L)).single()
        assertEquals(setOf("favorite"), update.changes.keys)
        b.apply("B", listOf(update))
        assertEquals("1", phoneB.text("SELECT favorite FROM stores WHERE id = 's1'"))
    }

    @Test
    fun editsOnBothPhonesEndTheSameEverywhere() = runBlocking {
        phoneA.addStore("s1", "Albert")
        a.flush("A")
        b.apply("B", a.opsFor(emptyMap()))
        phoneA.sql("UPDATE stores SET name = 'Albert Hypermarket' WHERE id = 's1'")
        phoneB.sql("UPDATE stores SET name = 'Albert Centrum' WHERE id = 's1'")
        a.flush("A")
        b.flush("B")
        val fromA = a.opsFor(emptyMap())
        val fromB = b.opsFor(emptyMap())
        a.apply("A", fromB)
        b.apply("B", fromA)
        assertEquals(phoneA.text("SELECT name FROM stores WHERE id = 's1'"), phoneB.text("SELECT name FROM stores WHERE id = 's1'"))
    }

    @Test
    fun aChangeForARowThatIsNotHereYetWaits() = runBlocking {
        phoneA.addStore("s1", "Albert")
        a.flush("A")
        phoneA.sql("UPDATE stores SET name = 'Lidl' WHERE id = 's1'")
        a.flush("A")
        val (insert, update) = a.opsFor(emptyMap())

        val first = b.apply("B", listOf(update))
        assertEquals(0, first.applied)
        assertEquals(1, first.parked)
        assertEquals(mapOf<String, Long>(), b.versionVector().filterValues { it > 0 })

        val second = b.apply("B", listOf(insert))
        assertEquals(2, second.applied)
        assertEquals(0, second.parked)
        assertEquals("Lidl", phoneB.text("SELECT name FROM stores WHERE id = 's1'"))
        assertEquals(mapOf("A" to 2L), b.versionVector())
    }

    @Test
    fun aRemovedRowStaysRemoved() = runBlocking {
        phoneA.addStore("s1", "Albert")
        a.flush("A")
        b.apply("B", a.opsFor(emptyMap()))
        phoneB.sql("UPDATE stores SET name = 'Late edit' WHERE id = 's1'")
        b.flush("B")
        phoneA.sql("DELETE FROM stores WHERE id = 's1'")
        a.flush("A")
        b.apply("B", a.opsFor(mapOf("A" to 1L)))
        a.apply("A", b.opsFor(mapOf("A" to 2L)))
        assertNull(phoneA.text("SELECT name FROM stores WHERE id = 's1'"))
        assertNull(phoneB.text("SELECT name FROM stores WHERE id = 's1'"))
    }

    @Test
    fun aFoodIsSharedOnlyOnceSomethingSharedUsesIt() = runBlocking {
        phoneA.sql("INSERT INTO foods (name, kcalPer100g, source, lastUsedAt, uuid) VALUES ('Granola', 450, 'CUSTOM', 999, 'f1')")
        phoneA.sql("INSERT INTO foods (name, kcalPer100g, source, lastUsedAt, uuid, `key`) VALUES ('Oats', 370, 'BASIC', 1, 'f2', 'oats')")
        // Only in the diary so far: nothing leaves the phone.
        assertEquals(0, a.flush("A"))

        phoneA.sql("INSERT INTO shopping_items (id, name, section, foodUuid, createdAt, updatedAt) VALUES ('i1', 'Granola', 'OTHER', 'f1', 1, 1)")
        phoneA.sql("INSERT INTO shopping_items (id, name, section, foodUuid, createdAt, updatedAt) VALUES ('i2', 'Oats', 'OTHER', 'f2', 1, 1)")
        assertEquals(3, a.flush("A"))
        val ops = a.opsFor(emptyMap())
        assertEquals(listOf("foods", "shopping_items", "shopping_items"), ops.map { it.table })
        val food = ops.first()
        assertEquals("f1", food.rowId)
        assertEquals(false, food.changes.containsKey("lastUsedAt") || food.changes.containsKey("id"))

        // Later changes to the food are shared now.
        phoneA.sql("UPDATE foods SET kcalPer100g = 460 WHERE uuid = 'f1'")
        assertEquals(1, a.flush("A"))

        b.apply("B", a.opsFor(emptyMap()))
        assertEquals("Granola", phoneB.text("SELECT name FROM foods WHERE uuid = 'f1'"))
        // SQLite's own text of the value: Android's Cursor.getString() would print the REAL 460.0 as "460".
        assertEquals("460.0", phoneB.text("SELECT CAST(kcalPer100g AS TEXT) FROM foods WHERE uuid = 'f1'"))
        assertEquals("0", phoneB.text("SELECT lastUsedAt FROM foods WHERE uuid = 'f1'"))
    }

    @Test
    fun makingOrJoiningAHouseholdSendsNoBundledRowNobodyChanged() = runBlocking {
        a.setRecording(false)
        a.addBundled(phoneA)
        // Before the household: the user changed some bundled rows and made their own.
        phoneA.sql("UPDATE recipes SET name = 'Guláš podle babičky', userEdited = 1 WHERE id = 'r-goulash'")
        phoneA.sql("INSERT INTO recipe_steps (id, recipeId, position, text) VALUES ('rs-goulash', 'r-goulash', 0, 'Duste 2 hodiny.')")
        phoneA.sql("UPDATE recipes SET learnedYield = 0.94, learnedYieldCount = 1 WHERE id = 'r-pack'")
        phoneA.sql("UPDATE stores SET favorite = 1 WHERE id = 'st-lidl'")
        phoneA.addRecipe("r-mine", null, "Polévka")
        phoneA.addStore("st-mine", "Večerka")
        phoneA.sql(
            "INSERT INTO prices (id, storeProductId, priceHalers, currency, date, source, createdAt, updatedAt) " +
                "VALUES ('p-mine', 'sp-milk', 2290, 'CZK', '2026-11-05', 'USER', 1, 1)",
        )

        a.setRecording(true)
        a.snapshotAll()
        a.flush("A")

        val sent = a.opsFor(emptyMap()).associate { "${it.table}/${it.rowId}" to it.changes.keys }
        assertEquals(
            setOf(
                "recipes/r-goulash", "recipe_steps/rs-goulash", "recipes/r-pack",
                "stores/st-lidl", "recipes/r-mine", "stores/st-mine", "prices/p-mine",
            ),
            sent.keys,
        )
        // Of a bundled row, only what the user changed in it.
        assertEquals(setOf("learnedYield", "learnedYieldCount"), sent["recipes/r-pack"])
        assertEquals(setOf("favorite", "defaultForSections"), sent["stores/st-lidl"])
    }

    @Test
    fun aJoiningPhoneNeverUndoesAChangeMadeInTheHousehold() = runBlocking {
        // HH-2 from the user test: the host changed a bundled recipe, then a new phone joined.
        a.setRecording(false)
        b.setRecording(false)
        a.addBundled(phoneA)
        b.addBundled(phoneB)
        // Phone B had also changed the goulash, before it joined.
        phoneB.sql("UPDATE recipes SET name = 'Guláš podle babičky', userEdited = 1 WHERE id = 'r-goulash'")

        a.setRecording(true)
        a.snapshotAll()
        a.flush("A")
        phoneA.sql("UPDATE recipes SET name = 'Aglio e olio s brokolicí', userEdited = 1 WHERE id = 'r-pack'")
        phoneA.sql("UPDATE recipes SET name = 'Guláš (Tomův)', userEdited = 1 WHERE id = 'r-goulash'")
        a.flush("A")

        // An hour later phone B joins: it sends what it has, then gets the household's changes.
        val joining = SyncStore(phoneB, Clock.offset(clock, Duration.ofHours(1)))
        joining.setRecording(true)
        joining.snapshotAll()
        joining.flush("B")
        a.apply("A", joining.opsFor(emptyMap()))
        joining.apply("B", a.opsFor(joining.versionVector()))

        for (phone in listOf(phoneA, phoneB)) {
            assertEquals("Aglio e olio s brokolicí", phone.text("SELECT name FROM recipes WHERE id = 'r-pack'"))
            assertEquals("Guláš (Tomův)", phone.text("SELECT name FROM recipes WHERE id = 'r-goulash'"))
        }
    }

    @Test
    fun whatAPhoneHadWhenItJoinedIsKeptForPhonesThatJoinLater() = runBlocking {
        a.setRecording(false)
        phoneA.addStore("s1", "Albert")
        a.setRecording(true)
        a.snapshotAll()
        assertEquals(1, a.flush("A"))
        // Phone B has seen it, but a phone that joins next week still needs it.
        assertEquals(0, a.compact(mapOf("B" to mapOf("A" to 1L))))
        assertEquals(1, a.opsFor(emptyMap()).size)
    }

    @Test
    fun aChangeMadeOfflineDoesNotWinOverALaterOne() = runBlocking {
        phoneA.addStore("s1", "Albert")
        a.flush("A")
        b.apply("B", a.opsFor(emptyMap()))
        // HH-5 from the user test: B changes the row while offline, A changes it a moment later and syncs at once.
        phoneB.sql("UPDATE stores SET name = 'Albert Centrum' WHERE id = 's1'")
        Thread.sleep(50)
        phoneA.sql("UPDATE stores SET name = 'Albert Hypermarket' WHERE id = 's1'")
        a.flush("A")
        // B is back on home Wi-Fi ten minutes later.
        val home = SyncStore(phoneB, Clock.offset(clock, Duration.ofMinutes(10)))
        home.flush("B")
        val fromB = home.opsFor(a.versionVector())
        val fromA = a.opsFor(home.versionVector())
        a.apply("A", fromB)
        home.apply("B", fromA)
        assertEquals("Albert Hypermarket", phoneA.text("SELECT name FROM stores WHERE id = 's1'"))
        assertEquals("Albert Hypermarket", phoneB.text("SELECT name FROM stores WHERE id = 's1'"))
    }

    @Test
    fun whoeverTookTheBoxLaterIsTold() = runBlocking {
        phoneA.sql("INSERT INTO boxes (id, code, storage, state, eatByDate, createdAt, updatedAt) VALUES ('box', 'AO1', 'FRIDGE', 'READY', '2026-11-09', 1, 1)")
        a.flush("A")
        b.apply("B", a.opsFor(emptyMap()))
        // B is offline and takes the box first; A takes it a moment later and syncs at once.
        phoneB.sql("UPDATE boxes SET state = 'EATEN', remainingFraction = 0 WHERE id = 'box'")
        Thread.sleep(50)
        phoneA.sql("UPDATE boxes SET state = 'EATEN', remainingFraction = 0 WHERE id = 'box'")
        a.flush("A")
        val home = SyncStore(phoneB, Clock.offset(clock, Duration.ofMinutes(10)))
        home.flush("B")
        val fromB = home.opsFor(a.versionVector())
        val fromA = a.opsFor(home.versionVector())
        // A22: the earlier take wins, so A (later) is told that B had already taken it; B is told nothing.
        assertEquals(listOf(TakeConflict("box", "B")), a.apply("A", fromB).conflicts)
        assertEquals(emptyList<TakeConflict>(), home.apply("B", fromA).conflicts)
    }

    @Test
    fun nothingIsRecordedOutsideAHousehold() = runBlocking {
        a.setRecording(false)
        phoneA.addStore("s1", "Albert")
        assertEquals(0, a.flush("A"))
        a.setRecording(true)
        a.snapshotAll()
        assertEquals(1, a.flush("A"))
    }
}

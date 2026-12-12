package com.calore.tracker.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class AppPrefsTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun defaultsAreCzechAndFirstRunIsPending() = runTest {
        val prefs = AppPrefs(store(backgroundScope))
        assertEquals(AppSettings(country = "CZ", currency = "CZK", firstRunDone = false), prefs.settings.first())
    }

    @Test
    fun changesAreStored() = runTest {
        val prefs = AppPrefs(store(backgroundScope))
        prefs.setFirstRunDone(true)
        prefs.setCountry("SK")
        prefs.setCurrency("EUR")
        assertEquals(AppSettings(country = "SK", currency = "EUR", firstRunDone = true), prefs.settings.first())
    }

    @Test
    fun boxesTakenFirstStayUntilAnswered() = runTest {
        val prefs = AppPrefs(store(backgroundScope))
        val c3 = TakenFirst("box-c3", "anna-phone")
        prefs.addTakenFirst(listOf(c3, TakenFirst("box-a1", "tom-phone")))
        prefs.addTakenFirst(listOf(c3))
        assertEquals(setOf(c3, TakenFirst("box-a1", "tom-phone")), prefs.settings.first().takenFirst)
        prefs.answeredTakenFirst(c3)
        assertEquals(setOf(TakenFirst("box-a1", "tom-phone")), prefs.settings.first().takenFirst)
    }

    // A real file on disk, written through Okio. In JVM unit tests Android's SDK_INT is 0, so DataStore's
    // java.io.File storage falls back to File.renameTo, which cannot replace an existing file on Windows: the
    // second write would fail there. Okio always moves with "replace existing". Phones (API 26+) are not
    // affected, and the instrumented tests cover the java.io.File storage on the device.
    private fun store(scope: CoroutineScope): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
            File(folder.root, "app_prefs.preferences_pb").toOkioPath()
        },
        scope = scope,
    )
}

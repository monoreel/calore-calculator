package com.calore.tracker.data.prefs

import androidx.datastore.core.DataStore
import androidx.datastore.core.okio.OkioStorage
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferencesSerializer
import com.calore.tracker.domain.cycle.AppLock
import com.calore.tracker.domain.cycle.Contraception
import com.calore.tracker.domain.cycle.CycleSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** M7.6: the app lock is stored on its own, so nothing but its own setter can change it. */
class CyclePrefsTest {

    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun thereIsNoLockAtFirst() = runTest {
        assertEquals(AppLock.OFF, CyclePrefs(store(backgroundScope)).settings.first().appLock)
    }

    @Test
    fun theLockIsStored() = runTest {
        val prefs = CyclePrefs(store(backgroundScope))
        prefs.setAppLock(AppLock.CYCLE)
        assertEquals(AppLock.CYCLE, prefs.settings.first().appLock)
        prefs.setAppLock(AppLock.APP)
        assertEquals(AppLock.APP, prefs.settings.first().appLock)
        prefs.setAppLock(AppLock.OFF)
        assertEquals(AppLock.OFF, prefs.settings.first().appLock)
    }

    /** A screen that still holds the settings from before the lock was set must not undo the lock. */
    @Test
    fun savingOtherSettingsFromAnOldCopyKeepsTheLock() = runTest {
        val prefs = CyclePrefs(store(backgroundScope))
        prefs.setEnabled(true)
        val oldCopy = prefs.settings.first()
        prefs.setAppLock(AppLock.CYCLE)

        prefs.save(oldCopy.copy(contraception = Contraception.entries.last()))

        val now = prefs.settings.first()
        assertEquals(AppLock.CYCLE, now.appLock)
        assertEquals(Contraception.entries.last(), now.contraception)
        assertTrue(now.enabled)
    }

    @Test
    fun saveDoesNotSetTheLock() = runTest {
        val prefs = CyclePrefs(store(backgroundScope))
        prefs.save(CycleSettings(enabled = true, appLock = AppLock.APP))
        assertEquals(AppLock.OFF, prefs.settings.first().appLock)
    }

    @Test
    fun switchingTrackingOnAndOffKeepsTheLockAndTheOtherSettings() = runTest {
        val prefs = CyclePrefs(store(backgroundScope))
        prefs.save(CycleSettings(enabled = true, pregnant = true))
        prefs.setAppLock(AppLock.CYCLE)
        prefs.setEnabled(false)
        assertEquals(CycleSettings(enabled = false, pregnant = true, appLock = AppLock.CYCLE), prefs.settings.first())
        prefs.setEnabled(true)
        assertEquals(CycleSettings(enabled = true, pregnant = true, appLock = AppLock.CYCLE), prefs.settings.first())
    }

    /** "Delete all cycle data" clears the health settings; the lock stays (M7.6). */
    @Test
    fun clearingTheHealthSettingsKeepsTheLock() = runTest {
        val prefs = CyclePrefs(store(backgroundScope))
        prefs.save(CycleSettings(enabled = true, pregnant = true))
        prefs.setAppLock(AppLock.APP)
        prefs.clearHealthSettings()
        assertEquals(CycleSettings(enabled = true, appLock = AppLock.APP), prefs.settings.first())
    }

    // Okio storage: see AppPrefsTest (plain file storage cannot replace a file on Windows in unit tests).
    private fun store(scope: CoroutineScope): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        storage = OkioStorage(FileSystem.SYSTEM, PreferencesSerializer) {
            File(folder.root, "cycle_prefs.preferences_pb").toOkioPath()
        },
        scope = scope,
    )
}

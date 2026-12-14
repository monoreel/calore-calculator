package com.calore.tracker.ui.cycle

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.android.ComposeNotIdleException
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.calore.tracker.CaloreApp
import com.calore.tracker.MainActivity
import com.calore.tracker.R
import com.calore.tracker.domain.cycle.AppLock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * M7.6: the lock closes every time the app leaves the screen and every time it is opened anew,
 * and locked content is not on the screen. (On a phone with a screen lock Android shows its unlock
 * window over the app during these tests; the tests never answer it.)
 */
@RunWith(AndroidJUnit4::class)
class AppLockTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val container get() = (context.applicationContext as CaloreApp).container
    private fun text(id: Int) = context.getString(id)
    private var wasEnabled = false
    private var lockBefore = AppLock.OFF

    @Before
    fun skipSetup() {
        runBlocking {
            container.memberRepository.ensureMe()
            container.appPrefs.setFirstRunDone(true)
            container.appPrefs.setCookingAsked()
            val settings = container.cycleRepository.settings.first()
            wasEnabled = settings.enabled
            lockBefore = settings.appLock
        }
    }

    @After
    fun restoreSettings() {
        runBlocking {
            container.cycleRepository.setAppLock(lockBefore)
            if (!wasEnabled) container.cycleRepository.saveSettings(container.cycleRepository.settings.first().copy(enabled = false))
        }
        container.appLock.lock()
    }

    /**
     * Whether a text is on the screen. On a slow phone the app can stay busy for a while right after
     * it opens (the first start fills the database); the question is then asked again by [waitFor].
     */
    private fun shows(id: Int) = try {
        compose.onAllNodesWithText(text(id)).fetchSemanticsNodes().isNotEmpty()
    } catch (e: ComposeNotIdleException) {
        false
    }

    private fun waitFor(id: Int) = compose.waitUntil(WAIT_MS) { shows(id) }

    @Test
    fun anAppOpenedAnewIsLocked() {
        container.appLock.unlock()
        ActivityScenario.launch(MainActivity::class.java).use {
            assertFalse("Opening the app must lock it", container.appLock.unlocked.value)
        }
    }

    @Test
    fun leavingTheScreenLocks() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            container.appLock.unlock()
            scenario.moveToState(Lifecycle.State.CREATED)
            assertFalse("Leaving the app must lock it", container.appLock.unlocked.value)
        }
    }

    @Test
    fun turningThePhoneKeepsItOpen() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            container.appLock.unlock()
            scenario.recreate()
            assertTrue("Turning the phone must not lock the app", container.appLock.unlocked.value)
        }
    }

    private fun lockTheWholeApp() = runBlocking {
        container.cycleRepository.setEnabled(true)
        container.cycleRepository.setAppLock(AppLock.APP)
    }

    @Test
    fun theLockedAppShowsOnlyTheLockScreen() {
        lockTheWholeApp()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(R.string.lock_text)
            compose.onNodeWithText(text(R.string.lock_text)).assertIsDisplayed()
            assertFalse(shows(R.string.nav_me))
        }
    }

    @Test
    fun unlockingOpensTheApp() {
        lockTheWholeApp()
        ActivityScenario.launch(MainActivity::class.java).use {
            waitFor(R.string.lock_text)
            container.appLock.unlock()
            waitFor(R.string.nav_me)
            assertFalse(shows(R.string.lock_text))
        }
    }

    /** Away and back, as with the Home button: the lock screen is there again, and nothing else. */
    @Test
    fun comingBackShowsTheLockScreenAgain() {
        lockTheWholeApp()
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            waitFor(R.string.lock_text)
            container.appLock.unlock()

            scenario.moveToState(Lifecycle.State.CREATED)
            assertFalse("Leaving the app must lock it", container.appLock.unlocked.value)
            scenario.moveToState(Lifecycle.State.RESUMED)

            waitFor(R.string.lock_text)
            compose.onNodeWithText(text(R.string.lock_text)).assertIsDisplayed()
            assertFalse(shows(R.string.nav_me))
        }
    }

    private companion object {
        const val WAIT_MS = 120_000L
    }
}

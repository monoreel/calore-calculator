package com.calore.tracker.ui.household

import android.content.Context
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.calore.tracker.R
import com.calore.tracker.data.db.CaloreDatabase
import com.calore.tracker.data.household.HouseholdKeys
import com.calore.tracker.data.household.HouseholdNetwork
import com.calore.tracker.data.household.HouseholdRepository
import com.calore.tracker.data.household.HouseholdSync
import com.calore.tracker.data.prefs.AppPrefs
import com.calore.tracker.data.prefs.SettingsStore
import com.calore.tracker.data.repository.MemberRepository
import com.calore.tracker.data.sync.SyncStore
import com.calore.tracker.notifications.Notifications
import com.calore.tracker.ui.theme.CaloreTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.Clock

/**
 * The household needs notifications (M11.5 the hub's notification, M11.7 requests and answers,
 * "this phone is the hub now"). Like reminders (M1.6), it must ask for the permission when the
 * user switches on something that needs it. The user test of December 2026 found that hub mode
 * never asked, so none of these notifications could show.
 */
@RunWith(AndroidJUnit4::class)
class HouseholdNotificationPermissionTest {

    @get:Rule
    val compose = createComposeRule()

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val clock = Clock.systemUTC()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val name = "notify-${System.nanoTime()}"
    private lateinit var db: CaloreDatabase
    private lateinit var household: HouseholdRepository
    private var hubService: Boolean? = null

    @Before
    fun setUp() {
        // The question only exists on Android 13+, and only while notifications are not allowed yet
        // (a fresh install of the app under test).
        assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !Notifications.canPost(context))
        db = Room.inMemoryDatabaseBuilder(context, CaloreDatabase::class.java).addCallback(CaloreDatabase.SyncCallback).build()
        val members = MemberRepository(
            memberDao = db.memberDao(),
            weightDao = db.weightDao(),
            legacySettings = SettingsStore(PreferenceDataStoreFactory.create { File(context.cacheDir, "test-$name-settings.preferences_pb") }),
            appPrefs = AppPrefs(PreferenceDataStoreFactory.create { File(context.cacheDir, "test-$name-app.preferences_pb") }),
            clock = clock,
        )
        household = HouseholdRepository(db.householdDao(), SyncStore(db, clock), HouseholdKeys(context, "test-$name"), members, clock)
        runBlocking { members.ensureMe() }
    }

    @After
    fun tearDown() {
        if (!::db.isInitialized) return
        runBlocking { household.leave() }
        household.hubMode = false
        scope.cancel()
    }

    @Test
    fun startingHubModeAsksForNotifications() {
        val sync = HouseholdSync(household, HouseholdNetwork(context), scope, clock) { }
        val viewModel = HouseholdViewModel(household, sync) { on -> hubService = on }
        compose.setContent {
            CaloreTheme { HouseholdScreen(onBack = {}, onJoin = {}, onOpenRequests = {}, viewModel = viewModel) }
        }

        compose.onNodeWithText(context.getString(R.string.household_create)).performClick()
        compose.onNode(hasSetTextAction()).performTextInput("Test family")
        compose.onNodeWithText(context.getString(R.string.household_next)).performClick()
        compose.onNodeWithText(context.getString(R.string.hub_explain_start)).performClick()

        compose.onNodeWithText(context.getString(R.string.notify_permission_title)).assertIsDisplayed()
        compose.onNodeWithText(context.getString(R.string.household_notify_permission_text)).assertIsDisplayed()

        // Saying "Not now" still starts the hub: the notifications are a help, not a condition.
        compose.onNodeWithText(context.getString(R.string.not_now)).performClick()
        compose.waitUntil(5_000) { hubService == true }
    }
}

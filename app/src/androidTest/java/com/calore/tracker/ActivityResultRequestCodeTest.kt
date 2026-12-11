package com.calore.tracker

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.core.app.ActivityCompat
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Every permission request (camera for the scanner and the household QR code, notifications for
 * reminders and timers) and every system screen with a result (the backup file pickers) goes through
 * the activity's ActivityResultRegistry, which uses request codes from 0x10000 up.
 *
 * MainActivity is a FragmentActivity (BiometricPrompt needs one). The old FragmentActivity that
 * androidx.biometric 1.1.0 brought (androidx.fragment 1.2.5) refused request codes above 16 bits,
 * so the app crashed the first time it asked for a permission or opened a file picker.
 */
@RunWith(AndroidJUnit4::class)
class ActivityResultRequestCodeTest {

    /** What ActivityResultRegistry hands out: codes start above 16 bits. */
    private val registryRequestCode = 0x10000 + 1

    @Before
    fun skipSetup() {
        runBlocking {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            val container = (context.applicationContext as CaloreApp).container
            container.memberRepository.ensureMe()
            container.appPrefs.setFirstRunDone(true)
        }
    }

    @Test
    fun permissionRequestCodesFromTheRegistryAreAccepted() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var refused: Throwable? = null
            scenario.onActivity { activity ->
                // ActivityCompat.requestPermissions runs exactly this check before asking Android.
                try {
                    (activity as? ActivityCompat.RequestPermissionsRequestCodeValidator)
                        ?.validateRequestPermissionsRequestCode(registryRequestCode)
                } catch (e: IllegalArgumentException) {
                    refused = e
                }
            }
            assertTrue("A permission request would crash the app: $refused", refused == null)
        }
    }

    @Test
    fun activityResultRequestCodesFromTheRegistryAreAccepted() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            var outcome: Throwable? = null
            scenario.onActivity { activity ->
                // An intent that nothing handles: a working activity gets as far as asking Android
                // and fails with "not found"; the old one refused the request code first.
                try {
                    @Suppress("DEPRECATION")
                    activity.startActivityForResult(Intent("com.calore.tracker.test.NOTHING_HANDLES_THIS"), registryRequestCode)
                } catch (e: ActivityNotFoundException) {
                    outcome = e
                } catch (e: IllegalArgumentException) {
                    outcome = e
                }
            }
            assertTrue("Opening a file picker would crash the app: $outcome", outcome is ActivityNotFoundException)
        }
    }
}

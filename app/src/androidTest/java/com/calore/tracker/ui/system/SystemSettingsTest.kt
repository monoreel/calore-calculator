package com.calore.tracker.ui.system

import android.app.admin.DevicePolicyManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * When only the phone's settings can allow something, Calore opens the page closest to the switch,
 * and falls back to pages every phone has.
 */
@RunWith(AndroidJUnit4::class)
class SystemSettingsTest {

    private val app = "com.calore.tracker.test.app"

    @Test
    fun notificationsOpenTheAppsNotificationPageFirst() {
        val pages = SystemSettings.notificationPages(app)
        assertEquals(Settings.ACTION_APP_NOTIFICATION_SETTINGS, pages.first().action)
        assertEquals(app, pages.first().getStringExtra(Settings.EXTRA_APP_PACKAGE))
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pages[1].action)
        assertEquals(Uri.parse("package:$app"), pages[1].data)
        assertEquals(Settings.ACTION_SETTINGS, pages.last().action)
    }

    @Test
    fun theAppPageIsThisAppsPage() {
        val pages = SystemSettings.appPages(app)
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pages.first().action)
        assertEquals(Uri.parse("package:$app"), pages.first().data)
        assertEquals(Settings.ACTION_SETTINGS, pages.last().action)
    }

    @Test
    fun theScreenLockOpensThePageThatSetsOne() {
        val actions = SystemSettings.screenLockPages().map { it.action }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) assertEquals(Settings.ACTION_BIOMETRIC_ENROLL, actions.first())
        assertTrue(DevicePolicyManager.ACTION_SET_NEW_PASSWORD in actions)
        assertEquals(listOf(Settings.ACTION_SECURITY_SETTINGS, Settings.ACTION_SETTINGS), actions.takeLast(2))
    }
}

package com.calore.tracker.ui.system

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL

/**
 * The phone's settings pages Calore sends the user to when only the settings can allow something.
 * Each list starts with the page closest to the switch the user needs and ends with a page every
 * phone has; the first page the phone can open is used.
 */
object SystemSettings {

    /** This app's notification page: the "Allow notifications" switch is on it. */
    fun notificationPages(packageName: String): List<Intent> = listOf(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
        appPage(packageName),
        Intent(Settings.ACTION_SETTINGS),
    )

    /**
     * This app's page in the settings. Android has no public page for one permission (the camera),
     * so the screen tells the user what to tap there.
     */
    fun appPages(packageName: String): List<Intent> = listOf(appPage(packageName), Intent(Settings.ACTION_SETTINGS))

    /** Where a screen lock (PIN, pattern, password) or a fingerprint or face is set up. */
    fun screenLockPages(): List<Intent> = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            add(Intent(Settings.ACTION_BIOMETRIC_ENROLL).putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, BIOMETRIC_WEAK or DEVICE_CREDENTIAL))
        }
        add(Intent(DevicePolicyManager.ACTION_SET_NEW_PASSWORD))
        add(Intent(Settings.ACTION_SECURITY_SETTINGS))
        add(Intent(Settings.ACTION_SETTINGS))
    }

    /**
     * Opens the first of [pages] the phone has; false when it has none. From a screen, the page
     * opens on top of Calore, so the Back button comes straight back to the place the user left.
     */
    fun open(context: Context, pages: List<Intent>): Boolean {
        val fromScreen = context.findActivity() != null
        for (page in pages) {
            if (!fromScreen) page.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(page)
                return true
            } catch (_: ActivityNotFoundException) {
                // Not on this phone: try the next page.
            } catch (_: SecurityException) {
                // A phone maker closed this page to apps: try the next page.
            }
        }
        return false
    }

    private fun appPage(packageName: String) =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))

    private fun Context.findActivity(): Activity? {
        var c: Context? = this
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }
}

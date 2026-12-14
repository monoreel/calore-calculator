package com.calore.tracker.notifications

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.app.ActivityCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.calore.tracker.R
import com.calore.tracker.domain.permission.PermissionOutcome
import com.calore.tracker.domain.permission.PermissionOutcomes
import com.calore.tracker.ui.system.SystemSettings

/**
 * Asks for permission to post notifications (Android 13+), with a short explanation first, and
 * only when the user switches on something that needs it (M1.6). Returns the function that
 * starts the request; [onResult] gets true when notifications can be shown. [text] says what the
 * notifications are for.
 *
 * When Android shows no question any more (the user refused it for good, or notifications are
 * switched off in the phone's settings), a window offers to open this app's notification page.
 * Coming back from there reads the permission again, so the thing the user switched on goes on.
 */
@Composable
fun rememberNotificationPermission(
    @StringRes text: Int = R.string.notify_permission_text,
    onResult: (Boolean) -> Unit,
): () -> Unit {
    val context = LocalContext.current
    val activity = LocalActivity.current
    val result by rememberUpdatedState(onResult)
    var explaining by rememberSaveable { mutableStateOf(false) }
    var offeringSettings by rememberSaveable { mutableStateOf(false) }
    var inSettings by rememberSaveable { mutableStateOf(false) }
    var explainBefore by rememberSaveable { mutableStateOf(false) }
    fun shouldExplain() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && activity != null &&
        ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val allowed = granted && Notifications.canPost(context)
        val outcome = PermissionOutcomes.of(allowed, explainBefore, shouldExplain())
        // A "no" the user tapped just now is an answer. No question at all needs the settings.
        if (outcome == PermissionOutcome.NOT_ASKED) offeringSettings = true else result(allowed)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        if (inSettings) {
            inSettings = false
            result(Notifications.canPost(context))
        }
    }

    if (explaining) {
        AlertDialog(
            onDismissRequest = {
                explaining = false
                result(false)
            },
            title = { Text(stringResource(R.string.notify_permission_title)) },
            text = { Text(stringResource(text)) },
            confirmButton = {
                TextButton(onClick = {
                    explaining = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        explainBefore = shouldExplain()
                        launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }) { Text(stringResource(R.string.notify_permission_allow)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    explaining = false
                    result(false)
                }) { Text(stringResource(R.string.not_now)) }
            },
        )
    }

    if (offeringSettings) {
        AlertDialog(
            onDismissRequest = {
                offeringSettings = false
                result(false)
            },
            title = { Text(stringResource(R.string.notify_settings_title)) },
            text = { Text(stringResource(R.string.notify_settings_text)) },
            confirmButton = {
                TextButton(onClick = {
                    offeringSettings = false
                    if (SystemSettings.open(context, SystemSettings.notificationPages(context.packageName))) {
                        inSettings = true
                    } else {
                        result(false)
                    }
                }) { Text(stringResource(R.string.open_settings)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    offeringSettings = false
                    result(false)
                }) { Text(stringResource(R.string.not_now)) }
            },
        )
    }

    return {
        when {
            Notifications.canPost(context) -> result(true)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU -> explaining = true
            // Older Android has no question: notifications were switched off in the phone's settings.
            else -> offeringSettings = true
        }
    }
}

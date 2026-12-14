package com.calore.tracker.ui.cycle

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.withResumed
import com.calore.tracker.R
import com.calore.tracker.ui.scanner.openSecuritySettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The app's lock state, provided by the activity. */
val LocalAppLock = staticCompositionLocalOf { AppLockState() }

/**
 * The app lock (M7.6): unlocked with the fingerprint or face, or the phone's PIN, pattern or
 * password. It locks again whenever the app leaves the screen, and every time the app is opened
 * anew. In memory only, and locked from the start.
 *
 * Screens read [unlocked] with `collectAsState()`, not the lifecycle-aware kind: that one stops
 * listening while the app is off the screen, so coming back would draw the open content once
 * more before the lock arrived.
 */
class AppLockState {
    private val open = MutableStateFlow(false)
    val unlocked: StateFlow<Boolean> = open.asStateFlow()

    fun unlock() {
        open.value = true
    }

    fun lock() {
        open.value = false
    }
}

object AppLocks {
    private const val AUTHENTICATORS = BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    /** A lock needs a screen lock (PIN, pattern, password) or a fingerprint or face on the phone. */
    fun canLock(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(AUTHENTICATORS) == BiometricManager.BIOMETRIC_SUCCESS

    /** Shows the system prompt; [onUnlocked] runs after a fingerprint, face, PIN, pattern or password. */
    fun prompt(activity: FragmentActivity, title: String, onUnlocked: () -> Unit) {
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) = onUnlocked()
            },
        )
        prompt.authenticate(BiometricPrompt.PromptInfo.Builder().setTitle(title).setAllowedAuthenticators(AUTHENTICATORS).build())
    }

    fun Context.findActivity(): FragmentActivity? {
        var c: Context? = this
        while (c is ContextWrapper) {
            if (c is FragmentActivity) return c
            c = c.baseContext
        }
        return null
    }
}

/**
 * Shown instead of locked content; asks to unlock right away and on the button. When the phone has
 * no screen lock any more, nothing can unlock: the screen says so and opens the page that sets one.
 */
@Composable
fun LockedContent(state: AppLockState, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val title = stringResource(R.string.lock_title)
    var canLock by remember { mutableStateOf(AppLocks.canLock(context)) }
    fun ask() {
        canLock = AppLocks.canLock(context)
        if (canLock) with(AppLocks) { context.findActivity() }?.let { AppLocks.prompt(it, title) { state.unlock() } }
    }
    // Ask once when the lock screen appears. It can appear while the app is still off the screen
    // (the lock closes as the app leaves), and Android shows its window only to an app in front.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(Unit) { lifecycle.withResumed { ask() } }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { canLock = AppLocks.canLock(context) }
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.lock_text), style = MaterialTheme.typography.bodyLarge)
        if (canLock) {
            Button(onClick = { ask() }) { Text(stringResource(R.string.lock_unlock)) }
        } else {
            Text(stringResource(R.string.lock_needs_screen_lock), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
            Button(onClick = { openSecuritySettings(context) }) { Text(stringResource(R.string.open_settings)) }
        }
    }
}

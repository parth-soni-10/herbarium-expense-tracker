package com.herbarium.app.ui.security

import android.content.Context
import android.content.ContextWrapper
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * A fingerprint (or face) that opens the apothecary instead of the PIN.
 * The PIN stays as the fallback: this only ever shortcuts the lock screen.
 */
object BiometricUnlock {

    private val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK

    /** True when the phone has a sensor and at least one fingerprint is enrolled. */
    fun isAvailable(context: Context): Boolean =
        BiometricManager.from(context).canAuthenticate(authenticators) ==
            BiometricManager.BIOMETRIC_SUCCESS

    /**
     * Shows the system prompt. Returns false when no prompt could be shown, so the
     * caller can fall back to the keypad without waiting.
     */
    fun prompt(
        context: Context,
        onSuccess: () -> Unit,
        onDismissed: () -> Unit,
    ): Boolean {
        val activity = context.findFragmentActivity() ?: return false
        if (!isAvailable(activity)) return false
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    onDismissed()
                }

                override fun onAuthenticationFailed() {
                    // A finger that does not match: the system prompt stays up for another try.
                }
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle("Open the apothecary")
                .setSubtitle("Touch the sensor with your fingerprint")
                .setNegativeButtonText("Use the PIN")
                .setAllowedAuthenticators(authenticators)
                .build(),
        )
        return true
    }
}

private fun Context.findFragmentActivity(): FragmentActivity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is FragmentActivity) return current
        current = current.baseContext
    }
    return null
}

package com.example.data.security

import android.app.KeyguardManager
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

data class DeviceAuthCapability(
    val hasBiometrics: Boolean = false,
    val hasDeviceCredential: Boolean = false,
    val summaryLabel: String = "Checking device security…"
) {
    val isAvailable: Boolean
        get() = hasBiometrics || hasDeviceCredential
}

object DeviceSecurityHelper {

    fun inspectCapability(context: Context): DeviceAuthCapability {
        val biometricManager = BiometricManager.from(context)
        val keyguard = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        val isDeviceSecure = keyguard?.isDeviceSecure == true

        val hasBiometrics = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            biometricManager.canAuthenticate(
                Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK
            ) == BiometricManager.BIOMETRIC_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            biometricManager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
        }

        val hasDeviceCredential = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            biometricManager.canAuthenticate(Authenticators.DEVICE_CREDENTIAL) ==
                BiometricManager.BIOMETRIC_SUCCESS || isDeviceSecure
        } else {
            isDeviceSecure
        }

        val label = when {
            hasBiometrics && hasDeviceCredential ->
                "Available: Fingerprint / Face & Device PIN / Pattern / Password"
            hasBiometrics ->
                "Available: Biometric authentication (Fingerprint / Face)"
            hasDeviceCredential ->
                "Available: Device PIN, Pattern, or Password"
            else ->
                "No system screen lock set up on this device (use Sonder 4-Digit Passcode or enable a lock in Android Settings)."
        }

        return DeviceAuthCapability(
            hasBiometrics = hasBiometrics,
            hasDeviceCredential = hasDeviceCredential,
            summaryLabel = label
        )
    }

    fun authenticate(
        activity: FragmentActivity,
        title: String,
        subtitle: String,
        onSuccess: () -> Unit,
        onCancelledOrError: (message: String?, wasCancelled: Boolean) -> Unit
    ) {
        val capability = inspectCapability(activity)
        if (!capability.isAvailable) {
            onCancelledOrError(
                "No device screen lock or biometric is enrolled. Set one up in Android Settings first.",
                false
            )
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    val cancelled = errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    onCancelledOrError(
                        if (cancelled) null else errString.toString(),
                        cancelled
                    )
                }

                override fun onAuthenticationFailed() {
                    // System BiometricPrompt keeps the sheet open and displays its own retry message.
                }
            }
        )

        val builder = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val authenticators = when {
                capability.hasBiometrics && capability.hasDeviceCredential ->
                    Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL
                capability.hasDeviceCredential ->
                    Authenticators.DEVICE_CREDENTIAL
                else ->
                    Authenticators.BIOMETRIC_STRONG or Authenticators.BIOMETRIC_WEAK
            }
            builder.setAllowedAuthenticators(authenticators)
            if ((authenticators and Authenticators.DEVICE_CREDENTIAL) == 0) {
                builder.setNegativeButtonText("Cancel")
            }
        } else {
            if (capability.hasDeviceCredential) {
                @Suppress("DEPRECATION")
                builder.setDeviceCredentialAllowed(true)
            } else {
                builder.setNegativeButtonText("Cancel")
            }
        }

        runCatching {
            prompt.authenticate(builder.build())
        }.onFailure { err ->
            onCancelledOrError(err.localizedMessage ?: "Unable to launch device authentication.", false)
        }
    }
}

tailrec fun Context?.findFragmentActivity(): FragmentActivity? = when (this) {
    is FragmentActivity -> this
    is ContextWrapper -> baseContext.findFragmentActivity()
    else -> null
}

tailrec fun Context?.findActivity(): android.app.Activity? = when (this) {
    is android.app.Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

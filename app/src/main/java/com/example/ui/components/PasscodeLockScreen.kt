package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Pin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLockMethod
import com.example.data.security.DeviceAuthCapability
import kotlinx.coroutines.delay

@Composable
fun PasscodeLockOverlay(
    lockMethod: AppLockMethod,
    deviceAuthCapability: DeviceAuthCapability,
    pinFailedAttempts: Int,
    pinLockoutUntilMillis: Long,
    deviceAuthError: String?,
    onRequestDeviceAuth: () -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    val supportsDeviceAuth = (lockMethod == AppLockMethod.DEVICE_SECURITY ||
        lockMethod == AppLockMethod.DEVICE_AND_PIN) && deviceAuthCapability.isAvailable
    val supportsPin = lockMethod == AppLockMethod.APP_PIN || lockMethod == AppLockMethod.DEVICE_AND_PIN

    var usePinMode by remember(lockMethod, supportsDeviceAuth) {
        mutableStateOf(!supportsDeviceAuth)
    }
    var entered by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val lockoutRemainingSec = ((pinLockoutUntilMillis - nowMillis) / 1000L).coerceAtLeast(0L)
    val isLockedOut = lockoutRemainingSec > 0L

    LaunchedEffect(pinLockoutUntilMillis) {
        while (System.currentTimeMillis() < pinLockoutUntilMillis) {
            nowMillis = System.currentTimeMillis()
            delay(500L)
        }
        nowMillis = System.currentTimeMillis()
    }

    // Automatically trigger system Fingerprint / Face / Device PIN prompt when lock screen opens
    LaunchedEffect(lockMethod, supportsDeviceAuth) {
        if (supportsDeviceAuth && !usePinMode) {
            onRequestDeviceAuth()
        }
    }

    LaunchedEffect(entered, isLockedOut) {
        if (!isLockedOut && entered.length == 4) {
            val ok = onVerifyPin(entered)
            if (ok) {
                errorMessage = null
                entered = ""
                onUnlocked()
            } else {
                val attemptsLeft = (5 - (pinFailedAttempts + 1)).coerceAtLeast(0)
                errorMessage = if (attemptsLeft == 0) {
                    "Too many attempts. Wait 30 seconds."
                } else {
                    "Incorrect passcode ($attemptsLeft attempt${if (attemptsLeft == 1) "" else "s"} left)."
                }
                entered = ""
            }
        }
    }

    val isGlassLock = com.example.ui.theme.LocalAppUiStyle.current.isGlassStyle
    com.example.ui.theme.SonderGlassBackdropHost(
        modifier = Modifier
            .fillMaxSize()
            .testTag("passcode_lock_screen")
    ) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = if (isGlassLock) Color.Transparent else MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 330.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (!usePinMode && deviceAuthCapability.hasBiometrics) {
                            Icons.Outlined.Fingerprint
                        } else {
                            Icons.Outlined.Lock
                        },
                        contentDescription = "Sonder locked",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Sonder",
                    style = MaterialTheme.typography.headlineLarge
                )
                Spacer(modifier = Modifier.height(6.dp))

                if (!usePinMode && supportsDeviceAuth) {
                    Text(
                        text = if (deviceAuthCapability.hasBiometrics) {
                            "Authenticate with Fingerprint, Face, or your Device PIN"
                        } else {
                            "Authenticate with your Device PIN, Pattern, or Password"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = deviceAuthError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.height(22.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = onRequestDeviceAuth,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_device_security_button")
                    ) {
                        Icon(
                            imageVector = if (deviceAuthCapability.hasBiometrics) {
                                Icons.Outlined.Fingerprint
                            } else {
                                Icons.Outlined.Lock
                            },
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Unlock with Device Security")
                    }

                    if (supportsPin) {
                        Spacer(modifier = Modifier.height(10.dp))
                        TextButton(
                            onClick = { usePinMode = true },
                            modifier = Modifier.testTag("unlock_switch_to_pin_button")
                        ) {
                            Icon(Icons.Outlined.Pin, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use 4-Digit Passcode Instead")
                        }
                    }
                } else {
                    Text(
                        text = "Enter your 4-digit passcode",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(24.dp))
                    PinDotsRow(
                        length = entered.length,
                        hasError = errorMessage != null || isLockedOut
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = when {
                            isLockedOut -> "Too many attempts. Try again in ${lockoutRemainingSec}s."
                            !errorMessage.isNullOrBlank() -> errorMessage!!
                            else -> ""
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.height(22.dp)
                    )

                    Spacer(modifier = Modifier.height(18.dp))
                    NumericPinKeypad(
                        enabled = !isLockedOut,
                        onDigit = { digit ->
                            if (!isLockedOut && entered.length < 4) {
                                errorMessage = null
                                entered += digit
                            }
                        },
                        onBackspace = {
                            if (entered.isNotEmpty()) entered = entered.dropLast(1)
                        }
                    )

                    if (supportsDeviceAuth) {
                        Spacer(modifier = Modifier.height(16.dp))
                        TextButton(
                            onClick = {
                                usePinMode = false
                                onRequestDeviceAuth()
                            },
                            modifier = Modifier.testTag("unlock_switch_to_biometric_button")
                        ) {
                            Icon(
                                Icons.Outlined.Fingerprint,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Use Biometrics / Device PIN")
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun PinSetupDialog(
    isUpdating: Boolean,
    onPinConfirmed: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var firstPin by remember { mutableStateOf<String?>(null) }
    var currentInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentInput) {
        if (currentInput.length == 4) {
            val existing = firstPin
            if (existing == null) {
                firstPin = currentInput
                currentInput = ""
                errorMessage = null
            } else if (existing == currentInput) {
                onPinConfirmed(currentInput)
            } else {
                errorMessage = "Passcodes didn't match. Try again."
                firstPin = null
                currentInput = ""
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when {
                    firstPin != null -> "Confirm Passcode"
                    isUpdating -> "New 4-Digit Passcode"
                    else -> "Set 4-Digit Passcode"
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (firstPin != null) {
                        "Re-enter your 4 digits to confirm."
                    } else {
                        "Protect your private mood journal with a 4-digit passcode."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                PinDotsRow(length = currentInput.length, hasError = errorMessage != null)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.height(18.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                NumericPinKeypad(
                    enabled = true,
                    onDigit = { digit ->
                        if (currentInput.length < 4) {
                            errorMessage = null
                            currentInput += digit
                        }
                    },
                    onBackspace = {
                        if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
                    },
                    compact = true
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PinVerifyDialog(
    title: String,
    subtitle: String,
    onVerifyPin: suspend (String) -> Boolean,
    onVerified: () -> Unit,
    onDismiss: () -> Unit
) {
    var currentInput by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentInput) {
        if (currentInput.length == 4) {
            val ok = onVerifyPin(currentInput)
            if (ok) {
                onVerified()
            } else {
                errorMessage = "Incorrect passcode. Please try again."
                currentInput = ""
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                PinDotsRow(length = currentInput.length, hasError = errorMessage != null)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMessage.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.height(18.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                NumericPinKeypad(
                    enabled = true,
                    onDigit = { digit ->
                        if (currentInput.length < 4) {
                            errorMessage = null
                            currentInput += digit
                        }
                    },
                    onBackspace = {
                        if (currentInput.isNotEmpty()) currentInput = currentInput.dropLast(1)
                    },
                    compact = true
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun PinDotsRow(length: Int, hasError: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        repeat(4) { index ->
            val filled = index < length
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            hasError -> MaterialTheme.colorScheme.error
                            filled -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (hasError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant,
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun NumericPinKeypad(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    compact: Boolean = false
) {
    val keySize = if (compact) 54.dp else 66.dp
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "DEL")
    )
    Column(
        modifier = Modifier.alpha(if (enabled) 1f else 0.4f),
        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 14.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(modifier = Modifier.size(keySize))
                        "DEL" -> Box(
                            modifier = Modifier
                                .size(keySize)
                                .clip(CircleShape)
                                .clickable(enabled = enabled, onClick = onBackspace)
                                .testTag("pin_key_backspace"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "Delete digit",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        else -> com.example.ui.theme.SonderStyledSubCard(
                            shape = CircleShape,
                            modifier = Modifier
                                .size(keySize)
                                .clip(CircleShape)
                                .clickable(enabled = enabled) { onDigit(key) }
                                .testTag("pin_key_$key")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

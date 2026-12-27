package com.example.ui.theme

import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import java.util.Locale

data class AmoledSupportInfo(
    val isLikelySupported: Boolean,
    val reason: String
)

/**
 * Best-effort OLED/AMOLED detection on Android. Android does not expose a single guaranteed
 * hardware API for panel chemistry, so we combine HDR display capability with common OEM/model
 * heuristics and let users override if their OLED panel isn't matched.
 */
object AmoledDisplayHelper {

    fun detectAmoledSupport(context: Context): AmoledSupportInfo {
        val hasHdr = runCatching {
            val dm = context.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
            val display: Display? = dm?.getDisplay(Display.DEFAULT_DISPLAY)
            display?.isHdr == true
        }.getOrDefault(false)

        if (hasHdr) {
            return AmoledSupportInfo(
                isLikelySupported = true,
                reason = "HDR display detected — ideal for True Black (#000000) power savings and contrast."
            )
        }

        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase(Locale.US)
        val model = Build.MODEL.orEmpty().lowercase(Locale.US)
        val device = Build.DEVICE.orEmpty().lowercase(Locale.US)

        val likelyOled = when {
            manufacturer.contains("google") && model.contains("pixel") -> true
            manufacturer.contains("samsung") && (
                model.startsWith("sm-s") || model.startsWith("sm-g") ||
                    model.startsWith("sm-n") || model.startsWith("sm-f") ||
                    model.startsWith("sm-a5") || model.startsWith("sm-a3") ||
                    model.startsWith("sm-a7") || model.contains("galaxy s") ||
                    model.contains("galaxy z")
                ) -> true
            manufacturer.contains("oneplus") -> true
            manufacturer.contains("nothing") -> true
            manufacturer.contains("asus") && (model.contains("zenfone") || model.contains("rog")) -> true
            manufacturer.contains("sony") && model.contains("xq-") -> true
            manufacturer.contains("motorola") && (model.contains("razr") || model.contains("edge")) -> true
            manufacturer.contains("xiaomi") && (device.contains("pro") || model.contains("ultra")) -> true
            else -> false
        }

        return if (likelyOled) {
            AmoledSupportInfo(
                isLikelySupported = true,
                reason = "OLED/AMOLED display likely supported on ${Build.MODEL}."
            )
        } else {
            AmoledSupportInfo(
                isLikelySupported = false,
                reason = "Could not confirm OLED/AMOLED on ${Build.MODEL}. You can still enable True Black manually below."
            )
        }
    }
}

/**
 * Converts any dark [ColorScheme] (standard, Dynamic Wallpaper, or Holiday Theme) to True Black
 * (#000000) for AMOLED displays while retaining subtle dark-gray card separation and outlines.
 */
fun ColorScheme.toTrueBlackAmoled(): ColorScheme = copy(
    background = Color.Black,
    surface = Color.Black,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF1A1A1A),
    surfaceContainerHighest = Color(0xFF222222),
    surfaceVariant = Color(0xFF161616),
    outlineVariant = outlineVariant.copy(alpha = 0.65f)
)

package com.example.tiles

import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R
import com.example.navigation.SonderDeepLink
import com.example.navigation.SonderShortcutAction

/**
 * Shared base for Sonder's Android Quick Settings (Control Panel) tiles.
 * All tiles act as calm, privacy-safe action launchers that delegate authentication to Sonder's
 * existing App Lock flow after opening.
 */
abstract class BaseSonderTileService(
    private val action: SonderShortcutAction,
    @StringRes private val labelRes: Int,
    @DrawableRes private val iconRes: Int,
    private val requestCode: Int
) : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.apply {
            state = Tile.STATE_INACTIVE
            label = getString(labelRes)
            icon = Icon.createWithResource(this@BaseSonderTileService, iconRes)
            updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        unlockAndRun {
            launchDestination()
        }
    }

    private fun launchDestination() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = SonderDeepLink.buildPendingIntent(
                context = this,
                action = action,
                requestCode = requestCode
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            val intent = SonderDeepLink.buildLaunchIntent(this, action)
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }
}

class TodayTileService : BaseSonderTileService(
    action = SonderShortcutAction.TODAY,
    labelRes = R.string.tile_today_label,
    iconRes = R.drawable.ic_shortcut_today,
    requestCode = 9101
)

class TemperatureCheckTileService : BaseSonderTileService(
    action = SonderShortcutAction.TEMP_CHECK,
    labelRes = R.string.tile_temp_check_label,
    iconRes = R.drawable.ic_shortcut_temp_check,
    requestCode = 9102
)

class EndOfDayTileService : BaseSonderTileService(
    action = SonderShortcutAction.END_OF_DAY,
    labelRes = R.string.tile_eod_label,
    iconRes = R.drawable.ic_shortcut_eod,
    requestCode = 9103
)

class NewJournalTileService : BaseSonderTileService(
    action = SonderShortcutAction.NEW_JOURNAL,
    labelRes = R.string.tile_journal_label,
    iconRes = R.drawable.ic_shortcut_journal,
    requestCode = 9104
)

class InsightsTileService : BaseSonderTileService(
    action = SonderShortcutAction.INSIGHTS,
    labelRes = R.string.tile_insights_label,
    iconRes = R.drawable.ic_shortcut_insights,
    requestCode = 9105
)

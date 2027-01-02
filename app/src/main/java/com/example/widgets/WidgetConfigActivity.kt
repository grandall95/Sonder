package com.example.widgets

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PreferencesRepository
import com.example.data.model.UserPreferences
import com.example.navigation.SonderShortcutAction
import com.example.ui.theme.SonderGlassBackdropHost
import com.example.ui.theme.SonderStyledCard
import com.example.ui.theme.SonderTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Reconfigurable per-widget customization screen launched from the Android home screen
 * widget picker or by long-pressing an existing Sonder widget and selecting Reconfigure.
 */
class WidgetConfigActivity : ComponentActivity() {

    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // Default to CANCELED if user backs out before saving.
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val kind = SonderWidgetUpdater.findKindForWidgetId(this, appWidgetId)
        val initialConfig = WidgetConfigStore.load(this, appWidgetId)

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            var prefs by remember { mutableStateOf<UserPreferences?>(null) }
            var config by remember { mutableStateOf(initialConfig) }

            LaunchedEffect(Unit) {
                prefs = PreferencesRepository(context).preferencesFlow.first()
            }

            val loadedPrefs = prefs ?: UserPreferences()
            SonderTheme(
                themeMode = loadedPrefs.themeMode,
                palette = loadedPrefs.colorPalette,
                uiStyle = loadedPrefs.uiStyle,
                glassStyleConfig = loadedPrefs.glassStyleConfig,
                holidayThemesAutoEnabled = loadedPrefs.holidayThemesAutoEnabled,
                holidayThemeOverride = loadedPrefs.holidayThemeOverride,
                amoledTrueBlackEnabled = loadedPrefs.amoledTrueBlackEnabled
            ) {
                SonderGlassBackdropHost {
                    WidgetConfigScreen(
                        kind = kind,
                        appPrefs = loadedPrefs,
                        config = config,
                        onConfigChange = { config = it.clamped() },
                        onCancel = { finish() },
                        onSave = {
                            scope.launch {
                                val safeConfig = config.clamped()
                                WidgetConfigStore.save(context, appWidgetId, safeConfig)
                                SonderWidgetUpdater.refreshWidget(context, appWidgetId, kind)
                                setResult(
                                    RESULT_OK,
                                    Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                                )
                                finish()
                            }
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WidgetConfigScreen(
    kind: SonderWidgetKind,
    appPrefs: UserPreferences,
    config: WidgetInstanceConfig,
    onConfigChange: (WidgetInstanceConfig) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val systemDark = isSystemInDarkTheme()

    val resolvedStyle = remember(appPrefs, config, systemDark) {
        WidgetThemeResolver.resolveStyle(
            prefs = appPrefs,
            config = config,
            systemDark = systemDark,
            context = context
        )
    }

    val previewBitmap = remember(resolvedStyle, kind) {
        val h = if (kind == SonderWidgetKind.QUICK_ACTIONS || kind == SonderWidgetKind.MICRO_ACTION) 76 else 128
        WidgetArtworkRenderer.renderCardBackground(
            widthPx = (320 * density).toInt(),
            heightPx = (h * density).toInt(),
            density = density,
            style = resolvedStyle
        ).asImageBitmap()
    }

    val hideDetails = WidgetThemeResolver.shouldHidePersonalData(appPrefs, config)

    Scaffold(
        containerColor = Color.Transparent,
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Text(
                        text = "Save Widget",
                        modifier = Modifier.padding(vertical = 4.dp),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
                    .statusBarsPadding(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Configure Widget",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${kind.displayName} · ${kind.defaultSizeLabel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onCancel) {
                            Icon(Icons.Default.Close, contentDescription = "Cancel")
                        }
                    }
                }

                item(key = "preview") {
                    val isCompact = kind == SonderWidgetKind.QUICK_ACTIONS || kind == SonderWidgetKind.MICRO_ACTION
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompact) 108.dp else 156.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(if (kind == SonderWidgetKind.MICRO_ACTION) 0.48f else 0.92f)
                                .height(if (isCompact) 68.dp else 124.dp)
                        ) {
                            Image(
                                bitmap = previewBitmap,
                                contentDescription = "Widget preview",
                                contentScale = ContentScale.FillBounds,
                                modifier = Modifier.fillMaxSize()
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val iconRes = if (kind == SonderWidgetKind.MICRO_ACTION) {
                                        SonderWidgetUpdater.iconResForAction(config.microAction)
                                    } else {
                                        SonderWidgetUpdater.iconResForAction(SonderShortcutAction.TEMP_CHECK)
                                    }
                                    Icon(
                                        painter = painterResource(iconRes),
                                        contentDescription = null,
                                        tint = Color(resolvedStyle.primaryColor),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (kind == SonderWidgetKind.MICRO_ACTION) {
                                            config.microAction.label
                                        } else {
                                            kind.displayName
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(resolvedStyle.onSurfaceColor)
                                    )
                                }
                                if (!isCompact) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = buildString {
                                            append(resolvedStyle.uiStyle.label)
                                            append(" · ")
                                            append(if (resolvedStyle.isDark) "Dark" else "Light")
                                            if (resolvedStyle.trueBlack) append(" OLED")
                                            resolvedStyle.holidayBadgeLabel?.let { append(" · $it") }
                                            if (hideDetails) append(" · Details hidden")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(resolvedStyle.onSurfaceVariantColor)
                                    )
                                }
                            }
                        }
                    }
                }

                if (kind == SonderWidgetKind.MICRO_ACTION) {
                    item(key = "micro_action") {
                        SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Shortcut Action", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SonderShortcutAction.entries.forEach { action ->
                                        FilterChip(
                                            selected = config.microAction == action,
                                            onClick = { onConfigChange(config.copy(microAction = action)) },
                                            label = { Text(action.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "ui_style") {
                    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("UI Style", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetUiStyleOverride.entries.forEach { style ->
                                    FilterChip(
                                        selected = config.uiStyle == style,
                                        onClick = { onConfigChange(config.copy(uiStyle = style)) },
                                        label = { Text(style.label) }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "theme_and_palette") {
                    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Theme Mode", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetThemeModeOverride.entries.forEach { mode ->
                                    FilterChip(
                                        selected = config.themeMode == mode,
                                        onClick = { onConfigChange(config.copy(themeMode = mode)) },
                                        label = { Text(mode.label) }
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        val next = when (config.amoledOverride) {
                                            null -> true
                                            true -> false
                                            false -> null
                                        }
                                        onConfigChange(config.copy(amoledOverride = next))
                                    },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("True Black (AMOLED)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = when (config.amoledOverride) {
                                            null -> "Following app setting"
                                            true -> "Forced on in Dark Mode"
                                            false -> "Forced off"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = config.amoledOverride ?: appPrefs.amoledTrueBlackEnabled,
                                    onCheckedChange = { checked ->
                                        onConfigChange(config.copy(amoledOverride = checked))
                                    }
                                )
                            }

                            Text("Color Palette", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetPaletteOverride.entries.forEach { palette ->
                                    val supported = palette != WidgetPaletteOverride.DYNAMIC_WALLPAPER ||
                                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                                    FilterChip(
                                        selected = config.palette == palette,
                                        enabled = supported,
                                        onClick = { onConfigChange(config.copy(palette = palette)) },
                                        label = { Text(palette.label) }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "holiday") {
                    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Holiday Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                WidgetHolidayOverride.entries.forEach { holiday ->
                                    FilterChip(
                                        selected = config.holiday == holiday,
                                        onClick = { onConfigChange(config.copy(holiday = holiday)) },
                                        label = { Text(holiday.label) }
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "opacity") {
                    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("Surface Opacity", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = "${(config.surfaceOpacity * 100).roundToInt()}%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = config.surfaceOpacity,
                                onValueChange = { onConfigChange(config.copy(surfaceOpacity = it)) },
                                valueRange = WidgetInstanceConfig.MIN_SURFACE_OPACITY..WidgetInstanceConfig.MAX_SURFACE_OPACITY
                            )
                        }
                    }
                }

                item(key = "privacy") {
                    SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text("Privacy", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            WidgetPrivacyMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = config.privacyMode == mode,
                                    onClick = { onConfigChange(config.copy(privacyMode = mode)) },
                                    label = { Text("${mode.label}") },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Text(
                                    text = mode.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

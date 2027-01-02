package com.example.ui.screens

import android.appwidget.AppWidgetManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.example.navigation.SonderShortcutAction
import com.example.ui.SonderUiState
import com.example.ui.theme.SonderStyledCard
import com.example.ui.theme.SonderStyledSubCard
import com.example.widgets.SonderWidgetKind
import com.example.widgets.SonderWidgetUpdater
import com.example.widgets.WidgetArtworkRenderer
import com.example.widgets.WidgetInstanceConfig
import com.example.widgets.WidgetThemeResolver

@Composable
fun WidgetsShortcutsScreen(
    state: SonderUiState,
    onLaunchAction: (SonderShortcutAction) -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val systemDark = isSystemInDarkTheme()
    val pinSupported = remember(context) {
        AppWidgetManager.getInstance(context)?.isRequestPinAppWidgetSupported == true
    }

    val defaultResolvedStyle = remember(state.preferences, systemDark) {
        WidgetThemeResolver.resolveStyle(
            prefs = state.preferences,
            config = WidgetInstanceConfig(),
            systemDark = systemDark,
            context = context
        )
    }

    val previewBannerBitmap = remember(defaultResolvedStyle) {
        WidgetArtworkRenderer.renderCardBackground(
            widthPx = (320 * density).toInt(),
            heightPx = (74 * density).toInt(),
            density = density,
            style = defaultResolvedStyle
        ).asImageBitmap()
    }

    SettingsDetailScaffold(
        title = "Widgets & Shortcuts",
        subtitle = "Home screen widgets, Quick Settings tiles & long-press links",
        listState = listState,
        onBack = onBack
    ) {
        item(key = "privacy_banner") {
            SonderStyledCard(accented = true, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (state.preferences.isAppLockEnabled) {
                                "Privacy Protection Active"
                            } else {
                                "App Lock Privacy Ready"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "When App Lock is on, widgets automatically hide mood levels, counts, and 7-day trends unless overridden per widget. Long-press any placed widget to customize its theme, UI style, opacity, or privacy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "widgets_section_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Home Screen Widgets",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "Currently previewing in ${defaultResolvedStyle.uiStyle.label} · ${state.preferences.colorPalette.label}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(SonderWidgetKind.entries, key = { "widget_${it.id}" }) { kind ->
            SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = kind.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Size: ${kind.defaultSizeLabel} · Resizable",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        FilledTonalButton(
                            onClick = {
                                val pinned = SonderWidgetUpdater.requestPinWidget(context, kind)
                                if (!pinned) {
                                    onShowMessage("Long-press your home screen and choose Widgets → Sonder to add ${kind.displayName}.")
                                }
                            },
                            enabled = pinSupported
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PushPin,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pin")
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        Image(
                            bitmap = previewBannerBitmap,
                            contentDescription = null,
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize()
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val iconAction = when (kind) {
                                SonderWidgetKind.DAILY_HUB -> SonderShortcutAction.TODAY
                                SonderWidgetKind.QUICK_ACTIONS -> SonderShortcutAction.TEMP_CHECK
                                SonderWidgetKind.MOOD_PULSE -> SonderShortcutAction.INSIGHTS
                                SonderWidgetKind.REFLECTION_PROMPT -> SonderShortcutAction.NEW_JOURNAL
                                SonderWidgetKind.MICRO_ACTION -> SonderShortcutAction.TEMP_CHECK
                            }
                            Icon(
                                painter = painterResource(SonderWidgetUpdater.iconResForAction(iconAction)),
                                contentDescription = null,
                                tint = Color(defaultResolvedStyle.primaryColor),
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = kind.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(defaultResolvedStyle.onSurfaceColor),
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }

        item(key = "tiles_section") {
            SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Quick Settings Tiles",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Text(
                        text = "Swipe down twice from the top of your screen, tap Edit, and drag any of these 5 Sonder tiles into your Quick Settings panel:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SonderShortcutAction.entries.forEach { action ->
                        SonderStyledSubCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    painter = painterResource(SonderWidgetUpdater.iconResForAction(action)),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = action.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onLaunchAction(action) }) {
                                    Text("Open")
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "shortcuts_section") {
            SonderStyledCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "App Icon Shortcuts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Press and hold the Sonder icon on your home screen or app drawer for instant access to Temperature Check, End-of-Day Reflection, New Journal Entry, and Insights. Drag any shortcut onto your home screen to pin it.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

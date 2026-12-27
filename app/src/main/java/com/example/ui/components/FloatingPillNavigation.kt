package com.example.ui.components

import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUiStyle
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.LocalGlassStyleConfig
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalIsPowerSaveMode
import com.example.ui.theme.LocalIsTrueBlackAmoled
import kotlin.math.roundToInt

/** Bottom padding recommended for scrollable tab content so nothing hides under the floating pill bar. */
val SonderFloatingNavBottomClearance = 104.dp

@Immutable
data class SonderNavDestination(
    val id: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

/**
 * Modern floating pill-shaped bottom navigation bar.
 * - Stays cleanly above the system gesture bar without interfering with list content (paired with bottom clearance).
 * - Supports both tapping and horizontal slide-to-switch across tabs.
 * - While sliding, a preview pill tracks the finger with subtle haptic ticks; the actual tab switch
 *   only takes effect when the user lifts their finger.
 * - Adapts seamlessly to Material 3, OneUI, Frosted Glass, and Liquid Glass UI styles.
 */
@Composable
fun SonderFloatingPillBar(
    destinations: List<SonderNavDestination>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (destinations.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val pillShape = RoundedCornerShape(999.dp)

    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)
    var isDragging by remember { mutableStateOf(false) }
    var dragHoverIndex by remember { mutableIntStateOf(selectedIndex) }
    val activeIndex = if (isDragging) dragHoverIndex else selectedIndex

    val (containerBrush, borderBrush, elevation) = rememberFloatingNavSurfaceStyle()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(elevation = elevation, shape = pillShape, clip = false)
                .clip(pillShape)
                .border(width = 1.dp, brush = borderBrush, shape = pillShape)
                .pointerInput(destinations.size) {
                    var currentHovered = latestSelectedIndex
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val itemWidthPx = (size.width.toFloat() / destinations.size.coerceAtLeast(1)).coerceAtLeast(1f)
                            val idx = (offset.x / itemWidthPx).toInt().coerceIn(0, destinations.lastIndex)
                            currentHovered = idx
                            dragHoverIndex = idx
                            isDragging = true
                        },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val itemWidthPx = (size.width.toFloat() / destinations.size.coerceAtLeast(1)).coerceAtLeast(1f)
                            val idx = (change.position.x / itemWidthPx).toInt().coerceIn(0, destinations.lastIndex)
                            if (idx != currentHovered) {
                                currentHovered = idx
                                dragHoverIndex = idx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val committed = currentHovered.coerceIn(0, destinations.lastIndex)
                            isDragging = false
                            if (committed != latestSelectedIndex) {
                                latestOnSelectIndex(committed)
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            currentHovered = latestSelectedIndex
                            dragHoverIndex = latestSelectedIndex
                        }
                    )
                }
        ) {
            val slotWidth = maxWidth / destinations.size
            val slotWidthPx = with(density) { slotWidth.toPx() }
            val padPx = with(density) { 5.dp.toPx() }
            val indicatorOffsetX by animateFloatAsState(
                targetValue = activeIndex * slotWidthPx + padPx,
                animationSpec = SonderMotion.FastSpringFloat,
                label = "pill_indicator_x"
            )
            val indicatorScale by animateFloatAsState(
                targetValue = if (isDragging) 1.04f else 1f,
                animationSpec = SonderMotion.FastSpringFloat,
                label = "pill_indicator_scale"
            )

            // Backing surface layer (gets RenderEffect blur on glass modes without blurring foreground text/icons)
            val uiStyle = LocalAppUiStyle.current
            val glassConfig = LocalGlassStyleConfig.current
            val powerSave = LocalIsPowerSaveMode.current
            val backingBlur = remember(uiStyle, glassConfig.blurIntensity, powerSave) {
                if (uiStyle.isGlassStyle && !powerSave && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val r = (10f + glassConfig.blurIntensity * 28f).coerceIn(1f, 60f)
                    AndroidRenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP).asComposeRenderEffect()
                } else null
            }

            Box(
                modifier = Modifier
                    .matchParentSize()
                    .then(
                        if (backingBlur != null) {
                            Modifier.graphicsLayer { renderEffect = backingBlur }
                        } else Modifier
                    )
                    .background(containerBrush)
            )

            // Animated sliding pill indicator
            Box(
                modifier = Modifier
                    .offset { IntOffset(indicatorOffsetX.roundToInt(), padPx.roundToInt()) }
                    .width(slotWidth - 10.dp)
                    .fillMaxHeight()
                    .padding(bottom = 10.dp)
                    .graphicsLayer {
                        scaleX = indicatorScale
                        scaleY = indicatorScale
                    }
                    .clip(pillShape)
                    .background(
                        if (isDragging) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f)
                        }
                    )
            )

            // Destination items
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { idx, dest ->
                    val isActive = idx == activeIndex
                    val tint by animateColorAsState(
                        targetValue = if (isActive) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        label = "nav_item_tint_$idx"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isActive) 1.08f else 0.96f,
                        animationSpec = SonderMotion.FastSpringFloat,
                        label = "nav_icon_scale_$idx"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab
                            ) {
                                if (idx != selectedIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectIndex(idx)
                                }
                            }
                            .semantics {
                                selected = idx == selectedIndex
                                role = Role.Tab
                                contentDescription = dest.label
                            }
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = if (isActive) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Matching vertical floating pill rail for wide screens / tablets (≥ 600dp).
 * Supports tap and vertical slide-to-switch (committing on finger lift).
 */
@Composable
fun SonderFloatingPillRail(
    destinations: List<SonderNavDestination>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (destinations.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val pillShape = RoundedCornerShape(36.dp)

    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)
    var isDragging by remember { mutableStateOf(false) }
    var dragHoverIndex by remember { mutableIntStateOf(selectedIndex) }
    val activeIndex = if (isDragging) dragHoverIndex else selectedIndex

    val (containerBrush, borderBrush, elevation) = rememberFloatingNavSurfaceStyle()
    val slotHeight = 68.dp
    val railHeight = slotHeight * destinations.size + 16.dp
    val slotHeightPx = with(density) { slotHeight.toPx() }
    val padPx = with(density) { 8.dp.toPx() }

    val indicatorOffsetY by animateDpAsState(
        targetValue = (slotHeight * activeIndex) + 8.dp,
        animationSpec = SonderMotion.FastSpringFloat.let {
            androidx.compose.animation.core.spring(dampingRatio = 0.84f, stiffness = 540f)
        },
        label = "rail_indicator_y"
    )

    Box(
        modifier = modifier
            .fillMaxHeight()
            .padding(start = 14.dp, end = 6.dp, top = 16.dp, bottom = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(78.dp)
                .height(railHeight)
                .shadow(elevation = elevation, shape = pillShape, clip = false)
                .clip(pillShape)
                .background(containerBrush)
                .border(width = 1.dp, brush = borderBrush, shape = pillShape)
                .pointerInput(destinations.size) {
                    var currentHovered = latestSelectedIndex
                    detectVerticalDragGestures(
                        onDragStart = { offset ->
                            val idx = ((offset.y - padPx) / slotHeightPx.coerceAtLeast(1f)).toInt().coerceIn(0, destinations.lastIndex)
                            currentHovered = idx
                            dragHoverIndex = idx
                            isDragging = true
                        },
                        onVerticalDrag = { change, _ ->
                            change.consume()
                            val idx = ((change.position.y - padPx) / slotHeightPx.coerceAtLeast(1f)).toInt().coerceIn(0, destinations.lastIndex)
                            if (idx != currentHovered) {
                                currentHovered = idx
                                dragHoverIndex = idx
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                        onDragEnd = {
                            val committed = currentHovered.coerceIn(0, destinations.lastIndex)
                            isDragging = false
                            if (committed != latestSelectedIndex) {
                                latestOnSelectIndex(committed)
                            }
                        },
                        onDragCancel = {
                            isDragging = false
                            currentHovered = latestSelectedIndex
                            dragHoverIndex = latestSelectedIndex
                        }
                    )
                }
        ) {
            Box(
                modifier = Modifier
                    .offset(x = 8.dp, y = indicatorOffsetY)
                    .size(width = 62.dp, height = slotHeight - 8.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                destinations.forEachIndexed { idx, dest ->
                    val isActive = idx == activeIndex
                    val tint = if (isActive) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(slotHeight)
                            .clip(RoundedCornerShape(28.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab
                            ) {
                                if (idx != selectedIndex) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectIndex(idx)
                                }
                            }
                            .semantics {
                                selected = idx == selectedIndex
                                role = Role.Tab
                                contentDescription = dest.label
                            }
                            .testTag(dest.testTag),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isActive) dest.selectedIcon else dest.unselectedIcon,
                                contentDescription = null,
                                tint = tint,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = dest.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Medium,
                                color = tint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun rememberFloatingNavSurfaceStyle(): Triple<Brush, Brush, androidx.compose.ui.unit.Dp> {
    val uiStyle = LocalAppUiStyle.current
    val glassConfig = LocalGlassStyleConfig.current
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current

    return remember(uiStyle, glassConfig, scheme, isDark, trueBlack) {
        when (uiStyle) {
            AppUiStyle.MATERIAL_3 -> {
                val base = if (trueBlack) Color(0xFF141416) else scheme.surfaceContainerHigh
                Triple(
                    Brush.verticalGradient(listOf(base.copy(alpha = 0.96f), base.copy(alpha = 0.96f))),
                    Brush.verticalGradient(listOf(scheme.outlineVariant.copy(alpha = 0.6f), scheme.outlineVariant.copy(alpha = 0.4f))),
                    8.dp
                )
            }
            AppUiStyle.ONE_UI -> {
                val base = if (trueBlack) Color(0xFF18181B) else if (isDark) scheme.surfaceContainerHighest else scheme.surfaceContainerLowest
                Triple(
                    Brush.verticalGradient(listOf(base.copy(alpha = 0.98f), base.copy(alpha = 0.98f))),
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
                    10.dp
                )
            }
            AppUiStyle.FROSTED_GLASS,
            AppUiStyle.LIQUID_GLASS -> {
                val isLiquid = uiStyle == AppUiStyle.LIQUID_GLASS
                val alpha = (glassConfig.transparency + 0.06f).coerceIn(0.45f, 0.94f)
                val base = if (trueBlack) Color(0xFF101014) else if (isDark) scheme.surfaceContainerHigh else Color.White
                val rimTop = Color.White.copy(alpha = (glassConfig.specularHighlight * if (isDark) 0.42f else 0.85f).coerceIn(0.15f, 0.9f))
                val rimBottom = if (isLiquid) {
                    scheme.primary.copy(alpha = (glassConfig.specularHighlight * 0.45f).coerceIn(0.1f, 0.6f))
                } else {
                    scheme.outlineVariant.copy(alpha = 0.4f)
                }
                Triple(
                    Brush.linearGradient(
                        listOf(
                            base.copy(alpha = alpha),
                            scheme.primaryContainer.copy(alpha = (alpha * (0.28f + glassConfig.tintStrength * 0.3f)).coerceIn(0.15f, 0.55f))
                        )
                    ),
                    Brush.linearGradient(listOf(rimTop, rimBottom)),
                    if (isLiquid) 14.dp else 10.dp
                )
            }
        }
    }
}

package com.example.ui.components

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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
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
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUiStyle
import com.example.ui.theme.GlassOpticalBackdropLayer
import com.example.ui.theme.LocalAmbientBackdropState
import com.example.ui.theme.LocalAppUiStyle
import com.example.ui.theme.LocalGlassStyleConfig
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalIsPowerSaveMode
import com.example.ui.theme.LocalIsTrueBlackAmoled
import com.example.ui.theme.LocalScreenBackdropState
import com.example.ui.theme.rememberGlassRimBrush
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
 * - In Frosted Glass & Liquid Glass modes, samples the real live scrolling screen content underneath
 *   using [LocalScreenBackdropState] for true Gaussian frosted blur or SDF optical lens refraction.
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
    val uiStyle = LocalAppUiStyle.current
    val glassConfig = LocalGlassStyleConfig.current
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current
    val powerSave = LocalIsPowerSaveMode.current
    val screenBackdrop = LocalScreenBackdropState.current ?: LocalAmbientBackdropState.current
    val isGlass = uiStyle.isGlassStyle
    val isLiquid = uiStyle == AppUiStyle.LIQUID_GLASS
    val pillCornerDp = 33.dp
    val pillShape = RoundedCornerShape(999.dp)

    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)
    var isDragging by remember { mutableStateOf(false) }
    var dragHoverIndex by remember { mutableIntStateOf(selectedIndex) }
    val activeIndex = if (isDragging) dragHoverIndex else selectedIndex

    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val (containerBrush, solidBorderBrush, solidElevation) = rememberFloatingNavSurfaceStyle()
    val glassRimBrush = rememberGlassRimBrush(uiStyle, glassConfig, isDark)
    val activeBorderBrush = if (isGlass) glassRimBrush else solidBorderBrush
    val activeElevation = when {
        !isGlass -> solidElevation
        trueBlack -> 0.dp
        isLiquid -> if (isDark) 12.dp else 16.dp
        else -> if (isDark) 8.dp else 12.dp
    }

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
                .shadow(
                    elevation = activeElevation,
                    shape = pillShape,
                    clip = false,
                    ambientColor = if (isDark) Color.Black.copy(alpha = 0.55f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.20f),
                    spotColor = if (isDark) Color.Black.copy(alpha = 0.60f) else Color.Black.copy(alpha = 0.18f)
                )
                .clip(pillShape)
                .onGloballyPositioned { coords ->
                    originInRoot = coords.positionInRoot()
                    sizePx = coords.size
                }
                .border(
                    width = if (isLiquid) 1.25.dp else 1.dp,
                    brush = activeBorderBrush,
                    shape = pillShape
                )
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
                targetValue = if (isDragging) 1.07f else 1f,
                animationSpec = SonderMotion.FastSpringFloat,
                label = "pill_indicator_scale"
            )

            // Backing surface layer: real live optical glass vs solid tonal surface
            if (isGlass) {
                GlassOpticalBackdropLayer(
                    backdropState = screenBackdrop,
                    style = uiStyle,
                    config = glassConfig,
                    cornerRadiusDp = pillCornerDp,
                    elementOriginInRoot = originInRoot,
                    elementSizePx = sizePx,
                    isDark = isDark,
                    trueBlack = trueBlack,
                    powerSave = powerSave,
                    isFloatingNav = true,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(containerBrush)
                )
            }

            // Animated sliding pill indicator (glossy liquid lens droplet in Liquid Glass; soft frosted capsule in Frosted)
            val indicatorModifier = Modifier
                .offset { IntOffset(indicatorOffsetX.roundToInt(), padPx.roundToInt()) }
                .width(slotWidth - 10.dp)
                .fillMaxHeight()
                .padding(bottom = 10.dp)
                .graphicsLayer {
                    scaleX = indicatorScale
                    scaleY = indicatorScale
                }
                .clip(pillShape)

            if (isGlass) {
                val indicatorFill = if (isLiquid) {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) (if (isDragging) 0.28f else 0.20f) else (if (isDragging) 0.72f else 0.56f)),
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) (if (isDragging) 0.34f else 0.24f) else (if (isDragging) 0.44f else 0.30f)),
                            Color.White.copy(alpha = if (isDark) 0.08f else 0.24f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDragging) 0.72f else 0.56f),
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDragging) 0.58f else 0.42f)
                        )
                    )
                }
                val indicatorRim = if (isLiquid) {
                    Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.70f else 0.96f),
                            MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.28f else 0.25f),
                            Color.White.copy(alpha = if (isDark) 0.36f else 0.70f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (isDark) 0.40f else 0.78f),
                            Color.White.copy(alpha = if (isDark) 0.08f else 0.22f)
                        )
                    )
                }
                Box(
                    modifier = indicatorModifier
                        .background(indicatorFill)
                        .border(width = if (isLiquid) 1.dp else 0.75.dp, brush = indicatorRim, shape = pillShape)
                )
            } else {
                Box(
                    modifier = indicatorModifier
                        .background(
                            if (isDragging) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f)
                            }
                        )
                )
            }

            // Destination items
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { idx, dest ->
                    val isActive = idx == activeIndex
                    val tint by animateColorAsState(
                        targetValue = if (isActive) {
                            if (isLiquid && isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            if (isGlass && isDark) Color.White.copy(alpha = 0.80f) else MaterialTheme.colorScheme.onSurfaceVariant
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
 * Supports tap and vertical slide-to-switch (committing on finger lift) and real Frosted/Liquid Glass optics.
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
    val uiStyle = LocalAppUiStyle.current
    val glassConfig = LocalGlassStyleConfig.current
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current
    val powerSave = LocalIsPowerSaveMode.current
    val backdropState = LocalScreenBackdropState.current ?: LocalAmbientBackdropState.current
    val isGlass = uiStyle.isGlassStyle
    val isLiquid = uiStyle == AppUiStyle.LIQUID_GLASS
    val railCornerDp = 36.dp
    val pillShape = RoundedCornerShape(railCornerDp)

    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)
    var isDragging by remember { mutableStateOf(false) }
    var dragHoverIndex by remember { mutableIntStateOf(selectedIndex) }
    val activeIndex = if (isDragging) dragHoverIndex else selectedIndex

    var originInRoot by remember { mutableStateOf(Offset.Zero) }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    val (containerBrush, solidBorderBrush, solidElevation) = rememberFloatingNavSurfaceStyle()
    val glassRimBrush = rememberGlassRimBrush(uiStyle, glassConfig, isDark)
    val activeBorderBrush = if (isGlass) glassRimBrush else solidBorderBrush
    val activeElevation = when {
        !isGlass -> solidElevation
        trueBlack -> 0.dp
        isLiquid -> 14.dp
        else -> 10.dp
    }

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
                .shadow(elevation = activeElevation, shape = pillShape, clip = false)
                .clip(pillShape)
                .onGloballyPositioned { coords ->
                    originInRoot = coords.positionInRoot()
                    sizePx = coords.size
                }
                .border(
                    width = if (isLiquid) 1.25.dp else 1.dp,
                    brush = activeBorderBrush,
                    shape = pillShape
                )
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
            if (isGlass) {
                GlassOpticalBackdropLayer(
                    backdropState = backdropState,
                    style = uiStyle,
                    config = glassConfig,
                    cornerRadiusDp = railCornerDp,
                    elementOriginInRoot = originInRoot,
                    elementSizePx = sizePx,
                    isDark = isDark,
                    trueBlack = trueBlack,
                    powerSave = powerSave,
                    isFloatingNav = true,
                    modifier = Modifier.matchParentSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(containerBrush)
                )
            }

            val indicatorShape = RoundedCornerShape(28.dp)
            Box(
                modifier = Modifier
                    .offset(x = 8.dp, y = indicatorOffsetY)
                    .size(width = 62.dp, height = slotHeight - 8.dp)
                    .clip(indicatorShape)
                    .then(
                        if (isGlass) {
                            Modifier
                                .background(
                                    if (isLiquid) {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = if (isDark) 0.24f else 0.62f),
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.26f else 0.34f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.64f),
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.48f)
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = if (isLiquid) 1.dp else 0.75.dp,
                                    color = Color.White.copy(alpha = if (isDark) 0.45f else 0.78f),
                                    shape = indicatorShape
                                )
                        } else {
                            Modifier.background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f))
                        }
                    )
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
                        if (isLiquid && isDark) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        if (isGlass && isDark) Color.White.copy(alpha = 0.80f) else MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(slotHeight)
                            .clip(indicatorShape)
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
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current

    return remember(uiStyle, scheme, isDark, trueBlack) {
        when (uiStyle) {
            AppUiStyle.ONE_UI -> {
                val base = if (trueBlack) Color(0xFF18181B) else if (isDark) scheme.surfaceContainerHighest else scheme.surfaceContainerLowest
                Triple(
                    Brush.verticalGradient(listOf(base.copy(alpha = 0.98f), base.copy(alpha = 0.98f))),
                    Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent)),
                    10.dp
                )
            }
            else -> {
                val base = if (trueBlack) Color(0xFF141416) else scheme.surfaceContainerHigh
                Triple(
                    Brush.verticalGradient(listOf(base.copy(alpha = 0.96f), base.copy(alpha = 0.96f))),
                    Brush.verticalGradient(listOf(scheme.outlineVariant.copy(alpha = 0.6f), scheme.outlineVariant.copy(alpha = 0.4f))),
                    8.dp
                )
            }
        }
    }
}

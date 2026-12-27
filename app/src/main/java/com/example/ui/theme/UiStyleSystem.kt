package com.example.ui.theme

import android.content.Context
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppUiStyle
import com.example.data.model.GlassStyleConfig

@Immutable
data class UiStyleMetrics(
    val style: AppUiStyle = AppUiStyle.MATERIAL_3,
    val cardCornerRadius: Dp = 22.dp,
    val innerCornerRadius: Dp = 16.dp,
    val cardPadding: Dp = 18.dp,
    val sectionSpacing: Dp = 16.dp,
    val borderWidth: Dp = 1.dp,
    val useFlatTonalSurface: Boolean = false,
    val useGenerousHeader: Boolean = false,
    val usePillControls: Boolean = false
)

val LocalAppUiStyle = staticCompositionLocalOf { AppUiStyle.MATERIAL_3 }
val LocalGlassStyleConfig = staticCompositionLocalOf { GlassStyleConfig() }
val LocalUiStyleMetrics = staticCompositionLocalOf { UiStyleMetrics() }
val LocalIsPowerSaveMode = staticCompositionLocalOf { false }

fun metricsForUiStyle(style: AppUiStyle): UiStyleMetrics = when (style) {
    AppUiStyle.MATERIAL_3 -> UiStyleMetrics(
        style = style,
        cardCornerRadius = 22.dp,
        innerCornerRadius = 16.dp,
        cardPadding = 18.dp,
        sectionSpacing = 16.dp,
        borderWidth = 1.dp,
        useFlatTonalSurface = false,
        useGenerousHeader = false,
        usePillControls = false
    )
    AppUiStyle.ONE_UI -> UiStyleMetrics(
        style = style,
        cardCornerRadius = 28.dp,
        innerCornerRadius = 20.dp,
        cardPadding = 20.dp,
        sectionSpacing = 18.dp,
        borderWidth = 0.dp,
        useFlatTonalSurface = true,
        useGenerousHeader = true,
        usePillControls = true
    )
    AppUiStyle.FROSTED_GLASS -> UiStyleMetrics(
        style = style,
        cardCornerRadius = 24.dp,
        innerCornerRadius = 18.dp,
        cardPadding = 18.dp,
        sectionSpacing = 16.dp,
        borderWidth = 1.dp,
        useFlatTonalSurface = false,
        useGenerousHeader = false,
        usePillControls = true
    )
    AppUiStyle.LIQUID_GLASS -> UiStyleMetrics(
        style = style,
        cardCornerRadius = 28.dp,
        innerCornerRadius = 20.dp,
        cardPadding = 18.dp,
        sectionSpacing = 16.dp,
        borderWidth = 1.25.dp,
        useFlatTonalSurface = false,
        useGenerousHeader = true,
        usePillControls = true
    )
}

fun shapesForUiStyle(style: AppUiStyle): Shapes = when (style) {
    AppUiStyle.MATERIAL_3 -> SonderShapes
    AppUiStyle.ONE_UI -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(24.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp)
    )
    AppUiStyle.FROSTED_GLASS -> Shapes(
        extraSmall = RoundedCornerShape(10.dp),
        small = RoundedCornerShape(14.dp),
        medium = RoundedCornerShape(20.dp),
        large = RoundedCornerShape(24.dp),
        extraLarge = RoundedCornerShape(32.dp)
    )
    AppUiStyle.LIQUID_GLASS -> Shapes(
        extraSmall = RoundedCornerShape(12.dp),
        small = RoundedCornerShape(16.dp),
        medium = RoundedCornerShape(22.dp),
        large = RoundedCornerShape(28.dp),
        extraLarge = RoundedCornerShape(36.dp)
    )
}

@Composable
fun rememberIsPowerSaveMode(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isPowerSaveMode == true
        }.getOrDefault(false)
    }
}

/**
 * AGSL shader simulating subtle Liquid Glass chromatic/lens edge refraction on Android 13+ (API 33+).
 * Purely deterministic and keyed by slider parameters—zero idle animation ticks for minimal battery use.
 */
private const val LIQUID_REFRACTION_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float strength;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(resolution, float2(1.0, 1.0));
    float2 centered = uv - 0.5;
    float edgeDist = length(centered * float2(1.0, 1.25));
    float lens = smoothstep(0.15, 0.72, edgeDist) * strength * 10.0;
    float2 dir = normalize(centered + float2(0.0001, 0.0001));
    float2 offset = dir * lens;
    half4 base = content.eval(fragCoord - offset);
    float sheen = smoothstep(0.55, 0.1, abs((uv.x * 0.65 + uv.y) - 0.35)) * (strength * 0.10);
    return half4(clamp(base.rgb + half3(sheen), 0.0, 1.0), base.a);
}
"""

@RequiresApi(Build.VERSION_CODES.S)
private fun createBlurAndroidEffect(blurRadiusPx: Float): AndroidRenderEffect {
    val radius = blurRadiusPx.coerceIn(1f, 64f)
    return AndroidRenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidGlassAndroidEffect(
    blurRadiusPx: Float,
    refractionStrength: Float,
    widthPx: Float,
    heightPx: Float
): AndroidRenderEffect {
    val blur = createBlurAndroidEffect(blurRadiusPx)
    if (refractionStrength <= 0.02f || widthPx < 1f || heightPx < 1f) return blur
    return runCatching {
        val shader = RuntimeShader(LIQUID_REFRACTION_AGSL).apply {
            setFloatUniform("resolution", widthPx, heightPx)
            setFloatUniform("strength", refractionStrength.coerceIn(0f, 1f))
        }
        val refract = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
        AndroidRenderEffect.createChainEffect(refract, blur)
    }.getOrElse { blur }
}

/**
 * Calm, palette-derived ambient mesh backdrop rendered behind glass UI styles.
 * Draws soft static radial gradients (zero animation loops, minimal battery impact).
 */
@Composable
fun SonderAmbientBackdrop(
    modifier: Modifier = Modifier,
    forceShow: Boolean = false
) {
    val style = LocalAppUiStyle.current
    if (!forceShow && !style.isGlassStyle) return

    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current
    val config = LocalGlassStyleConfig.current
    val intensityScale = if (trueBlack) 0.55f else if (isDark) 0.78f else 0.90f
    val primaryAlpha = (0.16f + config.tintStrength * 0.22f) * intensityScale
    val secondaryAlpha = (0.12f + config.tintStrength * 0.18f) * intensityScale
    val tertiaryAlpha = (0.10f + config.tintStrength * 0.14f) * intensityScale

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(scheme.background)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = primaryAlpha), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.14f),
                        radius = size.maxDimension * 0.58f
                    ),
                    center = Offset(size.width * 0.18f, size.height * 0.14f),
                    radius = size.maxDimension * 0.58f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.secondary.copy(alpha = secondaryAlpha), Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.42f),
                        radius = size.maxDimension * 0.52f
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.42f),
                    radius = size.maxDimension * 0.52f
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.tertiary.copy(alpha = tertiaryAlpha), Color.Transparent),
                        center = Offset(size.width * 0.32f, size.height * 0.86f),
                        radius = size.maxDimension * 0.55f
                    ),
                    center = Offset(size.width * 0.32f, size.height * 0.86f),
                    radius = size.maxDimension * 0.55f
                )
            }
    )
}

/**
 * Computes a translucent surface fill and specular border brush matching the active UI style
 * and user glass customization sliders while keeping foreground text crisp and legible.
 */
@Composable
fun SonderStyledCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    styleOverride: AppUiStyle? = null,
    configOverride: GlassStyleConfig? = null,
    accented: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val activeStyle = styleOverride ?: LocalAppUiStyle.current
    val glassConfig = (configOverride ?: LocalGlassStyleConfig.current).clamped()
    val metrics = metricsForUiStyle(activeStyle)
    val resolvedShape = shape ?: RoundedCornerShape(metrics.cardCornerRadius)
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current
    val powerSave = LocalIsPowerSaveMode.current

    when (activeStyle) {
        AppUiStyle.MATERIAL_3 -> {
            Surface(
                shape = resolvedShape,
                color = if (accented) scheme.primaryContainer.copy(alpha = 0.42f) else scheme.surfaceContainerLowest,
                contentColor = if (accented) scheme.onPrimaryContainer else scheme.onSurface,
                border = BorderStroke(
                    1.dp,
                    if (accented) scheme.primary.copy(alpha = 0.28f) else scheme.outlineVariant
                ),
                modifier = modifier
            ) {
                Box(content = content)
            }
        }

        AppUiStyle.ONE_UI -> {
            val oneUiColor = when {
                accented -> scheme.primaryContainer.copy(alpha = if (isDark) 0.36f else 0.52f)
                trueBlack -> Color(0xFF141416)
                isDark -> scheme.surfaceContainerHigh.copy(alpha = 0.90f)
                else -> scheme.surfaceContainerLowest
            }
            Surface(
                shape = resolvedShape,
                color = oneUiColor,
                contentColor = if (accented) scheme.onPrimaryContainer else scheme.onSurface,
                border = null,
                tonalElevation = if (isDark) 0.dp else 1.dp,
                shadowElevation = if (isDark) 0.dp else 1.dp,
                modifier = modifier
            ) {
                Box(content = content)
            }
        }

        AppUiStyle.FROSTED_GLASS,
        AppUiStyle.LIQUID_GLASS -> {
            val isLiquid = activeStyle == AppUiStyle.LIQUID_GLASS
            val baseSurface = when {
                trueBlack -> Color(0xFF0D0D10)
                isDark -> scheme.surfaceContainerHigh
                else -> Color.White
            }
            // Blend tint strength softly with primary/secondary container hue
            val tintBase = if (accented) scheme.primary else scheme.primaryContainer
            val tintMix = glassConfig.tintStrength * (if (isDark) 0.22f else 0.28f)
            val fillAlpha = glassConfig.transparency
            val topHighlightAlpha = glassConfig.specularHighlight * (if (isDark) 0.34f else 0.72f)
            val bottomHighlightAlpha = glassConfig.specularHighlight * (if (isDark) 0.10f else 0.26f)
            val sheenAlpha = if (isLiquid) {
                glassConfig.specularHighlight * (if (isDark) 0.14f else 0.30f)
            } else {
                glassConfig.specularHighlight * (if (isDark) 0.05f else 0.12f)
            }

            val fillBrush = remember(baseSurface, tintBase, tintMix, fillAlpha, sheenAlpha, isLiquid) {
                val tinted = lerpColor(baseSurface, tintBase, tintMix)
                Brush.linearGradient(
                    colors = listOf(
                        lerpColor(tinted, Color.White, sheenAlpha).copy(alpha = (fillAlpha + 0.06f).coerceAtMost(0.97f)),
                        tinted.copy(alpha = fillAlpha),
                        tinted.copy(alpha = (fillAlpha - if (isLiquid) 0.08f else 0.03f).coerceAtLeast(0.28f))
                    ),
                    start = Offset.Zero,
                    end = Offset(600f, 600f)
                )
            }

            val rimBrush = remember(scheme.primary, topHighlightAlpha, bottomHighlightAlpha, isLiquid) {
                Brush.linearGradient(
                    colors = if (isLiquid) {
                        listOf(
                            Color.White.copy(alpha = topHighlightAlpha),
                            scheme.primary.copy(alpha = topHighlightAlpha * 0.45f),
                            Color.White.copy(alpha = bottomHighlightAlpha)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = topHighlightAlpha * 0.85f),
                            scheme.outlineVariant.copy(alpha = (0.35f + bottomHighlightAlpha).coerceAtMost(0.75f))
                        )
                    }
                )
            }

            // Real RenderEffect backing layer (API 31+ / AGSL API 33+), disabled automatically in Battery Saver
            val useHardwareEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !powerSave
            val blurRadiusPx = 6f + (glassConfig.blurIntensity * 34f)
            val composeEffect = remember(useHardwareEffect, isLiquid, blurRadiusPx, glassConfig.refractionStrength) {
                if (!useHardwareEffect) {
                    null
                } else if (isLiquid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    createLiquidGlassAndroidEffect(
                        blurRadiusPx = blurRadiusPx,
                        refractionStrength = glassConfig.refractionStrength,
                        widthPx = 900f,
                        heightPx = 360f
                    ).asComposeRenderEffect()
                } else {
                    createBlurAndroidEffect(blurRadiusPx).asComposeRenderEffect()
                }
            }

            Box(
                modifier = modifier
                    .clip(resolvedShape)
                    .border(
                        width = if (isLiquid) 1.25.dp else 1.dp,
                        brush = rimBrush,
                        shape = resolvedShape
                    )
            ) {
                // Backing layer receives RenderEffect blur/refraction so foreground text remains razor sharp
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .then(
                            if (composeEffect != null) {
                                Modifier.graphicsLayer {
                                    renderEffect = composeEffect
                                }
                            } else Modifier
                        )
                        .background(fillBrush)
                )
                CompositionLocalProvider(
                    LocalContentColor provides if (accented) scheme.onPrimaryContainer else scheme.onSurface
                ) {
                    Box(content = content)
                }
            }
        }
    }
}

private fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
    val t = fraction.coerceIn(0f, 1f)
    return Color(
        red = start.red + (stop.red - start.red) * t,
        green = start.green + (stop.green - start.green) * t,
        blue = start.blue + (stop.blue - start.blue) * t,
        alpha = start.alpha + (stop.alpha - start.alpha) * t
    )
}

/**
 * Live interactive preview card rendered inside Display Mode when Frosted Glass or Liquid Glass is selected.
 */
@Composable
fun SonderGlassPreviewCard(
    style: AppUiStyle,
    config: GlassStyleConfig,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val powerSave = LocalIsPowerSaveMode.current
    val apiNote = when {
        powerSave -> "Battery Saver active · Using lightweight translucent glass."
        style == AppUiStyle.LIQUID_GLASS && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            "Real RenderEffect blur + AGSL refraction active."
        style.isGlassStyle && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            "Real RenderEffect blur active (refraction requires Android 13+)."
        else -> "Using graceful translucent glass fallback on this Android version."
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(164.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        scheme.primary.copy(alpha = if (isDark) 0.55f else 0.42f),
                        scheme.secondary.copy(alpha = if (isDark) 0.45f else 0.36f),
                        scheme.tertiary.copy(alpha = if (isDark) 0.50f else 0.40f)
                    )
                )
            )
    ) {
        // Decorative shapes behind the glass card so transparency/blur/refraction are unmistakably visible
        Box(
            modifier = Modifier
                .size(86.dp)
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 14.dp)
                .clip(CircleShape)
                .background(scheme.primaryContainer.copy(alpha = 0.85f))
        )
        Box(
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.BottomStart)
                .padding(start = 18.dp, bottom = 10.dp)
                .clip(CircleShape)
                .background(scheme.tertiaryContainer.copy(alpha = 0.85f))
        )

        SonderStyledCard(
            styleOverride = style,
            configOverride = config,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(scheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = scheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${style.label} Preview",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface
                        )
                        Text(
                            text = "Steady · Calm & grounded",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = apiNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
    }
}

package com.example.ui.theme

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.os.PowerManager
import androidx.annotation.RequiresApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppUiStyle
import com.example.data.model.GlassStyleConfig
import kotlin.math.min
import kotlin.math.roundToInt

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

/**
 * Holds a recorded Compose [GraphicsLayer] and its root-window coordinate origin so descendant or
 * sibling glass surfaces (cards, floating pill nav, preview cards) can sample, blur, and refract
 * the real pixels positioned behind them with pixel-accurate alignment.
 */
@Stable
class GlassBackdropState(val layer: GraphicsLayer) {
    var originInRoot by mutableStateOf(Offset.Zero)
    var sizePx by mutableStateOf(IntSize.Zero)
}

@Composable
fun rememberGlassBackdropState(): GlassBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { GlassBackdropState(layer) }
}

val LocalAppUiStyle = staticCompositionLocalOf { AppUiStyle.MATERIAL_3 }
val LocalGlassStyleConfig = staticCompositionLocalOf { GlassStyleConfig() }
val LocalUiStyleMetrics = staticCompositionLocalOf { UiStyleMetrics() }
val LocalIsPowerSaveMode = staticCompositionLocalOf { false }

/** Recorded static ambient mesh backdrop behind cards inside the current screen or overlay. */
val LocalAmbientBackdropState = staticCompositionLocalOf<GlassBackdropState?> { null }

/** Recorded live screen content (ambient + scrolling lists/cards) behind floating pill navigation. */
val LocalScreenBackdropState = staticCompositionLocalOf<GlassBackdropState?> { null }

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
        borderWidth = 1.15.dp,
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
 * Deterministic fine monochrome satin noise tile cached once for authentic Frosted Glass micro-grain.
 * Zero per-frame allocation and minimal GPU cost.
 */
private object FrostedNoiseCache {
    private const val TILE_SIZE = 96
    @Volatile
    private var cachedBrush: ShaderBrush? = null

    fun grainBrush(): ShaderBrush {
        cachedBrush?.let { return it }
        return synchronized(this) {
            cachedBrush ?: createGrainBrush().also { cachedBrush = it }
        }
    }

    private fun createGrainBrush(): ShaderBrush {
        val pixels = IntArray(TILE_SIZE * TILE_SIZE)
        var seed = 0x51F7A329.toInt()
        for (i in pixels.indices) {
            // Fast xorshift32 PRNG for deterministic subtle satin grain
            seed = seed xor (seed shl 13)
            seed = seed xor (seed ushr 17)
            seed = seed xor (seed shl 5)
            val luma = (seed and 0xFF)
            val alpha = 14 + (luma * 22 / 255) // faint tactile grain when composited
            pixels[i] = (alpha shl 24) or (luma shl 16) or (luma shl 8) or luma
        }
        val bmp = Bitmap.createBitmap(pixels, TILE_SIZE, TILE_SIZE, Bitmap.Config.ARGB_8888)
        val shader = BitmapShader(bmp, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
        return ShaderBrush(shader)
    }
}

/**
 * True SDF-based Liquid Glass optical refraction shader for Android 13+ (API 33+).
 * - Computes the exact rounded-rectangle/capsule SDF and outward surface normal for real pixel bounds.
 * - Displaces actual sampled backdrop pixels along a convex dome bezel (bending straight lines & text).
 * - Adds subtle chromatic RGB dispersion strictly along the curved outer bezel edge.
 * - Adds crisp Fresnel specular crescent lighting, bounce light, and faint inner thickness meniscus.
 */
private const val LIQUID_REFRACTION_AGSL = """
uniform shader content;
uniform float2 resolution;
uniform float cornerRadius;
uniform float strength;
uniform float specular;
uniform float isDark;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float2 gradRoundedBox(float2 p, float2 b, float r) {
    float eps = 1.5;
    float dx = sdRoundedBox(p + float2(eps, 0.0), b, r) - sdRoundedBox(p - float2(eps, 0.0), b, r);
    float dy = sdRoundedBox(p + float2(0.0, eps), b, r) - sdRoundedBox(p - float2(0.0, eps), b, r);
    float len = max(length(float2(dx, dy)), 0.0001);
    return float2(dx, dy) / len;
}

half4 main(float2 fragCoord) {
    float2 safeRes = max(resolution, float2(2.0, 2.0));
    float2 halfSize = safeRes * 0.5;
    float maxR = min(halfSize.x, halfSize.y);
    float r = clamp(cornerRadius, 1.0, maxR);

    float2 p = fragCoord - halfSize;
    float dist = sdRoundedBox(p, halfSize, r);
    float distInside = max(-dist, 0.0);

    // Bevel width scales organically from compact pill bars to tall cards
    float bevelW = clamp(min(safeRes.x, safeRes.y) * 0.38, 18.0, 74.0);
    float t = clamp(distInside / bevelW, 0.0, 1.0);
    float dome = 1.0 - t;
    float slope = pow(dome, 2.1);

    float2 n = gradRoundedBox(p, halfSize, r);

    // Slight crystal magnification across center + pronounced curved bezel bending near edges
    float2 centerMag = -p * (0.018 * strength);
    float maxShift = bevelW * 0.68 * strength;
    float2 refractOffset = -n * (slope * maxShift) + centerMag;

    float2 baseCoord = clamp(fragCoord + refractOffset, float2(0.5), safeRes - float2(0.5));

    // Subtle prismatic RGB dispersion near high-curvature bezel edges
    float dispAmount = slope * strength * 5.6;
    float2 coordR = clamp(baseCoord + n * dispAmount, float2(0.5), safeRes - float2(0.5));
    float2 coordB = clamp(baseCoord - n * dispAmount, float2(0.5), safeRes - float2(0.5));

    half4 sampleG = content.eval(baseCoord);
    half4 sampleR = content.eval(coordR);
    half4 sampleB = content.eval(coordB);
    float3 refracted = float3(float(sampleR.r), float(sampleG.g), float(sampleB.b));

    // Gentle lens vibrancy boost inside curved glass rim
    float lum = dot(refracted, float3(0.299, 0.587, 0.114));
    float3 vibrant = mix(float3(lum), refracted, 1.0 + 0.18 * strength * dome);

    // Fresnel specular rim (top-left primary light + bottom-right caustic bounce)
    float rimBand = 1.0 - smoothstep(0.0, 3.0, distInside);
    float softInnerBand = 1.0 - smoothstep(0.0, bevelW * 0.52, distInside);
    float2 lightDir = normalize(float2(-0.55, -0.83));
    float keyLight = max(dot(n, lightDir), 0.0);
    float bounceLight = max(dot(n, -lightDir), 0.0);

    float specScale = specular * mix(0.52, 0.34, isDark);
    float topSpec = rimBand * pow(keyLight, 1.4) * specScale * 1.35;
    float bottomSpec = rimBand * pow(bounceLight, 2.0) * specScale * 0.78;
    float innerCaustic = softInnerBand * (0.24 + 0.76 * pow(bounceLight, 1.6)) * specScale * 0.24;

    float2 uv = fragCoord / safeRes;
    float diagDist = abs((uv.x * 0.48 + uv.y) - 0.30);
    float faceSheen = (1.0 - smoothstep(0.0, 0.32, diagDist)) * specScale * 0.16 * (1.0 - isDark * 0.45);

    // Subtle dark inner meniscus line right inside the rim to convey physical glass thickness
    float meniscus = smoothstep(1.4, 4.4, distInside) * (1.0 - smoothstep(4.4, 11.5, distInside)) * 0.08 * strength;

    float outAlpha = max(float(sampleG.a), 0.001);
    float3 lit = clamp(vibrant + float3(topSpec + bottomSpec + innerCaustic + faceSheen) - float3(meniscus), float3(0.0), float3(outAlpha));
    return half4(half3(lit), sampleG.a);
}
"""

@RequiresApi(Build.VERSION_CODES.S)
private fun createBlurAndroidEffect(blurRadiusPx: Float): AndroidRenderEffect {
    val radius = blurRadiusPx.coerceIn(1f, 80f)
    // MIRROR avoids darkened/washed-out edges inside clipped cards and floating pills
    return AndroidRenderEffect.createBlurEffect(radius, radius, Shader.TileMode.MIRROR)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createLiquidGlassAndroidEffect(
    blurRadiusPx: Float,
    refractionStrength: Float,
    specularHighlight: Float,
    isDark: Boolean,
    cornerRadiusPx: Float,
    widthPx: Float,
    heightPx: Float
): AndroidRenderEffect? {
    if (widthPx < 4f || heightPx < 4f) return null
    val safeBlur = if (blurRadiusPx >= 1f) createBlurAndroidEffect(blurRadiusPx) else null
    if (refractionStrength <= 0.01f && specularHighlight <= 0.01f) return safeBlur

    return runCatching {
        val shader = RuntimeShader(LIQUID_REFRACTION_AGSL).apply {
            setFloatUniform("resolution", widthPx, heightPx)
            setFloatUniform("cornerRadius", cornerRadiusPx.coerceIn(1f, min(widthPx, heightPx) * 0.5f))
            setFloatUniform("strength", refractionStrength.coerceIn(0f, 1f))
            setFloatUniform("specular", specularHighlight.coerceIn(0f, 1f))
            setFloatUniform("isDark", if (isDark) 1f else 0f)
        }
        val refract = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
        if (safeBlur != null) {
            AndroidRenderEffect.createChainEffect(refract, safeBlur)
        } else {
            refract
        }
    }.getOrElse { safeBlur }
}

/**
 * Attaches root-coordinate tracking and records this container's drawn pixels into [backdropState]
 * so sibling floating glass controls (pill bar / pill rail) can blur & refract live content behind them.
 */
fun Modifier.captureGlassBackdrop(backdropState: GlassBackdropState): Modifier =
    this
        .onGloballyPositioned { coords ->
            backdropState.originInRoot = coords.positionInRoot()
            backdropState.sizePx = coords.size
        }
        .drawWithContent {
            if (size.width >= 1f && size.height >= 1f) {
                runCatching {
                    backdropState.layer.record {
                        this@drawWithContent.drawContent()
                    }
                    drawLayer(backdropState.layer)
                }.onFailure {
                    drawContent()
                }
            } else {
                drawContent()
            }
        }

/**
 * Renders the real sampled pixels from [backdropState] aligned to this glass element's position,
 * then applies the active UI style's hardware optical pipeline:
 * - Frosted Glass: deep MIRROR Gaussian blur + translucent milky/tinted veil + satin micro-grain.
 * - Liquid Glass: light crystal softening + SDF lens refraction + chromatic RGB dispersion + Fresnel rims.
 */
@Composable
fun GlassOpticalBackdropLayer(
    backdropState: GlassBackdropState?,
    style: AppUiStyle,
    config: GlassStyleConfig,
    cornerRadiusDp: Dp,
    elementOriginInRoot: Offset,
    elementSizePx: IntSize,
    isDark: Boolean,
    trueBlack: Boolean,
    powerSave: Boolean,
    accented: Boolean = false,
    isFloatingNav: Boolean = false,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val isLiquid = style == AppUiStyle.LIQUID_GLASS
    val widthPx = elementSizePx.width.toFloat()
    val heightPx = elementSizePx.height.toFloat()
    val cornerRadiusPx = remember(cornerRadiusDp, density, widthPx, heightPx) {
        val raw = with(density) { cornerRadiusDp.toPx() }
        if (widthPx > 0f && heightPx > 0f) raw.coerceAtMost(min(widthPx, heightPx) * 0.5f) else raw
    }

    val useHardwareEffect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !powerSave
    // Frosted Glass uses deep lush blur; Liquid Glass keeps blur subtle so refracted bending stays crisp
    val blurRadiusPx = if (isLiquid) {
        (config.blurIntensity * 22f).coerceIn(0f, 44f)
    } else {
        (8f + config.blurIntensity * 52f).coerceIn(1f, 80f)
    }

    // Quantize size slightly (nearest 4px) so RuntimeShader isn't recreated on tiny sub-pixel jitters
    val quantizedW = ((widthPx / 4f).roundToInt() * 4).coerceAtLeast(4).toFloat()
    val quantizedH = ((heightPx / 4f).roundToInt() * 4).coerceAtLeast(4).toFloat()
    val quantizedR = ((cornerRadiusPx / 2f).roundToInt() * 2).coerceAtLeast(2).toFloat()

    val composeEffect = remember(
        useHardwareEffect,
        isLiquid,
        blurRadiusPx,
        config.refractionStrength,
        config.specularHighlight,
        isDark,
        quantizedW,
        quantizedH,
        quantizedR
    ) {
        if (!useHardwareEffect) {
            null
        } else if (isLiquid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            createLiquidGlassAndroidEffect(
                blurRadiusPx = blurRadiusPx,
                refractionStrength = config.refractionStrength,
                specularHighlight = config.specularHighlight,
                isDark = isDark,
                cornerRadiusPx = quantizedR,
                widthPx = quantizedW,
                heightPx = quantizedH
            )?.asComposeRenderEffect()
        } else {
            createBlurAndroidEffect(blurRadiusPx.coerceAtLeast(1f)).asComposeRenderEffect()
        }
    }

    val hasValidBackdrop = backdropState != null &&
        backdropState.sizePx.width >= 1 &&
        backdropState.sizePx.height >= 1 &&
        widthPx >= 1f &&
        heightPx >= 1f &&
        !powerSave

    // 1. Live sampled & optically processed backdrop layer
    if (hasValidBackdrop && backdropState != null) {
        val dx = backdropState.originInRoot.x - elementOriginInRoot.x
        val dy = backdropState.originInRoot.y - elementOriginInRoot.y
        // Subtle optical zoom fallback on Android 12 (where AGSL RuntimeShader isn't available)
        val fallbackMagScale = if (isLiquid && Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            1f + config.refractionStrength * 0.045f
        } else {
            1f
        }

        Box(
            modifier = modifier
                .graphicsLayer {
                    scaleX = fallbackMagScale
                    scaleY = fallbackMagScale
                    if (composeEffect != null) {
                        renderEffect = composeEffect
                    }
                }
                .drawBehind {
                    runCatching {
                        translate(left = dx, top = dy) {
                            drawLayer(backdropState.layer)
                        }
                    }
                }
        )
    }

    // 2. Translucent glass tint veil + subtle frosted satin micro-grain
    val baseGlass = when {
        trueBlack -> if (isLiquid) Color(0xFF0A0B0F) else Color(0xFF101218)
        isDark -> if (isLiquid) scheme.surfaceContainer else scheme.surfaceContainerHigh
        else -> Color.White
    }
    val tintBase = when {
        accented -> scheme.primary
        isLiquid -> scheme.primaryContainer
        else -> scheme.surfaceVariant
    }
    val tintMix = config.tintStrength * (if (isLiquid) 0.24f else 0.34f)
    val tinted = lerpColor(baseGlass, tintBase, tintMix)

    // Floating nav bars can be slightly clearer to showcase dramatic live scrolling refraction/blur;
    // text-heavy cards keep a gentle floor so copy always stays crisp & legible.
    val effectiveAlpha = when {
        !hasValidBackdrop -> config.transparency.coerceIn(0.68f, 0.96f)
        isFloatingNav && isLiquid -> (config.transparency * 0.72f).coerceIn(0.08f, 0.65f)
        isFloatingNav -> (config.transparency * 0.90f).coerceIn(0.24f, 0.78f)
        isLiquid -> config.transparency.coerceIn(0.14f, 0.85f)
        else -> (config.transparency + 0.08f).coerceIn(0.32f, 0.92f)
    }

    val topSheenMix = config.specularHighlight * when {
        isLiquid && isDark -> 0.16f
        isLiquid -> 0.38f
        isDark -> 0.09f
        else -> 0.22f
    }

    val veilBrush = remember(tinted, effectiveAlpha, topSheenMix, isLiquid, isDark) {
        if (isLiquid) {
            Brush.verticalGradient(
                colors = listOf(
                    lerpColor(tinted, Color.White, topSheenMix).copy(alpha = (effectiveAlpha + 0.10f).coerceAtMost(0.94f)),
                    tinted.copy(alpha = effectiveAlpha),
                    lerpColor(tinted, Color.White, topSheenMix * 0.35f).copy(alpha = (effectiveAlpha + 0.04f).coerceAtMost(0.92f))
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    lerpColor(tinted, Color.White, topSheenMix).copy(alpha = (effectiveAlpha + 0.08f).coerceAtMost(0.95f)),
                    tinted.copy(alpha = effectiveAlpha),
                    lerpColor(tinted, if (isDark) Color.Black else scheme.primaryContainer, 0.06f)
                        .copy(alpha = (effectiveAlpha - 0.02f).coerceAtLeast(0.20f))
                ),
                start = Offset.Zero,
                end = Offset(700f, 700f)
            )
        }
    }

    val grainBrush = remember { FrostedNoiseCache.grainBrush() }
    val showGrain = !isLiquid && !powerSave

    Box(
        modifier = modifier
            .background(veilBrush)
            .drawBehind {
                // Fine tactile satin grain exclusively on Frosted Glass (matches reference cards)
                if (showGrain) {
                    drawRect(
                        brush = grainBrush,
                        alpha = if (isDark) 0.45f else 0.36f
                    )
                }

                // Subtle top & bottom luminous inner edge blooms (matches Medium frosted pill & weather card refs)
                val bloomAlpha = config.specularHighlight * (if (isDark) 0.20f else 0.46f) * (if (isFloatingNav) 1.15f else 0.65f)
                if (bloomAlpha > 0.02f) {
                    val topCenter = Offset(size.width * 0.5f, 0f)
                    val topRadius = (size.width * 0.42f).coerceAtLeast(24f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = bloomAlpha), Color.Transparent),
                            center = topCenter,
                            radius = topRadius
                        ),
                        center = topCenter,
                        radius = topRadius
                    )

                    if (isFloatingNav) {
                        val bottomCenter = Offset(size.width * 0.5f, size.height)
                        val bottomColor = if (isLiquid) scheme.primary else Color.White
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(bottomColor.copy(alpha = bloomAlpha * 0.72f), Color.Transparent),
                                center = bottomCenter,
                                radius = topRadius * 0.85f
                            ),
                            center = bottomCenter,
                            radius = topRadius * 0.85f
                        )
                    }
                }
            }
    )
}

/**
 * Computes the signature specular hairline rim border brush for Frosted Glass vs Liquid Glass.
 */
@Composable
fun rememberGlassRimBrush(
    style: AppUiStyle,
    config: GlassStyleConfig,
    isDark: Boolean
): Brush {
    val scheme = MaterialTheme.colorScheme
    val isLiquid = style == AppUiStyle.LIQUID_GLASS
    return remember(isLiquid, config.specularHighlight, isDark, scheme.primary, scheme.tertiary, scheme.outlineVariant) {
        val topPeak = (config.specularHighlight * if (isDark) 0.58f else 0.94f).coerceIn(0.18f, 0.96f)
        val sideMid = (config.specularHighlight * if (isDark) 0.16f else 0.38f).coerceIn(0.06f, 0.50f)
        val bottomBounce = (config.specularHighlight * if (isDark) 0.34f else 0.68f).coerceIn(0.10f, 0.78f)
        if (isLiquid) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = topPeak),
                    lerpColor(Color.White, scheme.primary, 0.40f).copy(alpha = sideMid),
                    lerpColor(Color.White, scheme.tertiary, 0.30f).copy(alpha = sideMid * 0.8f),
                    lerpColor(Color.White, scheme.primary, 0.25f).copy(alpha = bottomBounce)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = topPeak * 0.92f),
                    lerpColor(scheme.outlineVariant, Color.White, if (isDark) 0.12f else 0.35f)
                        .copy(alpha = (0.28f + sideMid).coerceAtMost(0.68f)),
                    lerpColor(Color.White, scheme.outlineVariant, 0.45f)
                        .copy(alpha = bottomBounce * 0.55f)
                )
            )
        }
    }
}

/**
 * Rich, calm, palette-derived organic ambient mesh backdrop rendered behind glass UI styles.
 * Draws layered static radial orbs (zero animation loops, minimal battery impact) and can optionally
 * record into a [GlassBackdropState] so descendant cards blur/refract the real backdrop behind them.
 */
@Composable
fun SonderAmbientBackdrop(
    modifier: Modifier = Modifier,
    forceShow: Boolean = false,
    backdropState: GlassBackdropState? = null
) {
    val style = LocalAppUiStyle.current
    if (!forceShow && !style.isGlassStyle) return

    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current
    val config = LocalGlassStyleConfig.current
    val isLiquid = style == AppUiStyle.LIQUID_GLASS
    val intensityScale = when {
        trueBlack -> if (isLiquid) 0.68f else 0.56f
        isDark -> if (isLiquid) 0.92f else 0.82f
        else -> if (isLiquid) 1.0f else 0.92f
    }
    val primaryAlpha = (0.26f + config.tintStrength * 0.26f) * intensityScale
    val secondaryAlpha = (0.20f + config.tintStrength * 0.22f) * intensityScale
    val tertiaryAlpha = (0.18f + config.tintStrength * 0.20f) * intensityScale

    val baseMod = modifier
        .fillMaxSize()
        .then(
            if (backdropState != null) {
                Modifier.captureGlassBackdrop(backdropState)
            } else {
                Modifier
            }
        )

    Box(
        modifier = baseMod
            .background(scheme.background)
            .drawBehind {
                // Soft upper-left primary bloom
                val c1 = Offset(size.width * 0.14f, size.height * 0.12f)
                val r1 = size.maxDimension * 0.56f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = primaryAlpha), Color.Transparent),
                        center = c1,
                        radius = r1
                    ),
                    center = c1,
                    radius = r1
                )

                // Mid-right secondary luminous orb
                val c2 = Offset(size.width * 0.92f, size.height * 0.36f)
                val r2 = size.maxDimension * 0.50f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.secondary.copy(alpha = secondaryAlpha), Color.Transparent),
                        center = c2,
                        radius = r2
                    ),
                    center = c2,
                    radius = r2
                )

                // Lower-left tertiary warm accent orb
                val c3 = Offset(size.width * 0.24f, size.height * 0.78f)
                val r3 = size.maxDimension * 0.52f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.tertiary.copy(alpha = tertiaryAlpha), Color.Transparent),
                        center = c3,
                        radius = r3
                    ),
                    center = c3,
                    radius = r3
                )

                // Subtle tighter jewel accent nodes behind cards so blur & refraction edges clearly pop
                val c4 = Offset(size.width * 0.74f, size.height * 0.66f)
                val r4 = size.minDimension * 0.42f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.primary.copy(alpha = primaryAlpha * 0.72f), Color.Transparent),
                        center = c4,
                        radius = r4
                    ),
                    center = c4,
                    radius = r4
                )

                val c5 = Offset(size.width * 0.62f, size.height * 0.18f)
                val r5 = size.minDimension * 0.34f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(scheme.tertiary.copy(alpha = tertiaryAlpha * 0.68f), Color.Transparent),
                        center = c5,
                        radius = r5
                    ),
                    center = c5,
                    radius = r5
                )
            }
    )
}

/**
 * Provides a screen-level ambient backdrop behind its [content] so all nested [SonderStyledCard]
 * instances sample, blur, and refract the real palette-derived background behind their exact coordinates.
 */
@Composable
fun SonderGlassBackdropHost(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val style = LocalAppUiStyle.current
    val ambientState = if (style.isGlassStyle) rememberGlassBackdropState() else null

    Box(modifier = modifier.fillMaxSize()) {
        if (style.isGlassStyle && ambientState != null) {
            SonderAmbientBackdrop(backdropState = ambientState)
        }
        CompositionLocalProvider(LocalAmbientBackdropState provides ambientState) {
            content()
        }
    }
}

/**
 * Computes a translucent surface fill and real optical glass backing matching the active UI style
 * and user glass customization sliders while keeping foreground text crisp and legible.
 */
@Composable
fun SonderStyledCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    cornerRadiusOverride: Dp? = null,
    styleOverride: AppUiStyle? = null,
    configOverride: GlassStyleConfig? = null,
    accented: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val activeStyle = styleOverride ?: LocalAppUiStyle.current
    val glassConfig = (configOverride ?: LocalGlassStyleConfig.current).clamped()
    val metrics = metricsForUiStyle(activeStyle)
    val resolvedCornerRadius = cornerRadiusOverride ?: metrics.cardCornerRadius
    val resolvedShape = shape ?: RoundedCornerShape(resolvedCornerRadius)
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current
    val powerSave = LocalIsPowerSaveMode.current
    val ambientBackdrop = LocalAmbientBackdropState.current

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
            val oneUiColor = oneUiCardContainerColor(
                scheme = scheme,
                isDark = isDark,
                trueBlack = trueBlack,
                accented = accented
            )
            Surface(
                shape = resolvedShape,
                color = oneUiColor,
                contentColor = if (accented) scheme.onPrimaryContainer else scheme.onSurface,
                border = null,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                modifier = modifier
            ) {
                Box(content = content)
            }
        }

        AppUiStyle.FROSTED_GLASS,
        AppUiStyle.LIQUID_GLASS -> {
            val isLiquid = activeStyle == AppUiStyle.LIQUID_GLASS
            val rimBrush = rememberGlassRimBrush(activeStyle, glassConfig, isDark)
            var originInRoot by remember { mutableStateOf(Offset.Zero) }
            var sizePx by remember { mutableStateOf(IntSize.Zero) }

            val shadowElevation = when {
                trueBlack -> 0.dp
                isDark -> if (isLiquid) 8.dp else 4.dp
                else -> if (isLiquid) 12.dp else 6.dp
            }

            Box(
                modifier = modifier
                    .shadow(
                        elevation = shadowElevation,
                        shape = resolvedShape,
                        clip = false,
                        ambientColor = if (isDark) Color.Black.copy(alpha = 0.45f) else scheme.primary.copy(alpha = 0.16f),
                        spotColor = if (isDark) Color.Black.copy(alpha = 0.50f) else Color.Black.copy(alpha = 0.14f)
                    )
                    .clip(resolvedShape)
                    .onGloballyPositioned { coords ->
                        originInRoot = coords.positionInRoot()
                        sizePx = coords.size
                    }
                    .border(
                        width = if (isLiquid) 1.15.dp else 1.dp,
                        brush = rimBrush,
                        shape = resolvedShape
                    )
            ) {
                GlassOpticalBackdropLayer(
                    backdropState = ambientBackdrop,
                    style = activeStyle,
                    config = glassConfig,
                    cornerRadiusDp = resolvedCornerRadius,
                    elementOriginInRoot = originInRoot,
                    elementSizePx = sizePx,
                    isDark = isDark,
                    trueBlack = trueBlack,
                    powerSave = powerSave,
                    accented = accented,
                    isFloatingNav = false,
                    modifier = Modifier.matchParentSize()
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

/**
 * Lightweight nested card/tile container designed to sit cleanly inside [SonderStyledCard] or forms
 * without triggering double RenderEffect offscreen passes (stays 60fps across long lists).
 * Adapts corner geometry, fill translucency, borders, and specular rims to all 4 UI styles:
 * - Material 3: clean outlined surfaceContainerLow card.
 * - OneUI: flat, borderless soft tonal squircle card.
 * - Frosted Glass: subtle translucent matte frosted pane with crisp hairline rim (matches weather card ref).
 * - Liquid Glass: glossy translucent pane with bright specular top/bottom edge highlight.
 */
@Composable
fun SonderStyledSubCard(
    modifier: Modifier = Modifier,
    shape: Shape? = null,
    accented: Boolean = false,
    error: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val activeStyle = LocalAppUiStyle.current
    val glassConfig = LocalGlassStyleConfig.current.clamped()
    val metrics = metricsForUiStyle(activeStyle)
    val resolvedShape = shape ?: RoundedCornerShape(metrics.innerCornerRadius)
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current

    when (activeStyle) {
        AppUiStyle.MATERIAL_3 -> {
            val bg = when {
                error -> scheme.errorContainer.copy(alpha = 0.35f)
                accented -> scheme.primaryContainer.copy(alpha = 0.45f)
                else -> scheme.surfaceContainerLow
            }
            val borderCol = when {
                error -> scheme.error.copy(alpha = 0.40f)
                accented -> scheme.primary.copy(alpha = 0.38f)
                else -> scheme.outlineVariant
            }
            val fg = when {
                error -> scheme.onErrorContainer
                accented -> scheme.onPrimaryContainer
                else -> scheme.onSurface
            }
            Surface(
                shape = resolvedShape,
                color = bg,
                contentColor = fg,
                border = BorderStroke(1.dp, borderCol),
                modifier = modifier
            ) {
                Box(content = content)
            }
        }

        AppUiStyle.ONE_UI -> {
            val bg = oneUiSubCardContainerColor(
                scheme = scheme,
                isDark = isDark,
                trueBlack = trueBlack,
                accented = accented,
                error = error
            )
            val fg = when {
                error -> scheme.onErrorContainer
                accented -> scheme.onPrimaryContainer
                else -> scheme.onSurface
            }
            Surface(
                shape = resolvedShape,
                color = bg,
                contentColor = fg,
                border = null,
                modifier = modifier
            ) {
                Box(content = content)
            }
        }

        AppUiStyle.FROSTED_GLASS,
        AppUiStyle.LIQUID_GLASS -> {
            val isLiquid = activeStyle == AppUiStyle.LIQUID_GLASS
            val baseTint = when {
                error -> scheme.errorContainer
                accented -> scheme.primaryContainer
                isDark -> Color.White
                else -> Color.White
            }
            val fillAlpha = when {
                error || accented -> if (isDark) (if (isLiquid) 0.22f else 0.28f) else (if (isLiquid) 0.38f else 0.52f)
                trueBlack -> if (isLiquid) 0.08f else 0.11f
                isDark -> if (isLiquid) 0.08f else 0.12f
                else -> if (isLiquid) 0.32f else 0.48f
            }
            val rimTopAlpha = (glassConfig.specularHighlight * if (isDark) (if (isLiquid) 0.44f else 0.30f) else (if (isLiquid) 0.85f else 0.72f)).coerceIn(0.14f, 0.90f)
            val rimBottomAlpha = (glassConfig.specularHighlight * if (isDark) 0.14f else 0.30f).coerceIn(0.06f, 0.45f)
            val rimBrush = remember(error, accented, isLiquid, rimTopAlpha, rimBottomAlpha, scheme.error, scheme.primary, scheme.outlineVariant) {
                when {
                    error -> Brush.verticalGradient(listOf(scheme.error.copy(alpha = 0.55f), scheme.error.copy(alpha = 0.25f)))
                    accented -> Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = rimTopAlpha * 0.9f),
                            scheme.primary.copy(alpha = 0.48f)
                        )
                    )
                    isLiquid -> Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = rimTopAlpha),
                            scheme.primary.copy(alpha = rimBottomAlpha * 0.8f),
                            Color.White.copy(alpha = rimBottomAlpha)
                        )
                    )
                    else -> Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = rimTopAlpha * 0.85f),
                            scheme.outlineVariant.copy(alpha = 0.42f)
                        )
                    )
                }
            }
            val fillBrush = remember(baseTint, fillAlpha, isLiquid, isDark) {
                Brush.verticalGradient(
                    listOf(
                        baseTint.copy(alpha = (fillAlpha + if (isLiquid) 0.06f else 0.03f).coerceAtMost(0.75f)),
                        baseTint.copy(alpha = (fillAlpha - 0.02f).coerceAtLeast(0.04f))
                    )
                )
            }
            val fg = when {
                error -> scheme.onErrorContainer
                accented -> scheme.onPrimaryContainer
                else -> scheme.onSurface
            }

            Box(
                modifier = modifier
                    .clip(resolvedShape)
                    .background(fillBrush)
                    .border(
                        width = if (isLiquid) 1.dp else 0.8.dp,
                        brush = rimBrush,
                        shape = resolvedShape
                    )
            ) {
                CompositionLocalProvider(LocalContentColor provides fg) {
                    Box(content = content)
                }
            }
        }
    }
}

/**
 * Returns a consistent container color for dialogs & modal bottom sheets across all 4 UI styles.
 */
@Composable
fun rememberStyledModalContainerColor(): Color {
    val style = LocalAppUiStyle.current
    val scheme = MaterialTheme.colorScheme
    val isDark = LocalIsDarkTheme.current
    val trueBlack = LocalIsTrueBlackAmoled.current
    return remember(style, scheme, isDark, trueBlack) {
        when (style) {
            AppUiStyle.MATERIAL_3 -> scheme.surface
            AppUiStyle.ONE_UI -> when {
                trueBlack -> Color(0xFF141416)
                isDark -> scheme.surfaceContainerHigh
                else -> scheme.surfaceContainerLowest
            }
            AppUiStyle.FROSTED_GLASS -> when {
                trueBlack -> Color(0xEB101218)
                isDark -> lerpColor(scheme.surfaceContainerHigh, Color(0xFF1B2030), 0.25f).copy(alpha = 0.90f)
                else -> Color.White.copy(alpha = 0.90f)
            }
            AppUiStyle.LIQUID_GLASS -> when {
                trueBlack -> Color(0xE00C0E14)
                isDark -> lerpColor(scheme.surfaceContainer, scheme.primaryContainer, 0.16f).copy(alpha = 0.86f)
                else -> lerpColor(Color.White, scheme.primaryContainer, 0.10f).copy(alpha = 0.88f)
            }
        }
    }
}

internal fun oneUiCardContainerColor(
    scheme: ColorScheme,
    isDark: Boolean,
    trueBlack: Boolean,
    accented: Boolean
): Color {
    val baseSurface = when {
        trueBlack -> Color(0xFF141416)
        isDark -> scheme.surfaceContainerHigh
        else -> scheme.surfaceContainerLowest
    }
    return if (accented) {
        lerpColor(baseSurface, scheme.primaryContainer, if (isDark) 0.36f else 0.52f)
    } else {
        baseSurface
    }
}

internal fun oneUiSubCardContainerColor(
    scheme: ColorScheme,
    isDark: Boolean,
    trueBlack: Boolean,
    accented: Boolean,
    error: Boolean
): Color {
    val baseSurface = when {
        trueBlack -> Color(0xFF1A1A1E)
        isDark -> lerpColor(scheme.surfaceContainerHigh, scheme.surfaceContainerHighest, 0.72f)
        else -> scheme.surfaceContainerLow
    }
    return when {
        error -> lerpColor(baseSurface, scheme.errorContainer, if (isDark) 0.34f else 0.48f)
        accented -> lerpColor(baseSurface, scheme.primaryContainer, if (isDark) 0.34f else 0.50f)
        else -> baseSurface
    }
}

internal fun lerpColor(start: Color, stop: Color, fraction: Float): Color {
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
 * Records vivid overlapping shapes and crisp geometric lines behind the glass card into a dedicated
 * [GlassBackdropState], so moving Transparency, Blur, Refraction, Specular Highlight, and Tint sliders
 * produces unmistakable real-time blur diffusion (Frosted) and optical bezel bending (Liquid).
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
    val isLiquid = style == AppUiStyle.LIQUID_GLASS
    val previewBackdrop = rememberGlassBackdropState()

    val apiNote = when {
        powerSave -> "Battery Saver active · Lightweight translucent glass."
        isLiquid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
            "Live SDF lens refraction + chromatic rim dispersion."
        isLiquid && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            "Live RenderEffect glass + magnification (AGSL refraction needs Android 13+)."
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            "Live MIRROR RenderEffect blur + satin frosted grain."
        else -> "Live layered glass fallback on this Android version."
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(186.dp)
            .clip(RoundedCornerShape(24.dp))
    ) {
        // High-contrast test backdrop captured into previewBackdrop for live blur & optical bending
        Box(
            modifier = Modifier
                .fillMaxSize()
                .captureGlassBackdrop(previewBackdrop)
                .background(
                    Brush.linearGradient(
                        colors = if (isDark) {
                            listOf(
                                lerpColor(scheme.background, scheme.primary, 0.34f),
                                lerpColor(scheme.background, scheme.secondary, 0.28f),
                                lerpColor(scheme.background, scheme.tertiary, 0.32f)
                            )
                        } else {
                            listOf(
                                lerpColor(scheme.primary, Color(0xFF4267E8), 0.25f).copy(alpha = 0.62f),
                                lerpColor(scheme.secondary, Color(0xFF19B6D1), 0.28f).copy(alpha = 0.56f),
                                lerpColor(scheme.tertiary, Color(0xFFFF7A59), 0.35f).copy(alpha = 0.58f)
                            )
                        }
                    )
                )
        ) {
            // Crisp diagonal bands + vivid orbs behind the glass so bending & frost diffusion are unmistakably visible
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bandColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.45f)
                val stripeCount = 8
                val step = size.width / stripeCount
                for (i in -1..stripeCount + 1) {
                    val x = i * step
                    drawLine(
                        color = bandColor,
                        start = Offset(x, size.height),
                        end = Offset(x + size.height * 0.45f, 0f),
                        strokeWidth = 3.dp.toPx()
                    )
                }

                // Vivid overlapping circles
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFFFF4D6D), Color(0xFFFF9B54))
                    ),
                    radius = 52.dp.toPx(),
                    center = Offset(size.width * 0.18f, size.height * 0.28f)
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF2563EB), Color(0xFF22D3EE))
                    ),
                    radius = 58.dp.toPx(),
                    center = Offset(size.width * 0.84f, size.height * 0.34f)
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        listOf(Color(0xFF10B981), Color(0xFF84CC16))
                    ),
                    radius = 44.dp.toPx(),
                    center = Offset(size.width * 0.62f, size.height * 0.86f)
                )
                drawRoundRect(
                    color = scheme.primaryContainer.copy(alpha = 0.90f),
                    topLeft = Offset(size.width * 0.06f, size.height * 0.62f),
                    size = Size(82.dp.toPx(), 42.dp.toPx()),
                    cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                )
            }

            // Crisp background labels positioned across top/bottom edges to showcase liquid lens bending
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "REFRACT · BLUR · DEPTH",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White.copy(alpha = if (isDark) 0.72f else 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "OPTICAL GLASS · 0.0.15",
                    style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.6.sp),
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White.copy(alpha = if (isDark) 0.72f else 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }

        // Foreground glass card genuinely sampling, blurring, and bending previewBackdrop!
        CompositionLocalProvider(LocalAmbientBackdropState provides previewBackdrop) {
            SonderStyledCard(
                styleOverride = style,
                configOverride = config,
                cornerRadiusOverride = if (isLiquid) 28.dp else 22.dp,
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
}

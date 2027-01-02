package com.example.widgets

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.ColorInt
import androidx.compose.ui.graphics.toArgb
import com.example.data.model.AppUiStyle
import com.example.ui.theme.moodColorForLevel
import kotlin.math.min

/**
 * Renders density-aware, Binder-safe Bitmap artwork for Sonder Home Screen widgets and the
 * live preview inside [WidgetConfigActivity].
 *
 * Supports all 4 Sonder UI styles (Material 3, OneUI, Frosted Glass, Liquid Glass), including
 * satin micro-grain for Frosted Glass and luminous specular Fresnel rims for Liquid Glass.
 */
object WidgetArtworkRenderer {

    private const val MAX_BITMAP_SIDE_PX = 1080
    private const val NOISE_TILE_PX = 72

    @Volatile
    private var cachedNoiseTile: Bitmap? = null

    private fun noiseTile(): Bitmap {
        cachedNoiseTile?.let { return it }
        return synchronized(this) {
            cachedNoiseTile ?: run {
                val pixels = IntArray(NOISE_TILE_PX * NOISE_TILE_PX)
                var seed = 0x51F7A329
                for (i in pixels.indices) {
                    seed = seed xor (seed shl 13)
                    seed = seed xor (seed ushr 17)
                    seed = seed xor (seed shl 5)
                    val luma = seed and 0xFF
                    val alpha = 10 + (luma * 18 / 255)
                    pixels[i] = (alpha shl 24) or (luma shl 16) or (luma shl 8) or luma
                }
                Bitmap.createBitmap(pixels, NOISE_TILE_PX, NOISE_TILE_PX, Bitmap.Config.ARGB_8888)
                    .also { cachedNoiseTile = it }
            }
        }
    }

    fun renderCardBackground(
        widthPx: Int,
        heightPx: Int,
        density: Float,
        style: WidgetResolvedStyle
    ): Bitmap {
        val safeW = widthPx.coerceIn(120, MAX_BITMAP_SIDE_PX)
        val safeH = heightPx.coerceIn(96, MAX_BITMAP_SIDE_PX)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val inset = (1f * density).coerceAtLeast(1f)
        val rect = RectF(inset, inset, safeW - inset, safeH - inset)
        val maxR = min(rect.width(), rect.height()) * 0.48f
        val cornerR = (style.cornerRadiusDp * density).coerceIn(10f, maxR)

        val clipPath = Path().apply {
            addRoundRect(rect, cornerR, cornerR, Path.Direction.CW)
        }

        val alpha = (style.surfaceOpacity * 255f).toInt().coerceIn(60, 255)

        when (style.uiStyle) {
            AppUiStyle.ONE_UI -> drawOneUiCard(canvas, rect, cornerR, style, alpha)
            AppUiStyle.MATERIAL_3 -> drawMaterial3Card(canvas, rect, cornerR, style, alpha, density)
            AppUiStyle.FROSTED_GLASS -> drawFrostedGlassCard(canvas, rect, clipPath, cornerR, style, alpha, density)
            AppUiStyle.LIQUID_GLASS -> drawLiquidGlassCard(canvas, rect, clipPath, cornerR, style, alpha, density)
        }

        return bitmap
    }

    private fun drawOneUiCard(
        canvas: Canvas,
        rect: RectF,
        cornerR: Float,
        style: WidgetResolvedStyle,
        alpha: Int
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(style.surfaceColor, alpha)
            this.style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, cornerR, cornerR, fill)
    }

    private fun drawMaterial3Card(
        canvas: Canvas,
        rect: RectF,
        cornerR: Float,
        style: WidgetResolvedStyle,
        alpha: Int,
        density: Float
    ) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                withAlpha(blend(style.surfaceColor, style.primaryContainerColor, if (style.isDark) 0.14f else 0.12f), alpha),
                withAlpha(style.surfaceColor, alpha),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerR, cornerR, fill)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = (1.1f * density).coerceAtLeast(1f)
            color = withAlpha(style.outlineVariantColor, if (style.isDark) 170 else 210)
        }
        canvas.drawRoundRect(rect, cornerR, cornerR, border)
    }

    private fun drawFrostedGlassCard(
        canvas: Canvas,
        rect: RectF,
        clipPath: Path,
        cornerR: Float,
        style: WidgetResolvedStyle,
        alpha: Int,
        density: Float
    ) {
        canvas.save()
        canvas.clipPath(clipPath)

        val base = if (style.trueBlack) {
            Color.rgb(16, 18, 24)
        } else if (style.isDark) {
            blend(style.surfaceColor, style.primaryContainerColor, 0.22f)
        } else {
            blend(Color.WHITE, style.surfaceVariantColor, 0.30f)
        }

        val topVeil = blend(base, Color.WHITE, if (style.isDark) 0.10f else 0.32f)
        val bottomVeil = blend(base, if (style.isDark) Color.BLACK else style.primaryContainerColor, 0.14f)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                withAlpha(topVeil, (alpha + 14).coerceAtMost(245)),
                withAlpha(bottomVeil, (alpha - 10).coerceAtLeast(65)),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, fill)

        // Palette ambient orb glow inside frosted card
        val orb1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val c = style.primaryColor
            shader = RadialGradient(
                rect.left + rect.width() * 0.16f,
                rect.top + rect.height() * 0.15f,
                rect.width() * 0.62f,
                withAlpha(c, if (style.isDark) 62 else 48),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, orb1)

        val orb2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val c = style.secondaryColor
            shader = RadialGradient(
                rect.left + rect.width() * 0.88f,
                rect.top + rect.height() * 0.85f,
                rect.width() * 0.56f,
                withAlpha(c, if (style.isDark) 44 else 38),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, orb2)

        // Fine satin micro-grain overlay
        val noisePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(noiseTile(), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            this.alpha = if (style.isDark) 110 else 86
        }
        canvas.drawRect(rect, noisePaint)

        // Soft top-center luminous bloom
        val bloom = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.centerX(),
                rect.top,
                rect.width() * 0.48f,
                withAlpha(Color.WHITE, if (style.isDark) 46 else 108),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, bloom)
        canvas.restore()

        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = (1.15f * density).coerceAtLeast(1.2f)
            shader = LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                intArrayOf(
                    withAlpha(Color.WHITE, if (style.isDark) 140 else 225),
                    withAlpha(blend(style.outlineVariantColor, Color.WHITE, 0.35f), if (style.isDark) 95 else 140),
                    withAlpha(Color.WHITE, if (style.isDark) 70 else 155)
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerR, cornerR, rim)
    }

    private fun drawLiquidGlassCard(
        canvas: Canvas,
        rect: RectF,
        clipPath: Path,
        cornerR: Float,
        style: WidgetResolvedStyle,
        alpha: Int,
        density: Float
    ) {
        canvas.save()
        canvas.clipPath(clipPath)

        val base = if (style.trueBlack) {
            Color.rgb(10, 11, 15)
        } else if (style.isDark) {
            blend(style.surfaceColor, style.primaryColor, 0.14f)
        } else {
            blend(Color.WHITE, style.primaryContainerColor, 0.24f)
        }

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                intArrayOf(
                    withAlpha(blend(base, Color.WHITE, if (style.isDark) 0.16f else 0.48f), (alpha + 18).coerceAtMost(240)),
                    withAlpha(base, alpha),
                    withAlpha(blend(base, Color.WHITE, if (style.isDark) 0.08f else 0.24f), (alpha + 8).coerceAtMost(236))
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, fill)

        // Organic refracted jewel accents
        val accent1 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.left + rect.width() * 0.20f,
                rect.top + rect.height() * 0.18f,
                rect.width() * 0.55f,
                withAlpha(style.primaryColor, if (style.isDark) 82 else 66),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, accent1)

        val accent2 = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                rect.left + rect.width() * 0.84f,
                rect.top + rect.height() * 0.82f,
                rect.width() * 0.52f,
                withAlpha(style.tertiaryColor, if (style.isDark) 74 else 58),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, accent2)

        // Diagonal glossy droplet face sheen
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.right * 0.68f, rect.bottom * 0.65f,
                intArrayOf(
                    withAlpha(Color.WHITE, if (style.isDark) 44 else 112),
                    withAlpha(Color.WHITE, 0)
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(rect, sheen)

        // Subtle inner thickness meniscus
        val meniscusInset = (3.5f * density).coerceAtLeast(3f)
        val meniscusRect = RectF(
            rect.left + meniscusInset,
            rect.top + meniscusInset,
            rect.right - meniscusInset,
            rect.bottom - meniscusInset
        )
        val meniscusPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = (2.2f * density).coerceAtLeast(2f)
            color = withAlpha(if (style.isDark) Color.WHITE else style.primaryColor, if (style.isDark) 18 else 22)
        }
        canvas.drawRoundRect(
            meniscusRect,
            (cornerR - meniscusInset).coerceAtLeast(4f),
            (cornerR - meniscusInset).coerceAtLeast(4f),
            meniscusPaint
        )
        canvas.restore()

        // Prismatic Fresnel specular rim
        val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = (1.5f * density).coerceAtLeast(1.5f)
            shader = LinearGradient(
                rect.left, rect.top, rect.right, rect.bottom,
                intArrayOf(
                    withAlpha(Color.WHITE, if (style.isDark) 168 else 242),
                    withAlpha(blend(Color.WHITE, style.primaryColor, 0.42f), if (style.isDark) 96 else 130),
                    withAlpha(blend(Color.WHITE, style.tertiaryColor, 0.35f), if (style.isDark) 82 else 115),
                    withAlpha(blend(Color.WHITE, style.primaryColor, 0.25f), if (style.isDark) 136 else 196)
                ),
                floatArrayOf(0f, 0.35f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerR, cornerR, rim)
    }

    /**
     * Renders the 7-day mood pulse sparkline and day-letter dots. When [hidePersonalData] is true,
     * draws calm neutral dots so nothing sensitive is exposed on the Home Screen.
     */
    fun renderMoodPulseChart(
        widthPx: Int,
        heightPx: Int,
        density: Float,
        style: WidgetResolvedStyle,
        days: List<DayMoodPoint>,
        hidePersonalData: Boolean
    ): Bitmap {
        val safeW = widthPx.coerceIn(220, MAX_BITMAP_SIDE_PX)
        val safeH = heightPx.coerceIn(90, 360)
        val bitmap = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val safeDays = if (days.size == 7) days else List(7) { i ->
            days.getOrNull(i) ?: DayMoodPoint("", listOf("M", "T", "W", "T", "F", "S", "S")[i], null, 0)
        }

        val padX = 20f * density
        val topPad = 14f * density
        val labelSpace = 22f * density
        val chartBottom = safeH - labelSpace
        val chartTop = topPad
        val chartH = (chartBottom - chartTop).coerceAtLeast(24f)
        val usableW = (safeW - padX * 2f).coerceAtLeast(60f)
        val stepX = usableW / 6f

        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(style.outlineVariantColor, if (style.isDark) 95 else 130)
            strokeWidth = (1f * density).coerceAtLeast(1f)
        }
        val midY = chartTop + chartH * 0.5f
        canvas.drawLine(padX, midY, safeW - padX, midY, guidePaint)

        val points = safeDays.mapIndexed { idx, day ->
            val x = padX + stepX * idx
            val y = if (!hidePersonalData && day.moodLevel != null) {
                val frac = (day.moodLevel.coerceIn(1, 5) - 1) / 4f
                chartBottom - frac * chartH
            } else {
                midY
            }
            Triple(x, y, day)
        }

        if (!hidePersonalData) {
            val definedPoints = points.filter { it.third.moodLevel != null }
            if (definedPoints.size >= 2) {
                val linePath = Path().apply {
                    moveTo(definedPoints.first().first, definedPoints.first().second)
                    for (i in 1 until definedPoints.size) {
                        val prev = definedPoints[i - 1]
                        val curr = definedPoints[i]
                        val cx = (prev.first + curr.first) * 0.5f
                        cubicTo(cx, prev.second, cx, curr.second, curr.first, curr.second)
                    }
                }
                val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    this.style = Paint.Style.STROKE
                    strokeWidth = (2.6f * density).coerceAtLeast(2f)
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    color = withAlpha(style.primaryColor, 200)
                }
                canvas.drawPath(linePath, linePaint)
            }
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(style.onSurfaceVariantColor, 215)
            textSize = 11f * density
            textAlign = Paint.Align.CENTER
            isFakeBoldText = false
        }

        val dotRadius = (5.5f * density).coerceAtLeast(5f)
        val dotFill = Paint(Paint.ANTI_ALIAS_FLAG)
        val dotRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = (1.5f * density).coerceAtLeast(1.2f)
        }

        points.forEachIndexed { idx, (x, y, day) ->
            val level = if (hidePersonalData) null else day.moodLevel
            if (level != null) {
                val color = moodColorForLevel(level, style.isDark).toArgb()
                dotFill.color = color
                dotRing.color = withAlpha(style.surfaceColor, 235)
                canvas.drawCircle(x, y, dotRadius + 1.5f * density, dotRing)
                canvas.drawCircle(x, y, dotRadius, dotFill)
            } else {
                dotFill.color = withAlpha(style.outlineVariantColor, if (style.isDark) 130 else 170)
                canvas.drawCircle(x, y, dotRadius * 0.72f, dotFill)
            }
            labelPaint.isFakeBoldText = idx == points.lastIndex
            labelPaint.color = if (idx == points.lastIndex) {
                style.onSurfaceColor
            } else {
                withAlpha(style.onSurfaceVariantColor, 200)
            }
            canvas.drawText(day.dayLetter, x, safeH - 5f * density, labelPaint)
        }

        return bitmap
    }

    /**
     * Draws a crisp circular mood badge matching Sonder's minimal calm face icons.
     */
    fun renderMoodBadge(
        sizePx: Int,
        moodLevel: Int?,
        style: WidgetResolvedStyle
    ): Bitmap {
        val safeSize = sizePx.coerceIn(48, 180)
        val bitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val c = safeSize * 0.5f
        val r = safeSize * 0.44f

        val baseColor = if (moodLevel != null) {
            moodColorForLevel(moodLevel.coerceIn(1, 5), style.isDark).toArgb()
        } else {
            style.primaryContainerColor
        }

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (moodLevel != null) withAlpha(baseColor, 58) else baseColor
        }
        canvas.drawCircle(c, c, r, bg)

        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = (safeSize * 0.065f).coerceAtLeast(2.2f)
            strokeCap = Paint.Cap.ROUND
            color = if (moodLevel != null) baseColor else style.onPrimaryContainerColor
        }
        canvas.drawCircle(c, c, r, stroke)

        if (moodLevel == null) {
            // Simple neutral sparkle dot when no check-in or hidden
            val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.onPrimaryContainerColor }
            canvas.drawCircle(c, c, safeSize * 0.09f, dot)
            return bitmap
        }

        val eyeY = c - r * 0.22f
        val eyeOffsetX = r * 0.30f
        val eyeR = (safeSize * 0.055f).coerceAtLeast(2f)
        val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = baseColor }
        canvas.drawCircle(c - eyeOffsetX, eyeY, eyeR, eyePaint)
        canvas.drawCircle(c + eyeOffsetX, eyeY, eyeR, eyePaint)

        val mouthPath = Path()
        val mouthW = r * 0.40f
        val mouthY = c + r * 0.24f
        when (moodLevel.coerceIn(1, 5)) {
            1 -> {
                mouthPath.moveTo(c - mouthW, mouthY + r * 0.14f)
                mouthPath.quadTo(c, mouthY - r * 0.16f, c + mouthW, mouthY + r * 0.14f)
            }
            2 -> {
                mouthPath.moveTo(c - mouthW, mouthY + r * 0.08f)
                mouthPath.quadTo(c, mouthY - r * 0.06f, c + mouthW, mouthY + r * 0.08f)
            }
            3 -> {
                mouthPath.moveTo(c - mouthW, mouthY)
                mouthPath.lineTo(c + mouthW, mouthY)
            }
            4 -> {
                mouthPath.moveTo(c - mouthW, mouthY - r * 0.04f)
                mouthPath.quadTo(c, mouthY + r * 0.22f, c + mouthW, mouthY - r * 0.04f)
            }
            else -> {
                mouthPath.moveTo(c - mouthW * 1.05f, mouthY - r * 0.10f)
                mouthPath.quadTo(c, mouthY + r * 0.34f, c + mouthW * 1.05f, mouthY - r * 0.10f)
            }
        }
        canvas.drawPath(mouthPath, stroke)
        return bitmap
    }

    @ColorInt
    fun withAlpha(@ColorInt color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    @ColorInt
    fun blend(@ColorInt from: Int, @ColorInt to: Int, ratio: Float): Int {
        val t = ratio.coerceIn(0f, 1f)
        val inv = 1f - t
        return Color.argb(
            (Color.alpha(from) * inv + Color.alpha(to) * t).toInt(),
            (Color.red(from) * inv + Color.red(to) * t).toInt(),
            (Color.green(from) * inv + Color.green(to) * t).toInt(),
            (Color.blue(from) * inv + Color.blue(to) * t).toInt()
        )
    }
}

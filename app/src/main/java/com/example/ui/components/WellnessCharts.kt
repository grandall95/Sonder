package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.model.AssessmentType
import com.example.data.model.WellnessAssessment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyMoodPoint(
    val dateLabel: String,
    val avgMood: Float,        // 1..5
    val avgTemperature: Float? // 1..10
)

@Composable
fun MoodAndTemperatureChart(
    points: List<DailyMoodPoint>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendDot(color = primary, label = "Mood (1–5)")
            LegendDot(color = secondary, label = "Intensity (1–10)")
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Log check-ins to chart your emotional rhythm",
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
            ) {
                val padH = 16.dp.toPx()
                val padV = 12.dp.toPx()
                val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                val chartH = (size.height - padV * 2).coerceAtLeast(1f)

                // Horizontal reference lines for levels 1..5
                for (i in 0..4) {
                    val y = padV + chartH * (i / 4f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.5f),
                        start = Offset(padH, y),
                        end = Offset(padH + chartW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val stepX = if (points.size <= 1) 0f else chartW / (points.size - 1)
                val moodOffsets = points.mapIndexed { idx, pt ->
                    val x = if (points.size == 1) padH + chartW / 2f else padH + idx * stepX
                    val norm = ((pt.avgMood - 1f) / 4f).coerceIn(0f, 1f)
                    val y = padV + chartH * (1f - norm)
                    Offset(x, y)
                }

                // Temperature line (normalized 1..10 -> 0..1)
                val tempOffsets = points.mapIndexedNotNull { idx, pt ->
                    val t = pt.avgTemperature ?: return@mapIndexedNotNull null
                    val x = if (points.size == 1) padH + chartW / 2f else padH + idx * stepX
                    val norm = ((t - 1f) / 9f).coerceIn(0f, 1f)
                    val y = padV + chartH * (1f - norm)
                    Offset(x, y)
                }

                if (tempOffsets.size >= 2) {
                    val tempPath = Path().apply {
                        moveTo(tempOffsets.first().x, tempOffsets.first().y)
                        tempOffsets.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = tempPath,
                        color = secondary.copy(alpha = 0.7f),
                        style = Stroke(
                            width = 2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                        )
                    )
                }
                tempOffsets.forEach { pt ->
                    drawCircle(color = secondary, radius = 3.5.dp.toPx(), center = pt)
                }

                if (moodOffsets.size >= 2) {
                    val moodPath = Path().apply {
                        moveTo(moodOffsets.first().x, moodOffsets.first().y)
                        moodOffsets.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(
                        path = moodPath,
                        color = primary,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }
                moodOffsets.forEach { pt ->
                    drawCircle(color = primary, radius = 5.dp.toPx(), center = pt)
                    drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = points.first().dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                if (points.size > 2) {
                    Text(
                        text = points[points.size / 2].dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }
                if (points.size > 1) {
                    Text(
                        text = points.last().dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }
            }
        }
    }
}

@Composable
fun FrequencyBarList(
    items: List<Pair<String, Int>>,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val maxCount = (items.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items.forEach { (label, count) ->
            val fraction = (count.toFloat() / maxCount.toFloat()).coerceIn(0.08f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${count}×",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val trackColor = if (com.example.ui.theme.LocalAppUiStyle.current.isGlassStyle) {
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(trackColor)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

@Composable
fun AssessmentTrendChart(
    assessments: List<WellnessAssessment>,
    modifier: Modifier = Modifier
) {
    val phqColor = MaterialTheme.colorScheme.primary
    val gadColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    val sorted = assessments.sortedBy { it.completedAtMillis }
    val phq = sorted.filter { it.type == AssessmentType.PHQ9 }
    val gad = sorted.filter { it.type == AssessmentType.GAD7 }
    val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            LegendDot(color = phqColor, label = "PHQ-9 (0–27)")
            LegendDot(color = gadColor, label = "GAD-7 (0–21)")
        }
        Spacer(modifier = Modifier.height(10.dp))

        if (sorted.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Complete your first bi-weekly screening to track scores over time",
                    style = MaterialTheme.typography.bodySmall,
                    color = labelColor
                )
            }
        } else {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(144.dp)
            ) {
                val padH = 14.dp.toPx()
                val padV = 12.dp.toPx()
                val chartW = (size.width - padH * 2).coerceAtLeast(1f)
                val chartH = (size.height - padV * 2).coerceAtLeast(1f)
                val maxScale = 27f

                // Reference bands at 5 (Mild), 10 (Moderate), 15 (Mod Severe)
                listOf(5f, 10f, 15f, 20f).forEach { threshold ->
                    val y = padV + chartH * (1f - (threshold / maxScale))
                    drawLine(
                        color = gridColor.copy(alpha = 0.55f),
                        start = Offset(padH, y),
                        end = Offset(padH + chartW, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                val minTime = sorted.first().completedAtMillis
                val maxTime = sorted.last().completedAtMillis
                val span = (maxTime - minTime).coerceAtLeast(1L)

                fun plotSeries(series: List<WellnessAssessment>, color: Color) {
                    if (series.isEmpty()) return
                    val offsets = series.mapIndexed { idx, a ->
                        val x = if (sorted.size == 1 || span <= 1L) {
                            padH + chartW * ((idx + 1f) / (series.size + 1f))
                        } else {
                            padH + chartW * ((a.completedAtMillis - minTime).toFloat() / span.toFloat())
                        }
                        val y = padV + chartH * (1f - (a.totalScore.toFloat() / maxScale).coerceIn(0f, 1f))
                        Offset(x, y)
                    }
                    if (offsets.size >= 2) {
                        val path = Path().apply {
                            moveTo(offsets.first().x, offsets.first().y)
                            offsets.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(
                            path = path,
                            color = color,
                            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                        )
                    }
                    offsets.forEach { pt ->
                        drawCircle(color = color, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
                    }
                }

                plotSeries(phq, phqColor)
                plotSeries(gad, gadColor)
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = dateFmt.format(Date(sorted.first().completedAtMillis)),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
                if (sorted.size > 1) {
                    Text(
                        text = dateFmt.format(Date(sorted.last().completedAtMillis)),
                        style = MaterialTheme.typography.labelSmall,
                        color = labelColor
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.data.model.AssessmentType
import com.example.data.model.WellnessAssessment
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

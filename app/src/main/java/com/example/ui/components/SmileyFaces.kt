package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.MoodSmiley
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.moodColorForLevel

@Composable
fun FiveSmileySelector(
    selectedLevel: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    showLabels: Boolean = true
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        MoodSmiley.entries.forEach { mood ->
            val isSelected = selectedLevel == mood.level
            val accent = moodColorForLevel(mood.level, isDark)
            val scale by animateFloatAsState(
                targetValue = if (isSelected) 1.08f else 0.96f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                ),
                label = "smiley_scale_${mood.level}"
            )
            val containerColor by animateColorAsState(
                targetValue = if (isSelected) {
                    accent.copy(alpha = if (isDark) 0.24f else 0.16f)
                } else {
                    Color.Transparent
                },
                label = "smiley_bg_${mood.level}"
            )
            val borderColor by animateColorAsState(
                targetValue = if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant,
                label = "smiley_border_${mood.level}"
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = ripple(bounded = true),
                        role = Role.RadioButton,
                        onClick = { onSelect(mood.level) }
                    )
                    .semantics {
                        selected = isSelected
                        contentDescription = "${mood.label} mood: ${mood.shortHint}"
                    }
                    .testTag("mood_smiley_${mood.level}")
                    .padding(vertical = 6.dp, horizontal = 2.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .scale(scale)
                        .clip(CircleShape)
                        .background(containerColor)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = borderColor,
                            shape = CircleShape
                        )
                ) {
                    SmileyFaceGlyph(
                        level = mood.level,
                        tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        filled = isSelected,
                        modifier = Modifier.size(34.dp)
                    )
                }
                if (showLabels) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun SmileyFaceBadge(
    level: Int,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val isDark = LocalIsDarkTheme.current
    val accent = moodColorForLevel(level, isDark)
    val mood = MoodSmiley.fromLevel(level)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = if (isDark) 0.22f else 0.14f))
            .border(1.dp, accent.copy(alpha = 0.45f), CircleShape)
            .semantics { contentDescription = "Mood: ${mood.label}" }
    ) {
        SmileyFaceGlyph(
            level = level,
            tint = accent,
            filled = true,
            modifier = Modifier.size(size * 0.64f)
        )
    }
}

@Composable
fun SmileyFaceGlyph(
    level: Int,
    tint: Color,
    filled: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.085f).coerceAtLeast(2.2f)
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round)

        val cx = w / 2f
        val cy = h / 2f
        val radius = minOf(w, h) * 0.44f

        // Subtle face ring
        drawCircle(
            color = tint.copy(alpha = if (filled) 0.12f else 0f),
            radius = radius,
            center = Offset(cx, cy)
        )
        drawCircle(
            color = tint,
            radius = radius,
            center = Offset(cx, cy),
            style = stroke
        )

        val eyeY = cy - radius * 0.22f
        val eyeOffsetX = radius * 0.34f
        val eyeRadius = radius * 0.095f

        when (level.coerceIn(1, 5)) {
            1 -> {
                // Low: gently downcast eyes & deep frown arc
                drawLine(
                    color = tint,
                    start = Offset(cx - eyeOffsetX - eyeRadius, eyeY - eyeRadius * 0.3f),
                    end = Offset(cx - eyeOffsetX + eyeRadius, eyeY + eyeRadius * 0.5f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(cx + eyeOffsetX + eyeRadius, eyeY - eyeRadius * 0.3f),
                    end = Offset(cx + eyeOffsetX - eyeRadius, eyeY + eyeRadius * 0.5f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
                drawArc(
                    color = tint,
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 0.40f, cy + radius * 0.18f),
                    size = Size(radius * 0.80f, radius * 0.55f),
                    style = stroke
                )
            }
            2 -> {
                // Heavy: soft dot eyes & subtle downward mouth
                drawCircle(color = tint, radius = eyeRadius, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(color = tint, radius = eyeRadius, center = Offset(cx + eyeOffsetX, eyeY))
                drawArc(
                    color = tint,
                    startAngle = 215f,
                    sweepAngle = 110f,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 0.36f, cy + radius * 0.24f),
                    size = Size(radius * 0.72f, radius * 0.32f),
                    style = stroke
                )
            }
            3 -> {
                // Steady: calm dot eyes & serene horizontal line
                drawCircle(color = tint, radius = eyeRadius, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(color = tint, radius = eyeRadius, center = Offset(cx + eyeOffsetX, eyeY))
                drawLine(
                    color = tint,
                    start = Offset(cx - radius * 0.30f, cy + radius * 0.28f),
                    end = Offset(cx + radius * 0.30f, cy + radius * 0.28f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }
            4 -> {
                // Good: bright dot eyes & warm smile
                drawCircle(color = tint, radius = eyeRadius, center = Offset(cx - eyeOffsetX, eyeY))
                drawCircle(color = tint, radius = eyeRadius, center = Offset(cx + eyeOffsetX, eyeY))
                drawArc(
                    color = tint,
                    startAngle = 25f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 0.40f, cy - radius * 0.04f),
                    size = Size(radius * 0.80f, radius * 0.56f),
                    style = stroke
                )
            }
            else -> {
                // Radiant: happy curved eyes & broad joyful smile
                drawArc(
                    color = tint,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - eyeOffsetX - eyeRadius * 1.4f, eyeY - eyeRadius),
                    size = Size(eyeRadius * 2.8f, eyeRadius * 2.2f),
                    style = stroke
                )
                drawArc(
                    color = tint,
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx + eyeOffsetX - eyeRadius * 1.4f, eyeY - eyeRadius),
                    size = Size(eyeRadius * 2.8f, eyeRadius * 2.2f),
                    style = stroke
                )
                drawArc(
                    color = tint,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - radius * 0.45f, cy - radius * 0.08f),
                    size = Size(radius * 0.90f, radius * 0.68f),
                    style = stroke
                )
            }
        }
    }
}

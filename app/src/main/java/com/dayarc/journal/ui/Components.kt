package com.dayarc.journal.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayarc.journal.data.Quote
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SectionLabel(text: String, color: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color)
}

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
    Button(
        onClick = onClick, enabled = enabled, modifier = modifier.heightIn(min = 56.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
    ) {
        if (icon != null) { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun IconLabelButton(icon: ImageVector, label: String, onClick: () -> Unit, tint: Color = MaterialTheme.colorScheme.onSurface) {
    Row(
        Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 12.dp)
            .semantics { contentDescription = label },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = tint)
    }
}

/** Signature Day Arc: sun disc travels the arc with time of day; progress arc fills with ritual completion. */
@Composable
fun DayArc(progress: Float, ritualFraction: Float, streak: Int, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    val clay = MaterialTheme.colorScheme.primary
    val sage = MaterialTheme.colorScheme.secondary
    val hair = MaterialTheme.colorScheme.outline
    val animProgress by animateFloatAsState(progress, tween(1200, easing = FastOutSlowInEasing), label = "arc")
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        Canvas(
            Modifier.weight(1f).height(104.dp)
                .semantics { contentDescription = "Day arc. Sun position shows time of day. Streak $streak days." }
        ) {
            val w = size.width; val h = size.height
            val arcW = w * 0.92f; val arcH = h * 1.55f
            val left = (w - arcW) / 2f; val top = h - arcH + 14f
            drawArc(hair, 180f, 180f, false, Offset(left, top), Size(arcW, arcH), style = Stroke(2.5f, cap = StrokeCap.Round))
            if (ritualFraction > 0f) drawArc(clay, 180f, 180f * ritualFraction.coerceIn(0f, 1f), false,
                Offset(left, top), Size(arcW, arcH), style = Stroke(size.minDimension * 0.042f, cap = StrokeCap.Round))
            drawLine(sage, Offset(0f, h - 2f), Offset(w, h - 2f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            val angle = PI * (1.0 - animProgress)
            val cx = left + arcW / 2f + (arcW / 2f) * cos(angle).toFloat()
            val cy = top + arcH / 2f - (arcH / 2f) * sin(angle).toFloat()
            drawCircle(clay, radius = 11f, center = Offset(cx, cy))
        }
        Spacer(Modifier.width(16.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("$streak", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 44.sp, lineHeight = 44.sp, color = ink, maxLines = 1)
            Text("day streak", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
fun QuotePoster(quote: Quote, modifier: Modifier = Modifier, dark: Boolean = false, big: Boolean = false) {
    val bg = if (dark) PosterDark else SageDeep
    Column(
        modifier.clip(RoundedCornerShape(20.dp)).background(bg).padding(if (big) 32.dp else 24.dp)
    ) {
        Canvas(Modifier.size(width = 44.dp, height = 20.dp)) {
            drawArc(Cream, 180f, 180f, false, Offset(2f, 2f), Size(size.width - 4f, size.height * 1.7f), style = Stroke(2.5f, cap = StrokeCap.Round))
            drawLine(Cream, Offset(0f, size.height - 2f), Offset(size.width, size.height - 2f), 2.5f, StrokeCap.Round)
        }
        Spacer(Modifier.height(16.dp))
        Text("“${quote.text}”", fontFamily = Serif, fontWeight = FontWeight.Medium,
            fontSize = if (big) 32.sp else 24.sp, lineHeight = if (big) 40.sp else 32.sp, color = Cream)
        Spacer(Modifier.height(16.dp))
        Text(quote.displayAttribution, style = MaterialTheme.typography.labelMedium, color = Cream.copy(alpha = 0.75f))
    }
}

/** Original flat vector-style series covers, motif by index. */
@Composable
fun SeriesCover(index: Int, modifier: Modifier = Modifier) {
    val palettes = listOf(
        Color(0xFFDCE5DA) to Sage, Color(0xFFF0DFCE) to Clay, Color(0xFFE4E0D2) to SageDeep,
        Color(0xFFF3EDE1) to Sage, Color(0xFFEAD9D2) to ClayDark, Color(0xFFDDE3D5) to SageDeep
    )
    val (bg, fg) = palettes[index % palettes.size]
    Canvas(modifier.clip(RoundedCornerShape(16.dp)).background(bg)) {
        val w = size.width; val h = size.height
        when (index % 4) {
            0 -> { // dawn arc
                drawArc(fg, 180f, 180f, false, Offset(w * 0.18f, h * 0.28f), Size(w * 0.64f, h * 0.95f), style = Stroke(size.minDimension * 0.042f, cap = StrokeCap.Round))
                drawCircle(Clay, size.minDimension * 0.135f, Offset(w * 0.62f, h * 0.36f))
                drawLine(fg, Offset(w * 0.1f, h * 0.76f), Offset(w * 0.9f, h * 0.76f), size.minDimension * 0.042f, StrokeCap.Round)
            }
            1 -> { // branch
                val path = Path().apply { moveTo(w * 0.3f, h * 0.88f); quadraticTo(w * 0.42f, h * 0.5f, w * 0.66f, h * 0.16f) }
                drawPath(path, fg, style = Stroke(size.minDimension * 0.042f, cap = StrokeCap.Round))
                listOf(0.42f to 0.62f, 0.5f to 0.46f, 0.58f to 0.32f).forEach { (x, y) ->
                    drawCircle(fg, size.minDimension * 0.156f, Offset(w * x, h * y))
                    drawCircle(fg.copy(alpha = 0.55f), size.minDimension * 0.125f, Offset(w * (x + 0.13f), h * (y - 0.06f)))
                }
            }
            2 -> { // mountains
                val path = Path().apply {
                    moveTo(w * 0.06f, h * 0.82f); lineTo(w * 0.36f, h * 0.3f); lineTo(w * 0.56f, h * 0.58f)
                    lineTo(w * 0.72f, h * 0.36f); lineTo(w * 0.96f, h * 0.82f); close()
                }
                drawPath(path, fg.copy(alpha = 0.85f))
                drawCircle(Clay, size.minDimension * 0.125f, Offset(w * 0.78f, h * 0.24f))
            }
            else -> { // moon
                drawCircle(fg, w * 0.21f, Offset(w * 0.5f, h * 0.46f))
                drawCircle(bg, w * 0.18f, Offset(w * 0.6f, h * 0.38f))
                drawCircle(Clay, size.minDimension * 0.062f, Offset(w * 0.76f, h * 0.66f))
                drawCircle(fg, size.minDimension * 0.042f, Offset(w * 0.26f, h * 0.24f))
            }
        }
    }
}

val MoodLabels = listOf("Heavy", "Low", "Steady", "Light", "Bright")

/** Line face drawn on canvas; mouth curve encodes mood. */
@Composable
fun MoodFace(mood: Int, selected: Boolean, onClick: () -> Unit) {
    val clay = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    val ring = if (selected) clay else MaterialTheme.colorScheme.outline
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(56.dp).clip(CircleShape)
                .background(if (selected) clay.copy(alpha = 0.12f) else Color.Transparent)
                .border(if (selected) 2.dp else 1.dp, ring, CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = "Mood ${MoodLabels.getOrNull(mood) ?: ""}${if (selected) ", selected" else ""}" },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(36.dp)) {
                val c = if (selected) clay else ink
                drawCircle(c, 3.2f, Offset(size.width * 0.36f, size.height * 0.4f))
                drawCircle(c, 3.2f, Offset(size.width * 0.64f, size.height * 0.4f))
                val curve = (mood - 2) * 5f // -10..+10
                val path = Path().apply {
                    moveTo(size.width * 0.32f, size.height * 0.66f - curve * 0.4f)
                    quadraticTo(size.width * 0.5f, size.height * 0.66f + curve, size.width * 0.68f, size.height * 0.66f - curve * 0.4f)
                }
                drawPath(path, c, style = Stroke(3f, cap = StrokeCap.Round))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(MoodLabels.getOrNull(mood) ?: "", style = MaterialTheme.typography.labelSmall,
            color = if (selected) clay else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center)
    }
}

package com.dayarc.journal.ui.breathing

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Breathing visuals: every pattern gets its own shape + motion, so the
 * exercise is recognisable before a word is read. Pure Canvas, no theme
 * dependency — drawn on PosterDark, cream/sage/slate/gold/clay only.
 *
 * [breathLevel] is 0 (empty) .. 1 (full); [phaseProgress] is 0..1 within
 * the current phase; [cycle] counts completed rounds (alternate-nostril
 * side flips with its parity).
 */

enum class BreathPhase { IN, HOLD_IN, OUT, HOLD_OUT }

private val PosterDark = Color(0xFF14201A)
private val Cream = Color(0xFFF3EDE1)
private val Sage = Color(0xFF9DB3A2)
private val SageMid = Color(0xFF5F7161)
private val Slate = Color(0xFF7A8BA8)
private val Gold = Color(0xFFD9A441)
private val Clay = Color(0xFFD97B4F)

/** Family colour per pattern: calm sage, sleep slate, energy gold, focus clay. */
fun breathAccent(patternKey: String): Color = when (patternKey) {
    "box", "sos" -> Clay
    "awake", "energy-boost", "before-exercising", "creativity-boost" -> Gold
    "unwind-work", "before-sleep", "afternoon-nap" -> Slate
    // deep, calm, pain-relief, rotate-inhalation (split sage/clay in-canvas),
    // lung-health, before-eating, easy-calm, and anything unknown.
    else -> Sage
}

/**
 * True when the shape leaves the centre quiet enough for the phase word +
 * count to sit inside the canvas. False shapes put their meaning in the
 * middle (perimeter, wave, staircase, twin dots, hammock) — text goes below.
 */
fun breathTextInside(patternKey: String): Boolean = when (patternKey) {
    "box", "rotate-inhalation", "unwind-work", "before-exercising", "afternoon-nap" -> false
    else -> true
}

@Composable
fun BreathCanvas(
    patternKey: String,
    phase: BreathPhase,
    phaseProgress: Float,
    breathLevel: Float,
    cycle: Int,
    modifier: Modifier = Modifier
) {
    val p = phaseProgress.coerceIn(0f, 1f)
    val b = breathLevel.coerceIn(0f, 1f)
    Canvas(modifier) {
        val c = center
        val r = size.minDimension * 0.42f
        if (r <= 0f) return@Canvas
        when (patternKey) {
            "box" -> drawBox(c, r, phase, p)
            "awake" -> drawSunRise(c, r, b)
            "calm" -> drawTideArc(c, r, phase, p, b)
            "energy-boost" -> drawPulseRings(c, r, b)
            "before-exercising" -> drawSteps(c, r, phase, p)
            "sos" -> drawAnchorRing(c, r, phase, b)
            "creativity-boost" -> drawPetalBloom(c, r, b)
            "unwind-work" -> drawWaveLine(c, r, p, b)
            "before-sleep" -> drawMoonArc(c, r, b)
            "afternoon-nap" -> drawHammock(c, r, b)
            "pain-relief" -> drawSoftHalo(c, r, b)
            "rotate-inhalation" -> drawTwinDots(c, r, phase, p, b, cycle)
            "lung-health" -> drawBellows(c, r, b)
            "before-eating" -> drawBowlFill(c, r, b)
            "easy-calm" -> drawSingleDot(c, r, b)
            else -> drawSineDisc(c, r, b) // "deep" and unknown keys
        }
    }
}

/** Static mini glyph for the selector grid: same shape, mid-breath. */
@Composable
fun BreathGlyph(patternKey: String, modifier: Modifier = Modifier) {
    BreathCanvas(
        patternKey = patternKey,
        phase = BreathPhase.IN,
        phaseProgress = 0.5f,
        breathLevel = 0.7f,
        cycle = 0,
        modifier = modifier
    )
}

/**
 * The rhythm itself, as segments: width ∝ seconds, completed full accent,
 * active filled to [phaseProgress] over a cream track, upcoming track only.
 */
@Composable
fun BreathPhaseBar(
    phases: List<Pair<BreathPhase, Int>>,
    activeIndex: Int,
    phaseProgress: Float,
    patternKey: String,
    modifier: Modifier = Modifier
) {
    val accent = breathAccent(patternKey)
    val p = phaseProgress.coerceIn(0f, 1f)
    Canvas(modifier.height(6.dp)) {
        if (phases.isEmpty()) return@Canvas
        val gap = 4.dp.toPx()
        val corner = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        val seconds = phases.map { it.second.coerceAtLeast(1) }
        val total = seconds.sum().toFloat()
        val usable = (size.width - gap * (phases.size - 1)).coerceAtLeast(0f)
        var x = 0f
        phases.forEachIndexed { i, _ ->
            val w = usable * seconds[i] / total
            if (w > 0f) {
                drawRoundRect(
                    color = Cream.copy(alpha = 0.18f),
                    topLeft = Offset(x, 0f),
                    size = Size(w, size.height),
                    cornerRadius = corner
                )
                val fill = when {
                    i < activeIndex -> 1f
                    i == activeIndex -> p
                    else -> 0f
                }
                if (fill > 0f) {
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(x, 0f),
                        size = Size((w * fill).coerceAtLeast(size.height).coerceAtMost(w), size.height),
                        cornerRadius = corner
                    )
                }
            }
            x += w + gap
        }
    }
}

// ---------------------------------------------------------------- shapes

private fun DrawScope.hair(r: Float): Float = (r * 0.02f).coerceAtLeast(1.2f)

private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/** box — a clay sun walks the square: one edge per phase. */
private fun DrawScope.drawBox(c: Offset, r: Float, phase: BreathPhase, p: Float) {
    val h = r * 0.86f
    drawRoundRect(
        color = Cream.copy(alpha = 0.25f),
        topLeft = Offset(c.x - h, c.y - h),
        size = Size(h * 2f, h * 2f),
        cornerRadius = CornerRadius(r * 0.10f, r * 0.10f),
        style = Stroke(width = hair(r))
    )
    // Corners in walking order, starting bottom-left.
    val corners = listOf(
        Offset(c.x - h, c.y + h), Offset(c.x + h, c.y + h),
        Offset(c.x + h, c.y - h), Offset(c.x - h, c.y - h),
        Offset(c.x - h, c.y + h)
    )
    val edge = phase.ordinal // IN bottom, HOLD_IN right, OUT top, HOLD_OUT left
    drawPolyline(corners, (edge + p) / 4f, Clay, r * 0.035f)
    val dot = pointAlong(corners, (edge + p) / 4f)
    drawCircle(Clay, radius = r * 0.06f, center = dot)
    drawCircle(Cream, radius = r * 0.025f, center = dot)
    drawCircle(Cream.copy(alpha = 0.30f), radius = r * 0.02f, center = c)
}

/** deep (and fallback) — a sage disc swelling toward a fixed target ring. */
private fun DrawScope.drawSineDisc(c: Offset, r: Float, b: Float) {
    drawCircle(
        color = Sage.copy(alpha = 0.40f),
        radius = r * 0.94f,
        center = c,
        style = Stroke(
            width = hair(r),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.06f, r * 0.05f))
        )
    )
    drawCircle(SageMid, radius = r * (0.38f + 0.50f * b), center = c)
    drawCircle(
        color = Sage.copy(alpha = 0.55f),
        radius = r * (0.38f + 0.50f * b),
        center = c,
        style = Stroke(width = hair(r))
    )
}

/** awake — a gold sun crossing a semicircle over the horizon. */
private fun DrawScope.drawSunRise(c: Offset, r: Float, b: Float) {
    val horizonY = c.y + r * 0.62f
    val arcR = r * 0.78f
    drawArc(
        color = Cream.copy(alpha = 0.22f),
        startAngle = 180f, sweepAngle = 180f, useCenter = false,
        topLeft = Offset(c.x - arcR, horizonY - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = hair(r), cap = StrokeCap.Round)
    )
    drawLine(
        color = Cream.copy(alpha = 0.45f),
        start = Offset(c.x - r * 0.95f, horizonY),
        end = Offset(c.x + r * 0.95f, horizonY),
        strokeWidth = hair(r),
        cap = StrokeCap.Round
    )
    val angle = PI * (1.0 - b) // left horizon -> top -> right horizon
    val sun = Offset(
        c.x + (cos(angle) * arcR).toFloat(),
        horizonY - (sin(angle) * arcR).toFloat()
    )
    drawCircle(Gold.copy(alpha = 0.25f), radius = r * 0.17f, center = sun)
    drawCircle(Gold, radius = r * 0.10f, center = sun)
}

/** calm — a thick tide arc filling with the breath; holds breathe alpha. */
private fun DrawScope.drawTideArc(c: Offset, r: Float, phase: BreathPhase, p: Float, b: Float) {
    val arcR = r * 0.80f
    val topLeft = Offset(c.x - arcR, c.y - arcR)
    val arcSize = Size(arcR * 2f, arcR * 2f)
    drawArc(
        color = Cream.copy(alpha = 0.14f),
        startAngle = 150f, sweepAngle = 240f, useCenter = false,
        topLeft = topLeft, size = arcSize,
        style = Stroke(width = r * 0.13f, cap = StrokeCap.Round)
    )
    val holding = phase == BreathPhase.HOLD_IN || phase == BreathPhase.HOLD_OUT
    val alpha = if (holding) 0.65f + 0.35f * sin(p * PI).toFloat() else 1f
    val sweep = 240f * b
    if (sweep > 0.5f) {
        drawArc(
            color = Sage.copy(alpha = alpha),
            startAngle = 150f, sweepAngle = sweep, useCenter = false,
            topLeft = topLeft, size = arcSize,
            style = Stroke(width = r * 0.13f, cap = StrokeCap.Round)
        )
    }
    val endAngle = (150f + sweep) * PI / 180.0
    drawCircle(
        Cream, radius = r * 0.045f,
        center = Offset(
            c.x + (cos(endAngle) * arcR).toFloat(),
            c.y + (sin(endAngle) * arcR).toFloat()
        )
    )
}

/** energy-boost — gold rings pulsing outward from a bright core. */
private fun DrawScope.drawPulseRings(c: Offset, r: Float, b: Float) {
    for (i in 0..2) {
        val t = (b + i / 3f) % 1f
        drawCircle(
            color = Gold.copy(alpha = (1f - t) * 0.75f),
            radius = r * (0.22f + 0.72f * t),
            center = c,
            style = Stroke(width = r * 0.03f)
        )
    }
    drawCircle(Gold, radius = r * (0.10f + 0.05f * b), center = c)
}

/** before-exercising — a staircase the dot climbs, one flight per phase. */
private fun DrawScope.drawSteps(c: Offset, r: Float, phase: BreathPhase, p: Float) {
    val x0 = c.x - r * 0.88f
    val tread = r * 0.44f
    val rise = r * 0.36f
    val baseY = c.y + r * 0.66f
    val points = mutableListOf(Offset(x0, baseY))
    for (i in 0..3) {
        points += Offset(x0 + tread * (i + 1), baseY - rise * i)
        if (i < 3) points += Offset(x0 + tread * (i + 1), baseY - rise * (i + 1))
    }
    drawPolyline(points, 1f, Cream.copy(alpha = 0.28f), hair(r) * 1.4f)
    val t = (phase.ordinal + p) / 4f
    drawPolyline(points, t, Gold, r * 0.035f)
    drawCircle(Gold, radius = r * 0.06f, center = pointAlong(points, t))
    drawCircle(Cream, radius = r * 0.025f, center = pointAlong(points, t))
    // The top step is the goal.
    drawCircle(Gold.copy(alpha = 0.5f), radius = r * 0.04f, center = points.last())
}

/** sos — one thick anchor ring; colour tells the phase at a glance. */
private fun DrawScope.drawAnchorRing(c: Offset, r: Float, phase: BreathPhase, b: Float) {
    drawCircle(
        color = Cream.copy(alpha = 0.12f),
        radius = r * 0.92f, center = c,
        style = Stroke(width = hair(r))
    )
    val color = when (phase) {
        BreathPhase.IN -> Clay
        BreathPhase.HOLD_IN -> Cream
        BreathPhase.OUT -> Sage
        BreathPhase.HOLD_OUT -> Sage.copy(alpha = 0.55f)
    }
    drawCircle(
        color = color,
        radius = r * (0.45f + 0.40f * b),
        center = c,
        style = Stroke(width = r * 0.14f)
    )
    drawCircle(Cream.copy(alpha = 0.6f), radius = r * 0.03f, center = c)
}

/** creativity-boost — four petals opening and turning as the breath fills. */
private fun DrawScope.drawPetalBloom(c: Offset, r: Float, b: Float) {
    val offset = r * (0.24f + 0.34f * b)
    val len = r * (0.55f + 0.38f * b)
    val wid = r * (0.30f + 0.16f * b)
    for (i in 0..3) {
        val angle = 45f + i * 90f + b * 22f
        withTransform({ rotate(angle, c) }) {
            drawOval(
                color = Gold.copy(alpha = 0.30f),
                topLeft = Offset(c.x + offset - len / 2f, c.y - wid / 2f),
                size = Size(len, wid)
            )
            drawOval(
                color = Gold.copy(alpha = 0.85f),
                topLeft = Offset(c.x + offset - len / 2f, c.y - wid / 2f),
                size = Size(len, wid),
                style = Stroke(width = hair(r) * 1.3f)
            )
        }
    }
    drawCircle(Gold, radius = r * 0.07f, center = c)
    drawCircle(Cream, radius = r * 0.03f, center = c)
}

/** unwind-work — a choppy wave flattening as the exhale lengthens. */
private fun DrawScope.drawWaveLine(c: Offset, r: Float, p: Float, b: Float) {
    fun wave(amplitude: Float, phaseShift: Float, color: Color, width: Float) {
        val path = Path()
        val steps = 64
        for (i in 0..steps) {
            val t = i / steps.toFloat()
            val x = c.x - r * 0.92f + t * r * 1.84f
            val y = c.y + sin(t * 3.0 * PI + phaseShift).toFloat() * amplitude
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round))
    }
    val amp = r * (0.40f * (1f - b) + 0.04f)
    wave(amp * 0.65f, (PI * 0.6 + p * PI).toFloat(), Slate.copy(alpha = 0.30f), hair(r) * 1.4f)
    wave(amp, (p * PI).toFloat(), Slate, r * 0.045f)
}

/** before-sleep — a crescent moon inside a slow slate arc. */
private fun DrawScope.drawMoonArc(c: Offset, r: Float, b: Float) {
    val arcR = r * 0.92f
    drawArc(
        color = Cream.copy(alpha = 0.12f),
        startAngle = 120f, sweepAngle = 240f, useCenter = false,
        topLeft = Offset(c.x - arcR, c.y - arcR),
        size = Size(arcR * 2f, arcR * 2f),
        style = Stroke(width = r * 0.05f, cap = StrokeCap.Round)
    )
    if (b > 0.01f) {
        drawArc(
            color = Slate.copy(alpha = 0.85f),
            startAngle = 120f, sweepAngle = 240f * b, useCenter = false,
            topLeft = Offset(c.x - arcR, c.y - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = r * 0.05f, cap = StrokeCap.Round)
        )
    }
    val moon = Offset(c.x - r * 0.08f, c.y)
    drawCircle(Slate.copy(alpha = 0.90f), radius = r * 0.60f, center = moon)
    drawCircle(
        PosterDark, radius = r * 0.52f,
        center = Offset(moon.x + r * 0.34f, moon.y - r * 0.20f)
    )
    // Three quiet stars.
    drawCircle(Cream.copy(alpha = 0.65f), radius = r * 0.022f, center = Offset(c.x + r * 0.52f, c.y - r * 0.42f))
    drawCircle(Cream.copy(alpha = 0.45f), radius = r * 0.018f, center = Offset(c.x + r * 0.66f, c.y + r * 0.10f))
    drawCircle(Cream.copy(alpha = 0.55f), radius = r * 0.020f, center = Offset(c.x + r * 0.38f, c.y + r * 0.48f))
}

/** afternoon-nap — a hammock sagging deeper as the breath settles. */
private fun DrawScope.drawHammock(c: Offset, r: Float, b: Float) {
    val left = Offset(c.x - r * 0.90f, c.y - r * 0.38f)
    val right = Offset(c.x + r * 0.90f, c.y - r * 0.38f)
    val sag = r * (0.34f + 0.56f * b)
    val midY = left.y + sag
    val controlY = 2f * midY - left.y
    fun hammock(dy: Float, color: Color, width: Float) {
        val path = Path().apply {
            moveTo(left.x, left.y + dy)
            quadraticBezierTo(c.x, controlY + dy, right.x, right.y + dy)
        }
        drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round))
    }
    hammock(r * 0.10f, Slate.copy(alpha = 0.30f), hair(r) * 1.4f)
    hammock(0f, Slate, r * 0.045f)
    drawCircle(Cream.copy(alpha = 0.7f), radius = r * 0.035f, center = left)
    drawCircle(Cream.copy(alpha = 0.7f), radius = r * 0.035f, center = right)
    drawCircle(Gold, radius = r * 0.07f, center = Offset(c.x, midY))
    drawCircle(Cream, radius = r * 0.03f, center = Offset(c.x, midY))
}

/** pain-relief — soft halos drifting outward on the exhale. */
private fun DrawScope.drawSoftHalo(c: Offset, r: Float, b: Float) {
    val e = 1f - b // expansion rides the exhale
    for (i in 0..2) {
        val t = (e + i / 3f) % 1f
        drawCircle(
            color = Sage.copy(alpha = (1f - t) * 0.30f),
            radius = r * (0.30f + 0.62f * t),
            center = c,
            style = Stroke(width = r * 0.11f)
        )
    }
    drawCircle(Sage.copy(alpha = 0.28f), radius = r * (0.26f + 0.10f * b), center = c)
    drawCircle(Cream.copy(alpha = 0.55f), radius = r * 0.03f, center = c)
}

/** rotate-inhalation — twin dots; the lit side alternates each round. */
private fun DrawScope.drawTwinDots(
    c: Offset, r: Float, phase: BreathPhase, p: Float, b: Float, cycle: Int
) {
    val dx = r * 0.55f
    val left = Offset(c.x - dx, c.y + r * 0.18f)
    val right = Offset(c.x + dx, c.y + r * 0.18f)
    // Inhale side this round: left on even cycles, right on odd.
    val inIsLeft = abs(cycle) % 2 == 0
    val activeIsLeft = when (phase) {
        BreathPhase.IN, BreathPhase.HOLD_IN -> inIsLeft
        BreathPhase.OUT, BreathPhase.HOLD_OUT -> !inIsLeft
    }
    // Connecting arc over the top, with a travelling dot.
    val arcRect = Rect(
        left = c.x - dx, top = c.y + r * 0.18f - r * 0.48f,
        right = c.x + dx, bottom = c.y + r * 0.18f + r * 0.48f
    )
    drawArc(
        color = Cream.copy(alpha = 0.25f),
        startAngle = 180f, sweepAngle = 180f, useCenter = false,
        topLeft = arcRect.topLeft, size = arcRect.size,
        style = Stroke(width = hair(r), cap = StrokeCap.Round)
    )
    val fromLeft = when (phase) {
        BreathPhase.IN -> !inIsLeft
        BreathPhase.HOLD_IN -> inIsLeft
        BreathPhase.OUT -> inIsLeft
        BreathPhase.HOLD_OUT -> !inIsLeft
    }
    val travel = when (phase) {
        BreathPhase.IN, BreathPhase.OUT -> p
        else -> 0f
    }
    val thetaDeg = if (fromLeft) lerp(180f, 0f, travel) else lerp(0f, 180f, travel)
    val theta = thetaDeg * PI / 180.0
    val traveller = Offset(
        c.x + (cos(theta) * dx).toFloat(),
        c.y + r * 0.18f - (sin(theta) * r * 0.48f).toFloat()
    )
    val activeColor = if (activeIsLeft) Sage else Clay
    drawCircle(activeColor, radius = r * 0.045f, center = traveller)

    fun dot(center: Offset, isLeft: Boolean) {
        val color = if (isLeft) Sage else Clay
        if (activeIsLeft == isLeft) {
            drawCircle(color.copy(alpha = 0.25f), radius = r * (0.22f + 0.08f * b), center = center)
            drawCircle(color, radius = r * (0.14f + 0.09f * b), center = center)
            drawCircle(Cream, radius = r * 0.035f, center = center)
        } else {
            drawCircle(
                color = Cream.copy(alpha = 0.40f),
                radius = r * 0.16f, center = center,
                style = Stroke(width = hair(r) * 1.4f)
            )
            drawCircle(color.copy(alpha = 0.45f), radius = r * 0.035f, center = center)
        }
    }
    dot(left, isLeft = true)
    dot(right, isLeft = false)
}

/** lung-health — bellows stretching tall, ribs spacing with the breath. */
private fun DrawScope.drawBellows(c: Offset, r: Float, b: Float) {
    val halfW = r * (0.46f - 0.06f * b)
    val halfH = r * (0.46f + 0.42f * b)
    drawOval(
        color = Sage.copy(alpha = 0.16f),
        topLeft = Offset(c.x - halfW, c.y - halfH),
        size = Size(halfW * 2f, halfH * 2f)
    )
    drawOval(
        color = Sage,
        topLeft = Offset(c.x - halfW, c.y - halfH),
        size = Size(halfW * 2f, halfH * 2f),
        style = Stroke(width = r * 0.04f)
    )
    for (f in listOf(-0.62f, -0.31f, 0f, 0.31f, 0.62f)) {
        val chordHalf = halfW * sqrt((1f - f * f).coerceAtLeast(0f)) * 0.92f
        drawLine(
            color = Sage.copy(alpha = 0.40f),
            start = Offset(c.x - chordHalf, c.y + f * halfH),
            end = Offset(c.x + chordHalf, c.y + f * halfH),
            strokeWidth = hair(r) * 1.3f,
            cap = StrokeCap.Round
        )
    }
}

/** before-eating — a bowl filling as you arrive at the meal. */
private fun DrawScope.drawBowlFill(c: Offset, r: Float, b: Float) {
    val bowlR = r * 0.80f
    val bowlC = Offset(c.x, c.y - r * 0.25f)
    val rect = Rect(
        left = bowlC.x - bowlR, top = bowlC.y - bowlR,
        right = bowlC.x + bowlR, bottom = bowlC.y + bowlR
    )
    // Fill: circular segment up to the level line.
    val bottomY = bowlC.y + bowlR * 0.94f
    val levelY = bottomY - b * r * 0.50f
    val dy = (levelY - bowlC.y).coerceIn(-bowlR, bowlR)
    val halfChord = sqrt((bowlR * bowlR - dy * dy).coerceAtLeast(0f))
    val phiDeg = (atan2(dy, halfChord) * 180.0 / PI).toFloat() // right point
    val fill = Path().apply {
        arcTo(rect, phiDeg, 180f - 2f * phiDeg, forceMoveTo = true)
        close()
    }
    drawPath(fill, SageMid.copy(alpha = 0.85f))
    drawLine(
        color = Sage,
        start = Offset(c.x - halfChord, levelY),
        end = Offset(c.x + halfChord, levelY),
        strokeWidth = r * 0.03f,
        cap = StrokeCap.Round
    )
    // Bowl wall over the fill.
    drawArc(
        color = Cream.copy(alpha = 0.55f),
        startAngle = 20f, sweepAngle = 140f, useCenter = false,
        topLeft = rect.topLeft, size = rect.size,
        style = Stroke(width = r * 0.05f, cap = StrokeCap.Round)
    )
    // Two steam wisps.
    for (sx in listOf(-0.28f, 0.28f)) {
        val wisp = Path().apply {
            moveTo(c.x + sx * r, c.y - r * 0.42f)
            cubicTo(
                c.x + (sx - 0.10f) * r, c.y - r * 0.58f,
                c.x + (sx + 0.10f) * r, c.y - r * 0.70f,
                c.x + sx * r, c.y - r * 0.86f
            )
        }
        drawPath(
            wisp, Cream.copy(alpha = 0.40f),
            style = Stroke(width = hair(r) * 1.5f, cap = StrokeCap.Round)
        )
    }
}

/** easy-calm — almost nothing: one dot inside a hairline ring. */
private fun DrawScope.drawSingleDot(c: Offset, r: Float, b: Float) {
    drawCircle(
        color = Cream.copy(alpha = 0.25f),
        radius = r * 0.82f, center = c,
        style = Stroke(width = hair(r))
    )
    drawCircle(Sage, radius = r * (0.08f + 0.12f * b), center = c)
    drawCircle(Cream, radius = r * 0.03f, center = c)
}

// ---------------------------------------------------------------- helpers

private fun polylineLength(points: List<Offset>): Float {
    var total = 0f
    for (i in 1 until points.size) {
        val dx = points[i].x - points[i - 1].x
        val dy = points[i].y - points[i - 1].y
        total += sqrt(dx * dx + dy * dy)
    }
    return total
}

private fun pointAlong(points: List<Offset>, fraction: Float): Offset {
    if (points.isEmpty()) return Offset.Zero
    if (points.size == 1) return points[0]
    var remaining = polylineLength(points) * fraction.coerceIn(0f, 1f)
    for (i in 1 until points.size) {
        val a = points[i - 1]
        val bPt = points[i]
        val dx = bPt.x - a.x
        val dy = bPt.y - a.y
        val seg = sqrt(dx * dx + dy * dy)
        if (remaining <= seg) {
            val t = if (seg == 0f) 0f else remaining / seg
            return Offset(a.x + dx * t, a.y + dy * t)
        }
        remaining -= seg
    }
    return points.last()
}

/** Draws the first [fraction] of a polyline (by length), round caps/joins. */
private fun DrawScope.drawPolyline(
    points: List<Offset>,
    fraction: Float,
    color: Color,
    width: Float
) {
    if (points.size < 2 || fraction <= 0f) return
    var remaining = polylineLength(points) * fraction.coerceIn(0f, 1f)
    val path = Path().apply { moveTo(points[0].x, points[0].y) }
    for (i in 1 until points.size) {
        val a = points[i - 1]
        val bPt = points[i]
        val dx = bPt.x - a.x
        val dy = bPt.y - a.y
        val seg = sqrt(dx * dx + dy * dy)
        if (remaining >= seg) {
            path.lineTo(bPt.x, bPt.y)
            remaining -= seg
        } else {
            val t = if (seg == 0f) 0f else remaining / seg
            path.lineTo(a.x + dx * t, a.y + dy * t)
            break
        }
    }
    drawPath(
        path, color,
        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

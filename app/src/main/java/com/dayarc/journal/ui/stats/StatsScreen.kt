package com.dayarc.journal.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.dayarc.journal.R

// Theme-aware tokens: these screens follow Light/Dark/Sunlight like the rest
// of the app instead of pinning the light palette.
private val Paper: Color @Composable get() = MaterialTheme.colorScheme.background
private val Ink: Color @Composable get() = MaterialTheme.colorScheme.onBackground
private val Muted: Color @Composable get() = MaterialTheme.colorScheme.onSurfaceVariant
private val Clay: Color @Composable get() = MaterialTheme.colorScheme.primary
private val Hairline: Color @Composable get() = MaterialTheme.colorScheme.outline
private val CardWhite: Color @Composable get() = MaterialTheme.colorScheme.surface
private val Sage: Color @Composable get() = MaterialTheme.colorScheme.secondary

/** Icon kinds for badges; drawn on Canvas so no icon-font dependency. */
enum class BadgeIcon { FirstWeek, EarlyRiser, ThirtyDays, DeepBreath, Gratitude, NightOwl, Generic }

data class DayarcBadge(
    val id: String,
    val label: String,
    val earned: Boolean,
    val icon: BadgeIcon = BadgeIcon.Generic,
    /** e.g. "Earned 12 Dec" or "18 of 30 days" — shown to TalkBack / on tap. */
    val detail: String = "",
)

/**
 * Everything [StatsScreen] renders. Compute from local source data
 * (PRD §8.12: recomputed, no drift after import/edit/delete).
 *
 * @param moodLast14Days one value per day, 0f = Heavy … 1f = Bright,
 *   null = no check-in that day (gap in the line, never interpolated as data).
 * @param weeklyRhythm exactly 7 entries, Monday first; true = ritual done.
 */
data class StatsUiState(
    val currentStreakDays: Int,
    val ritualDays: Int,
    val minutesCalm: Int,
    val moodLast14Days: List<Float?>,
    val weeklyRhythm: List<Boolean>,
    val badges: List<DayarcBadge>,
)

/**
 * "Your practice" stats screen matching design 11. Bottom navigation is
 * owned by the lead app shell and intentionally not included here.
 *
 * @param serifFamily pass Newsreader; @param sansFamily pass Inter.
 */
@Composable
fun StatsScreen(
    state: StatsUiState,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
    onBadgeClick: (DayarcBadge) -> Unit = {},
    serifFamily: FontFamily = FontFamily.Serif,
    sansFamily: FontFamily = FontFamily.SansSerif,
) {
    Surface(modifier = modifier.fillMaxSize(), color = Paper) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Dayarc",
                    fontFamily = serifFamily, fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold, color = Ink,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onSettingsClick)
                        .semantics { contentDescription = "Settings" },
                    contentAlignment = Alignment.Center,
                ) {
                    GearGlyph()
                }
            }

            Spacer(Modifier.height(20.dp))
            Text(
                "Your practice",
                fontFamily = serifFamily, fontSize = 36.sp, lineHeight = 44.sp, color = Ink,
            )
            Spacer(Modifier.height(24.dp))

            NumeralsCard(state, serifFamily, sansFamily)
            Spacer(Modifier.height(16.dp))
            MoodCard(state.moodLast14Days, serifFamily, sansFamily)
            Spacer(Modifier.height(16.dp))
            WeeklyRhythmCard(state.weeklyRhythm, serifFamily, sansFamily)
            Spacer(Modifier.height(24.dp))

            Text(
                "Badges",
                fontFamily = serifFamily, fontSize = 24.sp, color = Ink,
            )
            Spacer(Modifier.height(16.dp))
            state.badges.chunked(3).forEach { rowBadges ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowBadges.forEach { badge ->
                        BadgeItem(
                            badge = badge,
                            onClick = { onBadgeClick(badge) },
                            sansFamily = sansFamily,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(3 - rowBadges.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(24.dp))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun StatsCard(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(CardWhite)
            .border(1.dp, Hairline, RoundedCornerShape(20.dp))
            .padding(24.dp),
    ) { content() }
}

@Composable
private fun NumeralsCard(state: StatsUiState, serifFamily: FontFamily, sansFamily: FontFamily) {
    StatsCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = "${state.currentStreakDays} day streak, " +
                        "${state.ritualDays} ritual days, ${state.minutesCalm} minutes calm"
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Numeral(state.currentStreakDays, "day streak", serifFamily, sansFamily, Modifier.weight(1f))
            VerticalHairline()
            Numeral(state.ritualDays, "ritual days", serifFamily, sansFamily, Modifier.weight(1f))
            VerticalHairline()
            Numeral(state.minutesCalm, "minutes calm", serifFamily, sansFamily, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Numeral(
    value: Int,
    label: String,
    serifFamily: FontFamily,
    sansFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            value.toString(),
            fontFamily = serifFamily, fontSize = 40.sp, color = Ink, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            fontFamily = sansFamily, fontSize = 14.sp, color = Muted, textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun VerticalHairline() {
    Box(
        Modifier
            .size(width = 1.dp, height = 56.dp)
            .background(Hairline),
    )
}

@Composable
private fun MoodCard(mood: List<Float?>, serifFamily: FontFamily, sansFamily: FontFamily) {
    val known = mood.filterNotNull()
    val summary = when {
        known.isEmpty() -> "No mood check-ins in the last 14 days yet"
        known.size == 1 -> "Mood recorded on 1 of the last 14 days"
        else -> {
            val direction = when {
                known.last() > known.first() + 0.08f -> "trending brighter"
                known.last() < known.first() - 0.08f -> "trending heavier"
                else -> "holding steady"
            }
            "Mood over the last 14 days, $direction, " +
                "recorded on ${known.size} of ${mood.size} days"
        }
    }
    StatsCard {
        Column {
            Text("Mood, last 14 days", fontFamily = serifFamily, fontSize = 24.sp, color = Ink)
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.height(112.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.mood_bright), fontFamily = sansFamily, fontSize = 14.sp, color = Muted)
                    Text(stringResource(R.string.mood_heavy), fontFamily = sansFamily, fontSize = 14.sp, color = Muted)
                }
                Spacer(Modifier.size(16.dp))
                val sage = Sage
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(112.dp)
                        .semantics { contentDescription = summary },
                ) {
                    if (mood.size < 2) return@Canvas
                    val stepX = size.width / (mood.size - 1).coerceAtLeast(1)
                    fun point(index: Int, value: Float): Offset =
                        Offset(index * stepX, size.height * (1f - value.coerceIn(0f, 1f)) * 0.86f + size.height * 0.07f)
                    // Line segments only between consecutive known days.
                    var previous: Offset? = null
                    mood.forEachIndexed { index, value ->
                        if (value == null) {
                            previous = null
                        } else {
                            val p = point(index, value)
                            previous?.let { prev ->
                                drawLine(sage, prev, p, strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            }
                            previous = p
                        }
                    }
                    mood.forEachIndexed { index, value ->
                        if (value != null) {
                            drawCircle(sage, radius = 3.4.dp.toPx(), center = point(index, value))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WeeklyRhythmCard(
    rhythm: List<Boolean>,
    serifFamily: FontFamily,
    sansFamily: FontFamily,
) {
    val days = listOf("M", "T", "W", "T", "F", "S", "S")
    val dayNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val doneCount = rhythm.count { it }
    StatsCard {
        Column {
            Text("Weekly rhythm", fontFamily = serifFamily, fontSize = 24.sp, color = Ink)
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "Weekly rhythm: ritual done on $doneCount of 7 days" +
                            dayNames.indices.joinToString("") { i ->
                                if (rhythm.getOrNull(i) == true) ", ${dayNames[i]} done" else ""
                            }
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                days.forEachIndexed { index, letter ->
                    val done = rhythm.getOrNull(index) == true
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(letter, fontFamily = sansFamily, fontSize = 14.sp, color = Muted)
                        Spacer(Modifier.height(12.dp))
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(if (done) Ink else Color(0xFFF3EDE2))
                                .border(1.dp, if (done) Ink else Hairline, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BadgeItem(
    badge: DayarcBadge,
    onClick: () -> Unit,
    sansFamily: FontFamily,
    modifier: Modifier = Modifier,
) {
    val fill = if (badge.earned) Color(0xFFF3EDE2) else CardWhite
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = buildString {
                    append(badge.label)
                    append(if (badge.earned) ", earned" else ", locked")
                    if (badge.detail.isNotBlank()) append(". ${badge.detail}")
                }
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(80.dp), contentAlignment = Alignment.Center) {
            val ink = Ink; val hairline = Hairline
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                drawCircle(fill, radius = radius, center = center)
                drawCircle(
                    color = if (badge.earned) ink else hairline,
                    radius = radius - 1.dp.toPx(),
                    center = center,
                    style = Stroke(
                        width = 1.4.dp.toPx(),
                        pathEffect = if (badge.earned) null
                        else PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
                    ),
                )
            }
            BadgeGlyph(badge.icon, tint = if (badge.earned) Ink else Muted)
        }
        Spacer(Modifier.height(12.dp))
        Text(
            badge.label,
            fontFamily = sansFamily, fontSize = 15.sp, color = Ink, textAlign = TextAlign.Center,
        )
    }
}

/** Simple line glyphs; replace with the app icon family when integrating. */
@Composable
private fun BadgeGlyph(icon: BadgeIcon, tint: Color) {
    Canvas(Modifier.size(32.dp)) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        val w = size.width
        val h = size.height
        when (icon) {
            BadgeIcon.FirstWeek -> {
                drawRect(tint, Offset(w * 0.18f, h * 0.18f),
                    androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.64f), style = stroke)
                drawLine(tint, Offset(w / 2, h * 0.34f), Offset(w / 2, h * 0.68f), stroke.width, StrokeCap.Round)
            }
            BadgeIcon.EarlyRiser -> { // sunrise over horizon
                drawArc(tint, 180f, 180f, false, Offset(w * 0.22f, h * 0.30f),
                    androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.56f), style = stroke)
                drawLine(tint, Offset(w * 0.08f, h * 0.72f), Offset(w * 0.92f, h * 0.72f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w / 2, h * 0.08f), Offset(w / 2, h * 0.20f), stroke.width, StrokeCap.Round)
            }
            BadgeIcon.ThirtyDays -> { // calendar
                drawRect(tint, Offset(w * 0.14f, h * 0.20f),
                    androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.64f), style = stroke)
                drawLine(tint, Offset(w * 0.14f, h * 0.40f), Offset(w * 0.86f, h * 0.40f), stroke.width, StrokeCap.Round)
            }
            BadgeIcon.DeepBreath -> { // wind lines
                drawLine(tint, Offset(w * 0.12f, h * 0.36f), Offset(w * 0.72f, h * 0.36f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.12f, h * 0.56f), Offset(w * 0.86f, h * 0.56f), stroke.width, StrokeCap.Round)
                drawLine(tint, Offset(w * 0.12f, h * 0.76f), Offset(w * 0.58f, h * 0.76f), stroke.width, StrokeCap.Round)
            }
            BadgeIcon.Gratitude -> {
                val path = Path().apply {
                    moveTo(w / 2, h * 0.86f)
                    cubicTo(w * 0.08f, h * 0.56f, w * 0.12f, h * 0.20f, w * 0.34f, h * 0.16f)
                    cubicTo(w * 0.45f, h * 0.14f, w / 2, h * 0.24f, w / 2, h * 0.32f)
                    cubicTo(w / 2, h * 0.24f, w * 0.55f, h * 0.14f, w * 0.66f, h * 0.16f)
                    cubicTo(w * 0.88f, h * 0.20f, w * 0.92f, h * 0.56f, w / 2, h * 0.86f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            BadgeIcon.NightOwl -> {
                val path = Path().apply {
                    moveTo(w * 0.78f, h * 0.12f)
                    cubicTo(w * 0.42f, h * 0.20f, w * 0.18f, h * 0.48f, w * 0.26f, h * 0.72f)
                    cubicTo(w * 0.32f, h * 0.92f, w * 0.58f, h * 0.98f, w * 0.82f, h * 0.86f)
                    cubicTo(w * 0.58f, h * 0.80f, w * 0.46f, h * 0.62f, w * 0.50f, h * 0.42f)
                    cubicTo(w * 0.54f, h * 0.24f, w * 0.64f, h * 0.14f, w * 0.78f, h * 0.12f)
                    close()
                }
                drawPath(path, tint, style = stroke)
            }
            BadgeIcon.Generic -> drawCircle(tint, radius = w * 0.28f, center = center, style = stroke)
        }
    }
}

@Composable
private fun GearGlyph() {
    val muted = Muted
    Canvas(Modifier.size(24.dp)) {
        val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(muted, radius = size.minDimension * 0.20f, center = center, style = stroke)
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val inner = size.minDimension * 0.32f
            val outer = size.minDimension * 0.46f
            drawLine(
                muted,
                Offset(center.x + inner * kotlin.math.cos(angle).toFloat(),
                    center.y + inner * kotlin.math.sin(angle).toFloat()),
                Offset(center.x + outer * kotlin.math.cos(angle).toFloat(),
                    center.y + outer * kotlin.math.sin(angle).toFloat()),
                stroke.width, StrokeCap.Round,
            )
        }
    }
}

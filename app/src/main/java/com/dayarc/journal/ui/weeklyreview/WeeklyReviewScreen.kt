package com.dayarc.journal.ui.weeklyreview

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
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
private val SageDeep = Color(0xFF46584A) // poster moment, same in every theme

/** One day in the review week. Dot colour encodes the dominant ritual. */
enum class ReviewDayState { Journaled, Calm, Missed }

data class ReviewTheme(val label: String, val count: Int)

/**
 * Everything [WeeklyReviewScreen] renders, generated solely from local
 * data (PRD §8.15: every number traceable to source entries).
 *
 * @param days exactly 7 entries, Monday first.
 * @param moodArc one value per recorded day, 0f = Heavy … 1f = Bright,
 *   in chronological order; gaps are simply absent points.
 * @param insight one honest template sentence, e.g.
 *   "Calmer after breathing days." — empty hides the line.
 */
data class WeeklyReviewUiState(
    val headline: String,
    val dateRangeLabel: String,
    val days: List<ReviewDayState>,
    val moodArc: List<Float>,
    val insight: String,
    val topThemes: List<ReviewTheme>,
    val quote: String,
    val quoteAttribution: String,
    val weekLabel: String,
    val nextSeriesTitle: String,
) {
    val daysJournaled: Int get() = days.count { it != ReviewDayState.Missed }
}

/**
 * Weekly review matching design 13. Presented as a dismissible sheet/screen;
 * the lead owns presentation (Sunday card entry, share intent, series nav).
 *
 * @param serifFamily pass Newsreader; @param sansFamily pass Inter.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyReviewScreen(
    state: WeeklyReviewUiState,
    onClose: () -> Unit,
    onShareReview: () -> Unit,
    onStartNextSeries: () -> Unit,
    onNotNow: () -> Unit,
    modifier: Modifier = Modifier,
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
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clickable(onClick = onClose)
                        .semantics { contentDescription = "Close weekly review" },
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✕", fontFamily = sansFamily, fontSize = 20.sp, color = Ink)
                }
                Text(
                    "Weekly review",
                    fontFamily = sansFamily, fontSize = 13.sp,
                    color = Muted, textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.size(48.dp))
            }

            Spacer(Modifier.height(16.dp))
            Text(
                state.headline,
                fontFamily = serifFamily, fontSize = 40.sp, lineHeight = 44.sp, color = Ink,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                state.dateRangeLabel,
                fontFamily = sansFamily, fontSize = 17.sp, color = Muted,
            )
            Spacer(Modifier.height(24.dp))

            WeekArcCard(state, serifFamily, sansFamily)
            Spacer(Modifier.height(16.dp))
            MoodArcCard(state, serifFamily, sansFamily)
            Spacer(Modifier.height(24.dp))

            Text("Top themes", fontFamily = sansFamily, fontSize = 16.sp, color = Muted)
            Spacer(Modifier.height(12.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                state.topThemes.forEach { theme ->
                    Row(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(CardWhite)
                            .border(1.dp, Hairline, RoundedCornerShape(24.dp))
                            .semantics {
                                contentDescription = "${theme.label}, ${theme.count} times"
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(theme.label, fontFamily = sansFamily, fontSize = 16.sp, color = Ink)
                        Spacer(Modifier.size(8.dp))
                        Text(
                            theme.count.toString(),
                            fontFamily = sansFamily, fontSize = 15.sp, color = Muted,
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            QuotePoster(state, serifFamily, sansFamily)
            Spacer(Modifier.height(16.dp))
            NextSeriesCard(state, onStartNextSeries, serifFamily, sansFamily)
            Spacer(Modifier.height(24.dp))

            Button(
                onClick = onShareReview,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Clay, contentColor = Color.White,
                ),
            ) {
                Text(
                    "Share review",
                    fontFamily = sansFamily, fontSize = 18.sp, fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            TextButton(
                onClick = onNotNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text("Not now", fontFamily = sansFamily, fontSize = 17.sp, color = Muted)
            }
        }
    }
}

@Composable
private fun ReviewCard(content: @Composable () -> Unit) {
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
private fun WeekArcCard(
    state: WeeklyReviewUiState,
    serifFamily: FontFamily,
    sansFamily: FontFamily,
) {
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    val dayNames = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    ReviewCard {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val hairline = Hairline; val clay = Clay
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
                    .semantics {
                        contentDescription =
                            "${state.daysJournaled} of 7 days journaled this week"
                    },
            ) {
                val arcSize = Size(size.width * 0.78f, size.height * 1.9f)
                val topLeft = Offset(size.width * 0.11f, size.height * 0.12f)
                // Remaining week: dashed continuation.
                drawArc(
                    color = hairline, startAngle = 180f, sweepAngle = 180f,
                    useCenter = false, topLeft = topLeft, size = arcSize,
                    style = Stroke(
                        width = 2.4.dp.toPx(), cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(2f, 10f)),
                    ),
                )
                // Completed portion proportional to days journaled.
                val fraction = state.daysJournaled / 7f
                drawArc(
                    color = clay, startAngle = 180f, sweepAngle = 180f * fraction,
                    useCenter = false, topLeft = topLeft, size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
                // Sun dot at the end of the completed arc.
                val angle = Math.toRadians(180.0 + 180.0 * fraction)
                val cx = topLeft.x + arcSize.width / 2f +
                    (arcSize.width / 2f * kotlin.math.cos(angle)).toFloat()
                val cy = topLeft.y + arcSize.height / 2f +
                    (arcSize.height / 2f * kotlin.math.sin(angle)).toFloat()
                drawCircle(clay, radius = 4.dp.toPx(), center = Offset(cx, cy))
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    state.daysJournaled.toString(),
                    fontFamily = serifFamily, fontSize = 56.sp, color = Ink,
                )
                Spacer(Modifier.size(12.dp))
                Text(
                    "of 7 days journaled",
                    fontFamily = sansFamily, fontSize = 18.sp, color = Muted,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            Spacer(Modifier.height(16.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Hairline),
            )
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = dayNames.indices.joinToString(", ") { i ->
                            val label = when (state.days.getOrNull(i)) {
                                ReviewDayState.Journaled -> "journaled"
                                ReviewDayState.Calm -> "calm practice"
                                else -> "missed"
                            }
                            "${dayNames[i]} $label"
                        }
                    },
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                letters.forEachIndexed { index, letter ->
                    val dayState = state.days.getOrNull(index) ?: ReviewDayState.Missed
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    when (dayState) {
                                        ReviewDayState.Journaled -> Ink
                                        ReviewDayState.Calm -> Sage
                                        ReviewDayState.Missed -> Color(0xFFF3EDE2)
                                    },
                                )
                                .border(
                                    1.dp,
                                    if (dayState == ReviewDayState.Missed) Hairline
                                    else Color.Transparent,
                                    CircleShape,
                                ),
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(letter, fontFamily = sansFamily, fontSize = 14.sp, color = Muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun MoodArcCard(
    state: WeeklyReviewUiState,
    serifFamily: FontFamily,
    sansFamily: FontFamily,
) {
    val summary = when {
        state.moodArc.isEmpty() -> "No mood recorded this week"
        state.moodArc.size == 1 -> "Mood recorded once this week"
        else -> {
            val direction = when {
                state.moodArc.last() > state.moodArc.first() + 0.08f -> "rising toward light"
                state.moodArc.last() < state.moodArc.first() - 0.08f -> "dipping heavier"
                else -> "holding steady"
            }
            "Mood arc Monday to Sunday, $direction"
        }
    }
    ReviewCard {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Mood arc",
                    fontFamily = serifFamily, fontSize = 24.sp, color = Ink,
                    modifier = Modifier.weight(1f),
                )
                Text("Mon – Sun", fontFamily = sansFamily, fontSize = 15.sp, color = Muted)
            }
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(
                    modifier = Modifier.height(96.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(stringResource(R.string.mood_bright), fontFamily = sansFamily, fontSize = 14.sp, color = Muted)
                    Text(stringResource(R.string.mood_heavy), fontFamily = sansFamily, fontSize = 14.sp, color = Muted)
                }
                Spacer(Modifier.size(16.dp))
                val hairline = Hairline; val sage = Sage; val clay = Clay
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(96.dp)
                        .semantics { contentDescription = summary },
                ) {
                    // Guide lines: light / middle (dashed) / heavy.
                    listOf(0.08f, 0.92f).forEach { yFraction ->
                        drawLine(
                            hairline,
                            Offset(0f, size.height * yFraction),
                            Offset(size.width, size.height * yFraction),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    drawLine(
                        hairline,
                        Offset(0f, size.height * 0.5f),
                        Offset(size.width, size.height * 0.5f),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 6f)),
                    )
                    if (state.moodArc.size >= 2) {
                        val stepX = size.width / (state.moodArc.size - 1)
                        fun point(index: Int, value: Float): Offset = Offset(
                            index * stepX,
                            size.height * (1f - value.coerceIn(0f, 1f)) * 0.84f +
                                size.height * 0.08f,
                        )
                        for (i in 0 until state.moodArc.lastIndex) {
                            drawLine(
                                sage,
                                point(i, state.moodArc[i]),
                                point(i + 1, state.moodArc[i + 1]),
                                strokeWidth = 2.4.dp.toPx(), cap = StrokeCap.Round,
                            )
                        }
                        state.moodArc.forEachIndexed { index, value ->
                            val isLast = index == state.moodArc.lastIndex
                            drawCircle(
                                if (isLast) clay else sage,
                                radius = if (isLast) 4.dp.toPx() else 4.dp.toPx(),
                                center = point(index, value),
                            )
                        }
                    }
                }
            }
            if (state.insight.isNotBlank()) {
                Spacer(Modifier.height(16.dp))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Hairline),
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    state.insight,
                    fontFamily = sansFamily, fontSize = 17.sp, color = Ink,
                )
            }
        }
    }
}

@Composable
private fun QuotePoster(
    state: WeeklyReviewUiState,
    serifFamily: FontFamily,
    sansFamily: FontFamily,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(SageDeep)
            .semantics {
                contentDescription = "Quote: ${state.quote} ${state.quoteAttribution}"
            }
            .padding(24.dp),
    ) {
        Column {
            Text(
                "“${state.quote}”",
                fontFamily = serifFamily, fontSize = 24.sp, lineHeight = 36.sp,
                color = Color(0xFFF3EFE4),
            )
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFF71806F)),
            )
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    state.quoteAttribution,
                    fontFamily = sansFamily, fontSize = 13.sp,
                    color = Color(0xFFF3EFE4), modifier = Modifier.weight(1f),
                )
                Text(
                    state.weekLabel,
                    fontFamily = sansFamily, fontSize = 14.sp, color = Color(0xFFD8DECF),
                )
            }
        }
    }
}

@Composable
private fun NextSeriesCard(
    state: WeeklyReviewUiState,
    onStartNextSeries: () -> Unit,
    serifFamily: FontFamily,
    sansFamily: FontFamily,
) {
    ReviewCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Next week", fontFamily = sansFamily, fontSize = 15.sp, color = Muted)
                Spacer(Modifier.height(4.dp))
                Text(
                    state.nextSeriesTitle,
                    fontFamily = serifFamily, fontSize = 24.sp, color = Ink,
                )
            }
            OutlinedButton(
                onClick = onStartNextSeries,
                modifier = Modifier.heightIn(min = 48.dp),
                shape = RoundedCornerShape(24.dp),
            ) {
                Text("Start", fontFamily = sansFamily, fontSize = 16.sp, color = Ink)
            }
        }
    }
}

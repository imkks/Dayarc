package com.dayarc.journal.ui

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.speech.tts.TextToSpeech
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayarc.journal.data.*
import com.dayarc.journal.ui.breathing.BreathCanvas
import com.dayarc.journal.ui.breathing.BreathGlyph
import com.dayarc.journal.ui.audio.DayarcAudio
import com.dayarc.journal.ui.audio.VoiceGuide
import com.dayarc.journal.ui.breathing.BreathPhase
import com.dayarc.journal.ui.breathing.BreathPhaseBar
import com.dayarc.journal.ui.breathing.breathAccent
import com.dayarc.journal.ui.breathing.breathTextInside
import androidx.compose.ui.res.stringResource
import com.dayarc.journal.R
import com.dayarc.journal.widgets.reminders.ReminderPrefs
import com.dayarc.journal.widgets.reminders.ReminderSlot
import kotlinx.coroutines.delay
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

fun shareText(context: Context, text: String, subject: String = "Dayarc") {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, subject); putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Share"))
}

@Composable
fun rememberTts(): (String) -> Unit {
    val context = LocalContext.current
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) { onDispose { runCatching { tts?.stop(); tts?.shutdown() } } }
    return { text ->
        // Build TTS only when Listen is tapped, and never let a missing/disabled
        // engine crash the screen.
        runCatching {
            val engine = tts ?: TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
            }.also { tts = it }
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "dayarc")
        }
        Unit
    }
}

@Composable
private fun quietChipColors(dark: Boolean = false) = FilterChipDefaults.filterChipColors(
    containerColor = Color.Transparent,
    labelColor = if (dark) Cream.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
    selectedContainerColor = if (dark) Cream.copy(alpha = 0.16f) else MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    selectedLabelColor = if (dark) Cream else MaterialTheme.colorScheme.primary,
)

@Composable
private fun quietChipBorder(dark: Boolean = false) = FilterChipDefaults.filterChipBorder(
    enabled = true, selected = false,
    borderColor = if (dark) Cream.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline,
    selectedBorderColor = if (dark) Cream else MaterialTheme.colorScheme.primary,
)

/** Borderless writing field: the page is the field. */
@Composable
private fun BorderlessField(
    value: String, onValueChange: (String) -> Unit, placeholder: String,
    modifier: Modifier = Modifier, textStyle: TextStyle? = null,
) {
    val style = textStyle ?: MaterialTheme.typography.bodyLarge.copy(
        fontFamily = Serif, fontSize = 20.sp, lineHeight = 28.sp)
    BasicTextField(
        value = value, onValueChange = onValueChange, modifier = modifier,
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        decorationBox = { inner ->
            Box {
                if (value.isEmpty()) Text(placeholder, style = style,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f))
                inner()
            }
        },
    )
}

/** Progress as arc segments — the DayArc signature, miniaturised. */
@Composable
private fun ArcSegments(segments: Int, current: Int, modifier: Modifier = Modifier) {
    val clay = MaterialTheme.colorScheme.primary
    val hair = MaterialTheme.colorScheme.outline
    Canvas(modifier.size(width = 72.dp, height = 36.dp)
        .semantics { contentDescription = "Step ${current + 1} of $segments" }) {
        val gap = 10f
        val sweep = (180f - gap * (segments - 1)) / segments
        repeat(segments) { i ->
            drawArc(
                color = if (i <= current) clay else hair,
                startAngle = 180f + i * (sweep + gap), sweepAngle = sweep, useCenter = false,
                topLeft = Offset(4f, 4f), size = Size(size.width - 8f, (size.height - 4f) * 2f),
                style = Stroke(9f, cap = StrokeCap.Round),
            )
        }
    }
}

/* ---------------- Today ---------------- */

@Composable
private fun CompactDayArc(progress: Float, ritualFraction: Float, streak: Int, modifier: Modifier = Modifier) {
    val ink = MaterialTheme.colorScheme.onBackground
    val clay = MaterialTheme.colorScheme.primary
    val sage = MaterialTheme.colorScheme.secondary
    val hair = MaterialTheme.colorScheme.outline
    val animProgress by animateFloatAsState(progress, tween(1200, easing = FastOutSlowInEasing), label = "arc")
    Row(modifier.fillMaxWidth().height(88.dp), verticalAlignment = Alignment.Bottom) {
        Canvas(
            Modifier.weight(1f).height(88.dp)
                .semantics { contentDescription = "Day arc. Sun position shows time of day. Streak $streak days." }
        ) {
            val w = size.width; val h = size.height
            val arcW = w * 0.92f; val arcH = h * 1.55f
            val left = (w - arcW) / 2f; val top = h - arcH + 12f
            drawArc(hair, 180f, 180f, false, Offset(left, top), Size(arcW, arcH), style = Stroke(2.5f, cap = StrokeCap.Round))
            if (ritualFraction > 0f) drawArc(clay, 180f, 180f * ritualFraction.coerceIn(0f, 1f), false,
                Offset(left, top), Size(arcW, arcH), style = Stroke(size.minDimension * 0.05f, cap = StrokeCap.Round))
            drawLine(sage, Offset(0f, h - 2f), Offset(w, h - 2f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            val angle = PI * (1.0 - animProgress)
            val cx = left + arcW / 2f + (arcW / 2f) * cos(angle).toFloat()
            val cy = top + arcH / 2f - (arcH / 2f) * sin(angle).toFloat()
            drawCircle(clay, radius = 10f, center = Offset(cx, cy))
        }
        Spacer(Modifier.width(16.dp))
        Column(horizontalAlignment = Alignment.End) {
            Text("$streak", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 40.sp, color = ink, maxLines = 1)
            Text("day streak", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        }
    }
}

@Composable
fun TodayScreen(
    content: ContentPack, entries: List<Entry>, streak: Int,
    onCheckIn: () -> Unit, onWrite: (String, String) -> Unit, onBreathing: () -> Unit, onSettings: () -> Unit,
    onStats: () -> Unit = {}, onWeekly: () -> Unit = {}, onQuote: () -> Unit = {}
) {
    val today = LocalDate.now(); val now = LocalTime.now()
    val prompt = content.promptFor(today); val quote = content.quoteFor(today)
    val slot = DaySlot.forTime(now)
    val todayEntries = entries.filter { it.epochDay == today.toEpochDay() }
    val doneSlots = todayEntries.filter { it.type == "checkin" }.mapNotNull { it.slot }.toSet()
    val writtenToday = todayEntries.any { it.type in setOf("journal", "series", "thought") }
    val speak = rememberTts()
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            SectionLabel(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())))
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onSettings, modifier = Modifier.offset(x = 12.dp).size(48.dp)) {
                Icon(DayarcIcons.Settings, contentDescription = stringResource(R.string.settings_title))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(greetingFor(now), style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))
        Box(Modifier.clickable(onClick = onStats)) {
            CompactDayArc(dayProgress(now), doneSlots.size / 3f, streak)
        }
        Spacer(Modifier.height(12.dp))
        // Ritual state as three dots: filled = done, ring = now.
        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            DaySlot.entries.forEach { s ->
                val done = doneSlots.contains(s.name)
                Column(horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.semantics {
                        contentDescription = "${s.label} check-in${when { done -> ", done"; s == slot -> ", now"; else -> "" }}"
                    }) {
                    Box(Modifier.size(14.dp).clip(CircleShape)
                        .background(if (done) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .border(if (s == slot && !done) 2.dp else 1.4.dp, when {
                            done -> MaterialTheme.colorScheme.primary
                            s == slot -> MaterialTheme.colorScheme.onSurface
                            else -> MaterialTheme.colorScheme.outline
                        }, CircleShape))
                    Spacer(Modifier.height(4.dp))
                    Text(s.label.take(1), style = MaterialTheme.typography.labelSmall,
                        color = if (s == slot) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        // One card, driven by where the day stands.
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(24.dp)) {
                when {
                    !doneSlots.contains(slot.name) -> {
                        SectionLabel("${slot.label} · 3 min")
                        Spacer(Modifier.height(8.dp))
                        Text(slot.subtitle, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton("Start", onCheckIn, Modifier.fillMaxWidth())
                    }
                    !writtenToday -> {
                        SectionLabel("Today's prompt")
                        Spacer(Modifier.height(8.dp))
                        Text(prompt.text, style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton("Write", { onWrite(prompt.text, "") }, Modifier.fillMaxWidth())
                        Spacer(Modifier.height(4.dp))
                        QuietButton("Listen", { speak(prompt.text) },
                            Modifier.align(Alignment.CenterHorizontally))
                    }
                    else -> {
                        SectionLabel("Done for today")
                        Spacer(Modifier.height(8.dp))
                        Text("Breathe for a minute", style = MaterialTheme.typography.headlineMedium)
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton("Breathe", onBreathing, Modifier.fillMaxWidth())
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Box(Modifier.clickable(onClick = onQuote)) {
            QuotePoster(quote, Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            QuietButton("Breathe", onBreathing, Modifier.offset(x = (-12).dp))
            Spacer(Modifier.weight(1f))
            if (today.dayOfWeek == DayOfWeek.SUNDAY || today.dayOfWeek == DayOfWeek.MONDAY) {
                QuietButton(stringResource(R.string.weekly_title), onWeekly, Modifier.offset(x = 12.dp))
            }
        }
    }
}

/* ---------------- Check-in + Completion ---------------- */

@Composable
private fun MoodFaceLarge(mood: Int, selected: Boolean, faceSize: Dp, onClick: () -> Unit) {
    val clay = MaterialTheme.colorScheme.primary
    val ink = MaterialTheme.colorScheme.onSurface
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(faceSize).clip(CircleShape)
                .background(if (selected) clay.copy(alpha = 0.12f) else Color.Transparent)
                .border(if (selected) 2.dp else 1.dp,
                    if (selected) clay else MaterialTheme.colorScheme.outline, CircleShape)
                .clickable(onClick = onClick)
                .semantics { contentDescription = "Mood ${MoodLabels.getOrNull(mood) ?: ""}${if (selected) ", selected" else ""}" },
            contentAlignment = Alignment.Center
        ) {
            Canvas(Modifier.size(faceSize * 0.62f)) {
                val c = if (selected) clay else ink
                drawCircle(c, faceSize.toPx() * 0.045f, Offset(this.size.width * 0.36f, this.size.height * 0.4f))
                drawCircle(c, faceSize.toPx() * 0.045f, Offset(this.size.width * 0.64f, this.size.height * 0.4f))
                val curve = (mood - 2) * this.size.height * 0.09f
                val path = androidx.compose.ui.graphics.Path().apply {
                    moveTo(this@Canvas.size.width * 0.32f, this@Canvas.size.height * 0.66f - curve * 0.4f)
                    quadraticTo(this@Canvas.size.width * 0.5f, this@Canvas.size.height * 0.66f + curve,
                        this@Canvas.size.width * 0.68f, this@Canvas.size.height * 0.66f - curve * 0.4f)
                }
                drawPath(path, c, style = Stroke(faceSize.toPx() * 0.042f, cap = StrokeCap.Round))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(MoodLabels.getOrNull(mood) ?: "", style = MaterialTheme.typography.labelSmall,
            color = if (selected) clay else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, textAlign = TextAlign.Center)
    }
}

@Composable
fun CheckInScreen(slot: DaySlot, prompt: Prompt, question: CheckInQuestion? = null,
                  onDone: (mood: Int, gratitude: String) -> Unit, onSkip: () -> Unit, onBack: () -> Unit) {
    var mood by remember { mutableStateOf<Int?>(null) }
    var text by remember { mutableStateOf("") }
    var beat by remember { mutableStateOf(1) }
    val speak = rememberTts()
    LaunchedEffect(mood) {
        if (mood != null && beat == 1) { delay(350); beat = 2 }
    }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (beat == 2) beat = 1 else onBack() },
                modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
            Spacer(Modifier.weight(1f))
            ArcSegments(segments = 2, current = beat - 1)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(48.dp))
        }
        if (beat == 1) {
            Spacer(Modifier.height(48.dp))
            Text("How does today feel?", style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(40.dp))
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val faceSize = minOf(72.dp, (maxWidth - 32.dp) / 5)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (0..4).forEach { m -> MoodFaceLarge(m, mood == m, faceSize) { mood = m } }
                }
            }
        } else {
            val headline = question?.text?.takeIf { it.isNotBlank() } ?: prompt.text
            Spacer(Modifier.height(32.dp))
            Text(headline, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(24.dp))
            BorderlessField(
                value = text, onValueChange = { text = it },
                placeholder = question?.hint?.takeIf { it.isNotBlank() } ?: "One line is enough",
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { speak(headline) },
                    modifier = Modifier.offset(x = (-12).dp).size(48.dp)) {
                    Icon(DayarcIcons.Volume, contentDescription = "Listen",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Save", { mood?.let { onDone(it, text.trim()) } },
                Modifier.fillMaxWidth(), enabled = mood != null)
        }
    }
}

@Composable
fun CompletionScreen(streak: Int, weekDots: List<Boolean>, quote: Quote,
                     affirmation: String? = null,
                     onBreathing: () -> Unit, onHome: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(1f))
        Text("$streak", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 84.sp, lineHeight = 84.sp)
        Text(if (streak == 1) "day steady" else "days steady", style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            weekDots.forEach { done ->
                Box(Modifier.size(12.dp).clip(CircleShape)
                    .background(if (done) MaterialTheme.colorScheme.primary else Color.Transparent)
                    .border(1.4.dp, if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape))
            }
        }
        Spacer(Modifier.height(32.dp))
        QuotePoster(quote, Modifier.fillMaxWidth())
        if (!affirmation.isNullOrBlank()) {
            Spacer(Modifier.height(20.dp))
            Text(affirmation, fontFamily = Serif, fontStyle = FontStyle.Italic,
                fontSize = 20.sp, lineHeight = 28.sp, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton("Done", onHome, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            QuietButton("Share", {
                shareText(context, "“${quote.text}” — ${quote.displayAttribution}\n\nDay $streak steady with Dayarc.")
            })
            Text("·", color = MaterialTheme.colorScheme.onSurfaceVariant)
            QuietButton("Breathe 1 min", onBreathing)
        }
    }
}

/* ---------------- Inspirations ---------------- */

@Composable
fun InspirationsScreen(content: ContentPack, favourites: Set<String>,
                       onToggleFavourite: (String) -> Unit, onReflect: (Quote) -> Unit,
                       onBack: () -> Unit = {}, initialQuoteId: String? = null) {
    var favouritesOnly by remember { mutableStateOf(false) }
    val quotes = if (favouritesOnly) content.quotes.filter { favourites.contains(it.id) } else content.quotes
    val initialPage = content.quotes.indexOfFirst { it.id == initialQuoteId }.coerceAtLeast(0)
    val pager = rememberPagerState(initialPage = initialPage, pageCount = { quotes.size })
    var firstToggle by remember { mutableStateOf(true) }
    LaunchedEffect(favouritesOnly) {
        if (firstToggle) firstToggle = false
        else if (quotes.isNotEmpty()) pager.scrollToPage(0)
    }
    val context = LocalContext.current
    val speak = rememberTts()
    Column(Modifier.fillMaxSize().background(PosterDark)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(DayarcIcons.ArrowBack, "Back", tint = Cream)
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.clip(RoundedCornerShape(16.dp)).clickable { favouritesOnly = !favouritesOnly }
                .heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 12.dp)
                .semantics { contentDescription = if (favouritesOnly) "Showing favourites. Tap to show all quotes" else "Show favourites only" },
                verticalAlignment = Alignment.CenterVertically) {
                Icon(if (favouritesOnly) DayarcIcons.Heart else DayarcIcons.HeartOutline,
                    contentDescription = null, tint = if (favouritesOnly) Clay else Cream.copy(alpha = 0.7f),
                    modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Favourites", style = MaterialTheme.typography.labelLarge,
                    color = if (favouritesOnly) Cream else Cream.copy(alpha = 0.7f))
            }
        }
        if (quotes.isEmpty()) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 32.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Text("No favourites yet", fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                    fontSize = 24.sp, lineHeight = 32.sp, color = Cream, textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text("Tap the heart on a quote and it stays here",
                    style = MaterialTheme.typography.bodyMedium, color = Cream.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = { favouritesOnly = false }, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Show all quotes", style = MaterialTheme.typography.labelLarge, color = Cream)
                }
            }
        } else HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            val quote = quotes[page]
            Column(Modifier.fillMaxSize().padding(horizontal = 32.dp), verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(width = 56.dp, height = 24.dp)) {
                    drawArc(Clay, 180f, 180f, false, Offset(2f, 2f),
                        Size(size.width - 4f, size.height * 1.7f), style = Stroke(3f, cap = StrokeCap.Round))
                    drawLine(Cream.copy(alpha = 0.6f), Offset(0f, size.height - 2f), Offset(size.width, size.height - 2f), 2.5f, StrokeCap.Round)
                    drawCircle(Clay, 4f, Offset(size.width / 2, size.height - 8f))
                }
                Spacer(Modifier.height(32.dp))
                Text("“${quote.text}”", fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                    fontSize = if (quote.text.length > 110) 24.sp else 32.sp,
                    lineHeight = if (quote.text.length > 110) 32.sp else 40.sp, color = Cream, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Text(quote.displayAttribution, style = MaterialTheme.typography.labelMedium,
                    color = Cream.copy(alpha = 0.65f), textAlign = TextAlign.Center)
            }
        }
        val current = quotes.getOrNull(pager.currentPage.coerceIn(0, maxOf(0, quotes.lastIndex)))
        if (current != null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                IconLabelButton(DayarcIcons.Volume, "Listen", { speak(current.text) }, tint = Cream)
                IconLabelButton(if (favourites.contains(current.id)) DayarcIcons.Heart else DayarcIcons.HeartOutline,
                    "Favourite", { onToggleFavourite(current.id) }, tint = Cream)
                IconLabelButton(DayarcIcons.Share, "Share", {
                    shareText(context, "“${current.text}” — ${current.displayAttribution}\n\nVia Dayarc")
                }, tint = Cream)
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Reflect", { onReflect(current) },
                Modifier.fillMaxWidth().padding(horizontal = 24.dp), icon = DayarcIcons.Edit)
            Spacer(Modifier.height(16.dp))
        }
    }
}

/* ---------------- Library ---------------- */

private fun normalizedTitle(title: String): String =
    title.lowercase().filter { it.isLetterOrDigit() }

private val ShelfMap: List<Pair<String, List<String>>> = listOf(
    "Settle" to listOf("7 Days of Calm", "Facing Worry", "Anger to Patience", "Digital Calm",
        "Sleep Well", "Body and Energy"),
    "Focus" to listOf("Morning Clarity", "Focus for Deep Work", "Decisions Without Dread",
        "Creativity Daily", "Simplicity at Home", "Nature as Teacher"),
    "Connect" to listOf("Gratitude Week", "Self-Compassion Practised", "Forgiveness Slowly",
        "Less Lonely", "Boundaries Kindly", "Joy on Purpose"),
    "Hard days" to listOf("Grief Gently", "The Steady Parent", "Money Without Panic",
        "Courage in Small Things", "Begin Again", "Seasons of Change"),
)

@Composable
private fun ExerciseTile(label: String, kind: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val clay = MaterialTheme.colorScheme.primary
    val sage = MaterialTheme.colorScheme.secondary
    Card(shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier.height(96.dp).clickable(onClick = onClick)) {
        Column(Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Canvas(Modifier.size(44.dp).semantics { contentDescription = label }) {
                val c = Offset(size.width / 2, size.height / 2)
                when (kind) {
                    0 -> { // breathe: rings closing in
                        listOf(0.46f, 0.33f, 0.20f).forEachIndexed { i, r ->
                            drawCircle(sage.copy(alpha = 0.35f + i * 0.25f), size.minDimension * r, c,
                                style = Stroke(3f))
                        }
                        drawCircle(clay, size.minDimension * 0.09f, c)
                    }
                    1 -> { // meditate: arc and sun
                        drawArc(sage, 180f, 180f, false, Offset(size.width * 0.08f, size.height * 0.18f),
                            Size(size.width * 0.84f, size.height * 1.1f), style = Stroke(3.5f, cap = StrokeCap.Round))
                        drawLine(sage, Offset(size.width * 0.04f, size.height * 0.78f),
                            Offset(size.width * 0.96f, size.height * 0.78f), 3f, StrokeCap.Round)
                        drawCircle(clay, size.minDimension * 0.11f, Offset(size.width * 0.62f, size.height * 0.42f))
                    }
                    else -> { // ground: five senses, five dots settling
                        repeat(5) { i ->
                            drawCircle(if (i == 4) clay else sage.copy(alpha = 0.45f + i * 0.12f),
                                size.minDimension * 0.07f,
                                Offset(size.width * (0.14f + i * 0.18f), size.height * (0.30f + i * 0.11f)))
                        }
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun LibraryScreen(content: ContentPack, entries: List<Entry> = emptyList(), onOpenSeries: (Series) -> Unit, onBreathing: () -> Unit,
                  onMeditation: () -> Unit = {}, onGrounding: () -> Unit = {}, onQuotes: () -> Unit = {}) {
    // Hero: the series last written in, else the one that fits the hour.
    val inProgress = content.series
        .map { s -> s to seriesProgress(entries, s.title, s.days) }
        .filter { (_, p) -> p.completed.isNotEmpty() && !p.isComplete }
        .maxByOrNull { (s, _) ->
            entries.filter { seriesDayOf(it, s.title) != null }.maxOfOrNull { it.createdAt } ?: 0L
        }
    val hero: Pair<Series, SeriesProgress> = inProgress ?: run {
        val wanted = when (DaySlot.forTime(LocalTime.now())) {
            DaySlot.MORNING -> "Morning Clarity"
            DaySlot.AFTERNOON -> "7 Days of Calm"
            DaySlot.EVENING -> "Sleep Well"
        }
        val s = content.series.firstOrNull { it.title.contains(wanted, ignoreCase = true) }
            ?: content.series.first()
        s to seriesProgress(entries, s.title, s.days)
    }
    val mapped = ShelfMap.flatMap { it.second }.map { normalizedTitle(it) }.toSet()
    val unmatched = content.series.filter { normalizedTitle(it.title) !in mapped }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 16.dp)) {
        // Continue / start here
        val (heroSeries, heroProgress) = hero
        Card(shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(160.dp)
                .clickable { onOpenSeries(heroSeries) }) {
            Row(Modifier.fillMaxSize()) {
                SeriesCover(content.series.indexOf(heroSeries), Modifier.width(128.dp).fillMaxHeight())
                Column(Modifier.weight(1f).padding(20.dp)) {
                    SectionLabel(if (heroProgress.completed.isEmpty()) "Start here"
                        else "Continue · Day ${heroProgress.nextDay ?: heroSeries.days} of ${heroSeries.days}")
                    Spacer(Modifier.height(8.dp))
                    Text(heroSeries.title, style = MaterialTheme.typography.headlineSmall,
                        maxLines = 2, overflow = TextOverflow.Ellipsis)
                    Spacer(Modifier.weight(1f))
                    if (heroProgress.completed.isNotEmpty()) {
                        LinearProgressIndicator(
                            progress = { heroProgress.fraction },
                            modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.outline,
                        )
                    } else {
                        Text("${heroSeries.days} days", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ExerciseTile("Breathe", 0, Modifier.weight(1f), onBreathing)
            ExerciseTile("Meditate", 1, Modifier.weight(1f), onMeditation)
            ExerciseTile("Ground", 2, Modifier.weight(1f), onGrounding)
        }
        ShelfMap.forEach { (shelf, titles) ->
            val shelfSeries = titles.mapNotNull { t ->
                content.series.firstOrNull { normalizedTitle(it.title) == normalizedTitle(t) }
            } + (if (shelf == "Settle") unmatched else emptyList())
            if (shelfSeries.isEmpty()) return@forEach
            Spacer(Modifier.height(28.dp))
            Box(Modifier.padding(horizontal = 24.dp)) { SectionLabel(shelf) }
            Spacer(Modifier.height(12.dp))
            LazyRow(contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(shelfSeries, key = { it.id }) { series ->
                    val progress = seriesProgress(entries, series.title, series.days)
                    Card(shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.width(148.dp).height(172.dp).clickable { onOpenSeries(series) }) {
                        Column(Modifier.fillMaxSize()) {
                            SeriesCover(content.series.indexOf(series),
                                Modifier.fillMaxWidth().height(84.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp, vertical = 10.dp)) {
                                Text(series.title, style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.weight(1f))
                                Text(when {
                                        progress.isComplete -> "Complete"
                                        progress.completed.isEmpty() -> "${series.days} days"
                                        else -> "Day ${progress.nextDay} of ${series.days}"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (progress.completed.isNotEmpty() && !progress.isComplete) {
                                    Spacer(Modifier.height(6.dp))
                                    LinearProgressIndicator(
                                        progress = { progress.fraction },
                                        modifier = Modifier.fillMaxWidth().height(4.dp)
                                            .clip(RoundedCornerShape(2.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.outline,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp).clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onQuotes).heightIn(min = 56.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Icon(DayarcIcons.Quote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text("Quotes", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(DayarcIcons.ArrowRight, contentDescription = "Open quotes", tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
fun SeriesScreen(series: Series, index: Int, entries: List<Entry> = emptyList(), onBack: () -> Unit,
                 onWrite: (dayNumber: Int, dayTitle: String, prompt: String) -> Unit) {
    val progress = seriesProgress(entries, series.title, series.days)
    val nextDay = progress.nextDay
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
            Spacer(Modifier.weight(1f))
            Text("${progress.completed.size} of ${series.days}", style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(16.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            SeriesCover(index, Modifier.size(96.dp))
            Spacer(Modifier.width(16.dp))
            Text(series.title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(24.dp))
        Card(shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(24.dp)) {
                if (nextDay != null) {
                    val day = series.arc.getOrNull(nextDay - 1)
                    SectionLabel("Today · Day $nextDay")
                    Spacer(Modifier.height(8.dp))
                    Text(day?.title ?: series.title, style = MaterialTheme.typography.headlineSmall)
                    val dayPrompt = day?.prompt.orEmpty()
                    if (dayPrompt.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(dayPrompt, style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Write", { onWrite(nextDay, day?.title ?: series.title, day?.prompt ?: "") },
                        Modifier.fillMaxWidth())
                } else {
                    SectionLabel("Complete")
                    Spacer(Modifier.height(8.dp))
                    Text("Every day written.", style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Write day 1 again",
                        { val d = series.arc.firstOrNull(); onWrite(1, d?.title ?: series.title, d?.prompt ?: "") },
                        Modifier.fillMaxWidth())
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Text("Your arc", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        series.arc.forEachIndexed { i, day ->
            val done = (i + 1) in progress.completed
            val current = (i + 1) == nextDay
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(if (current) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f) else Color.Transparent)
                .clickable { onWrite(i + 1, day.title, day.prompt) }
                .height(48.dp).padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(32.dp))
                Text(day.title, style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (current) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                if (done) Icon(DayarcIcons.Check, "Done",
                    tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
            if (i < series.arc.lastIndex)
                HorizontalDivider(color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.padding(horizontal = 12.dp))
        }
        Spacer(Modifier.height(16.dp))
    }
}

/* ---------------- Breathing / SOS ---------------- */

private data class BreathStep(val phase: BreathPhase, val seconds: Int, val word: String)

private val BreathGroups: List<Pair<String, List<String>>> = listOf(
    "Calm" to listOf("sos", "calm", "deep", "easy-calm", "unwind-work", "pain-relief"),
    "Sleep" to listOf("before-sleep", "afternoon-nap"),
    "Energy" to listOf("awake", "energy-boost", "before-exercising"),
    "Focus" to listOf("box", "creativity-boost", "lung-health"),
    "Balance" to listOf("rotate-inhalation", "before-eating"),
)

private fun rhythmOf(p: BreathingPattern): String =
    listOf(p.inhale, p.holdIn, p.exhale, p.holdOut).filter { it > 0 }.joinToString(" – ")

@Composable
fun BreathingScreen(patterns: List<BreathingPattern> = emptyList(), onBack: () -> Unit, onThoughtRecord: () -> Unit,
                    onGrounding: () -> Unit = {}, onSessionDone: (Int) -> Unit) {
    val fallback = BreathingPattern("fallback", "sos", "Breathing", 4, 2, 6, 0, 6, "", "")
    val all = if (patterns.isEmpty()) listOf(fallback) else patterns
    var selectedKey by remember { mutableStateOf(all.firstOrNull { it.key == "sos" }?.key ?: all.first().key) }
    val pattern = all.firstOrNull { it.key == selectedKey } ?: all.first()
    var showGrid by remember { mutableStateOf(false) }
    var running by remember { mutableStateOf(true) }

    val steps = listOfNotNull(
        BreathStep(BreathPhase.IN, pattern.inhale.coerceAtLeast(1), "In"),
        if (pattern.holdIn > 0) BreathStep(BreathPhase.HOLD_IN, pattern.holdIn, "Hold") else null,
        BreathStep(BreathPhase.OUT, pattern.exhale.coerceAtLeast(1), "Out"),
        if (pattern.holdOut > 0) BreathStep(BreathPhase.HOLD_OUT, pattern.holdOut, "Rest") else null,
    )
    val cycleMs = steps.sumOf { it.seconds } * 1000L

    // One continuous clock: pause freezes it, phase/progress/level all derive.
    var accumulatedMs by remember(selectedKey) { mutableLongStateOf(0L) }
    var anchorMs by remember(selectedKey) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var nowMs by remember(selectedKey) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(running, selectedKey) {
        if (running) {
            anchorMs = SystemClock.elapsedRealtime()
            while (true) { nowMs = SystemClock.elapsedRealtime(); delay(50) }
        } else {
            accumulatedMs += (nowMs - anchorMs).coerceAtLeast(0L)
            anchorMs = nowMs
        }
    }
    val elapsedMs = accumulatedMs + if (running) (nowMs - anchorMs).coerceAtLeast(0L) else 0L
    val cycle = (elapsedMs / cycleMs).toInt()
    val posInCycle = elapsedMs % cycleMs
    var acc = 0L
    var activeIndex = steps.lastIndex
    var phaseElapsedMs = 0L
    for ((i, step) in steps.withIndex()) {
        val dur = step.seconds * 1000L
        if (posInCycle < acc + dur) { activeIndex = i; phaseElapsedMs = posInCycle - acc; break }
        acc += dur
    }
    val active = steps[activeIndex]
    val phaseProgress = (phaseElapsedMs.toFloat() / (active.seconds * 1000f)).coerceIn(0f, 1f)
    val secondsLeft = ceil((active.seconds * 1000L - phaseElapsedMs) / 1000.0).toInt().coerceAtLeast(1)
    val eased = ((1.0 - cos(PI * phaseProgress)) / 2.0).toFloat()
    val breathLevel = when (active.phase) {
        BreathPhase.IN -> eased
        BreathPhase.HOLD_IN -> 1f
        BreathPhase.OUT -> 1f - eased
        BreathPhase.HOLD_OUT -> 0f
    }
    val view = LocalView.current
    var lastPhaseKey by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(selectedKey, cycle, activeIndex) {
        val key = "$selectedKey/$cycle/$activeIndex"
        if (lastPhaseKey != null && lastPhaseKey != key && running)
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        lastPhaseKey = key
    }
    var soundOn by remember { mutableStateOf(!DayarcAudio.muted) }
    val voiceContext = LocalContext.current
    DisposableEffect(Unit) {
        DayarcAudio.startBreath()
        VoiceGuide.intro(voiceContext)
        onDispose { DayarcAudio.stopBreath(); VoiceGuide.stop() }
    }
    // Voice loops with the breath: every phase for the first 3 cycles,
    // then a quiet inhale cue every 4th cycle so it guides, not nags.
    LaunchedEffect(selectedKey, cycle, activeIndex, running) {
        if (!running || !soundOn) return@LaunchedEffect
        if (cycle == 0 && activeIndex == 0) return@LaunchedEffect // intro is speaking
        when {
            cycle < 3 -> when (active.phase) {
                BreathPhase.IN -> VoiceGuide.breatheIn(voiceContext)
                BreathPhase.HOLD_IN -> VoiceGuide.hold(voiceContext)
                BreathPhase.OUT -> VoiceGuide.letGo(voiceContext)
                BreathPhase.HOLD_OUT -> VoiceGuide.rest(voiceContext)
            }
            cycle % 4 == 0 && active.phase == BreathPhase.IN ->
                VoiceGuide.again(voiceContext)
        }
    }
    LaunchedEffect(running) { if (running) DayarcAudio.startBreath() else DayarcAudio.stopBreath() }
    LaunchedEffect(activeIndex, phaseProgress, breathLevel, running) {
        if (running) DayarcAudio.setBreath(active.phase.ordinal, phaseProgress, breathLevel)
    }
    val accent = breathAccent(pattern.key)
    val tabular = TextStyle(fontFeatureSettings = "tnum")

    Column(
        Modifier.fillMaxSize().background(BreathDark).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (showGrid) showGrid = false else onBack() },
                modifier = Modifier.offset(x = (-12).dp).size(48.dp)) {
                Icon(DayarcIcons.ArrowBack, "Back", tint = Cream)
            }
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { soundOn = !soundOn; DayarcAudio.setMuted(!soundOn) },
                modifier = Modifier.heightIn(min = 48.dp)) {
                Text(if (soundOn) "Sound on" else "Sound off",
                    style = MaterialTheme.typography.labelLarge, color = Cream.copy(alpha = 0.8f))
            }
            if (!showGrid) TextButton(onClick = { showGrid = true },
                modifier = Modifier.offset(x = 12.dp).heightIn(min = 48.dp)) {
                Text("All exercises", style = MaterialTheme.typography.labelLarge,
                    color = Cream.copy(alpha = 0.8f))
            }
        }
        if (showGrid) {
            val groupedKeys = BreathGroups.flatMap { it.second }.toSet()
            val leftovers = all.filter { it.key !in groupedKeys }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                BreathGroups.forEach { (group, keys) ->
                    val groupPatterns = keys.mapNotNull { k -> all.firstOrNull { it.key == k } } + (if (group == "Balance") leftovers else emptyList())
                    if (groupPatterns.isEmpty()) return@forEach
                    Spacer(Modifier.height(20.dp))
                    SectionLabel(group, color = Cream.copy(alpha = 0.6f))
                    Spacer(Modifier.height(12.dp))
                    groupPatterns.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { p ->
                                Card(shape = RoundedCornerShape(20.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (p.key == selectedKey) Cream.copy(alpha = 0.14f)
                                                         else Cream.copy(alpha = 0.06f)),
                                    border = BorderStroke(1.dp,
                                        if (p.key == selectedKey) breathAccent(p.key)
                                        else Cream.copy(alpha = 0.18f)),
                                    modifier = Modifier.weight(1f).height(112.dp).clickable {
                                        selectedKey = p.key; running = true; showGrid = false
                                    }) {
                                    Column(Modifier.fillMaxSize().padding(14.dp)) {
                                        BreathGlyph(p.key, Modifier.size(40.dp))
                                        Spacer(Modifier.weight(1f))
                                        Text(p.name, style = MaterialTheme.typography.titleMedium,
                                            color = Cream, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(rhythmOf(p), style = MaterialTheme.typography.labelMedium
                                            .copy(fontFeatureSettings = "tnum"),
                                            color = Cream.copy(alpha = 0.6f))
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        } else {
            Spacer(Modifier.height(8.dp))
            Text(pattern.name, style = MaterialTheme.typography.headlineSmall, color = Cream,
                textAlign = TextAlign.Center)
            Box(Modifier.fillMaxWidth().weight(1f)
                .semantics { contentDescription = "${active.word}, $secondsLeft seconds. Cycle ${cycle + 1}." },
                contentAlignment = Alignment.Center) {
                BreathCanvas(pattern.key, active.phase, phaseProgress, breathLevel, cycle,
                    Modifier.fillMaxWidth().aspectRatio(1f))
                if (breathTextInside(pattern.key)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(active.word, fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                            fontSize = 28.sp, color = Cream)
                        Text("$secondsLeft", fontFamily = Serif, fontSize = 40.sp,
                            style = tabular, color = Cream.copy(alpha = 0.85f))
                    }
                }
            }
            if (!breathTextInside(pattern.key)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(active.word, fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                        fontSize = 28.sp, color = Cream)
                    Spacer(Modifier.width(12.dp))
                    Text("$secondsLeft", fontFamily = Serif, fontSize = 28.sp,
                        style = tabular, color = Cream.copy(alpha = 0.7f))
                }
                Spacer(Modifier.height(12.dp))
            }
            BreathPhaseBar(steps.map { it.phase to it.seconds }, activeIndex, phaseProgress,
                pattern.key, Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(rhythmOf(pattern), style = MaterialTheme.typography.labelLarge
                    .copy(fontFeatureSettings = "tnum"), color = Cream.copy(alpha = 0.7f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.semantics { contentDescription = "Cycle ${cycle + 1}" }) {
                    repeat(minOf(cycle + 1, 12)) { i ->
                        val done = i < cycle
                        Box(Modifier.size(8.dp).clip(CircleShape)
                            .background(if (done) accent else Color.Transparent)
                            .border(1.2.dp, if (done) accent else Cream.copy(alpha = 0.6f), CircleShape))
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = { running = !running }, modifier = Modifier.heightIn(min = 56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream)) {
                    Icon(if (running) DayarcIcons.Pause else DayarcIcons.Play, null); Spacer(Modifier.width(8.dp))
                    Text(if (running) "Pause" else "Resume")
                }
                PrimaryButton("Finish", { onSessionDone(cycle); onBack() }, icon = DayarcIcons.Check)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton(onClick = onGrounding, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Grounding", style = MaterialTheme.typography.labelLarge, color = Cream.copy(alpha = 0.8f))
                }
                TextButton(onClick = onThoughtRecord, modifier = Modifier.heightIn(min = 48.dp)) {
                    Text("Thought record", style = MaterialTheme.typography.labelLarge, color = Cream.copy(alpha = 0.8f))
                }
            }
            Text("Stop if dizzy", style = MaterialTheme.typography.labelSmall,
                color = Cream.copy(alpha = 0.45f))
        }
    }
}

@Composable
fun ThoughtRecordScreen(onBack: () -> Unit, onSave: (String) -> Unit) {
    var thought by remember { mutableStateOf("") }
    var challenge by remember { mutableStateOf("") }
    var alternative by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(0) }
    val questions = listOf(
        Triple("The thought", "What went through your mind?", thought),
        Triple("The challenge", "What would you say to a friend thinking this?", challenge),
        Triple("A steadier thought", "What is a kinder, truer way to see it?", alternative),
    )
    val (label, hint, value) = questions[step]
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { if (step > 0) step-- else onBack() },
                modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
            Spacer(Modifier.weight(1f))
            ArcSegments(segments = 3, current = step)
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(48.dp))
        }
        Spacer(Modifier.height(32.dp))
        if (step > 0) {
            val prev = questions[step - 1]
            if (prev.third.isNotBlank()) {
                SectionLabel(prev.first)
                Spacer(Modifier.height(4.dp))
                Text(prev.third, style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(28.dp))
            }
        }
        Text(label, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))
        BorderlessField(
            value = value,
            onValueChange = { v -> when (step) { 0 -> thought = v; 1 -> challenge = v; else -> alternative = v } },
            placeholder = hint,
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        if (step < 2) {
            PrimaryButton("Next", { step++ }, Modifier.fillMaxWidth())
        } else {
            PrimaryButton("Save", {
                onSave("Thought: $thought\n\nChallenge: $challenge\n\nSteadier thought: $alternative")
            }, Modifier.fillMaxWidth(), icon = DayarcIcons.Check,
                enabled = thought.isNotBlank() || challenge.isNotBlank() || alternative.isNotBlank())
        }
    }
}

/* ---------------- Editor / History / Settings ---------------- */

@Composable
fun EditorScreen(title: String, seed: String, onBack: () -> Unit, onSave: (String, String) -> Unit) {
    var text by remember { mutableStateOf(seed) }
    var voiceNote by remember { mutableStateOf<String?>(null) }
    val dictation = com.dayarc.journal.ui.voice.rememberVoiceDictation(
        onResult = { spoken -> text = if (text.isBlank()) spoken else text.trimEnd() + " " + spoken },
        onUnavailable = { voiceNote = "Voice input is not available on this phone" })
    var saved by remember { mutableStateOf(false) }
    LaunchedEffect(text) {
        if (text.isNotBlank()) { delay(900); onSave(title, text); saved = true }
    }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
            Spacer(Modifier.weight(1f))
            if (saved) Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp).clip(CircleShape)
                    .background(MaterialTheme.colorScheme.secondary))
                Spacer(Modifier.width(6.dp))
                Text("Saved", style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge,
            maxLines = if (text.isBlank()) 3 else 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(16.dp))
        BorderlessField(
            value = text, onValueChange = { text = it; saved = false },
            placeholder = "Write freely",
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (dictation.isAvailable) IconButton(onClick = { dictation() },
                modifier = Modifier.offset(x = (-12).dp).size(48.dp)) {
                Icon(DayarcIcons.Mic,
                    contentDescription = if (dictation.isListening.value) "Listening, tap to stop" else "Speak",
                    tint = if (dictation.isListening.value) MaterialTheme.colorScheme.primary
                           else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            voiceNote?.let { Text(it, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

@Composable
fun HistoryScreen(entries: List<Entry>, onOpen: (Entry) -> Unit, onWrite: () -> Unit) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(HistoryFilter.All) }
    var searchOpen by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(searchOpen) { if (searchOpen) runCatching { focusRequester.requestFocus() } }
    val filtered = filterEntries(entries, filter, query)
    val grouped = filtered.groupBy { it.epochDay }.toSortedMap(compareByDescending { it })
    val today = LocalDate.now()
    val moodColors = listOf(ClayDark, Clay, Sage, SageDeep, MaterialTheme.colorScheme.primary)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                IconButton(onClick = {
                        searchOpen = !searchOpen
                        if (!searchOpen) { query = ""; filter = HistoryFilter.All }
                    }, modifier = Modifier.offset(x = 12.dp).size(48.dp)) {
                    Icon(DayarcIcons.Search, contentDescription = if (searchOpen) "Close search" else "Search journal",
                        tint = if (searchOpen) MaterialTheme.colorScheme.primary
                               else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (searchOpen) {
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(query, { query = it },
                    Modifier.fillMaxWidth().focusRequester(focusRequester),
                    placeholder = { Text("Search journal") },
                    leadingIcon = { Icon(DayarcIcons.Search, null) },
                    shape = RoundedCornerShape(16.dp), singleLine = true)
                Spacer(Modifier.height(12.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HistoryFilter.entries.forEach { f ->
                        FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) },
                            modifier = Modifier.heightIn(min = 48.dp), colors = quietChipColors(),
                            border = quietChipBorder(), leadingIcon = null)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (!searchOpen && entries.none { it.epochDay == today.toEpochDay() }) {
                Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Today is unwritten", fontFamily = Serif, fontStyle = FontStyle.Italic,
                        fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f))
                    QuietButton("Write", onWrite, Modifier.offset(x = 12.dp))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
        if (filtered.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (query.isNotBlank() || filter != HistoryFilter.All) {
                    Text(if (query.isNotBlank()) "No matches for “$query”" else "Nothing in this filter",
                        style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    QuietButton("Clear search", { query = ""; filter = HistoryFilter.All })
                } else {
                    Text("Nothing here yet", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("Your first check-in starts it", style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton("Write an entry", onWrite, icon = DayarcIcons.Edit)
                }
            }
        }
        grouped.forEach { (day, dayEntries) ->
            item(key = "h$day") {
                val date = LocalDate.ofEpochDay(day)
                Spacer(Modifier.height(24.dp))
                SectionLabel(when (day) {
                    today.toEpochDay() -> "Today"
                    today.toEpochDay() - 1 -> "Yesterday"
                    else -> if (today.toEpochDay() - day in 2..6)
                        date.format(DateTimeFormatter.ofPattern("EEEE", Locale.getDefault()))
                    else date.format(DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault()))
                })
                Spacer(Modifier.height(4.dp))
            }
            items(dayEntries, key = { it.id }) { entry ->
                Column(Modifier.fillMaxWidth().clickable { onOpen(entry) }
                    .padding(vertical = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(entry.title, style = MaterialTheme.typography.titleMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        entry.mood?.let { m ->
                            Spacer(Modifier.width(12.dp))
                            Box(Modifier.size(10.dp).clip(CircleShape)
                                .background(moodColors.getOrElse(m) { Sage })
                                .semantics { contentDescription = "Mood ${MoodLabels.getOrNull(m) ?: ""}" })
                        }
                    }
                    if (entry.body.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        Text(entry.body, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
            }
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
fun EntryScreen(entry: Entry, onBack: () -> Unit, onDelete: () -> Unit) {
    val context = LocalContext.current
    var confirmDelete by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
        Spacer(Modifier.height(8.dp))
        SectionLabel(LocalDate.ofEpochDay(entry.epochDay).format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())))
        Spacer(Modifier.height(12.dp))
        Text(entry.title, style = MaterialTheme.typography.headlineLarge)
        entry.mood?.let {
            Spacer(Modifier.height(12.dp))
            Text(MoodLabels.getOrNull(it) ?: "", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (entry.body.isNotBlank()) {
            Spacer(Modifier.height(16.dp))
            Text(entry.body, fontFamily = Serif, fontSize = 20.sp, lineHeight = 28.sp)
        }
        Spacer(Modifier.height(32.dp))
        Row {
            IconLabelButton(DayarcIcons.Share, "Share", { shareText(context, "${entry.title}\n\n${entry.body}") })
            Spacer(Modifier.weight(1f))
            QuietButton("Delete entry", { confirmDelete = true })
        }
    }
    if (confirmDelete) AlertDialog(
        onDismissRequest = { confirmDelete = false },
        title = { Text("Delete this entry?") },
        text = { Text("It will be removed from this phone. This cannot be undone.") },
        confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete() }) {
            Text("Delete", color = MaterialTheme.colorScheme.error) } },
        dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep") } },
    )
}

@Composable
fun SettingsScreen(
    mode: ThemeMode, onMode: (ThemeMode) -> Unit, entries: List<Entry>, streak: Int,
    onBack: () -> Unit, onExport: () -> Unit,
    languageCode: String = "en", onLanguage: (String) -> Unit = {},
    onStats: () -> Unit = {}, onWeekly: () -> Unit = {},
    onRemindersChanged: () -> Unit = {},
    pinSet: Boolean = false, onPinToggle: () -> Unit = {}, onImport: () -> Unit = {},
) {
    val settingsContext = LocalContext.current
    var morningOn by remember { mutableStateOf(ReminderPrefs.isEnabled(settingsContext, ReminderSlot.MORNING)) }
    var eveningOn by remember { mutableStateOf(ReminderPrefs.isEnabled(settingsContext, ReminderSlot.EVENING)) }
    var morningTime by remember { mutableStateOf(ReminderPrefs.time(settingsContext, ReminderSlot.MORNING)) }
    var eveningTime by remember { mutableStateOf(ReminderPrefs.time(settingsContext, ReminderSlot.EVENING)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(28.dp))
        SectionLabel(stringResource(R.string.settings_reminders))
        Spacer(Modifier.height(8.dp))
        listOf(
            Triple(ReminderSlot.MORNING, morningOn, morningTime),
            Triple(ReminderSlot.EVENING, eveningOn, eveningTime),
        ).forEach { (slot, enabled, time) ->
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(if (slot == ReminderSlot.MORNING) "Morning ritual" else "Evening ritual",
                        style = MaterialTheme.typography.titleMedium)
                    Text(time.format(DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())),
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                // Tap time to cycle +30 min (simple, accessible alternative to a picker dialog)
                QuietButton("+30 min", onClick = {
                    val t = time.plusMinutes(30)
                    ReminderPrefs.setTime(settingsContext, slot, t)
                    if (slot == ReminderSlot.MORNING) morningTime = t else eveningTime = t
                    onRemindersChanged()
                })
                Switch(checked = enabled, onCheckedChange = { v ->
                    ReminderPrefs.setEnabled(settingsContext, slot, v)
                    if (slot == ReminderSlot.MORNING) morningOn = v else eveningOn = v
                    onRemindersChanged()
                })
            }
        }
        Spacer(Modifier.height(24.dp))
        SectionLabel("Privacy")
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("PIN lock", style = MaterialTheme.typography.titleMedium)
                Text(if (pinSet) "On, asked when Dayarc opens" else "Off",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = pinSet, onCheckedChange = { onPinToggle() })
        }
        Spacer(Modifier.height(24.dp))
        SectionLabel(stringResource(R.string.settings_theme))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ThemeMode.LIGHT to "Light", ThemeMode.DARK to "Dark", ThemeMode.SUNLIGHT to "Sunlight").forEach { (m, label) ->
                FilterChip(selected = mode == m, onClick = { onMode(m) }, label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp), colors = quietChipColors(), border = quietChipBorder(), leadingIcon = null)
            }
        }
        Spacer(Modifier.height(24.dp))
        SectionLabel("Language")
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("en" to "English", "es" to "Español", "pt" to "Português", "de" to "Deutsch", "fr" to "Français", "hi" to "हिन्दी").forEach { (code, label) ->
                FilterChip(selected = languageCode == code, onClick = { onLanguage(code) }, label = { Text(label) },
                    modifier = Modifier.heightIn(min = 48.dp), colors = quietChipColors(), border = quietChipBorder(), leadingIcon = null)
            }
        }
        Spacer(Modifier.height(24.dp))
        SectionLabel(stringResource(R.string.settings_your_data))
        Spacer(Modifier.height(8.dp))
        listOf("Export journal (JSON)" to onExport, "Import journal (JSON)" to onImport).forEach { (label, action) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = action)
                .heightIn(min = 56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(DayarcIcons.Download, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(DayarcIcons.ArrowRight, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(32.dp))
        Text("Everything in Dayarc is free. No account, no internet permission.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Text("Dayarc 0.3.3", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
    }
}

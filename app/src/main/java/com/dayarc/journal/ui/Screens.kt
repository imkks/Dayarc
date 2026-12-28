package com.dayarc.journal.ui

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dayarc.journal.data.*
import androidx.compose.ui.res.stringResource
import com.dayarc.journal.R
import com.dayarc.journal.widgets.reminders.ReminderPrefs
import com.dayarc.journal.widgets.reminders.ReminderSlot
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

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

/* ---------------- Today ---------------- */

@Composable
fun TodayScreen(
    content: ContentPack, entries: List<Entry>, streak: Int,
    onCheckIn: () -> Unit, onWrite: (String, String) -> Unit, onBreathing: () -> Unit, onSettings: () -> Unit,
    onStats: () -> Unit = {}, onWeekly: () -> Unit = {}
) {
    val today = LocalDate.now(); val now = LocalTime.now()
    val prompt = content.promptFor(today); val quote = content.quoteFor(today)
    val slot = DaySlot.forTime(now)
    val doneSlots = entries.filter { it.epochDay == today.toEpochDay() && it.type == "checkin" }.mapNotNull { it.slot }.toSet()
    val ritualFraction = doneSlots.size / 3f
    val speak = rememberTts()
    LazyColumn(
        Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Dayarc", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onSettings, modifier = Modifier.size(48.dp)) {
                    Icon(DayarcIcons.Settings, contentDescription = stringResource(R.string.settings_title))
                }
            }
            Spacer(Modifier.height(16.dp))
            SectionLabel(today.format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())))
            Spacer(Modifier.height(8.dp))
            Text(greetingFor(now), style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(24.dp))
            Box(Modifier.clickable(onClick = onStats)) { DayArc(dayProgress(now), ritualFraction, streak) }
        }
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(Modifier.padding(24.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        SectionLabel("${slot.label} check-in")
                        Spacer(Modifier.weight(1f))
                        Text("3 min", style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(if (doneSlots.contains(slot.name)) "Done for this ${slot.label.lowercase()}" else when (slot) { DaySlot.MORNING -> "Begin steady"; DaySlot.AFTERNOON -> "Pause and notice"; DaySlot.EVENING -> "Reflect and close" },
                        style = MaterialTheme.typography.headlineMedium)
                    Spacer(Modifier.height(16.dp))
                    PrimaryButton(if (doneSlots.contains(slot.name)) "Check in again" else "Start check-in", onCheckIn, Modifier.fillMaxWidth())
                }
            }
        }
        item {
            Column {
                DaySlot.entries.forEach { s ->
                    val done = doneSlots.contains(s.name)
                    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(16.dp).clip(CircleShape)
                            .background(if (done) MaterialTheme.colorScheme.primary else Color.Transparent)
                            .border(1.4.dp, when { done -> MaterialTheme.colorScheme.primary; s == slot -> MaterialTheme.colorScheme.onSurface; else -> MaterialTheme.colorScheme.outline }, CircleShape))
                        Spacer(Modifier.width(16.dp))
                        Text(s.label, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(12.dp))
                        Text(when { done -> "Done"; s == slot -> "Start now"; else -> s.subtitle },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (s == slot && !done) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (s == slot && !done) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
            }
        }
        item {
            SectionLabel("Today's prompt")
            Spacer(Modifier.height(8.dp))
            Text(prompt.text, style = MaterialTheme.typography.headlineMedium)
            if (prompt.followUp.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(prompt.followUp, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Row {
                IconLabelButton(DayarcIcons.Volume, "Listen", { speak(prompt.text) })
                Spacer(Modifier.width(12.dp))
                IconLabelButton(DayarcIcons.Edit, "Write", { onWrite(prompt.text, "") })
            }
        }
        item {
            Text(content.affirmationFor(today), style = MaterialTheme.typography.titleLarge)
        }
        item { QuotePoster(quote, Modifier.fillMaxWidth()) }
        item {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onWeekly)
                .heightIn(min = 56.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(DayarcIcons.Calendar, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.weekly_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(DayarcIcons.ArrowRight, contentDescription = "Open weekly review", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        item {
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onBreathing)
                    .heightIn(min = 56.dp).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(DayarcIcons.Wind, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.width(12.dp))
                Text("Breathe for a minute", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Icon(DayarcIcons.ArrowRight, contentDescription = "Open breathing", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/* ---------------- Check-in + Completion ---------------- */

@Composable
fun CheckInScreen(slot: DaySlot, prompt: Prompt, onDone: (mood: Int, gratitude: String) -> Unit, onSkip: () -> Unit, onBack: () -> Unit) {
    var mood by remember { mutableStateOf<Int?>(null) }
    var gratitude by remember { mutableStateOf("") }
    val speak = rememberTts()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
            SectionLabel("${slot.label} check-in")
        }
        Spacer(Modifier.height(32.dp))
        Text("How does today feel, honestly?", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            (0..4).forEach { m -> MoodFace(m, mood == m) { mood = m } }
        }
        Spacer(Modifier.height(32.dp))
        Text(prompt.text, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = gratitude, onValueChange = { gratitude = it }, modifier = Modifier.fillMaxWidth().heightIn(min = 128.dp),
            placeholder = { Text("One line is enough") },
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface)
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.offset(x = (-12).dp)) {
            IconLabelButton(DayarcIcons.Volume, "Listen", { speak(prompt.text) })
        }
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Continue", { onDone(mood ?: 2, gratitude.trim()) }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        QuietButton("Skip for now", onSkip, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
fun CompletionScreen(streak: Int, weekDots: List<Boolean>, quote: Quote, onBreathing: () -> Unit, onHome: () -> Unit) {
    val context = LocalContext.current
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(24.dp))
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
        Spacer(Modifier.height(24.dp))
        PrimaryButton("Done", onHome, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = { shareText(context, "“${quote.text}” — ${quote.displayAttribution}\n\nDay $streak steady with Dayarc.") },
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(DayarcIcons.Share, null); Spacer(Modifier.width(8.dp))
            Text("Share card", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onBreathing, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(DayarcIcons.Wind, null); Spacer(Modifier.width(8.dp))
            Text("Breathe 1 min", style = MaterialTheme.typography.labelLarge)
        }
    }
}

/* ---------------- Library ---------------- */

@Composable
fun LibraryScreen(content: ContentPack, onOpenSeries: (Series) -> Unit, onBreathing: () -> Unit) {
    // Honest filters: real durations from the pack, counts always true.
    val categories = listOf("All") + content.series.map { it.days }.distinct().sorted().map { "$it days" }
    var selected by remember { mutableStateOf("All") }
    val filtered = content.series.filter { s -> selected == "All" || "${s.days} days" == selected }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("Guided series", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(8.dp))
            Text("${content.series.size} series, ${content.series.sumOf { it.days }} days, all free",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                categories.forEach { c ->
                    FilterChip(selected = selected == c, onClick = { selected = c }, label = { Text(c) },
                        modifier = Modifier.heightIn(min = 48.dp), colors = quietChipColors(), border = quietChipBorder(), leadingIcon = null)
                }
            }
        }
        items(filtered, key = { it.id }) { series ->
            val index = content.series.indexOf(series)
            Card(shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().clickable { onOpenSeries(series) }) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    SeriesCover(index, Modifier.size(width = 96.dp, height = 96.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(series.title, style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(4.dp))
                        Text(series.promise, style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                            repeat(series.days) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.secondary))
                            }
                            Spacer(Modifier.width(4.dp))
                            Text("${series.days} days", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = onBreathing, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) {
                Icon(DayarcIcons.Wind, null); Spacer(Modifier.width(8.dp))
                Text("Breathing exercises", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun SeriesScreen(series: Series, index: Int, onBack: () -> Unit, onWrite: (String, String) -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
        Spacer(Modifier.height(8.dp))
        SeriesCover(index, Modifier.fillMaxWidth().height(192.dp))
        Spacer(Modifier.height(16.dp))
        Text(series.title, style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(8.dp))
        Text(series.promise, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Text("${series.days} days, all free", style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(16.dp))
        PrimaryButton("Start day 1", { onWrite(series.arc.firstOrNull() ?: series.title, "") }, Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
        series.arc.forEachIndexed { i, dayTitle ->
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${i + 1}", fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(36.dp))
                Text(dayTitle, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                IconLabelButton(DayarcIcons.Edit, "Write", { onWrite(dayTitle, "") })
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
        }
    }
}

/* ---------------- Inspirations ---------------- */

@Composable
fun InspirationsScreen(content: ContentPack, favourites: Set<String>, onToggleFavourite: (String) -> Unit, onReflect: (Quote) -> Unit) {
    val filters = listOf("All") + content.quotes.map { it.tag }.distinct().sorted() + "Favourites"
    var filter by remember { mutableStateOf("All") }
    val quotes = content.quotes.filter {
        when (filter) { "All" -> true; "Favourites" -> favourites.contains(it.id); else -> it.tag == filter }
    }
    val pager = rememberPagerState(pageCount = { quotes.size })
    val context = LocalContext.current
    val speak = rememberTts()
    Column(Modifier.fillMaxSize().background(PosterDark)) {
        Spacer(Modifier.height(20.dp))
        Text("Inspirations", style = MaterialTheme.typography.labelMedium, color = Cream.copy(alpha = 0.7f),
            modifier = Modifier.align(Alignment.CenterHorizontally))
        Spacer(Modifier.height(16.dp))
        Row(Modifier.align(Alignment.CenterHorizontally).horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            filters.forEach { f ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(f, style = MaterialTheme.typography.labelLarge,
                        color = if (filter == f) Cream else Cream.copy(alpha = 0.55f),
                        modifier = Modifier.clickable { filter = f }.heightIn(min = 48.dp).padding(vertical = 12.dp))
                    Box(Modifier.width(24.dp).height(2.4.dp)
                        .background(if (filter == f) Clay else Color.Transparent))
                }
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
            }
        } else HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
            val quote = quotes[page]
            Column(Modifier.fillMaxSize().padding(horizontal = 32.dp), verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(width = 56.dp, height = 24.dp)) {
                    drawArc(Clay, 180f, 180f, false, Offset(2f, 2f),
                        androidx.compose.ui.geometry.Size(size.width - 4f, size.height * 1.7f), style = Stroke(3f, cap = StrokeCap.Round))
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
        if (quotes.isNotEmpty()) {
            Text("${pager.currentPage + 1} / ${quotes.size}", style = MaterialTheme.typography.labelMedium,
                color = Cream.copy(alpha = 0.72f), modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(16.dp))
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

/* ---------------- Breathing / SOS ---------------- */

@Composable
fun BreathingScreen(patterns: List<BreathingPattern> = emptyList(), onBack: () -> Unit, onThoughtRecord: () -> Unit, onSessionDone: (Int) -> Unit) {
    var selectedKey by remember { mutableStateOf(patterns.firstOrNull { it.key == "sos" }?.key ?: patterns.firstOrNull()?.key ?: "sos") }
    val pattern = patterns.firstOrNull { it.key == selectedKey }
    // One clock drives circle, label, haptics. Phases from content pack pattern.
    val phases = if (pattern == null) listOf(Triple("Breathe in", 4, 1f), Triple("Hold", 2, 1f), Triple("Breathe out", 6, 0.45f))
        else listOfNotNull(
            Triple("Breathe in", pattern.inhale, 1f),
            if (pattern.holdIn > 0) Triple("Hold", pattern.holdIn, 1f) else null,
            Triple("Breathe out", pattern.exhale, 0.45f),
            if (pattern.holdOut > 0) Triple("Rest", pattern.holdOut, 0.45f) else null,
        )
    var running by remember { mutableStateOf(true) }
    var phaseIndex by remember { mutableStateOf(0) }
    var secondsLeft by remember { mutableStateOf(phases[0].second) }
    var cycles by remember { mutableStateOf(0) }
    val view = LocalView.current
    LaunchedEffect(running, selectedKey) { phaseIndex = 0; secondsLeft = phases[0].second; cycles = 0
        while (running) {
            delay(1000)
            if (secondsLeft > 1) secondsLeft-- else {
                val next = (phaseIndex + 1) % phases.size
                if (next == 0) cycles++
                phaseIndex = next; secondsLeft = phases[next].second
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
        }
    }
    val target = phases[phaseIndex].third
    val scale by animateFloatAsState(target, tween(phases[phaseIndex].second * 1000, easing = LinearEasing), label = "breath")
    Column(
        Modifier.fillMaxSize().background(BreathDark).padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back", tint = Cream) }
            Spacer(Modifier.weight(1f))
            Text(pattern?.name ?: "Breathing", style = MaterialTheme.typography.labelMedium, color = Cream.copy(alpha = 0.72f))
            Spacer(Modifier.weight(1f)); Spacer(Modifier.size(48.dp))
        }
        if (patterns.isNotEmpty()) {
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                patterns.forEach { p ->
                    FilterChip(selected = selectedKey == p.key, onClick = { selectedKey = p.key; running = true },
                        label = { Text(p.name) }, modifier = Modifier.heightIn(min = 48.dp), colors = quietChipColors(dark = true), border = quietChipBorder(dark = true), leadingIcon = null)
                }
            }
            pattern?.let {
                Spacer(Modifier.height(8.dp))
                Text(it.intent + if (it.caution.isNotBlank()) ". " + it.caution else "",
                    style = MaterialTheme.typography.bodyMedium, color = Cream.copy(alpha = 0.65f),
                    textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.size(288.dp).semantics { contentDescription = "${phases[phaseIndex].first}, $secondsLeft seconds. Cycle ${cycles + 1}." },
            contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2, size.height / 2)
                listOf(0.48f, 0.40f, 0.32f).forEachIndexed { i, r ->
                    drawCircle(Sage.copy(alpha = 0.25f + i * 0.18f), size.minDimension * r * (0.72f + 0.28f * scale),
                        center, style = Stroke(2.5f))
                }
                drawCircle(Clay.copy(alpha = 0.9f), size.minDimension * 0.13f * (0.7f + 0.5f * scale), center)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(phases[phaseIndex].first, fontFamily = Serif, fontWeight = FontWeight.SemiBold,
                    fontSize = 28.sp, color = Cream)
                Text("$secondsLeft", fontFamily = Serif, fontSize = 40.sp, color = Cream.copy(alpha = 0.85f))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text("Cycle ${cycles + 1}", style = MaterialTheme.typography.labelLarge, color = Cream.copy(alpha = 0.8f))
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            OutlinedButton(onClick = { running = !running }, modifier = Modifier.heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Cream)) {
                Icon(if (running) DayarcIcons.Pause else DayarcIcons.Play, null); Spacer(Modifier.width(8.dp))
                Text(if (running) "Pause" else "Resume")
            }
            PrimaryButton("Finish", { onSessionDone(cycles); onBack() }, icon = DayarcIcons.Check)
        }
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            IconLabelButton(DayarcIcons.Edit, "Thought record", onThoughtRecord, tint = Cream)
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
fun ThoughtRecordScreen(onBack: () -> Unit, onSave: (String) -> Unit) {
    var thought by remember { mutableStateOf("") }
    var challenge by remember { mutableStateOf("") }
    var alternative by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
        Spacer(Modifier.height(8.dp))
        Text("Untangle one thought", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(24.dp))
        listOf(
            arrayOf("The thought", "What went through your mind?", thought),
            arrayOf("The challenge", "What would you say to a friend thinking this?", challenge),
            arrayOf("A steadier thought", "What is a kinder, truer way to see it?", alternative)
        ).forEachIndexed { idx, (label, hint, value) ->
            val setter: (String) -> Unit = { v -> when (idx) { 0 -> thought = v; 1 -> challenge = v; else -> alternative = v } }
            Text(label, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value, setter, Modifier.fillMaxWidth().heightIn(min = 96.dp),
                placeholder = { Text(hint) }, shape = RoundedCornerShape(16.dp))
            Spacer(Modifier.height(20.dp))
        }
        PrimaryButton("Save", {
            onSave("Thought: $thought\n\nChallenge: $challenge\n\nSteadier thought: $alternative")
        }, Modifier.fillMaxWidth(), icon = DayarcIcons.Check,
            enabled = thought.isNotBlank() || challenge.isNotBlank() || alternative.isNotBlank())
        Spacer(Modifier.height(12.dp))
    }
}

/* ---------------- Editor / History / Settings ---------------- */

@Composable
fun EditorScreen(title: String, seed: String, onBack: () -> Unit, onSave: (String, String) -> Unit) {
    var text by remember { mutableStateOf(seed) }
    var saved by remember { mutableStateOf(false) }
    LaunchedEffect(text) {
        if (text.isNotBlank()) { delay(900); onSave(title, text); saved = true }
    }
    Column(Modifier.fillMaxSize().imePadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
            Spacer(Modifier.weight(1f))
            Text(when { saved -> "Saved"; text.isBlank() -> "Autosaves on this phone"; else -> "Saving" }, style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = text, onValueChange = { text = it; saved = false },
            modifier = Modifier.fillMaxWidth().weight(1f),
            placeholder = { Text("Write freely") },
            shape = RoundedCornerShape(16.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = Serif, fontSize = 20.sp, lineHeight = 28.sp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = MaterialTheme.colorScheme.outline,
                unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface)
        )
        Spacer(Modifier.height(12.dp))
        Row {
            Spacer(Modifier.weight(1f))
            val words = text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
            Text(if (words == 1) "1 word" else "$words words",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun HistoryScreen(entries: List<Entry>, onOpen: (Entry) -> Unit, onWrite: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val filtered = entries.filter {
        query.isBlank() || it.title.contains(query, true) || it.body.contains(query, true)
    }
    val grouped = filtered.groupBy { it.epochDay }.toSortedMap(compareByDescending { it })
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)) {
        item {
            Text("History", style = MaterialTheme.typography.displayMedium)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(),
                placeholder = { Text("Search journal") }, leadingIcon = { Icon(DayarcIcons.Search, null) },
                shape = RoundedCornerShape(16.dp), singleLine = true)
            Spacer(Modifier.height(8.dp))
        }
        if (filtered.isEmpty()) item {
            Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (query.isNotBlank()) {
                    Text("No matches for “$query”", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(16.dp))
                    QuietButton("Clear search", { query = "" })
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
                Text(LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.getDefault())),
                    style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(dayEntries, key = { it.id }) { entry ->
                Card(shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth().clickable { onOpen(entry) }) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            entry.mood?.let { Text(MoodLabels.getOrNull(it) ?: "", style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                        if (entry.body.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(entry.body, style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(entry.type.replaceFirstChar { it.uppercase() } + (entry.slot?.let { ", ${it.lowercase().replaceFirstChar { c -> c.uppercase() }}" } ?: ""),
                            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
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
) {
    val settingsContext = LocalContext.current
    var morningOn by remember { mutableStateOf(ReminderPrefs.isEnabled(settingsContext, ReminderSlot.MORNING)) }
    var eveningOn by remember { mutableStateOf(ReminderPrefs.isEnabled(settingsContext, ReminderSlot.EVENING)) }
    var morningTime by remember { mutableStateOf(ReminderPrefs.time(settingsContext, ReminderSlot.MORNING)) }
    var eveningTime by remember { mutableStateOf(ReminderPrefs.time(settingsContext, ReminderSlot.EVENING)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 16.dp)) {
        IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp).size(48.dp)) { Icon(DayarcIcons.ArrowBack, "Back") }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.displayMedium)
        Spacer(Modifier.height(16.dp))
        Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
            Column(Modifier.padding(20.dp)) {
                Text("Everything in Dayarc is free", style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(8.dp))
                Text("No account, no internet permission. Your journal never leaves this phone.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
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
        SectionLabel("Your practice")
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            StatBlock("$streak", "day streak", Modifier.weight(1f))
            StatBlock("${entries.count { it.type == "checkin" }}", "check-ins", Modifier.weight(1f))
            StatBlock("${entries.count { it.type == "journal" }}", "entries", Modifier.weight(1f))
            StatBlock("${entries.map { it.epochDay }.distinct().size}", "active days", Modifier.weight(1f))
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
        SectionLabel(stringResource(R.string.settings_reminders))
        Spacer(Modifier.height(12.dp))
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
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onStats, modifier = Modifier.weight(1f).heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) {
                Text(stringResource(R.string.stats_title), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(onClick = onWeekly, modifier = Modifier.weight(1f).heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) {
                Text(stringResource(R.string.weekly_title), style = MaterialTheme.typography.labelLarge)
            }
        }
        Spacer(Modifier.height(24.dp))
        SectionLabel(stringResource(R.string.settings_your_data))
        Spacer(Modifier.height(12.dp))
        OutlinedButton(onClick = onExport, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(16.dp)) {
            Icon(DayarcIcons.Download, null); Spacer(Modifier.width(12.dp))
            Text("Export journal (JSON)", style = MaterialTheme.typography.labelLarge)
        }
        Spacer(Modifier.height(24.dp))
        Text("Dayarc 0.2.4\nA steady mind, every day",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StatBlock(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = Serif, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 32.sp)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

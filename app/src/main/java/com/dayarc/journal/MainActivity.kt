package com.dayarc.journal

import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.dayarc.journal.data.*
import com.dayarc.journal.ui.*
import com.dayarc.journal.ui.onboarding.OnboardingGoal
import com.dayarc.journal.ui.onboarding.OnboardingScreen
import com.dayarc.journal.ui.stats.BadgeIcon
import com.dayarc.journal.ui.stats.DayarcBadge
import com.dayarc.journal.ui.stats.StatsScreen
import com.dayarc.journal.ui.stats.StatsUiState
import com.dayarc.journal.ui.weeklyreview.ReviewDayState
import com.dayarc.journal.ui.weeklyreview.ReviewTheme
import com.dayarc.journal.ui.weeklyreview.WeeklyReviewScreen
import com.dayarc.journal.ui.weeklyreview.WeeklyReviewUiState
import com.dayarc.journal.widgets.DayarcWidgets
import com.dayarc.journal.widgets.DeepLinks
import com.dayarc.journal.widgets.WidgetState
import com.dayarc.journal.widgets.WidgetStateStore
import com.dayarc.journal.widgets.reminders.ReminderPermissions
import com.dayarc.journal.widgets.reminders.ReminderPrefs
import com.dayarc.journal.widgets.reminders.ReminderScheduler
import com.dayarc.journal.widgets.reminders.ReminderSlot
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAdjusters
import java.time.temporal.WeekFields
import java.util.Locale

class DayarcApp : Application()

private val Context.dataStore by preferencesDataStore("dayarc_prefs")
private val THEME_KEY = stringPreferencesKey("theme_mode")
private val ONBOARDED_KEY = booleanPreferencesKey("onboarding_completed")
private val GOALS_KEY = stringSetPreferencesKey("onboarding_goals")
private val NOTIF_ASKED_KEY = booleanPreferencesKey("notification_asked")

/** Locale persistence (sync, for attachBaseContext). */
object LocaleStore {
    private const val PREFS = "dayarc_locale"
    fun code(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("language_code", null)
            ?: Locale.getDefault().language.takeIf { it in listOf("en", "es", "pt", "de", "fr", "hi") } ?: "en"
    fun set(context: Context, code: String) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("language_code", code).apply()
    fun wrap(base: Context): Context {
        val locale = Locale.forLanguageTag(code(base))
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}

sealed interface Route {
    data object Today : Route
    data object Library : Route
    data object History : Route
    data object Inspirations : Route
    data object CheckIn : Route
    data object Completion : Route
    data object Breathing : Route
    data object ThoughtRecord : Route
    data object Settings : Route
    data object Stats : Route
    data object Weekly : Route
    data class Editor(val title: String, val seed: String) : Route
    data class SeriesDetail(val series: Series, val index: Int) : Route
    data class EntryDetail(val entry: Entry) : Route
}

class MainActivity : ComponentActivity() {
    private var deepLink by mutableStateOf<String?>(null)
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(LocaleStore.wrap(newBase))
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        deepLink = intent?.data?.toString()
        runCatching { ReminderScheduler.scheduleAll(this) } // reminders must never block launch
        setContent { DayarcRoot(deepLink) { deepLink = null } }
    }
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLink = intent.data?.toString()
    }
}

@Composable
fun DayarcRoot(deepLink: String? = null, onDeepLinkHandled: () -> Unit = {}) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val db = remember { DayarcDb.get(context) }
    val content = remember { ContentPack.load(context) }
    val scope = rememberCoroutineScope()
    val entries by remember(db) { db.entries().observeAll().catch { emit(emptyList()) } }.collectAsState(initial = emptyList())
    val favouriteIds by remember(db) { db.favourites().observeIds().catch { emit(emptyList()) } }.collectAsState(initial = emptyList())
    val storedMode by remember(context) { context.dataStore.data.catch { emit(emptyPreferences()) }.map { it[THEME_KEY] } }.collectAsState(initial = null)
    // Absent key (fresh install) must map to false, not null: null is the
    // "DataStore hasn't emitted yet" sentinel below. Mapping absent -> null
    // left fresh installs on the blank-paper gate forever (v0.2.2 regression).
    val onboarded by remember(context) { context.dataStore.data.catch { emit(emptyPreferences()) }.map { it[ONBOARDED_KEY] ?: false } }.collectAsState(initial = null)
    val notifAsked by remember(context) { context.dataStore.data.catch { emit(emptyPreferences()) }.map { it[NOTIF_ASKED_KEY] ?: false } }.collectAsState(initial = true)
    val mode = storedMode?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: defaultThemeMode()

    var route by remember { mutableStateOf<Route>(Route.Today) }
    var language by rememberSaveable { mutableStateOf(LocaleStore.code(context)) }
    var goals by remember { mutableStateOf<Set<OnboardingGoal>>(emptySet()) }
    val today = LocalDate.now()
    val activeDays = entries.map { it.epochDay }.toSet()
    val streak = Streaks.currentStreak(activeDays, today)
    val slot = DaySlot.forTime(LocalTime.now())

    // Deep links from widgets / notifications
    LaunchedEffect(deepLink) {
        when (deepLink) {
            DeepLinks.CHECKIN_MORNING, DeepLinks.CHECKIN_EVENING -> route = Route.CheckIn
            DeepLinks.PROMPT_TODAY -> route = Route.Editor(content.promptFor(today).text, "")
            DeepLinks.QUOTE_TODAY -> route = Route.Inspirations
            DeepLinks.BREATHE_SOS -> route = Route.Breathing
            DeepLinks.HISTORY -> route = Route.History
            DeepLinks.TODAY -> route = Route.Today
            null -> Unit
            else -> route = Route.Today
        }
        if (deepLink != null) onDeepLinkHandled()
    }

    // Widget state sync on any relevant change
    LaunchedEffect(entries, streak) {
        val doneSlots = entries.filter { it.epochDay == today.toEpochDay() && it.type == "checkin" }
            .mapNotNull { it.slot }.toSet()
        val q = content.quoteFor(today)
        WidgetStateStore.write(context, WidgetState(
            quoteText = q.text,
            quoteAuthor = if (q.paraphrase) "after ${q.author}" else q.author,
            promptText = content.promptFor(today).text,
            streakDays = streak,
            ritualProgress = doneSlots.size / 3f,
            morningDone = doneSlots.contains("MORNING"),
            eveningDone = doneSlots.contains("EVENING"),
            forDate = today.toString(),
        ))
        DayarcWidgets.refreshAll(context)
    }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()) { /* denial never blocks the ritual */ }

    fun saveEntry(type: String, title: String, body: String, mood: Int? = null, slotName: String? = null) {
        scope.launch {
            db.entries().insert(Entry(epochDay = today.toEpochDay(), createdAt = System.currentTimeMillis(),
                type = type, slot = slotName, title = title, body = body, mood = mood))
        }
    }

    fun finishOnboarding() {
        scope.launch {
            // Persist first, then recreate: launching the edit async and
            // recreating immediately could cancel it and bounce a fresh
            // install straight back to onboarding.
            context.dataStore.edit {
                it[ONBOARDED_KEY] = true
                it[GOALS_KEY] = goals.map { g -> g.id }.toSet()
            }
            LocaleStore.set(context, language)
            runCatching { ReminderScheduler.scheduleAll(context) }
            route = Route.Today
            if (LocaleStore.code(context) != Locale.getDefault().language) activity?.recreate()
        }
    }

    DayarcTheme(mode) {
        if (onboarded == null) {
            // DataStore hasn't emitted yet: blank paper, no Today flash on fresh install.
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
            return@DayarcTheme
        }
        if (onboarded == false) {
            OnboardingScreen(
                selectedLanguageCode = language,
                onLanguageSelected = { language = it.code; LocaleStore.set(context, it.code) },
                selectedGoals = goals,
                onGoalToggled = { goal, checked -> goals = if (checked) goals + goal else goals - goal },
                onFinish = { finishOnboarding() },
                onSkip = { finishOnboarding() },
                serifFamily = Serif, sansFamily = Sans,
            )
            return@DayarcTheme
        }
        val showTabs = route in listOf(Route.Today, Route.Library, Route.History, Route.Inspirations)
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = { if (showTabs) BottomBar(route) { route = it } }
        ) { padding ->
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (val r = route) {
                    Route.Today -> TodayScreen(content, entries, streak,
                        onCheckIn = { route = Route.CheckIn },
                        onWrite = { title, seed -> route = Route.Editor(title, seed) },
                        onBreathing = { route = Route.Breathing },
                        onSettings = { route = Route.Settings },
                        onStats = { route = Route.Stats },
                        onWeekly = { route = Route.Weekly })
                    Route.Library -> LibraryScreen(content,
                        onOpenSeries = { s -> route = Route.SeriesDetail(s, content.series.indexOf(s)) },
                        onBreathing = { route = Route.Breathing })
                    Route.History -> HistoryScreen(entries,
                        onOpen = { route = Route.EntryDetail(it) },
                        onWrite = { route = Route.Editor("Free writing", "") })
                    Route.Inspirations -> InspirationsScreen(content, favouriteIds.toSet(),
                        onToggleFavourite = { id ->
                            scope.launch {
                                if (favouriteIds.contains(id)) db.favourites().remove(id)
                                else db.favourites().add(Favourite(id, System.currentTimeMillis()))
                            }
                        },
                        onReflect = { q -> route = Route.Editor("Reflect", "“${q.text}” — ${q.displayAttribution}\n\n") })
                    Route.CheckIn -> CheckInScreen(slot, content.promptFor(today),
                        onDone = { mood, gratitude ->
                            saveEntry("checkin", "${slot.label} check-in",
                                gratitude.ifBlank { content.promptFor(today).text }, mood, slot.name)
                            when (slot) {
                                DaySlot.MORNING -> ReminderPrefs.markCompleted(context, ReminderSlot.MORNING)
                                DaySlot.EVENING -> ReminderPrefs.markCompleted(context, ReminderSlot.EVENING)
                                DaySlot.AFTERNOON -> Unit
                            }
                            ReminderScheduler.scheduleAll(context)
                            // Ask notification permission only after first completion (PRD)
                            if (!notifAsked) {
                                scope.launch { context.dataStore.edit { it[NOTIF_ASKED_KEY] = true } }
                                ReminderPermissions.notificationPermissionToRequest()
                                    ?.let { notifLauncher.launch(it) }
                            }
                            route = Route.Completion
                        },
                        onSkip = { route = Route.Today }, onBack = { route = Route.Today })
                    Route.Completion -> CompletionScreen(
                        streak = maxOf(streak, 1),
                        weekDots = Streaks.weekDots(activeDays + today.toEpochDay(), today),
                        quote = content.quoteFor(today),
                        onBreathing = { route = Route.Breathing }, onHome = { route = Route.Today })
                    Route.Breathing -> BreathingScreen(content.breathingPatterns,
                        onBack = { route = Route.Today },
                        onThoughtRecord = { route = Route.ThoughtRecord },
                        onSessionDone = { cycles -> if (cycles > 0) saveEntry("breathing", "Breathing", "$cycles cycles completed.") })
                    Route.ThoughtRecord -> ThoughtRecordScreen(
                        onBack = { route = Route.Breathing },
                        onSave = { body -> saveEntry("thought", "Thought record", body); route = Route.History })
                    Route.Stats -> StatsScreen(
                        state = statsState(entries, streak, today),
                        onSettingsClick = { route = Route.Settings },
                        serifFamily = Serif, sansFamily = Sans)
                    Route.Weekly -> WeeklyReviewScreen(
                        state = weeklyState(entries, content, today),
                        onClose = { route = Route.Today },
                        onShareReview = {
                            val w = weeklyState(entries, content, today)
                            shareText(context, "My Dayarc week: ${w.daysJournaled} of 7 days journaled.\n“${w.quote}” ${w.quoteAttribution}\n\nThe calm ritual, without the cloud.")
                        },
                        onStartNextSeries = {
                            val s = content.series.firstOrNull { it.title == weeklyState(entries, content, today).nextSeriesTitle }
                                ?: content.series.first()
                            route = Route.SeriesDetail(s, content.series.indexOf(s))
                        },
                        onNotNow = { route = Route.Today },
                        serifFamily = Serif, sansFamily = Sans)
                    Route.Settings -> SettingsScreen(mode,
                        onMode = { m -> scope.launch { context.dataStore.edit { it[THEME_KEY] = m.name } } },
                        entries = entries, streak = streak,
                        onBack = { route = Route.Today },
                        languageCode = language,
                        onLanguage = { code ->
                            language = code; LocaleStore.set(context, code); activity?.recreate()
                        },
                        onStats = { route = Route.Stats },
                        onWeekly = { route = Route.Weekly },
                        onRemindersChanged = { ReminderScheduler.scheduleAll(context) },
                        onExport = {
                            val arr = JSONArray()
                            entries.forEach { e ->
                                arr.put(JSONObject().put("date", LocalDate.ofEpochDay(e.epochDay).toString())
                                    .put("type", e.type).put("slot", e.slot ?: JSONObject.NULL)
                                    .put("title", e.title).put("body", e.body).put("mood", e.mood ?: JSONObject.NULL))
                            }
                            val json = JSONObject().put("app", "Dayarc").put("exportedAt", System.currentTimeMillis())
                                .put("entries", arr).toString(2)
                            shareText(context, json, "Dayarc journal export")
                        })
                    is Route.Editor -> {
                        var savedId by remember(r.title) { mutableStateOf<Long?>(null) }
                        EditorScreen(r.title, r.seed, onBack = { route = Route.Today },
                            onSave = { title, body ->
                                scope.launch {
                                    val existing = savedId
                                    if (existing == null) {
                                        savedId = db.entries().insert(Entry(epochDay = today.toEpochDay(),
                                            createdAt = System.currentTimeMillis(), type = "journal", title = title, body = body))
                                    } else {
                                        db.entries().update(Entry(id = existing, epochDay = today.toEpochDay(),
                                            createdAt = System.currentTimeMillis(), type = "journal", title = title, body = body))
                                    }
                                }
                            })
                    }
                    is Route.SeriesDetail -> SeriesScreen(r.series, r.index,
                        onBack = { route = Route.Library },
                        onWrite = { title, seed -> route = Route.Editor("${r.series.title}, $title", seed) })
                    is Route.EntryDetail -> EntryScreen(r.entry,
                        onBack = { route = Route.History },
                        onDelete = { scope.launch { db.entries().delete(r.entry.id) }; route = Route.History })
                }
            }
        }
    }
}

private fun statsState(entries: List<Entry>, streak: Int, today: LocalDate): StatsUiState {
    val byDay = entries.groupBy { it.epochDay }
    val mood14 = (13 downTo 0).map { back ->
        val moods = byDay[today.minusDays(back.toLong()).toEpochDay()]?.mapNotNull { it.mood }
        if (moods.isNullOrEmpty()) null else (moods.average().toFloat()) / 4f
    }
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val rhythm = (0..6).map { byDay.containsKey(monday.plusDays(it.toLong()).toEpochDay()) }
    val ritualDays = byDay.keys.size
    val breathingSessions = entries.count { it.type == "breathing" }
    val checkins = entries.count { it.type == "checkin" }
    fun badge(id: String, label: String, earned: Boolean, icon: BadgeIcon, detail: String) =
        DayarcBadge(id, label, earned, icon, detail)
    return StatsUiState(
        currentStreakDays = streak,
        ritualDays = ritualDays,
        minutesCalm = breathingSessions * 2,
        moodLast14Days = mood14,
        weeklyRhythm = rhythm,
        badges = listOf(
            badge("first_week", "First week", streak >= 7, BadgeIcon.FirstWeek, "$streak of 7 days"),
            badge("thirty_days", "Thirty days", streak >= 30, BadgeIcon.ThirtyDays, "$streak of 30 days"),
            badge("deep_breath", "Deep breath", breathingSessions >= 5, BadgeIcon.DeepBreath, "$breathingSessions of 5 sessions"),
            badge("gratitude", "Gratitude", checkins >= 10, BadgeIcon.Gratitude, "$checkins of 10 check-ins"),
            badge("early_riser", "Early riser", entries.any { it.slot == "MORNING" }, BadgeIcon.EarlyRiser, "Morning check-in"),
            badge("night_owl", "Night owl", entries.any { it.slot == "EVENING" }, BadgeIcon.NightOwl, "Evening check-in"),
        ),
    )
}

private fun weeklyState(entries: List<Entry>, content: ContentPack, today: LocalDate): WeeklyReviewUiState {
    val monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    val sunday = monday.plusDays(6)
    val byDay = entries.groupBy { it.epochDay }
    val days = (0..6).map { i ->
        val dayEntries = byDay[monday.plusDays(i.toLong()).toEpochDay()].orEmpty()
        when {
            dayEntries.any { it.type == "journal" || it.type == "checkin" } -> ReviewDayState.Journaled
            dayEntries.any { it.type == "breathing" } -> ReviewDayState.Calm
            else -> ReviewDayState.Missed
        }
    }
    val moodArc = (0..6).mapNotNull { i ->
        val moods = byDay[monday.plusDays(i.toLong()).toEpochDay()]?.mapNotNull { it.mood }
        if (moods.isNullOrEmpty()) null else moods.average().toFloat() / 4f
    }
    val journaled = days.count { it != ReviewDayState.Missed }
    val fmt = DateTimeFormatter.ofPattern("MMMM d", Locale.getDefault())
    val q = content.quoteFor(today)
    val weekNo = today.get(WeekFields.ISO.weekOfWeekBasedYear())
    return WeeklyReviewUiState(
        headline = when {
            journaled >= 5 -> "A steadier week."
            journaled >= 3 -> "Finding the rhythm."
            journaled >= 1 -> "A gentle start."
            else -> "A quiet week."
        },
        dateRangeLabel = "${monday.format(fmt)} – ${sunday.format(fmt)}",
        days = days,
        moodArc = moodArc,
        insight = if (moodArc.size >= 2 && moodArc.last() > moodArc.first())
            "Mood trended brighter across the week." else "",
        topThemes = entries.filter { it.epochDay >= monday.toEpochDay() }
            .groupBy { it.type }.entries.sortedByDescending { it.value.size }.take(4)
            .map { ReviewTheme(it.key.replaceFirstChar { c -> c.uppercase() }, it.value.size) },
        quote = q.text,
        quoteAttribution = "— ${q.displayAttribution}",
        weekLabel = "Week $weekNo",
        nextSeriesTitle = content.series.getOrNull(weekNo % content.series.size)?.title
            ?: content.series.first().title,
    )
}

@Composable
private fun BottomBar(current: Route, onSelect: (Route) -> Unit) {
    val tabs: List<Triple<Route, ImageVector, String>> = listOf(
        Triple(Route.Today, DayarcIcons.Calendar, stringResource(R.string.tab_today)),
        Triple(Route.Library, DayarcIcons.Book, stringResource(R.string.tab_library)),
        Triple(Route.History, DayarcIcons.History, stringResource(R.string.tab_history)),
        Triple(Route.Inspirations, DayarcIcons.Quote, stringResource(R.string.tab_inspirations))
    )
    val dark = current == Route.Inspirations
    Row(
        Modifier.fillMaxWidth()
            .background(if (dark) PosterDark else MaterialTheme.colorScheme.background)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        tabs.forEach { (route, icon, label) ->
            val selected = current == route
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(when { !selected -> androidx.compose.ui.graphics.Color.Transparent; dark -> Cream.copy(alpha = 0.14f); else -> MaterialTheme.colorScheme.surfaceVariant })
                    .clickable { onSelect(route) }
                    .heightIn(min = 56.dp).padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(icon, contentDescription = label, modifier = Modifier.size(24.dp),
                    tint = when {
                        selected -> if (dark) Cream else MaterialTheme.colorScheme.primary
                        dark -> Cream.copy(alpha = 0.75f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    })
                Spacer(Modifier.height(4.dp))
                Text(label, style = MaterialTheme.typography.labelSmall,
                    color = when {
                        selected -> if (dark) Cream else MaterialTheme.colorScheme.primary
                        dark -> Cream.copy(alpha = 0.75f)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    })
            }
        }
    }
}

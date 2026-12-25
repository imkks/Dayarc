package com.dayarc.journal.widgets

import android.content.Context
import java.time.LocalDate

/**
 * Single source of truth the main app writes and every widget reads.
 *
 * Integration contract: after check-in completion, at local midnight, and on
 * any streak/quote/prompt change, the app calls [WidgetStateStore.write] and
 * then [DayarcWidgets.refreshAll]. Widgets never touch Room/DataStore
 * directly — that keeps widget processes light on 2 GB devices and decouples
 * this module from the app's storage choices.
 */
data class WidgetState(
    val quoteText: String,
    val quoteAuthor: String,
    val promptText: String,
    val streakDays: Int,
    /** 0f..1f — fraction of today's ritual complete (drives the Day Arc). */
    val ritualProgress: Float,
    val morningDone: Boolean,
    val eveningDone: Boolean,
    /** ISO local date this state belongs to; stale state falls back to rotation. */
    val forDate: String,
)

object WidgetStateStore {
    private const val PREFS = "dayarc_widget_state"

    fun write(context: Context, state: WidgetState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("quote_text", state.quoteText)
            .putString("quote_author", state.quoteAuthor)
            .putString("prompt_text", state.promptText)
            .putInt("streak_days", state.streakDays)
            .putFloat("ritual_progress", state.ritualProgress.coerceIn(0f, 1f))
            .putBoolean("morning_done", state.morningDone)
            .putBoolean("evening_done", state.eveningDone)
            .putString("for_date", state.forDate)
            .apply()
    }

    /** Returns stored state if it is for [today], otherwise a rotated fallback. */
    fun read(context: Context, today: LocalDate = LocalDate.now()): WidgetState {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val storedDate = p.getString("for_date", null)
        val fallback = FallbackContent.forDate(today)
        if (storedDate != today.toString()) {
            // Keep the streak (it survives midnight); refresh quote/prompt by rotation.
            return fallback.copy(streakDays = p.getInt("streak_days", 0))
        }
        return WidgetState(
            quoteText = p.getString("quote_text", fallback.quoteText) ?: fallback.quoteText,
            quoteAuthor = p.getString("quote_author", fallback.quoteAuthor) ?: fallback.quoteAuthor,
            promptText = p.getString("prompt_text", fallback.promptText) ?: fallback.promptText,
            streakDays = p.getInt("streak_days", 0),
            ritualProgress = p.getFloat("ritual_progress", 0f),
            morningDone = p.getBoolean("morning_done", false),
            eveningDone = p.getBoolean("evening_done", false),
            forDate = storedDate,
        )
    }
}

/**
 * Built-in rotation so a freshly placed widget is never blank, even before
 * the app has run today. Deterministic by local date (same quote for every
 * user that day — community feel, works in 2035, airplane mode forever).
 * Quotes are public-domain Stoic texts; prompts are original Dayarc writing.
 * The app's full content library overrides this via [WidgetStateStore.write].
 */
object FallbackContent {
    private val quotes = listOf(
        "The impediment to action advances action." to "Marcus Aurelius",
        "We suffer more often in imagination than in reality." to "Seneca",
        "No man is free who is not master of himself." to "Epictetus",
        "The soul becomes dyed with the colour of its thoughts." to "Marcus Aurelius",
        "He who fears death will never do anything worthy of a living man." to "Seneca",
        "First say to yourself what you would be; then do what you have to do." to "Epictetus",
        "Very little is needed to make a happy life." to "Marcus Aurelius",
    )
    private val prompts = listOf(
        "What is within my control today?",
        "What would a steady version of me do first?",
        "Name one thing that is already enough.",
        "Where can I be patient instead of perfect?",
        "What is the kindest true sentence about today?",
        "What can I release before the day begins?",
        "Who could use my steadiness today?",
    )

    fun forDate(date: LocalDate): WidgetState {
        val seed = date.toEpochDay()
        val (q, a) = quotes[Math.floorMod(seed, quotes.size.toLong()).toInt()]
        val prompt = prompts[Math.floorMod(seed * 31 + 7, prompts.size.toLong()).toInt()]
        return WidgetState(q, a, prompt, 0, 0f, false, false, date.toString())
    }
}

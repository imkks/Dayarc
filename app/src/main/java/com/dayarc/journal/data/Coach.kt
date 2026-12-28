package com.dayarc.journal.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * On-device reflection coach + badges. Pure logic over the user's own
 * entries: every number shown is computed from real rows, every insight
 * is gated by a minimum-data threshold, and correlations are worded as
 * patterns, never causes. No cloud, no fabricated insight.
 */

data class CoachInsight(val title: String, val body: String)

object ReflectionCoach {

    private val MOOD_LABELS = listOf("Heavy", "Low", "Steady", "Light", "Bright")

    private val STOPWORDS = setOf(
        "about", "after", "again", "also", "always", "because", "been", "before",
        "being", "between", "could", "day", "days", "did", "does", "doing", "done",
        "down", "each", "even", "every", "feel", "feeling", "felt", "for", "from",
        "get", "going", "good", "got", "had", "has", "have", "her", "here", "him",
        "his", "how", "into", "just", "keep", "kept", "know", "like", "little",
        "made", "make", "many", "more", "morning", "most", "much", "myself",
        "never", "night", "not", "now", "off", "once", "one", "only", "other",
        "our", "out", "over", "really", "right", "same", "she", "should", "since",
        "some", "still", "than", "that", "the", "their", "them", "then", "there",
        "these", "they", "thing", "things", "think", "this", "those", "through",
        "time", "today", "too", "two", "under", "until", "upon", "very", "want",
        "was", "way", "week", "well", "went", "were", "what", "when", "where",
        "which", "while", "who", "why", "will", "with", "work", "would", "write",
        "writing", "written", "you", "your",
    )

    /**
     * Up to 4 insights, strongest signals first. Empty when there is not
     * enough data to say anything honest — the UI decides what to show then.
     */
    fun insights(entries: List<Entry>, today: LocalDate): List<CoachInsight> {
        val todayDay = today.toEpochDay()
        val past = entries.filter { it.epochDay <= todayDay }
        if (past.isEmpty()) return emptyList()

        val moodByDay: Map<Long, Double> = past
            .filter { it.mood != null }
            .groupBy { it.epochDay }
            .mapValues { (_, day) -> day.mapNotNull { it.mood }.average() }
        val activeDays = past.map { it.epochDay }.toSet()

        val found = mutableListOf<CoachInsight>()
        moodTrend(moodByDay, todayDay)?.let(found::add)
        breathingPattern(past, moodByDay)?.let(found::add)
        bestSlot(past)?.let(found::add)
        recurringWord(past)?.let(found::add)
        consistency(past, todayDay)?.let(found::add)
        weekVsLast(past, todayDay)?.let(found::add)
        activeWeekday(activeDays)?.let(found::add)
        longestStreak(activeDays, today)?.let(found::add)
        return found.take(4)
    }

    // ---- individual signals, each threshold-gated ----

    /** Last 7 days vs the 7 before; needs 3+ mood days in each window. */
    private fun moodTrend(moodByDay: Map<Long, Double>, todayDay: Long): CoachInsight? {
        val recent = moodByDay.filterKeys { it in (todayDay - 6)..todayDay }.values
        val prior = moodByDay.filterKeys { it in (todayDay - 13)..(todayDay - 7) }.values
        if (recent.size < 3 || prior.size < 3) return null
        val now = recent.average()
        val before = prior.average()
        val diff = now - before
        val title = when {
            diff >= 0.4 -> "Mood is lifting"
            diff <= -0.4 -> "Mood has dipped"
            else -> "Mood is steady"
        }
        return CoachInsight(
            title,
            "Last 7 days averaged ${moodName(now)} (${oneDecimal(now)} of 4), " +
                "against ${moodName(before)} (${oneDecimal(before)}) the week before.",
        )
    }

    /** Same-day breathing vs mood; needs 3+ mood days on each side. */
    private fun breathingPattern(entries: List<Entry>, moodByDay: Map<Long, Double>): CoachInsight? {
        val breathingDays = entries.filter { it.type == "breathing" }.map { it.epochDay }.toSet()
        if (breathingDays.isEmpty()) return null
        val withBreathing = moodByDay.filterKeys { it in breathingDays }.values
        val without = moodByDay.filterKeys { it !in breathingDays }.values
        if (withBreathing.size < 3 || without.size < 3) return null
        val diff = withBreathing.average() - without.average()
        if (abs(diff) < 0.4) return null
        return if (diff > 0) CoachInsight(
            "Calmer on breathing days",
            "Mood averaged ${oneDecimal(withBreathing.average())} on ${withBreathing.size} days you breathed, " +
                "${oneDecimal(without.average())} on ${without.size} days you didn't. A pattern, not proof.",
        ) else CoachInsight(
            "Breathing on harder days",
            "Mood averaged ${oneDecimal(withBreathing.average())} on ${withBreathing.size} days you breathed, " +
                "${oneDecimal(without.average())} on ${without.size} days you didn't. " +
                "You may reach for it when the day is heavy.",
        )
    }

    /** Slot with the highest check-in mood; 3+ check-ins per compared slot. */
    private fun bestSlot(entries: List<Entry>): CoachInsight? {
        val bySlot = entries
            .filter { it.type == "checkin" && it.mood != null && it.slot != null }
            .groupBy { it.slot!! }
            .filterValues { it.size >= 3 }
        if (bySlot.size < 2) return null
        val ranked = bySlot.entries
            .map { (slot, rows) -> slot to rows.mapNotNull { it.mood }.average() }
            .sortedByDescending { it.second }
        val (bestSlot, bestAvg) = ranked.first()
        val (otherSlot, otherAvg) = ranked[1]
        if (bestAvg - otherAvg < 0.3) return null
        val bestCount = bySlot.getValue(bestSlot).size
        val name = slotName(bestSlot)
        return CoachInsight(
            "${name}s suit you",
            "$name check-ins average ${moodName(bestAvg)} (${oneDecimal(bestAvg)}, $bestCount check-ins), " +
                "ahead of ${slotName(otherSlot).lowercase()}s (${oneDecimal(otherAvg)}).",
        )
    }

    /**
     * Most recurring content word across journal entries, counted once per
     * entry so one long entry cannot dominate. Needs 3+ entries carrying it.
     */
    private fun recurringWord(entries: List<Entry>): CoachInsight? {
        val journals = entries.filter { it.type == "journal" && it.body.isNotBlank() }
        if (journals.size < 4) return null
        val perEntry = mutableMapOf<String, Int>()
        for (entry in journals) {
            val words = TOKEN.findAll(entry.body.lowercase())
                .map { it.value.trim('\'', '-') }
                .filter { it.length >= 4 && it !in STOPWORDS }
                .toSet()
            for (word in words) perEntry[word] = (perEntry[word] ?: 0) + 1
        }
        val top = perEntry.entries
            .filter { it.value >= 3 }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .firstOrNull() ?: return null
        return CoachInsight(
            "“${top.key}” keeps coming back",
            "It appears in ${top.value} of your ${journals.size} journal entries.",
        )
    }

    /** Check-in days in the last 14; only worth saying at half or better. */
    private fun consistency(entries: List<Entry>, todayDay: Long): CoachInsight? {
        val checkinDays = entries
            .filter { it.type == "checkin" && it.epochDay in (todayDay - 13)..todayDay }
            .map { it.epochDay }.toSet().size
        if (checkinDays < 7) return null
        return CoachInsight(
            "Check-ins are sticking",
            "You checked in on $checkinDays of the last 14 days.",
        )
    }

    /** Entries in the last 7 days vs the 7 before; needs a real swing. */
    private fun weekVsLast(entries: List<Entry>, todayDay: Long): CoachInsight? {
        val recent = entries.count { it.epochDay in (todayDay - 6)..todayDay }
        val prior = entries.count { it.epochDay in (todayDay - 13)..(todayDay - 7) }
        if (prior < 3 || abs(recent - prior) < 3) return null
        return if (recent > prior) CoachInsight(
            "More active this week",
            "$recent entries in the last 7 days, up from $prior the week before.",
        ) else CoachInsight(
            "A quieter week",
            "$recent entries in the last 7 days, down from $prior the week before.",
        )
    }

    /** Weekday with the most distinct active days; needs 14+ active days. */
    private fun activeWeekday(activeDays: Set<Long>): CoachInsight? {
        if (activeDays.size < 14) return null
        val byWeekday = activeDays
            .groupBy { LocalDate.ofEpochDay(it).dayOfWeek }
            .mapValues { it.value.size }
        val ranked = byWeekday.entries.sortedByDescending { it.value }
        val top = ranked.first()
        if (top.value < 3) return null
        if (ranked.size > 1 && ranked[1].value >= top.value) return null // tie: say nothing
        val name = top.key.getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        return CoachInsight(
            "${name}s are your day",
            "You've shown up on ${top.value} ${name}s, more than any other weekday.",
        )
    }

    /** Longest run of consecutive active days, once it reaches a week. */
    private fun longestStreak(activeDays: Set<Long>, today: LocalDate): CoachInsight? {
        val (length, endDay) = longestRun(activeDays)
        if (length < 7) return null
        val current = Streaks.currentStreak(activeDays, today)
        return if (current >= length) CoachInsight(
            "Longest run yet: $length days",
            "Your current streak is also your best. It is still going.",
        ) else {
            val end = LocalDate.ofEpochDay(endDay)
            val endLabel = "${end.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH)} ${end.dayOfMonth}"
            CoachInsight(
                "Longest run: $length days",
                "That streak ended $endLabel. Your current run is $current " +
                    if (current == 1) "day." else "days.",
            )
        }
    }

    // ---- helpers ----

    /** Longest consecutive run in [days]; returns (length, last day of run). */
    internal fun longestRun(days: Set<Long>): Pair<Int, Long> {
        var best = 0
        var bestEnd = 0L
        for (day in days) {
            if (day - 1 in days) continue // not a run start
            var length = 1
            while (day + length in days) length++
            if (length > best) {
                best = length
                bestEnd = day + length - 1
            }
        }
        return best to bestEnd
    }

    private fun moodName(avg: Double): String =
        MOOD_LABELS[avg.roundToInt().coerceIn(0, 4)]

    private fun slotName(slot: String): String = when (slot) {
        "MORNING" -> "Morning"
        "AFTERNOON" -> "Afternoon"
        "EVENING" -> "Evening"
        else -> slot.lowercase().replaceFirstChar { it.uppercase() }
    }

    /** 3.14 -> "3.1", 3.0 -> "3". */
    private fun oneDecimal(value: Double): String {
        val rounded = (value * 10).roundToInt() / 10.0
        return if (rounded == rounded.toInt().toDouble()) rounded.toInt().toString()
        else rounded.toString()
    }

    private val TOKEN = Regex("[\\p{L}][\\p{L}'-]*")
}

// ---------------------------------------------------------------- badges

data class BadgeProgress(
    val id: String,
    val label: String,
    val earned: Boolean,
    /** e.g. "18 of 30 days" — capped at the target once earned. */
    val progressText: String,
    /** 0f..1f, for a progress arc. */
    val fraction: Float,
)

object Badges {

    enum class Category { STREAK, JOURNALING, MINDFUL, GENERAL }

    /** One badge rule: reach [target] of [unit] on its metric. */
    data class Definition(
        val id: String,
        val label: String,
        val category: Category,
        val target: Int,
        val unit: String,
    )

    // Legacy ids (first_week, thirty_days, deep_breath, gratitude,
    // early_riser, night_owl) are kept so the existing Stats icons map over.
    val definitions: List<Definition> = listOf(
        // Streak — longest run ever, so an earned badge stays earned.
        Definition("streak_3", "First steps", Category.STREAK, 3, "days"),
        Definition("first_week", "First week", Category.STREAK, 7, "days"),
        Definition("streak_14", "Fortnight", Category.STREAK, 14, "days"),
        Definition("thirty_days", "Thirty days", Category.STREAK, 30, "days"),
        Definition("streak_60", "Sixty steady", Category.STREAK, 60, "days"),
        Definition("streak_100", "Hundred days", Category.STREAK, 100, "days"),
        // Journaling
        Definition("journal_1", "First page", Category.JOURNALING, 1, "entry"),
        Definition("journal_10", "Ten pages", Category.JOURNALING, 10, "entries"),
        Definition("journal_25", "Twenty-five pages", Category.JOURNALING, 25, "entries"),
        Definition("journal_50", "Fifty pages", Category.JOURNALING, 50, "entries"),
        Definition("words_1000", "A thousand words", Category.JOURNALING, 1_000, "journal words"),
        Definition("words_10000", "Ten thousand words", Category.JOURNALING, 10_000, "journal words"),
        // Mindful
        Definition("deep_breath", "Deep breath", Category.MINDFUL, 5, "sessions"),
        Definition("breath_20", "Calm regular", Category.MINDFUL, 20, "sessions"),
        Definition("thought_5", "Untangled", Category.MINDFUL, 5, "thought records"),
        Definition("gratitude", "Gratitude", Category.MINDFUL, 10, "check-ins"),
        Definition("checkin_30", "Steady check-ins", Category.MINDFUL, 30, "check-ins"),
        Definition("early_riser", "Early riser", Category.MINDFUL, 7, "mornings"),
        Definition("night_owl", "Night owl", Category.MINDFUL, 7, "evenings"),
        // General
        Definition("active_10", "Ten active days", Category.GENERAL, 10, "active days"),
        Definition("active_50", "Fifty active days", Category.GENERAL, 50, "active days"),
        Definition("active_100", "Hundred active days", Category.GENERAL, 100, "active days"),
        Definition("full_arc", "Full arc", Category.GENERAL, 3, "slots in a day"),
        Definition("weekend_8", "Weekend ritual", Category.GENERAL, 8, "weekend days"),
    )

    /** All 24 badges with live progress, in definition order. */
    fun progress(entries: List<Entry>, today: LocalDate): List<BadgeProgress> {
        val past = entries.filter { it.epochDay <= today.toEpochDay() }
        val metrics = metrics(past)
        return definitions.map { def ->
            val value = metrics.getValue(def.id)
            val shown = value.coerceAtMost(def.target)
            BadgeProgress(
                id = def.id,
                label = def.label,
                earned = value >= def.target,
                progressText = "$shown of ${def.target} ${def.unit}",
                fraction = (value.toFloat() / def.target).coerceIn(0f, 1f),
            )
        }
    }

    /** Raw metric per badge id, computed once from the entries. */
    private fun metrics(entries: List<Entry>): Map<String, Int> {
        val activeDays = entries.map { it.epochDay }.toSet()
        val longestStreak = ReflectionCoach.longestRun(activeDays).first
        val journals = entries.filter { it.type == "journal" }
        val journalWords = journals.sumOf { wordCount(it.body) }
        val breathing = entries.count { it.type == "breathing" }
        val thoughts = entries.count { it.type == "thought" }
        val checkins = entries.filter { it.type == "checkin" }
        // Distinct days per slot, so repeat taps in one morning cannot farm it.
        val mornings = checkins.filter { it.slot == "MORNING" }.map { it.epochDay }.toSet().size
        val evenings = checkins.filter { it.slot == "EVENING" }.map { it.epochDay }.toSet().size
        val fullArc = checkins.groupBy { it.epochDay }
            .values.maxOfOrNull { day -> day.mapNotNull { it.slot }.toSet().size } ?: 0
        val weekendDays = activeDays.count {
            LocalDate.ofEpochDay(it).dayOfWeek in setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)
        }
        return mapOf(
            "streak_3" to longestStreak,
            "first_week" to longestStreak,
            "streak_14" to longestStreak,
            "thirty_days" to longestStreak,
            "streak_60" to longestStreak,
            "streak_100" to longestStreak,
            "journal_1" to journals.size,
            "journal_10" to journals.size,
            "journal_25" to journals.size,
            "journal_50" to journals.size,
            "words_1000" to journalWords,
            "words_10000" to journalWords,
            "deep_breath" to breathing,
            "breath_20" to breathing,
            "thought_5" to thoughts,
            "gratitude" to checkins.size,
            "checkin_30" to checkins.size,
            "early_riser" to mornings,
            "night_owl" to evenings,
            "active_10" to activeDays.size,
            "active_50" to activeDays.size,
            "active_100" to activeDays.size,
            "full_arc" to fullArc,
            "weekend_8" to weekendDays,
        )
    }

    private fun wordCount(body: String): Int =
        body.split(Regex("\\s+")).count { it.isNotBlank() }
}

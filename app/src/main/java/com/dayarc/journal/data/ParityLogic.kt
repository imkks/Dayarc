package com.dayarc.journal.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Parity logic (swarm F): series progress, check-in questions, history
 * filters, journal import/export. Pure Kotlin + org.json + java.time;
 * no Android, no Compose. Entry/DaySlot/DaySeed live in Db.kt/Logic.kt.
 */

/* ---------------- Series progress ----------------
 *
 * A series day is stored as an Entry with type = "series" and title
 * "<seriesTitle> — Day N: <dayTitle>". [seriesEntryTitle] is the single
 * place that format is built; [seriesProgress] is the single place it
 * is read back. Keep both in sync by only using these two.
 */

fun seriesEntryTitle(seriesTitle: String, dayNumber: Int, dayTitle: String): String =
    "$seriesTitle — Day $dayNumber: $dayTitle"

/** Day number of [entry] if it is a series entry for [seriesTitle], else null. */
fun seriesDayOf(entry: Entry, seriesTitle: String): Int? {
    if (entry.type != "series") return null
    val prefix = "$seriesTitle — Day "
    if (!entry.title.startsWith(prefix)) return null
    val rest = entry.title.substring(prefix.length)
    val digits = rest.takeWhile { it.isDigit() }
    if (digits.isEmpty() || !rest.startsWith(":", digits.length)) return null
    return digits.toIntOrNull()?.takeIf { it >= 1 }
}

data class SeriesProgress(
    /** Completed day numbers, 1-based, within 1..[totalDays]. */
    val completed: Set<Int>,
    val totalDays: Int,
) {
    /** First not-yet-written day, or null when the series is finished. */
    val nextDay: Int? get() = (1..totalDays).firstOrNull { it !in completed }

    /** 0f..1f for progress arcs/bars. */
    val fraction: Float
        get() = if (totalDays <= 0) 0f else completed.size.toFloat() / totalDays

    val isComplete: Boolean get() = totalDays > 0 && nextDay == null
}

fun seriesProgress(entries: List<Entry>, seriesTitle: String, totalDays: Int): SeriesProgress {
    val done = entries.mapNotNull { seriesDayOf(it, seriesTitle) }
        .filter { it in 1..totalDays }
        .toSet()
    return SeriesProgress(done, totalDays)
}

/* ---------------- Check-in questions ----------------
 *
 * Content pack "checkinQuestions": 60 items, each
 * {id, slot, filter, type, text, hint, language, version} where slot is
 * "morning" | "midday" | "evening" | "any", filter is a theme
 * (recommended/calm/stoicism/...), type is text|scale|binary|metric|choice.
 */

data class CheckInQuestion(
    val id: String,
    val text: String,
    /** Raw pack slot: "morning" | "midday" | "evening" | "any", null if absent. */
    val slot: String? = null,
    val hint: String = "",
    val filter: String = "",
    val type: String = "text",
)

/** Tolerant parse of the pack's checkinQuestions array; malformed rows are skipped. */
fun parseCheckInQuestions(root: JSONObject): List<CheckInQuestion> {
    val arr = root.optJSONArray("checkinQuestions") ?: return emptyList()
    return List(arr.length()) { arr.optJSONObject(it) }
        .filterNotNull()
        .mapNotNull { o ->
            val id = o.optString("id")
            val text = o.optString("text")
            if (id.isBlank() || text.isBlank()) null else CheckInQuestion(
                id = id,
                text = text,
                slot = o.optString("slot").takeIf { it.isNotBlank() },
                hint = o.optString("hint"),
                filter = o.optString("filter"),
                type = o.optString("type", "text"),
            )
        }
}

/**
 * Deterministic question for [date] + [slot]: pool is the slot's own
 * questions plus "any" ones (pack "midday" serves DaySlot.AFTERNOON),
 * rotated with the same DaySeed cycle-shuffle as prompts/quotes, salted
 * per slot so morning/evening differ. Falls back to all questions if the
 * pool is empty; null only when [questions] is empty.
 */
fun questionFor(questions: List<CheckInQuestion>, date: LocalDate, slot: DaySlot): CheckInQuestion? {
    if (questions.isEmpty()) return null
    val wanted = when (slot) {
        DaySlot.MORNING -> "morning"
        DaySlot.AFTERNOON -> "midday"
        DaySlot.EVENING -> "evening"
    }
    val pool = questions.filter { it.slot == wanted || it.slot == "any" }
        .ifEmpty { questions }
    return pool[DaySeed.indexFor(date, pool.size, salt = 41L + slot.ordinal)]
}

/* ---------------- History filters + search ---------------- */

enum class HistoryFilter(val label: String, val entryType: String?) {
    All("All", null),
    CheckIns("Check-ins", "checkin"),
    Journal("Journal", "journal"),
    Series("Series", "series"),
    Thoughts("Thoughts", "thought"),
    Breathing("Breathing", "breathing"),
}

// Mirrors ui MoodLabels (Heavy..Bright); duplicated so data stays UI-free.
private val ParityMoodLabels = listOf("Heavy", "Low", "Steady", "Light", "Bright")

/**
 * Entries matching [filter] and [query]. Query is whitespace-split; every
 * token must appear (case-insensitive) in title, body, type, mood label,
 * or slot (name or label, so "morning" and "MORNING" both hit).
 * Input order is preserved.
 */
fun filterEntries(entries: List<Entry>, filter: HistoryFilter, query: String): List<Entry> {
    val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return entries.filter { e ->
        (filter.entryType == null || e.type == filter.entryType) &&
            tokens.all { token ->
                e.title.contains(token, ignoreCase = true) ||
                    e.body.contains(token, ignoreCase = true) ||
                    e.type.contains(token, ignoreCase = true) ||
                    (e.mood?.let { ParityMoodLabels.getOrNull(it) }
                        ?.contains(token, ignoreCase = true) == true) ||
                    (e.slot?.contains(token, ignoreCase = true) == true) ||
                    (e.slot?.let { runCatching { DaySlot.valueOf(it).label }.getOrNull() }
                        ?.contains(token, ignoreCase = true) == true)
            }
    }
}

/* ---------------- Export / import ----------------
 *
 * Existing export format (MainActivity onExport), matched exactly:
 * {"app":"Dayarc","exportedAt":<epochMillis>,"entries":[
 *   {"date":"yyyy-MM-dd","type":"checkin","slot":"MORNING"|null,
 *    "title":"...","body":"...","mood":0..4|null}, ...]}
 * Note: id and createdAt are NOT exported, so a round-trip cannot
 * restore them; imported rows get id = 0 (auto-generate on insert) and
 * createdAt = that date at noon UTC + row index (keeps same-day order).
 */

fun exportJson(entries: List<Entry>, exportedAt: Long = System.currentTimeMillis()): String {
    val arr = JSONArray()
    entries.forEach { e ->
        arr.put(
            JSONObject()
                .put("date", LocalDate.ofEpochDay(e.epochDay).toString())
                .put("type", e.type)
                .put("slot", e.slot ?: JSONObject.NULL)
                .put("title", e.title)
                .put("body", e.body)
                .put("mood", e.mood ?: JSONObject.NULL)
        )
    }
    return JSONObject()
        .put("app", "Dayarc")
        .put("exportedAt", exportedAt)
        .put("entries", arr)
        .toString(2)
}

/**
 * Tolerant import of [exportJson] output (also accepts a bare entries
 * array). Never throws: unparseable input yields an empty list, and
 * individual malformed rows (not an object, no valid date) are skipped.
 * Missing type defaults to "journal"; mood outside 0..4 becomes null;
 * unknown slot strings are kept as-is. A numeric "epochDay" is accepted
 * as a fallback when "date" is absent/invalid.
 */
fun parseImport(json: String): List<Entry> = runCatching {
    val trimmed = json.trim()
    val arr: JSONArray = when {
        trimmed.startsWith("[") -> JSONArray(trimmed)
        else -> JSONObject(trimmed).optJSONArray("entries") ?: return emptyList()
    }
    buildList {
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val epochDay = runCatching {
                LocalDate.parse(o.optString("date")).toEpochDay()
            }.getOrNull()
                ?: if (o.has("epochDay") && !o.isNull("epochDay")) o.optLong("epochDay") else continue
            add(
                Entry(
                    id = 0,
                    epochDay = epochDay,
                    createdAt = epochDay * 86_400_000L + 43_200_000L + i,
                    type = o.optString("type").takeIf { it.isNotBlank() } ?: "journal",
                    slot = if (o.isNull("slot")) null
                        else o.optString("slot").takeIf { it.isNotBlank() },
                    title = o.optString("title"),
                    body = o.optString("body"),
                    mood = if (o.isNull("mood")) null
                        else o.optInt("mood", -1).takeIf { it in 0..4 },
                )
            )
        }
    }
}.getOrDefault(emptyList())

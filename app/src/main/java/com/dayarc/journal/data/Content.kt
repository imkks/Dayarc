package com.dayarc.journal.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

data class Prompt(val id: String, val theme: String, val text: String, val followUp: String)
// Everything in Dayarc is free and open: no premium flags, no locked days.
data class SeriesDay(val title: String, val prompt: String)
data class Series(val id: String, val title: String, val promise: String, val days: Int,
                  val arc: List<SeriesDay>)
data class Quote(
    val id: String, val text: String, val author: String, val source: String, val tag: String,
    /** true = modern paraphrase; UI must show "after Author", never as verbatim. */
    val paraphrase: Boolean = false,
    val attribution: String = author,
) {
    val displayAttribution: String
        get() = if (paraphrase) "after $author, $source" else "$author, $source"
}
data class BreathingPattern(
    val id: String, val key: String, val name: String,
    val inhale: Int, val holdIn: Int, val exhale: Int, val holdOut: Int,
    val defaultCycles: Int, val intent: String, val caution: String,
)

/**
 * Content pack v1 loader (swarm C): 180 prompts, 60 affirmations, 60 quotes,
 * 12 series, 16 breathing patterns from assets/content-pack-v1.json.
 * Adapted to the app's existing model types; selection is date-seeded via
 * [DaySeed] (deterministic, never expires).
 */
class ContentPack(
    val prompts: List<Prompt>,
    val affirmations: List<String>,
    val series: List<Series>,
    val quotes: List<Quote>,
    val breathingPatterns: List<BreathingPattern>,
    val checkInQuestions: List<CheckInQuestion> = emptyList(),
) {
    fun promptFor(date: LocalDate): Prompt = prompts[DaySeed.indexFor(date, prompts.size, salt = 11L)]
    fun affirmationFor(date: LocalDate): String = affirmations[DaySeed.indexFor(date, affirmations.size, salt = 23L)]
    fun quoteFor(date: LocalDate): Quote = quotes[DaySeed.indexFor(date, quotes.size, salt = 37L)]

    companion object {
        @Volatile private var cached: ContentPack? = null
        fun load(context: Context): ContentPack = cached ?: synchronized(this) {
            cached ?: parse(context.assets.open("content-pack-v1.json").bufferedReader().use { it.readText() })
                .also { cached = it }
        }

        fun parse(raw: String): ContentPack {
            val root = JSONObject(raw)
            val prompts = root.getJSONArray("prompts").mapObjects { o ->
                Prompt(o.getString("id"), o.getString("theme"), o.getString("text"), o.optString("followUp"))
            }
            val affirmations = root.getJSONArray("affirmations").mapObjects { o ->
                if (o is JSONObject) o.optString("text") else o.toString()
            }.filter { it.isNotBlank() }
            val series = root.getJSONArray("series").mapObjects { o ->
                val arc = o.optJSONArray("arc")?.mapObjects { SeriesDay(it.optString("title"), it.optString("prompt")) } ?: emptyList()
                Series(o.getString("id"), o.getString("title"), o.optString("promise"),
                    o.optInt("days", arc.size), arc)
            }
            val quotes = root.getJSONArray("quotes").mapObjects { o ->
                Quote(
                    id = o.getString("id"), text = o.getString("text"), author = o.getString("author"),
                    source = o.optString("work"), tag = o.optString("theme", "Stoic")
                        .replaceFirstChar { it.uppercase() },
                    paraphrase = o.optBoolean("paraphrase"),
                    attribution = o.optString("attribution", o.getString("author")),
                )
            }
            val breathing = root.getJSONArray("breathingPatterns").mapObjects { o ->
                BreathingPattern(
                    o.getString("id"), o.getString("key"), o.getString("name"),
                    o.getInt("inhaleSeconds"), o.getInt("holdAfterInhaleSeconds"),
                    o.getInt("exhaleSeconds"), o.getInt("holdAfterExhaleSeconds"),
                    o.optInt("defaultCycles", 6), o.optString("intent"),
                    o.optString("caution"),
                )
            }
            return ContentPack(prompts, affirmations, series, quotes, breathing, parseCheckInQuestions(root))
        }
    }
}

private fun <T> JSONArray.mapObjects(transform: (JSONObject) -> T): List<T> =
    List(length()) { transform(getJSONObject(it)) }

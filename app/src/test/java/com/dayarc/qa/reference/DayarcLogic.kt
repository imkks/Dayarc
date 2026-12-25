package com.dayarc.qa.reference

import java.security.MessageDigest
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs

/**
 * Pure-logic REFERENCE implementations for Dayarc QA staging.
 * Written from PRD §12 (rotation), §8.12 (streak/freeze), §15 (voucher),
 * §8.12/weekly review (mood trend). No Android dependencies.
 * When lead's production classes land, adapt tests to call those instead
 * and delete this file (see INTEGRATION.md). Behaviour here is the spec.
 */

// ---------------------------------------------------------------- rotation

data class RotationItem(val id: String, val theme: String = "")

object DateSeededRotation {

    /** SplitMix64 PRNG, exactly as specified in PRD §12.1. */
    class SplitMix64(private var state: Long) {
        fun nextLong(): Long {
            state += -7046029254386353131L // 0x9E3779B97F4A7C15
            var z = state
            z = (z xor (z ushr 30)) * -4658895280553007687L // 0xBF58476D1CE4E5B9
            z = (z xor (z ushr 27)) * -7723592293110705685L // 0x94D049BB133111EB
            return z xor (z ushr 31)
        }

        /** Uniform-ish index in [0, bound); bound must be > 0. */
        fun nextInt(bound: Int): Int {
            require(bound > 0)
            return ((nextLong() ushr 1) % bound).toInt()
        }
    }

    private fun seedFromString(seed: String): Long {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(seed.toByteArray(Charsets.UTF_8))
        var value = 0L
        for (i in 0 until 8) { // first 8 bytes, little-endian
            value = value or ((digest[i].toLong() and 0xFF) shl (8 * i))
        }
        return value
    }

    private fun shuffle(pool: List<RotationItem>, seed: String): MutableList<RotationItem> {
        val rng = SplitMix64(seedFromString(seed))
        val result = pool.toMutableList()
        for (i in result.lastIndex downTo 1) { // Fisher–Yates
            val j = rng.nextInt(i + 1)
            val tmp = result[i]; result[i] = result[j]; result[j] = tmp
        }
        return result
    }

    /** Deterministic swap-forward repair: avoid same theme on consecutive days. */
    private fun repairThemes(items: MutableList<RotationItem>) {
        if (items.size < 3 || items.all { it.theme.isEmpty() }) return
        for (i in 1 until items.size) {
            if (items[i].theme.isEmpty() || items[i].theme != items[i - 1].theme) continue
            var swapWith = -1
            for (j in i + 1 until items.size) {
                val candidate = items[j]
                if (candidate.theme == items[i - 1].theme) continue
                val nextOk = j + 1 >= items.size || items[j + 1].theme != items[i].theme
                val prevOk = items[j - 1].theme != items[i].theme
                if (nextOk && prevOk) { swapWith = j; break }
            }
            if (swapWith >= 0) {
                val tmp = items[i]; items[i] = items[swapWith]; items[swapWith] = tmp
            } // else: constraint unsatisfiable here — accept, never loop (PRD §12)
        }
    }

    private fun seedString(kind: String, language: String, version: Int, cycle: Long, salt: Int) =
        "dayarc-rotation-v1|$kind|$language|$version|$cycle|$salt"

    /**
     * Permutation for one cycle. Boundary rule: first item must not equal the
     * previous cycle's last item; re-shuffle with incremented salt until it
     * doesn't (deterministic). Previous cycle uses its own final permutation.
     */
    fun permutationForCycle(
        pool: List<RotationItem>, kind: String, language: String,
        contentVersion: Int, cycle: Long,
    ): List<RotationItem> {
        require(pool.isNotEmpty()) { "pool must not be empty" }
        if (pool.size == 1) return pool
        // Boundary chain anchored at cycle 0 (epoch). Depth is ~56 cycles
        // for 2026 with a 365 pool — trivial. Production should memoize
        // per (kind, language, version, cycle).
        val previousLast = if (cycle <= 0) {
            shuffle(pool, seedString(kind, language, contentVersion, cycle - 1, 0))
                .also { repairThemes(it) }.last()
        } else {
            permutationForCycle(pool, kind, language, contentVersion, cycle - 1).last()
        }
        var salt = 0
        while (true) {
            val perm = shuffle(pool, seedString(kind, language, contentVersion, cycle, salt))
            repairThemes(perm)
            if (perm.first().id != previousLast.id || salt > 64) return perm
            salt++
        }
    }

    fun itemFor(
        date: LocalDate, pool: List<RotationItem>, kind: String,
        language: String, contentVersion: Int,
    ): RotationItem {
        require(pool.isNotEmpty()) { "pool must not be empty" }
        val sorted = pool.sortedBy { it.id }
        val epochDay = date.toEpochDay()
        val cycleLen = sorted.size.toLong()
        val cycle = Math.floorDiv(epochDay, cycleLen)
        val pos = (epochDay - cycle * cycleLen).toInt()
        return permutationForCycle(sorted, kind, language, contentVersion, cycle)[pos]
    }
}

// ------------------------------------------------------------------ streak

data class StreakResult(
    val current: Int,
    val longest: Int,
    val freezesApplied: Set<LocalDate>,
    val freezesRemaining: Int,
    val todayDone: Boolean,
    /** True when today is not done yet but the streak is still alive. */
    val atRisk: Boolean,
)

object StreakCalculator {

    /** PRD §8.12: earn 1 freeze per 7 ritual days, max bank 3. */
    fun freezesEarned(totalRitualDays: Int): Int = minOf(3, totalRitualDays / 7)

    fun localDay(instant: Instant, zone: ZoneId): LocalDate =
        instant.atZone(zone).toLocalDate()

    fun activeDays(instants: Collection<Instant>, zone: ZoneId): Set<LocalDate> =
        instants.map { localDay(it, zone) }.toSet()

    /**
     * Current streak counts consecutive active local days ending today
     * (or yesterday if today isn't done yet — streak alive, at risk).
     * A single missing day inside the run consumes one banked freeze if
     * available and the day before the gap is active; freezes are never
     * spent on today or on trailing gaps before the run starts.
     */
    fun calculate(
        activeDays: Set<LocalDate>, today: LocalDate, freezesAvailable: Int,
    ): StreakResult {
        val todayDone = today in activeDays
        val longestPure = longestRun(activeDays)
        if (activeDays.isEmpty()) {
            return StreakResult(0, 0, emptySet(), freezesAvailable.coerceAtLeast(0), false, false)
        }
        var cursor = when {
            todayDone -> today
            today.minusDays(1) in activeDays -> today.minusDays(1)
            else -> return StreakResult(
                0, longestPure, emptySet(), freezesAvailable.coerceAtLeast(0),
                todayDone = false, atRisk = false,
            )
        }
        var freezes = freezesAvailable.coerceAtLeast(0)
        val applied = mutableSetOf<LocalDate>()
        var current = 0
        while (true) {
            when {
                cursor in activeDays -> { current++; cursor = cursor.minusDays(1) }
                freezes > 0 && cursor.minusDays(1) in activeDays -> {
                    applied += cursor; freezes--; current++
                    cursor = cursor.minusDays(1)
                }
                else -> break
            }
        }
        return StreakResult(
            current = current,
            longest = maxOf(longestPure, current),
            freezesApplied = applied,
            freezesRemaining = freezes,
            todayDone = todayDone,
            atRisk = !todayDone && current > 0,
        )
    }

    fun longestRun(activeDays: Set<LocalDate>): Int {
        if (activeDays.isEmpty()) return 0
        var best = 1
        for (day in activeDays) {
            if (day.minusDays(1) !in activeDays) { // run start
                var length = 1
                var cursor = day
                while (cursor.plusDays(1) in activeDays) { length++; cursor = cursor.plusDays(1) }
                if (length > best) best = length
            }
        }
        return best
    }
}

// ----------------------------------------------------------------- voucher

sealed class VoucherFormatResult {
    data class Valid(val normalized: String) : VoucherFormatResult()
    data class Invalid(val reason: Reason) : VoucherFormatResult()
    enum class Reason { EMPTY, BAD_LENGTH, BAD_CHARACTER, BAD_CHECKSUM }
}

/**
 * Human voucher code format only (PRD §15): Crockford Base32, grouped in 4s,
 * final character is a checksum. Signature verification is production code
 * (Ed25519) and deliberately NOT reimplemented here.
 */
object VoucherCodeFormat {
    const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ" // Crockford, no I L O U
    const val MIN_LENGTH = 20
    const val MAX_LENGTH = 64

    /** Case-insensitive; O→0, I/L→1 per Crockford; spaces/hyphens ignored. */
    fun normalize(raw: String): String = raw
        .uppercase()
        .filter { it != ' ' && it != '-' && it != '\t' && it != '\n' }
        .map { when (it) { 'O' -> '0'; 'I', 'L' -> '1'; else -> it } }
        .joinToString("")

    fun checksumChar(payload: String): Char {
        var sum = 0
        payload.forEachIndexed { index, c ->
            sum += ALPHABET.indexOf(c) * (index + 1)
        }
        return ALPHABET[((sum % 32) + 32) % 32]
    }

    /** Build a grouped code from payload chars (test/issuer tooling). */
    fun makeCode(payload: String): String {
        val normalized = normalize(payload)
        require(normalized.all { it in ALPHABET }) { "payload must be Crockford Base32" }
        val full = normalized + checksumChar(normalized)
        return full.chunked(4).joinToString("-")
    }

    fun validate(raw: String): VoucherFormatResult {
        val code = normalize(raw)
        if (code.isEmpty()) return VoucherFormatResult.Invalid(VoucherFormatResult.Reason.EMPTY)
        if (code.length < MIN_LENGTH || code.length > MAX_LENGTH) {
            return VoucherFormatResult.Invalid(VoucherFormatResult.Reason.BAD_LENGTH)
        }
        if (code.any { it !in ALPHABET }) {
            return VoucherFormatResult.Invalid(VoucherFormatResult.Reason.BAD_CHARACTER)
        }
        val payload = code.dropLast(1)
        if (checksumChar(payload) != code.last()) {
            return VoucherFormatResult.Invalid(VoucherFormatResult.Reason.BAD_CHECKSUM)
        }
        return VoucherFormatResult.Valid(code)
    }
}

// -------------------------------------------------------------- mood trend

data class MoodEntry(val date: LocalDate, val score: Int) { // 1=Heavy … 5=Bright
    init { require(score in 1..5) { "mood score must be 1..5" } }
}

enum class TrendDirection { IMPROVING, STEADY, DIPPING, INSUFFICIENT_DATA }

data class MoodTrend(
    val dailyAverages: Map<LocalDate, Double>,
    val overallAverage: Double?,
    val slopePerDay: Double?,
    val direction: TrendDirection,
    val daysWithData: Int,
)

object MoodTrendCalculator {

    /** Multiple entries per day are averaged; missing days are excluded, never zero. */
    fun dailyAverages(entries: List<MoodEntry>): Map<LocalDate, Double> =
        entries.groupBy { it.date }
            .mapValues { (_, dayEntries) -> dayEntries.map { it.score }.average() }
            .toSortedMap()

    /** ISO week (Mon–Sun) averages keyed by the week's Monday. */
    fun weeklyAverages(entries: List<MoodEntry>): Map<LocalDate, Double> =
        dailyAverages(entries).entries
            .groupBy { it.key.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)) }
            .mapValues { (_, days) -> days.map { it.value }.average() }
            .toSortedMap()

    fun trend(entries: List<MoodEntry>, from: LocalDate, to: LocalDate): MoodTrend {
        val daily = dailyAverages(entries.filter { !it.date.isBefore(from) && !it.date.isAfter(to) })
        if (daily.size < 3) {
            return MoodTrend(
                daily, daily.values.takeIf { it.isNotEmpty() }?.average(),
                null, TrendDirection.INSUFFICIENT_DATA, daily.size,
            )
        }
        // Least-squares slope over epoch days.
        val xs = daily.keys.map { it.toEpochDay().toDouble() }
        val ys = daily.values.toList()
        val meanX = xs.average(); val meanY = ys.average()
        var numerator = 0.0; var denominator = 0.0
        for (i in xs.indices) {
            numerator += (xs[i] - meanX) * (ys[i] - meanY)
            denominator += (xs[i] - meanX) * (xs[i] - meanX)
        }
        val slope = if (denominator == 0.0) 0.0 else numerator / denominator
        val direction = when {
            slope > 0.05 -> TrendDirection.IMPROVING   // > ~0.35 mood pts/week
            slope < -0.05 -> TrendDirection.DIPPING
            else -> TrendDirection.STEADY
        }
        return MoodTrend(daily, meanY, slope, direction, daily.size)
    }

    fun isSteadySlope(slopePerDay: Double): Boolean = abs(slopePerDay) <= 0.05
}

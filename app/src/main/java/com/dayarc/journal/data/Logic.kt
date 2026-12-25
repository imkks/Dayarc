package com.dayarc.journal.data

import java.time.LocalDate
import java.time.LocalTime

/** Deterministic, never-expiring rotation. Same prompt for everyone on the same day, works in 2035. */
object DaySeed {
    fun splitMix64(x0: Long): Long {
        var x = x0 + 0x9E3779B97F4A7C15uL.toLong()
        x = (x xor (x ushr 30)) * 0xBF58476D1CE4E5B9uL.toLong()
        x = (x xor (x ushr 27)) * 0x94D049BB133111EBuL.toLong()
        return x xor (x ushr 31)
    }

    /** Index into a list of [size] for [date], salted per content type. No-repeat-ish via cycle shuffle. */
    fun indexFor(date: LocalDate, size: Int, salt: Long = 0L): Int {
        require(size > 0)
        val epochDay = date.toEpochDay()
        val cycle = Math.floorDiv(epochDay, size.toLong())
        val posInCycle = Math.floorMod(epochDay, size.toLong()).toInt()
        // Deterministic permutation of the cycle via seeded Fisher-Yates on indices
        val order = IntArray(size) { it }
        var state = splitMix64(cycle * 1_000_003L + salt)
        for (i in size - 1 downTo 1) {
            state = splitMix64(state)
            val j = Math.floorMod(state, (i + 1).toLong()).toInt()
            val tmp = order[i]; order[i] = order[j]; order[j] = tmp
        }
        return order[posInCycle]
    }
}

object Streaks {
    /** Current streak: consecutive days with activity ending today or yesterday. */
    fun currentStreak(activeDays: Set<Long>, today: LocalDate): Int {
        val t = today.toEpochDay()
        var start = when {
            activeDays.contains(t) -> t
            activeDays.contains(t - 1) -> t - 1
            else -> return 0
        }
        var count = 0
        while (activeDays.contains(start)) { count++; start-- }
        return count
    }

    /** Last 7 days (oldest→today) activity flags for week dots. */
    fun weekDots(activeDays: Set<Long>, today: LocalDate): List<Boolean> =
        (6 downTo 0).map { activeDays.contains(today.toEpochDay() - it) }
}

enum class DaySlot(val label: String, val subtitle: String) {
    MORNING("Morning", "Begin steady"),
    AFTERNOON("Afternoon", "Pause and notice"),
    EVENING("Evening", "Reflect and close");

    companion object {
        fun forTime(time: LocalTime): DaySlot = when {
            time.hour < 12 -> MORNING
            time.hour < 18 -> AFTERNOON
            else -> EVENING
        }
    }
}

fun greetingFor(time: LocalTime): String = when {
    time.hour < 5 -> "Still awake."
    time.hour < 12 -> "Good morning."
    time.hour < 18 -> "Good afternoon."
    else -> "Good evening."
}

/** 0f at 06:00 → 1f at 20:00, clamped; drives the sun disc on the Day Arc. */
fun dayProgress(time: LocalTime): Float {
    val minutes = time.hour * 60 + time.minute
    return ((minutes - 360).toFloat() / (1200 - 360)).coerceIn(0f, 1f)
}

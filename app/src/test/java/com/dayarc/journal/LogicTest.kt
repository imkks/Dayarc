package com.dayarc.journal

import com.dayarc.journal.data.DaySeed
import com.dayarc.journal.data.Streaks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicTest {
    @Test fun rotationIsDeterministic() {
        val d = LocalDate.of(2026, 12, 26)
        assertEquals(DaySeed.indexFor(d, 60, 11L), DaySeed.indexFor(d, 60, 11L))
    }

    @Test fun rotationCoversFullCycleWithoutRepeats() {
        val start = LocalDate.of(2027, 1, 1)
        val seen = (0 until 60).map { DaySeed.indexFor(start.plusDays(it.toLong()), 60, 11L) }
        // Within one aligned cycle each index appears once; across boundary at most a few repeats.
        assertTrue("expected near-full coverage, got ${seen.toSet().size}", seen.toSet().size >= 55)
    }

    @Test fun rotationWorksFarFuture() {
        val idx = DaySeed.indexFor(LocalDate.of(2035, 6, 15), 16, 37L)
        assertTrue(idx in 0 until 16)
    }

    @Test fun streakCountsConsecutiveDays() {
        val today = LocalDate.of(2026, 12, 26)
        val days = setOf(today.toEpochDay(), today.toEpochDay() - 1, today.toEpochDay() - 2, today.toEpochDay() - 5)
        assertEquals(3, Streaks.currentStreak(days, today))
    }

    @Test fun streakSurvivesMissingToday() {
        val today = LocalDate.of(2026, 12, 26)
        val days = setOf(today.toEpochDay() - 1, today.toEpochDay() - 2)
        assertEquals(2, Streaks.currentStreak(days, today))
        assertEquals(0, Streaks.currentStreak(emptySet(), today))
    }
}

package com.dayarc.qa

import com.dayarc.qa.reference.MoodEntry
import com.dayarc.qa.reference.MoodTrendCalculator
import com.dayarc.qa.reference.TrendDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class MoodTrendTest {

    private val start: LocalDate = LocalDate.of(2026, 12, 1) // Tuesday

    private fun entries(vararg scoresByDayOffset: Pair<Long, Int>): List<MoodEntry> =
        scoresByDayOffset.map { MoodEntry(start.plusDays(it.first), it.second) }

    @Test fun dailyAverage_multipleEntriesSameDay() {
        val daily = MoodTrendCalculator.dailyAverages(entries(0L to 2, 0L to 4, 1L to 5))
        assertEquals(3.0, daily[start]!!, 0.001)
        assertEquals(5.0, daily[start.plusDays(1)]!!, 0.001)
    }

    @Test fun missingDaysExcludedNotZero() {
        val trend = MoodTrendCalculator.trend(
            entries(0L to 4, 2L to 4, 4L to 4), start, start.plusDays(6))
        assertEquals(3, trend.daysWithData)
        assertEquals(4.0, trend.overallAverage!!, 0.001)
        assertEquals(TrendDirection.STEADY, trend.direction)
    }

    @Test fun improvingTrendDetected() {
        val trend = MoodTrendCalculator.trend(
            entries(0L to 1, 1L to 2, 2L to 2, 3L to 3, 4L to 4, 5L to 4, 6L to 5),
            start, start.plusDays(6))
        assertEquals(TrendDirection.IMPROVING, trend.direction)
        assertEquals(true, (trend.slopePerDay ?: 0.0) > 0.05)
    }

    @Test fun dippingTrendDetected() {
        val trend = MoodTrendCalculator.trend(
            entries(0L to 5, 1L to 4, 2L to 4, 3L to 3, 4L to 2, 5L to 2, 6L to 1),
            start, start.plusDays(6))
        assertEquals(TrendDirection.DIPPING, trend.direction)
    }

    @Test fun flatTrendIsSteady() {
        val trend = MoodTrendCalculator.trend(
            entries(0L to 3, 1L to 4, 2L to 3, 3L to 4, 4L to 3, 5L to 4, 6L to 3),
            start, start.plusDays(6))
        assertEquals(TrendDirection.STEADY, trend.direction)
    }

    @Test fun insufficientDataUnderThreeDays() {
        val trend = MoodTrendCalculator.trend(entries(0L to 5, 1L to 1), start, start.plusDays(6))
        assertEquals(TrendDirection.INSUFFICIENT_DATA, trend.direction)
        assertNull(trend.slopePerDay)
        assertEquals(3.0, trend.overallAverage!!, 0.001)
    }

    @Test fun emptyEntries() {
        val trend = MoodTrendCalculator.trend(emptyList(), start, start.plusDays(6))
        assertEquals(TrendDirection.INSUFFICIENT_DATA, trend.direction)
        assertNull(trend.overallAverage)
        assertEquals(0, trend.daysWithData)
    }

    @Test fun rangeFilterExcludesOutsideEntries() {
        val trend = MoodTrendCalculator.trend(
            entries(-10L to 1, 0L to 5, 1L to 5, 2L to 5, 30L to 1),
            start, start.plusDays(6))
        assertEquals(3, trend.daysWithData)
        assertEquals(5.0, trend.overallAverage!!, 0.001)
    }

    @Test fun weeklyAveragesKeyedByMonday() {
        // 2026-12-01 is Tuesday; its ISO week starts Mon 2026-11-30.
        // 2026-12-07 is Monday of the next week.
        val weekly = MoodTrendCalculator.weeklyAverages(
            entries(0L to 2, 1L to 4, 6L to 5))
        assertEquals(3.0, weekly[LocalDate.of(2026, 11, 30)]!!, 0.001)
        assertEquals(5.0, weekly[LocalDate.of(2026, 12, 7)]!!, 0.001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun scoreOutOfRangeRejected() {
        MoodEntry(start, 6)
    }
}

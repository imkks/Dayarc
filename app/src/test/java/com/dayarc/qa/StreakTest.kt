package com.dayarc.qa

import com.dayarc.qa.reference.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

class StreakTest {

    private val today: LocalDate = LocalDate.of(2026, 12, 25) // Friday

    private fun days(vararg offsetsFromToday: Long): Set<LocalDate> =
        offsetsFromToday.map { today.minusDays(it) }.toSet()

    @Test fun consecutiveDaysEndingToday() {
        val result = StreakCalculator.calculate(days(0, 1, 2, 3, 4), today, freezesAvailable = 0)
        assertEquals(5, result.current)
        assertEquals(5, result.longest)
        assertTrue(result.todayDone)
        assertFalse(result.atRisk)
    }

    @Test fun todayNotDoneYet_streakAliveAtRisk() {
        val result = StreakCalculator.calculate(days(1, 2, 3), today, freezesAvailable = 0)
        assertEquals(3, result.current)
        assertFalse(result.todayDone)
        assertTrue(result.atRisk)
    }

    @Test fun gapWithoutFreeze_breaksStreak() {
        // Active today + 2 days ago, missing yesterday, no freeze.
        val result = StreakCalculator.calculate(days(0, 2, 3, 4), today, freezesAvailable = 0)
        assertEquals(1, result.current)
        assertEquals(3, result.longest)
        assertTrue(result.freezesApplied.isEmpty())
    }

    @Test fun gapWithFreeze_freezeAppliedTransparently() {
        val result = StreakCalculator.calculate(days(0, 2, 3, 4), today, freezesAvailable = 1)
        assertEquals(5, result.current) // 4 active + 1 frozen day
        assertEquals(setOf(today.minusDays(1)), result.freezesApplied)
        assertEquals(0, result.freezesRemaining)
    }

    @Test fun freezeNotSpentOnTodayOrTrailingGap() {
        // Last active 3 days ago: streak already broken, freeze stays banked.
        val result = StreakCalculator.calculate(days(3, 4, 5), today, freezesAvailable = 2)
        assertEquals(0, result.current)
        assertEquals(3, result.longest)
        assertEquals(2, result.freezesRemaining)
        assertTrue(result.freezesApplied.isEmpty())
    }

    @Test fun twoGapsNeedTwoFreezes() {
        val active = days(0, 2, 4, 5)
        assertEquals(3, StreakCalculator.calculate(active, today, 1).current) // today+frozen+day-2
        assertEquals(6, StreakCalculator.calculate(active, today, 2).current)
    }

    @Test fun freezesEarned_onePerSevenMaxThree() {
        assertEquals(0, StreakCalculator.freezesEarned(6))
        assertEquals(1, StreakCalculator.freezesEarned(7))
        assertEquals(2, StreakCalculator.freezesEarned(14))
        assertEquals(3, StreakCalculator.freezesEarned(21))
        assertEquals(3, StreakCalculator.freezesEarned(365))
    }

    @Test fun emptyHistory() {
        val result = StreakCalculator.calculate(emptySet(), today, freezesAvailable = 1)
        assertEquals(0, result.current)
        assertEquals(0, result.longest)
        assertFalse(result.atRisk)
    }

    @Test fun duplicateSameDayEntriesCountOnce() {
        val zone = ZoneId.of("Asia/Kolkata")
        val instants = listOf(
            Instant.parse("2026-12-25T01:00:00Z"), // 06:30 IST
            Instant.parse("2026-12-25T15:00:00Z"), // 20:30 IST, same local day
            Instant.parse("2026-12-24T15:00:00Z"),
        )
        val active = StreakCalculator.activeDays(instants, zone)
        assertEquals(setOf(today, today.minusDays(1)), active)
        assertEquals(2, StreakCalculator.calculate(active, today, 0).current)
    }

    @Test fun timezoneTravel_sameInstantDifferentLocalDay() {
        val instant = Instant.parse("2026-12-25T02:00:00Z")
        assertEquals(LocalDate.of(2026, 12, 25),
            StreakCalculator.localDay(instant, ZoneId.of("Asia/Kolkata")))   // 07:30 IST
        assertEquals(LocalDate.of(2026, 12, 24),
            StreakCalculator.localDay(instant, ZoneId.of("America/New_York"))) // 21:00 EST prev day
    }

    @Test fun dstSpringForward_23HourDayStillOneLocalDay() {
        val zone = ZoneId.of("America/New_York")
        // 2026-03-08 spring forward: 02:00→03:00.
        val before = Instant.parse("2026-03-08T06:30:00Z") // 01:30 EST
        val after = Instant.parse("2026-03-08T07:30:00Z")  // 03:30 EDT
        assertEquals(LocalDate.of(2026, 3, 8), StreakCalculator.localDay(before, zone))
        assertEquals(LocalDate.of(2026, 3, 8), StreakCalculator.localDay(after, zone))
        val active = StreakCalculator.activeDays(
            listOf(Instant.parse("2026-03-07T15:00:00Z"), before, after), zone)
        assertEquals(2, active.size)
        assertEquals(2, StreakCalculator.calculate(active, LocalDate.of(2026, 3, 8), 0).current)
    }

    @Test fun dstFallBack_repeatedHourSameLocalDay() {
        val zone = ZoneId.of("America/New_York")
        // 2026-11-01 fall back: 01:30 happens twice.
        val first130 = Instant.parse("2026-11-01T05:30:00Z")  // 01:30 EDT
        val second130 = Instant.parse("2026-11-01T06:30:00Z") // 01:30 EST
        assertEquals(LocalDate.of(2026, 11, 1), StreakCalculator.localDay(first130, zone))
        assertEquals(LocalDate.of(2026, 11, 1), StreakCalculator.localDay(second130, zone))
        assertEquals(1, StreakCalculator.activeDays(listOf(first130, second130), zone).size)
    }

    @Test fun longestRunAcrossMonthAndYearBoundary() {
        val active = setOf(
            LocalDate.of(2025, 12, 30), LocalDate.of(2025, 12, 31),
            LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 2),
            LocalDate.of(2026, 2, 28), LocalDate.of(2026, 3, 1),
        )
        assertEquals(4, StreakCalculator.longestRun(active))
    }
}

package com.dayarc.qa

import com.dayarc.qa.reference.DateSeededRotation
import com.dayarc.qa.reference.RotationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class RotationTest {

    private val themes = listOf("gratitude", "courage", "patience", "perspective", "relationships", "purpose")
    private val pool365 = (1..365).map { RotationItem("prompt-%03d".format(it), themes[it % themes.size]) }
    private val pool60 = (1..60).map { RotationItem("p%02d".format(it), themes[it % themes.size]) }

    private fun item(date: LocalDate, pool: List<RotationItem> = pool365,
                     kind: String = "prompt", lang: String = "en", version: Int = 1) =
        DateSeededRotation.itemFor(date, pool, kind, lang, version)

    @Test fun deterministic_sameInputsSameItem() {
        val date = LocalDate.of(2026, 12, 25)
        assertEquals(item(date), item(date))
        // Pool order in the content pack must not matter (sorted by id).
        assertEquals(item(date), item(date, pool365.shuffled(java.util.Random(42))))
    }

    @Test fun noRepeatWithinCycle() {
        // One full 365-day cycle aligned to a cycle boundary.
        val cycleStartEpoch = Math.floorDiv(LocalDate.of(2027, 1, 1).toEpochDay(), 365L) * 365L
        val seen = (0L until 365L).map { item(LocalDate.ofEpochDay(cycleStartEpoch + it)).id }
        assertEquals(365, seen.toSet().size)
    }

    @Test fun noRepeatAcrossCycleBoundary() {
        var previous: String? = null
        var date = LocalDate.of(2026, 1, 1)
        val end = LocalDate.of(2035, 12, 31)
        while (!date.isAfter(end)) {
            val id = item(date, pool60).id
            assertNotEquals("boundary/consecutive repeat on $date", previous, id)
            previous = id
            date = date.plusDays(1)
        }
    }

    @Test fun worksAcrossYearsAndLeapDay() {
        // No crash, stable ids in pool, 2026→2035 incl. 2028-02-29.
        listOf(
            LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 25),
            LocalDate.of(2028, 2, 29), LocalDate.of(2035, 6, 15),
        ).forEach { date -> assertTrue(item(date).id in pool365.map { it.id }.toSet()) }
    }

    @Test fun kindAndLanguageGiveIndependentPairings() {
        val date = LocalDate.of(2026, 12, 25)
        val promptEn = item(date, kind = "prompt", lang = "en")
        val quoteEn = item(date, kind = "quote", lang = "en")
        val promptHi = item(date, kind = "prompt", lang = "hi")
        // Independent seeds: pairings differ on at least one of a sample of dates.
        val differ = (0L until 30L).any { offset ->
            val d = date.plusDays(offset)
            item(d, kind = "prompt") != item(d, kind = "quote") ||
                item(d, lang = "en") != item(d, lang = "hi")
        }
        assertTrue(differ)
        assertTrue(promptEn.id.isNotEmpty() && quoteEn.id.isNotEmpty() && promptHi.id.isNotEmpty())
    }

    @Test fun themeDoesNotRepeatConsecutivelyWhenPoolPermits() {
        var previousTheme: String? = null
        var repeats = 0
        var date = LocalDate.of(2027, 3, 1)
        repeat(365) {
            val theme = item(date).theme
            if (theme == previousTheme) repeats++
            previousTheme = theme
            date = date.plusDays(1)
        }
        // Repair is best-effort at cycle boundary; allow at most 1.
        assertTrue("theme repeats=$repeats", repeats <= 1)
    }

    @Test fun singleItemPoolAlwaysReturnsIt() {
        val only = listOf(RotationItem("only"))
        assertEquals("only", item(LocalDate.of(2030, 5, 5), only).id)
    }

    @Test(expected = IllegalArgumentException::class)
    fun emptyPoolRejected() {
        item(LocalDate.of(2026, 1, 1), emptyList())
    }

    @Test fun goldenVectors_stableAcrossRuns() {
        // GOLDEN VECTORS: fill/verify once production implementation exists;
        // these must then never change for contentVersion=1 (PRD §12.1).
        // Until then this asserts self-consistency of the reference impl.
        val dates = listOf(
            LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 25),
            LocalDate.of(2028, 2, 29), LocalDate.of(2035, 6, 15),
        )
        val first = dates.map { item(it).id }
        // Locked from reference impl run 2026-12-25 (41 tests OK).
        assertEquals(
            listOf("prompt-088", "prompt-251", "prompt-282", "prompt-051"), first)
    }
}

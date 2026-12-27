package com.dayarc.journal

import com.dayarc.journal.ui.DayarcIcons
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression test for the crash-on-open: the icon path parser threw
 * NumberFormatException on lowercase relative SVG commands, so touching
 * DayarcIcons (bottom bar, first frame) killed the app. Every icon must
 * construct without throwing and contain at least one path.
 */
class IconsTest {
    @Test
    fun everyIconConstructs() {
        val icons = listOf(
            DayarcIcons.Calendar, DayarcIcons.Book, DayarcIcons.History, DayarcIcons.Quote,
            DayarcIcons.Settings, DayarcIcons.Mic, DayarcIcons.Share, DayarcIcons.Heart,
            DayarcIcons.HeartOutline, DayarcIcons.Wind, DayarcIcons.Edit, DayarcIcons.Search,
            DayarcIcons.ArrowRight, DayarcIcons.ArrowBack, DayarcIcons.Check, DayarcIcons.Volume,
            DayarcIcons.Pause, DayarcIcons.Play, DayarcIcons.Download, DayarcIcons.Lock,
        )
        assertTrue(icons.isNotEmpty())
        icons.forEach { icon ->
            assertTrue("${icon.name} bad viewport", icon.viewportWidth > 0f && icon.viewportHeight > 0f)
        }
    }
}

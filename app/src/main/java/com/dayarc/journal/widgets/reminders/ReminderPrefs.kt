package com.dayarc.journal.widgets.reminders

import android.content.Context
import java.time.LocalDate
import java.time.LocalTime

enum class ReminderSlot(val key: String, val defaultTime: LocalTime) {
    MORNING("morning", LocalTime.of(7, 0)),
    EVENING("evening", LocalTime.of(20, 30)),
}

/** Reminder settings + completion marks, stored apart from widget state. */
object ReminderPrefs {
    private const val PREFS = "dayarc_reminders"

    private fun prefs(c: Context) = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(c: Context, slot: ReminderSlot): Boolean =
        prefs(c).getBoolean("${slot.key}_enabled", true)

    fun setEnabled(c: Context, slot: ReminderSlot, enabled: Boolean) =
        prefs(c).edit().putBoolean("${slot.key}_enabled", enabled).apply()

    fun time(c: Context, slot: ReminderSlot): LocalTime {
        val mins = prefs(c).getInt("${slot.key}_minutes", -1)
        return if (mins < 0) slot.defaultTime else LocalTime.of(mins / 60, mins % 60)
    }

    fun setTime(c: Context, slot: ReminderSlot, time: LocalTime) =
        prefs(c).edit().putInt("${slot.key}_minutes", time.hour * 60 + time.minute).apply()

    /** App calls this when a ritual completes so its reminder stays silent. */
    fun markCompleted(c: Context, slot: ReminderSlot, date: LocalDate = LocalDate.now()) =
        prefs(c).edit().putString("${slot.key}_completed_date", date.toString()).apply()

    fun isCompletedToday(c: Context, slot: ReminderSlot, date: LocalDate = LocalDate.now()): Boolean =
        prefs(c).getString("${slot.key}_completed_date", null) == date.toString()
}

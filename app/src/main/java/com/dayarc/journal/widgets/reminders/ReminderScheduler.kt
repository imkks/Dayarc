package com.dayarc.journal.widgets.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Reminder scheduling: AlarmManager primary + WorkManager safety net.
 *
 * Why not WorkManager alone: periodic work has a 15-minute floor, is
 * inexact by design, and aggressive OEM battery managers (Xiaomi/Oppo/Vivo
 * class) routinely defer or kill it — a 07:00 ritual reminder arriving at
 * 09:40 breaks the habit loop silently.
 * Why AlarmManager: `setExactAndAllowWhileIdle` is delivered by the system
 * even in Doze; single-shot chain (each firing re-arms tomorrow) is DST- and
 * timezone-safe because the next trigger is recomputed in local time.
 * WorkManager is kept as a 12-hourly safety net that re-arms alarms and
 * refreshes widgets at midnight — if an OEM kills anything, it self-heals
 * within half a day, and on next app open [ReminderScheduler.scheduleAll]
 * is called again.
 *
 * Exact-alarm permission (API 31+): if not granted we degrade to
 * `setAndAllowWhileIdle` (inexact, typically within ~10 min) and the app
 * shows the guidance flow in INTEGRATION.md — never a hard failure.
 */
object ReminderScheduler {

    fun scheduleAll(context: Context) {
        ReminderSlot.entries.forEach { slot -> schedule(context, slot) }
    }

    fun schedule(context: Context, slot: ReminderSlot) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context, slot)
        if (!ReminderPrefs.isEnabled(context, slot)) {
            alarm.cancel(pi); return
        }
        val triggerMs = nextTriggerMillis(context, slot)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarm.canScheduleExactAlarms()
        if (canExact) {
            alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        } else {
            alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi)
        }
    }

    fun cancelAll(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        ReminderSlot.entries.forEach { alarm.cancel(pendingIntent(context, it)) }
    }

    /** Next local occurrence of the slot time; today if still ahead, else tomorrow. */
    internal fun nextTriggerMillis(
        context: Context,
        slot: ReminderSlot,
        now: LocalDateTime = LocalDateTime.now(),
    ): Long {
        val time = ReminderPrefs.time(context, slot)
        var candidate = LocalDateTime.of(now.toLocalDate(), time)
        // If today's ritual is already done, skip straight to tomorrow.
        if (!candidate.isAfter(now) || ReminderPrefs.isCompletedToday(context, slot, now.toLocalDate())) {
            candidate = candidate.plusDays(1)
        }
        return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    internal fun pendingIntent(context: Context, slot: ReminderSlot): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java)
            .setAction("com.dayarc.journal.REMINDER_${slot.key.uppercase()}")
            .putExtra(ReminderReceiver.EXTRA_SLOT, slot.key)
        return PendingIntent.getBroadcast(
            context, 200 + slot.ordinal, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

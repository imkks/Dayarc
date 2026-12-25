package com.dayarc.journal.widgets.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.dayarc.journal.widgets.DayarcWidgets

/**
 * Fires a reminder notification (unless that ritual is already done),
 * re-arms tomorrow's alarm, and refreshes widgets (midnight rollover).
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val slot = ReminderSlot.entries
            .firstOrNull { it.key == intent.getStringExtra(EXTRA_SLOT) } ?: return
        if (ReminderPrefs.isEnabled(context, slot) &&
            !ReminderPrefs.isCompletedToday(context, slot)
        ) {
            ReminderNotifications.show(context, slot)
        }
        ReminderScheduler.schedule(context, slot) // chain tomorrow
        DayarcWidgets.refreshAll(context)
    }

    companion object { const val EXTRA_SLOT = "slot" }
}

/**
 * Re-arms everything after reboot, app update, timezone or clock change —
 * the moments OEMs and Android itself drop alarms. Manifest-registered
 * (see INTEGRATION.md); BOOT_COMPLETED requires RECEIVE_BOOT_COMPLETED.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            -> {
                ReminderScheduler.scheduleAll(context)
                DayarcWidgets.refreshAll(context)
            }
        }
    }
}

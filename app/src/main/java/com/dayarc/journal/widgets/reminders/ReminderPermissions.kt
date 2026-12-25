package com.dayarc.journal.widgets.reminders

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Permission helpers for the app's onboarding/settings flow.
 * Product rules (PRD): ask POST_NOTIFICATIONS only AFTER first check-in
 * completion, with a reason; "No thanks" has equal weight; exact-alarm
 * guidance is shown only if reminders are on and permission is missing.
 */
object ReminderPermissions {

    fun notificationsGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /** Runtime permission to request via ActivityResultLauncher (API 33+), else null. */
    fun notificationPermissionToRequest(): String? =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.POST_NOTIFICATIONS else null

    fun exactAlarmsGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            (context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true)

    /** Settings intent for "Alarms & reminders" (API 31+); null if not needed. */
    fun exactAlarmSettingsIntent(context: Context): Intent? {
        if (exactAlarmsGranted(context)) return null
        return Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.parse("package:${context.packageName}"),
        )
    }
}

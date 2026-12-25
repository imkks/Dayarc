package com.dayarc.journal.widgets.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dayarc.journal.R
import com.dayarc.journal.widgets.DeepLinks
import java.time.LocalDate

/**
 * Gentle, lock-screen-safe notifications: no journal content, no streak
 * guilt, one tap to the exact check-in. Copy rotates by date.
 */
object ReminderNotifications {
    private const val CHANNEL_MORNING = "dayarc_morning"
    private const val CHANNEL_EVENING = "dayarc_evening"

    private val morningCopy = listOf(
        "Good morning" to "Two steady minutes before the day begins?",
        "The arc is rising" to "Set today's intention, briefly.",
        "Morning check-in" to "What is within your control today?",
    )
    private val eveningCopy = listOf(
        "Good evening" to "Close the day with a clear head.",
        "The arc is setting" to "One line about today is enough.",
        "Evening check-in" to "What did today teach you?",
    )

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_MORNING, "Morning ritual", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "A gentle nudge for your morning check-in"; enableVibration(false) },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_EVENING, "Evening ritual", NotificationManager.IMPORTANCE_DEFAULT)
                .apply { description = "A gentle nudge for your evening check-in"; enableVibration(false) },
        )
    }

    fun show(context: Context, slot: ReminderSlot) {
        ensureChannels(context)
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) return // permission flow lives in the app; never crash a receiver

        val copy = if (slot == ReminderSlot.MORNING) morningCopy else eveningCopy
        val (title, body) = copy[Math.floorMod(LocalDate.now().toEpochDay(), copy.size.toLong()).toInt()]
        val channel = if (slot == ReminderSlot.MORNING) CHANNEL_MORNING else CHANNEL_EVENING
        val target = if (slot == ReminderSlot.MORNING) DeepLinks.CHECKIN_MORNING else DeepLinks.CHECKIN_EVENING

        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_dayarc)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(DeepLinks.pendingIntent(context, target, 300 + slot.ordinal))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC) // safe: no journal content
            .build()
        NotificationManagerCompat.from(context).notify(400 + slot.ordinal, notification)
    }
}

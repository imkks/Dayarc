package com.dayarc.journal.widgets

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Widget / notification tap targets. The app must handle these URIs in its
 * single Activity (intent-filter in INTEGRATION.md) and route to the exact
 * ritual step. Scheme is `dayarc://` (PRD draft said `still://` — superseded
 * by the Dayarc name decision).
 */
object DeepLinks {
    const val TODAY = "dayarc://today"
    const val CHECKIN_MORNING = "dayarc://checkin/morning"
    const val CHECKIN_EVENING = "dayarc://checkin/evening"
    const val PROMPT_TODAY = "dayarc://prompt/today"
    const val QUOTE_TODAY = "dayarc://quote/today"
    const val BREATHE_SOS = "dayarc://breathe/sos"
    const val HISTORY = "dayarc://history"

    fun pendingIntent(context: Context, uri: String, requestCode: Int): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uri)).apply {
            setPackage(context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context, requestCode, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

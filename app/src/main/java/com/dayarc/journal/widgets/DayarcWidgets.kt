package com.dayarc.journal.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import com.dayarc.journal.R
import java.time.LocalTime

/**
 * Four home-screen widgets matching design 14-widgets:
 *  - [QuoteWidgetProvider]   sage poster, daily quote (4x2)
 *  - [CheckInWidgetProvider] paper, Day Arc + Begin (4x2)
 *  - [PromptWidgetProvider]  paper, daily prompt + mic (2x2)
 *  - [StreakWidgetProvider]  dark, big numeral (2x2)
 *
 * RemoteViews (not Glance) — see INTEGRATION.md for the rationale. All
 * rendering is a pure function of [WidgetState]; call [DayarcWidgets.refreshAll]
 * after check-in completion and at midnight.
 */
object DayarcWidgets {
    fun refreshAll(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        listOf(
            QuoteWidgetProvider::class.java, CheckInWidgetProvider::class.java,
            PromptWidgetProvider::class.java, StreakWidgetProvider::class.java,
        ).forEach { cls ->
            runCatching {
                val ids = mgr.getAppWidgetIds(ComponentName(context, cls))
                if (ids.isNotEmpty()) {
                    val provider = cls.getDeclaredConstructor().newInstance() as AppWidgetProvider
                    provider.onUpdate(context, mgr, ids)
                }
            } // a widget failure must never crash the app
        }
    }
}

abstract class BaseWidgetProvider : AppWidgetProvider() {
    protected abstract fun buildViews(context: Context, state: WidgetState): RemoteViews
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val state = WidgetStateStore.read(context)
        ids.forEach { id -> manager.updateAppWidget(id, buildViews(context, state)) }
    }
}

class QuoteWidgetProvider : BaseWidgetProvider() {
    override fun buildViews(context: Context, state: WidgetState): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_quote).apply {
            setTextViewText(R.id.widget_quote_text, "“${state.quoteText}”")
            setTextViewText(R.id.widget_quote_author, "— ${state.quoteAuthor}")
            setOnClickPendingIntent(
                R.id.widget_quote_root,
                DeepLinks.pendingIntent(context, DeepLinks.QUOTE_TODAY, 101),
            )
        }
}

class CheckInWidgetProvider : BaseWidgetProvider() {
    override fun buildViews(context: Context, state: WidgetState): RemoteViews {
        val hour = LocalTime.now().hour
        val evening = hour >= 17
        val done = if (evening) state.eveningDone else state.morningDone
        val title = when {
            state.morningDone && state.eveningDone -> "Day complete"
            evening -> "Evening check-in"
            else -> "Morning check-in"
        }
        return RemoteViews(context.packageName, R.layout.widget_checkin).apply {
            setTextViewText(R.id.widget_checkin_title, title)
            setTextViewText(
                R.id.widget_checkin_subtitle,
                if (state.streakDays > 0) "${state.streakDays}-day streak" else "Begin your ritual",
            )
            setTextViewText(R.id.widget_checkin_begin, if (done) "Review" else "Begin")
            setImageViewBitmap(
                R.id.widget_checkin_arc,
                DayArcBitmap.render(state.ritualProgress),
            )
            val target = if (evening) DeepLinks.CHECKIN_EVENING else DeepLinks.CHECKIN_MORNING
            setOnClickPendingIntent(
                R.id.widget_checkin_root,
                DeepLinks.pendingIntent(context, target, 102),
            )
        }
    }
}

class PromptWidgetProvider : BaseWidgetProvider() {
    override fun buildViews(context: Context, state: WidgetState): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_prompt).apply {
            setTextViewText(R.id.widget_prompt_text, state.promptText)
            setOnClickPendingIntent(
                R.id.widget_prompt_root,
                DeepLinks.pendingIntent(context, DeepLinks.PROMPT_TODAY, 103),
            )
        }
}

class StreakWidgetProvider : BaseWidgetProvider() {
    override fun buildViews(context: Context, state: WidgetState): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_streak).apply {
            setTextViewText(R.id.widget_streak_number, state.streakDays.toString())
            setTextViewText(
                R.id.widget_streak_label,
                if (state.streakDays == 1) "day steady" else "days steady",
            )
            setOnClickPendingIntent(
                R.id.widget_streak_root,
                DeepLinks.pendingIntent(context, DeepLinks.TODAY, 104),
            )
        }
}

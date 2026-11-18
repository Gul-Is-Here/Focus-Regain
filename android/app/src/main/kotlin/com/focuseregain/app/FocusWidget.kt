package com.focuseregain.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.widget.RemoteViews
import java.text.DateFormat
import java.util.Date

/**
 * Home-screen widget: today's screen time against the daily target, and a button that starts
 * focus like the Quick Settings tile does.
 */
class FocusWidget : AppWidgetProvider() {
    companion object {
        private const val ACTION_FOCUS = "com.focuseregain.app.WIDGET_FOCUS"

        /** Redraws every placed widget, e.g. after a session starts or ends. */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FocusWidget::class.java))
            if (ids.isNotEmpty()) draw(context, manager, ids)
        }

        /** Asks the launcher to place the widget; false where it can't (Android 7, some launchers). */
        fun requestPin(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            return manager.requestPinAppWidget(ComponentName(context, FocusWidget::class.java), null, null)
        }

        private fun draw(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val views = RemoteViews(context.packageName, R.layout.focus_widget)
            val fmt = BlockerService::formatMinutes
            if (Permissions.hasUsageAccess(context)) {
                val now = System.currentTimeMillis()
                // shortcut: reads today's events on each redraw (every 30 min, on session changes and
                // when the app closes); fine for a day's events, move to a worker if it shows in traces.
                val used = (UsageTotals.forRange(context, startOfDay(now), now).values.sum() / 60_000L).toInt()
                val target = WeeklyRecap.targetMinutes(context)
                views.setTextViewText(R.id.widget_total, fmt(used))
                views.setTextViewText(
                    R.id.widget_goal,
                    if (used <= target) "${fmt(target - used)} left of ${fmt(target)}" else "Over your ${fmt(target)} target",
                )
            } else {
                views.setTextViewText(R.id.widget_total, "–")
                views.setTextViewText(R.id.widget_goal, "Open Regain Focus to set up")
            }
            val session = FocusStore.active(context)
            views.setTextViewText(
                R.id.widget_focus,
                if (session == null) "Start focus"
                else "Focusing until " + DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(session.endsAt)),
            )
            val openApp = PendingIntent.getActivity(
                context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
            val focus = PendingIntent.getBroadcast(
                context, 0,
                Intent(context, FocusWidget::class.java).setAction(ACTION_FOCUS),
                PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            views.setOnClickPendingIntent(R.id.widget_focus, focus)
            manager.updateAppWidget(ids, views)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = draw(context, manager, ids)

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FOCUS) return super.onReceive(context, intent)
        // Before the first session, or during one: open the app to pick apps or see time left.
        if (!FocusStore.startLikeLast(context)) {
            context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}

package com.focuseregain.app

import android.app.Notification
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.Calendar

/**
 * Holds back notifications while a focus session runs (from every app) and from apps that are
 * blocked right now. They are snoozed until the block ends, so nothing is lost; always-blocked
 * apps' notifications are dismissed. Only the package name is used, never the content.
 * Needs "Notification access".
 */
class NotificationBlocker : NotificationListenerService() {
    companion object {
        /** Re-checked this often during focus, so stopping a session early brings notifications back soon. */
        private const val FOCUS_RECHECK_MS = 5 * 60_000L

        // Main thread only: set and read from the service callbacks and the UI/blocker handlers.
        private var connected: NotificationBlocker? = null

        /** Holds back what is already showing, after rules change or a block or session starts. */
        fun sweep() {
            connected?.let { it.hold(it.activeNotifications?.toList().orEmpty()) }
        }
    }

    override fun onListenerConnected() {
        connected = this
        // Access may have been turned on in the middle of a session.
        if (FocusStore.active(this) != null) FocusQuiet.on(this)
        sweep()
    }

    override fun onListenerDisconnected() {
        if (connected === this) connected = null
    }

    override fun onDestroy() {
        if (connected === this) connected = null
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = hold(listOf(sbn))

    private fun hold(notifications: List<StatusBarNotification>) {
        val now = System.currentTimeMillis()
        val protectedApps = ProtectedApps.get(this)
        val focus = FocusStore.active(this, now)
        val reasons = HashMap<String, BlockReason?>()
        for (sbn in notifications) {
            // Ongoing ones (music, navigation, calls) and alarms stay, like the phone app and Settings.
            if (sbn.isOngoing || sbn.packageName in protectedApps ||
                sbn.notification.category == Notification.CATEGORY_ALARM
            ) continue
            val pkg = sbn.packageName
            if (pkg !in reasons) reasons[pkg] = blockReason(pkg, focus, now)
            val reason = reasons[pkg] ?: continue
            val end = BlockDecider.endsAt(reason, now)
            when {
                end == null -> cancelNotification(sbn.key)
                // Snoozing needs Android 8; before that, focus still has Do Not Disturb.
                Build.VERSION.SDK_INT < Build.VERSION_CODES.O -> continue
                reason is BlockReason.Focus -> snoozeNotification(sbn.key, minOf(end - now, FOCUS_RECHECK_MS))
                else -> snoozeNotification(sbn.key, end - now)
            }
        }
    }

    private fun blockReason(pkg: String, focus: FocusSession?, now: Long): BlockReason? {
        // A focus session quiets every app, not only the ones it covers.
        if (focus != null) return BlockReason.Focus(focus.endsAt)
        val rules = BlockingStore.rules(this)
        val (isoDay, minute) = BlockDecider.clock(Calendar.getInstance().apply { timeInMillis = now })
        val today by lazy { usageToday(now) }
        val reason = BlockDecider.reason(
            pkg, rules, null, isoDay, minute,
            categoryOf = { AppCategories.of(this, it) },
            categoryMinutes = { category ->
                minutes(today.filterKeys { AppCategories.of(this, it) == category }.values.sum())
            },
        ) { minutes(today[pkg]) } ?: return null
        // "Open anyway" from the mindful pause lets its notifications through too.
        if (rules.pauseStyle && BlockingStore.allowedUntil(this, pkg) > now) return null
        return reason
    }

    // shortcut: reads today's events on the main thread, only for apps with a limit (their own or
    // their category's); move it to a worker if a notification-heavy app makes the phone stutter.
    private fun usageToday(now: Long): Map<String, Long> {
        val dayStart = startOfDay(now)
        val events = UsageEventsReader.read(this, dayStart, now, UsageCalculator.EVENT_TYPES)
        return UsageCalculator.foregroundTimes(events, dayStart, now)
    }

    private fun minutes(ms: Long?): Int = ((ms ?: 0L) / 60_000L).toInt()
}

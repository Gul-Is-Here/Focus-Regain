package com.focuseregain.app

import android.app.NotificationManager
import android.content.Context

/**
 * Do Not Disturb for the length of a focus session, so held-back notifications make no sound
 * either. Possible once Notification access is on (it includes Do Not Disturb access).
 */
object FocusQuiet {
    private const val FILE = "focus_quiet"
    private const val KEY_ON = "on"

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun on(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        // Leave Do Not Disturb the user turned on alone, so we never switch it off for them later.
        if (!manager.isNotificationPolicyAccessGranted ||
            manager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
        ) return
        // Priority, not total silence: alarms and the user's own exceptions (e.g. starred callers) still ring.
        manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_PRIORITY)
        prefs(context).edit().putBoolean(KEY_ON, true).apply()
    }

    fun off(context: Context) {
        if (!prefs(context).getBoolean(KEY_ON, false)) return
        prefs(context).edit().remove(KEY_ON).apply()
        val manager = context.getSystemService(NotificationManager::class.java)
        if (manager.isNotificationPolicyAccessGranted) {
            manager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
        }
    }
}

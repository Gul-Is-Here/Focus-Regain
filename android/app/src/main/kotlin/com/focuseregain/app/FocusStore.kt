package com.focuseregain.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

data class FocusSession(
    val startedAt: Long,
    val endsAt: Long,
    val packages: Set<String>,
    val strict: Boolean,
    /** Set once the session is over (equal to [endsAt] if it ran to the end). */
    val endedAt: Long? = null,
    /** Pomodoro: this is round [round] of [rounds], with [breakMinutes] off between rounds. */
    val round: Int = 1,
    val rounds: Int = 1,
    val breakMinutes: Int = 0,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("startedAt", startedAt)
        .put("endsAt", endsAt)
        .put("packages", JSONArray(packages.toList()))
        .put("strict", strict)
        .put("endedAt", endedAt ?: JSONObject.NULL)
        .put("round", round)
        .put("rounds", rounds)
        .put("breakMinutes", breakMinutes)

    companion object {
        fun fromJson(o: JSONObject): FocusSession {
            val pkgs = o.getJSONArray("packages")
            return FocusSession(
                startedAt = o.getLong("startedAt"),
                endsAt = o.getLong("endsAt"),
                packages = (0 until pkgs.length()).map { pkgs.getString(it) }.toSet(),
                strict = o.optBoolean("strict"),
                endedAt = if (o.isNull("endedAt")) null else o.getLong("endedAt"),
                round = o.optInt("round", 1),
                rounds = o.optInt("rounds", 1),
                breakMinutes = o.optInt("breakMinutes", 0),
            )
        }
    }
}

/** The running focus session and past ones. Native, so a session outlives the Flutter UI. */
object FocusStore {
    private const val FILE = "focus"
    private const val KEY_ACTIVE = "active"
    private const val KEY_HISTORY = "history"
    private const val KEY_LAST = "last"
    /** Pomodoro break: the next round, timed to start when the break ends. */
    private const val KEY_NEXT = "next_round"
    private const val MAX_HISTORY = 200
    private const val DONE_CHANNEL = "focus_done"
    private const val DONE_NOTIFICATION_ID = 2

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** The running session, or null. A session past its end is recorded and cleared here. */
    fun active(context: Context, now: Long = System.currentTimeMillis()): FocusSession? {
        val raw = prefs(context).getString(KEY_ACTIVE, null) ?: return startDueRound(context, now)
        val session = try {
            FocusSession.fromJson(JSONObject(raw))
        } catch (e: JSONException) {
            prefs(context).edit().remove(KEY_ACTIVE).apply()
            return null
        }
        if (now < session.endsAt) return session
        finish(context, session, session.endsAt)
        // A short break may already be over, e.g. after the phone was off.
        return startDueRound(context, now)
    }

    /** During a Pomodoro break: the next round (its start is the end of the break), or null. */
    fun nextRound(context: Context): FocusSession? = try {
        prefs(context).getString(KEY_NEXT, null)?.let { FocusSession.fromJson(JSONObject(it)) }
    } catch (e: JSONException) {
        null
    }

    /**
     * Starts the next Pomodoro round once its break is over. Called from [active], which the
     * blocking service polls through the break, so the round starts on time with the app closed.
     */
    private fun startDueRound(context: Context, now: Long): FocusSession? {
        val next = nextRound(context) ?: return null
        if (now < next.startedAt) return null
        val session = next.copy(startedAt = now, endsAt = now + (next.endsAt - next.startedAt))
        prefs(context).edit()
            .putString(KEY_ACTIVE, session.toJson().toString())
            .remove(KEY_NEXT)
            .apply()
        FocusQuiet.on(context)
        NotificationBlocker.sweep()
        FocusTileService.refresh(context)
        FocusWidget.refresh(context)
        return session
    }

    /** Starts a session, or returns the one already running. */
    fun start(
        context: Context,
        minutes: Int,
        packages: Set<String>,
        strict: Boolean,
        rounds: Int = 1,
        breakMinutes: Int = 0,
    ): FocusSession {
        active(context)?.let { return it }
        val now = System.currentTimeMillis()
        val session = FocusSession(
            now, now + minutes * 60_000L, packages, strict,
            rounds = rounds.coerceAtLeast(1), breakMinutes = breakMinutes,
        )
        prefs(context).edit()
            .putString(KEY_ACTIVE, session.toJson().toString())
            .remove(KEY_NEXT)
            .putString(KEY_LAST, JSONObject().put("minutes", minutes).put("packages", JSONArray(packages.toList())).toString())
            .apply()
        FocusQuiet.on(context)
        FocusTileService.refresh(context)
        FocusWidget.refresh(context)
        return session
    }

    /**
     * From the tile or widget: starts a session like the last one, never strict so a stray
     * tap can't lock the phone. False if one is running or none was started yet.
     */
    fun startLikeLast(context: Context): Boolean {
        if (active(context) != null) return false
        val (minutes, packages) = last(context) ?: return false
        start(context, minutes, packages, strict = false)
        BlockerService.sync(context)
        return true
    }

    /** Minutes and apps of the last session started, for the tile and widget. */
    fun last(context: Context): Pair<Int, Set<String>>? = try {
        prefs(context).getString(KEY_LAST, null)?.let { JSONObject(it) }?.let { o ->
            val pkgs = o.getJSONArray("packages")
            o.getInt("minutes") to (0 until pkgs.length()).map { pkgs.getString(it) }.toSet()
        }
    } catch (e: JSONException) {
        null
    }

    /** Ends the running session early. False if strict mode forbids it. */
    fun stop(context: Context): Boolean {
        val session = active(context)
        if (session == null) {
            // On a Pomodoro break: ends the remaining rounds.
            val next = nextRound(context) ?: return true
            if (next.strict) return false
            prefs(context).edit().remove(KEY_NEXT).apply()
            FocusTileService.refresh(context)
            FocusWidget.refresh(context)
            return true
        }
        if (session.strict) return false
        finish(context, session, System.currentTimeMillis())
        return true
    }

    fun historyJson(context: Context): String = prefs(context).getString(KEY_HISTORY, null) ?: "[]"

    private fun finish(context: Context, session: FocusSession, endedAt: Long) {
        val history = try {
            JSONArray(historyJson(context))
        } catch (e: JSONException) {
            JSONArray()
        }
        history.put(session.copy(endedAt = endedAt).toJson())
        while (history.length() > MAX_HISTORY) history.remove(0)
        val completed = endedAt >= session.endsAt
        val edit = prefs(context).edit()
            .remove(KEY_ACTIVE)
            .putString(KEY_HISTORY, history.toString())
        if (completed && session.round < session.rounds) {
            val nextStart = session.endsAt + session.breakMinutes * 60_000L
            val next = session.copy(
                startedAt = nextStart,
                endsAt = nextStart + (session.endsAt - session.startedAt),
                round = session.round + 1,
            )
            edit.putString(KEY_NEXT, next.toJson().toString())
        }
        edit.apply()
        FocusQuiet.off(context)
        FocusTileService.refresh(context)
        FocusWidget.refresh(context)
        if (completed) notifyDone(context, session)
    }

    private fun notifyDone(context: Context, session: FocusSession) {
        val manager = context.getSystemService(NotificationManager::class.java)
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(DONE_CHANNEL, "Focus session done", NotificationManager.IMPORTANCE_DEFAULT)
            )
            Notification.Builder(context, DONE_CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val minutes = ((session.endsAt - session.startedAt) / 60_000L).toInt()
        val fmt = BlockerService::formatMinutes
        val (title, text) = when {
            session.round < session.rounds -> "Round ${session.round} of ${session.rounds} done" to
                "Take a ${fmt(session.breakMinutes)} break. The next round starts by itself."
            session.rounds > 1 -> "Pomodoro done" to
                "You focused for ${session.rounds} rounds of ${fmt(minutes)}."
            else -> "Focus session done" to "You stayed focused for ${fmt(minutes)}."
        }
        val openApp = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        manager.notify(
            DONE_NOTIFICATION_ID,
            builder
                .setSmallIcon(R.drawable.ic_stat_focus)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build(),
        )
    }
}

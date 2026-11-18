package com.focuseregain.app

import java.util.Calendar

sealed class BlockReason {
    data class Focus(val endsAt: Long) : BlockReason()
    data object Always : BlockReason()
    data class Scheduled(val name: String, val endMinute: Int) : BlockReason()
    data class LimitReached(val limitMinutes: Int) : BlockReason()
    data class CategoryLimitReached(val category: Int, val limitMinutes: Int) : BlockReason()
}

object BlockDecider {
    /** Most recent app-opened event newer than [handledUpTo]: its package (or null) and the new [handledUpTo]. */
    fun latestOpened(events: List<UsageEventRecord>, handledUpTo: Long): Pair<String?, Long> {
        val latest = events
            .filter { it.type == UsageCalculator.RESUMED && it.timestamp > handledUpTo }
            .maxByOrNull { it.timestamp }
            ?: return null to handledUpTo
        return latest.packageName to latest.timestamp
    }

    /**
     * Why [pkg] should be covered right now, or null. [usedMinutes] is only called for apps with a
     * limit; [categoryOf] and [categoryMinutes] (today's total for a category) only when a category
     * has a limit.
     */
    fun reason(
        pkg: String,
        rules: BlockingRules,
        focus: FocusSession?,
        isoDay: Int,
        minute: Int,
        categoryOf: (String) -> Int = { -1 },
        categoryMinutes: (Int) -> Int = { 0 },
        usedMinutes: () -> Int,
    ): BlockReason? {
        if (focus != null && pkg in focus.packages) return BlockReason.Focus(focus.endsAt)
        if (pkg in rules.alwaysBlocked) return BlockReason.Always
        rules.schedules.firstOrNull { pkg in it.packages && isActive(it, isoDay, minute) }
            ?.let { return BlockReason.Scheduled(it.name, it.endMinute) }
        rules.dailyLimits[pkg]?.let { limit ->
            if (usedMinutes() >= limit) return BlockReason.LimitReached(limit)
        }
        if (rules.categoryLimits.isEmpty()) return null
        val category = categoryOf(pkg)
        val limit = rules.categoryLimits[category] ?: return null
        return if (categoryMinutes(category) >= limit) BlockReason.CategoryLimitReached(category, limit) else null
    }

    /** ISO weekday (Monday = 1) and minute of the day of [cal]. */
    fun clock(cal: Calendar): Pair<Int, Int> =
        (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1 to // Calendar: Sunday = 1
            cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)

    /** When [reason] stops applying after [now], or null if it never does (always blocked). */
    fun endsAt(reason: BlockReason, now: Long): Long? = when (reason) {
        is BlockReason.Focus -> reason.endsAt
        BlockReason.Always -> null
        is BlockReason.Scheduled -> Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, reason.endMinute / 60)
            set(Calendar.MINUTE, reason.endMinute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= now) add(Calendar.DAY_OF_YEAR, 1) // overnight: ends tomorrow
        }.timeInMillis
        is BlockReason.LimitReached, is BlockReason.CategoryLimitReached -> Calendar.getInstance().apply {
            timeInMillis = startOfDay(now)
            add(Calendar.DAY_OF_YEAR, 1)
        }.timeInMillis
    }

    fun isActive(s: BlockSchedule, isoDay: Int, minute: Int): Boolean {
        if (s.startMinute == s.endMinute) return false
        if (s.startMinute < s.endMinute) {
            return isoDay in s.days && minute >= s.startMinute && minute < s.endMinute
        }
        // Overnight, e.g. 22:00-07:00: the early-morning part belongs to the previous day's schedule.
        val previousDay = if (isoDay == 1) 7 else isoDay - 1
        return (isoDay in s.days && minute >= s.startMinute) || (previousDay in s.days && minute < s.endMinute)
    }
}

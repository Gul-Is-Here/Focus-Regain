package com.focuseregain.app

import com.focuseregain.app.UsageCalculator.RESUMED
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BlockDeciderTest {
    private fun opened(pkg: String, t: Long) = UsageEventRecord(pkg, "Main", RESUMED, t)
    private val mon = 1
    private val tue = 2
    private val sun = 7

    @Test
    fun latestOpenedIsTheNewestUnhandledEvent() {
        assertEquals("video" to 200L, BlockDecider.latestOpened(listOf(opened("maps", 100), opened("video", 200)), 0))
        assertEquals(null to 300L, BlockDecider.latestOpened(listOf(opened("video", 200)), 300))
    }

    @Test
    fun alwaysBlockedWins() {
        val rules = BlockingRules(alwaysBlocked = setOf("video"), dailyLimits = mapOf("video" to 30))
        assertEquals(BlockReason.Always, BlockDecider.reason("video", rules, null, mon, 600) { 0 })
    }

    @Test
    fun limitBlocksOnlyOnceUsedUp() {
        val rules = BlockingRules(dailyLimits = mapOf("video" to 30))
        assertNull(BlockDecider.reason("video", rules, null, mon, 600) { 29 })
        assertEquals(BlockReason.LimitReached(30), BlockDecider.reason("video", rules, null, mon, 600) { 30 })
        // Apps without a limit never pay for a usage lookup.
        assertNull(BlockDecider.reason("maps", rules, null, mon, 600) { error("not needed") })
    }

    @Test
    fun scheduleBlocksInsideItsWindow() {
        val work = BlockSchedule("Work", setOf(mon), 9 * 60, 17 * 60, setOf("video"))
        val rules = BlockingRules(schedules = listOf(work))
        assertEquals(BlockReason.Scheduled("Work", 17 * 60), BlockDecider.reason("video", rules, null, mon, 9 * 60) { 0 })
        assertNull(BlockDecider.reason("video", rules, null, mon, 17 * 60) { 0 })
        assertNull(BlockDecider.reason("video", rules, null, tue, 10 * 60) { 0 })
    }

    @Test
    fun overnightScheduleCarriesIntoTheNextMorning() {
        val night = BlockSchedule("Bedtime", setOf(sun), 22 * 60, 7 * 60, setOf("video"))
        assertTrue(BlockDecider.isActive(night, sun, 23 * 60))
        assertTrue(BlockDecider.isActive(night, mon, 6 * 60)) // Sunday night's window, Monday morning
        assertFalse(BlockDecider.isActive(night, mon, 23 * 60))
        assertFalse(BlockDecider.isActive(night, sun, 6 * 60))
    }

    @Test
    fun focusSessionBlocksItsAppsFirst() {
        val focus = FocusSession(startedAt = 0, endsAt = 1_000, packages = setOf("video", "chat"), strict = false)
        val rules = BlockingRules(dailyLimits = mapOf("video" to 30))
        assertEquals(BlockReason.Focus(1_000), BlockDecider.reason("video", rules, focus, mon, 600) { 0 })
        assertEquals(BlockReason.Focus(1_000), BlockDecider.reason("chat", rules, focus, mon, 600) { 0 })
        assertNull(BlockDecider.reason("maps", rules, focus, mon, 600) { 0 })
    }

    @Test
    fun `a category limit blocks every app of that category once their total reaches it`() {
        val rules = BlockingRules(categoryLimits = mapOf(4 to 60))
        val categories = mapOf("chat" to 4, "feed" to 4, "maps" to 6)
        fun reason(pkg: String, socialMinutes: Int) = BlockDecider.reason(
            pkg, rules, null, mon, 600,
            categoryOf = { categories[it] ?: -1 },
            categoryMinutes = { if (it == 4) socialMinutes else 0 },
        ) { 0 }
        assertNull(reason("chat", 59))
        assertEquals(BlockReason.CategoryLimitReached(4, 60), reason("chat", 60))
        assertEquals(BlockReason.CategoryLimitReached(4, 60), reason("feed", 60))
        assertNull(reason("maps", 600))
    }

    private fun at(day: Int, hour: Int, minute: Int = 0): Long = Calendar.getInstance().apply {
        set(2026, Calendar.NOVEMBER, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    @Test
    fun blocksEndWhenTheirRuleDoes() {
        val now = at(9, 10) // Monday 10:00
        assertEquals(mon to 600, BlockDecider.clock(Calendar.getInstance().apply { timeInMillis = now }))
        assertEquals(now + 1_000L, BlockDecider.endsAt(BlockReason.Focus(now + 1_000L), now))
        assertNull(BlockDecider.endsAt(BlockReason.Always, now))
        assertEquals(at(9, 17), BlockDecider.endsAt(BlockReason.Scheduled("Work", 17 * 60), now))
        // Overnight schedule seen after midnight's start: it ends tomorrow morning.
        assertEquals(at(10, 7), BlockDecider.endsAt(BlockReason.Scheduled("Night", 7 * 60), at(9, 23)))
        assertEquals(at(10, 0), BlockDecider.endsAt(BlockReason.LimitReached(30), now))
    }
}

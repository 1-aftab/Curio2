package com.aftab.curioalarm

import com.aftab.curioalarm.alarm.UpcomingCopy
import com.aftab.curioalarm.alarm.UpcomingReminders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpcomingReminderTest {
    @Test
    fun phrasesMatchTheShade() {
        assertEquals("2 hours", UpcomingCopy.span(UpcomingReminders.TWO_HOURS))
        assertEquals("1 hour", UpcomingCopy.span(UpcomingReminders.ONE_HOUR))
        assertEquals("30 mins", UpcomingCopy.span(UpcomingReminders.THIRTY_MIN))
        assertEquals("15 mins", UpcomingCopy.span(UpcomingReminders.FIFTEEN_MIN))
        assertEquals("5 mins", UpcomingCopy.span(UpcomingReminders.FIVE_MIN))
        assertEquals("Alarm in 2 hours", UpcomingCopy.title(UpcomingReminders.TWO_HOURS))
        assertEquals("Alarm in 1 hour", UpcomingCopy.title(UpcomingReminders.ONE_HOUR))
        assertEquals("Alarm in 30 mins", UpcomingCopy.title(UpcomingReminders.THIRTY_MIN))
    }

    @Test
    fun mixedSpansStayReadable() {
        assertEquals("1 hour 30 mins", UpcomingCopy.span(90 * 60_000L))
        assertEquals("1 min", UpcomingCopy.span(60_000L))
        assertEquals("under a minute", UpcomingCopy.span(20_000L))
        assertEquals("1 day", UpcomingCopy.span(24 * 60 * 60_000L))
    }

    @Test
    fun leadsSkipThePastAndTheMomentItself() {
        val trigger = 10_000_000L
        val now = trigger - 45 * 60_000L
        assertEquals(
            listOf(UpcomingReminders.THIRTY_MIN, UpcomingReminders.FIFTEEN_MIN, UpcomingReminders.FIVE_MIN),
            UpcomingReminders.scheduled(trigger, now).map { it.leadMs }
        )
    }

    @Test
    fun aLeadDueNowIsNotScheduledAgain() {
        val trigger = 1_000_000_000L
        val now = trigger - UpcomingReminders.THIRTY_MIN
        val indexes = UpcomingReminders.scheduled(trigger, now).map { it.index }
        assertEquals(listOf(3, 4), indexes)
    }

    @Test
    fun nothingAfterTheAlarm() {
        assertTrue(UpcomingReminders.scheduled(1_000L, 2_000L).isEmpty())
        assertFalse(UpcomingReminders.withinReminderWindow(1_000L, 2_000L))
    }

    @Test
    fun windowIsTheFirstLead() {
        val trigger = 5_000_000L
        assertTrue(UpcomingReminders.withinReminderWindow(trigger, trigger - UpcomingReminders.TWO_HOURS))
        assertFalse(UpcomingReminders.withinReminderWindow(trigger, trigger - UpcomingReminders.TWO_HOURS - 60_000L))
    }

    @Test
    fun aSlightlyLateBroadcastKeepsTheMilestonePhrase() {
        val trigger = 9_000_000L
        val lead = UpcomingReminders.THIRTY_MIN
        assertEquals(lead, UpcomingReminders.phraseMillis(lead, trigger, trigger - lead + 20_000L))
        assertEquals(10 * 60_000L, UpcomingReminders.phraseMillis(lead, trigger, trigger - 10 * 60_000L))
    }

    @Test
    fun requestCodesStayClearOfAlarmAndSnoozeSlots() {
        assertTrue(UpcomingReminders.requestCode(1, 0) >= 1_000_000)
        assertEquals(
            UpcomingReminders.requestCode(3, 1) + 1,
            UpcomingReminders.requestCode(3, 2)
        )
    }
}

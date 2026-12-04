package com.aftab.curioalarm.alarm

/**
 * Phrases and lead times for "Alarm in 2 hours" style reminders.
 * Pure: unit tests cover the wording and which leads are still in the future.
 */
object UpcomingCopy {
    /** "2 hours", "1 hour", "30 mins", "1 hour 30 mins", "under a minute". */
    fun span(remainingMs: Long): String {
        val mins = (remainingMs.coerceAtLeast(0L) + 30_000L) / 60_000L
        if (mins <= 0L) return "under a minute"
        val days = mins / (24 * 60)
        val hours = (mins / 60) % 24
        val m = mins % 60
        val parts = ArrayList<String>(3)
        if (days > 0L) parts += if (days == 1L) "1 day" else "$days days"
        if (hours > 0L) parts += if (hours == 1L) "1 hour" else "$hours hours"
        if (m > 0L) parts += if (m == 1L) "1 min" else "$m mins"
        return parts.joinToString(" ")
    }

    fun title(remainingMs: Long): String = "Alarm in ${span(remainingMs)}"
}

object UpcomingReminders {
    const val TWO_HOURS = 2 * 60 * 60_000L
    const val ONE_HOUR = 60 * 60_000L
    const val THIRTY_MIN = 30 * 60_000L
    const val FIFTEEN_MIN = 15 * 60_000L
    const val FIVE_MIN = 5 * 60_000L

    /** Fixed order. Index is the AlarmManager request slot, so do not reorder. */
    val LEADS: List<Long> = listOf(TWO_HOURS, ONE_HOUR, THIRTY_MIN, FIFTEEN_MIN, FIVE_MIN)

    /** Extra slots so a future lead can be cancelled even if this build did not schedule it. */
    const val SLOTS = 8

    data class LeadFire(val index: Int, val leadMs: Long, val fireAt: Long)

    /**
     * Leads whose fire time is still strictly ahead of [now]. A lead that is due this
     * second is skipped; the caller posts the current phrase instead of a duplicate alarm.
     */
    fun scheduled(triggerAt: Long, now: Long, slackMs: Long = 15_000L): List<LeadFire> {
        if (triggerAt <= now) return emptyList()
        return LEADS.mapIndexedNotNull { index, lead ->
            val at = triggerAt - lead
            if (at > now + slackMs) LeadFire(index, lead, at) else null
        }
    }

    /** True when the next ring is inside the first lead, so a quiet restore should still show a phrase. */
    fun withinReminderWindow(triggerAt: Long, now: Long): Boolean {
        if (triggerAt <= now) return false
        return triggerAt - now <= LEADS.first()
    }

    /**
     * Milestone copy should say "30 mins", not "29 mins", if the broadcast is a few seconds late.
     * A large slip uses the real remaining time.
     */
    fun phraseMillis(leadMs: Long, triggerAt: Long, now: Long): Long {
        if (triggerAt <= now) return 0L
        val actual = triggerAt - now
        return if (leadMs > 0L && kotlin.math.abs(actual - leadMs) <= 90_000L) leadMs else actual
    }

    fun requestCode(alarmId: Int, index: Int): Int = 1_000_000 + alarmId * SLOTS + index
}

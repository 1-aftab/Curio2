package com.aftab.curioalarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.aftab.curioalarm.data.Alarm
import com.aftab.curioalarm.ui.MainActivity
import java.time.LocalTime
import java.time.ZonedDateTime

class AlarmScheduler(private val context: Context) {

    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExact(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()

    /** Next moment (strictly after [now]) this alarm should ring. */
    fun nextTrigger(alarm: Alarm, now: ZonedDateTime = ZonedDateTime.now()): ZonedDateTime {
        val time = LocalTime.of(alarm.hour, alarm.minute)
        for (offset in 0..8) {
            val candidate = ZonedDateTime.of(now.toLocalDate().plusDays(offset.toLong()), time, now.zone)
            if (!candidate.isAfter(now)) continue
            if (alarm.days.isEmpty() || candidate.dayOfWeek.value in alarm.days) return candidate
        }
        return now.plusDays(1)
    }

    /** Registers the next occurrence. Returns the trigger time in epoch millis. */
    fun schedule(alarm: Alarm): Long {
        val at = nextTrigger(alarm).toInstant().toEpochMilli()
        val operation = firePendingIntent(alarm.id, at)
        val showIntent = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            // setAlarmClock: exact, survives Doze, shown in the system UI as the next alarm.
            alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(at, showIntent), operation)
        } catch (e: SecurityException) {
            // Exact-alarm permission revoked: fall back to best-effort so the alarm still rings.
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, operation)
        }
        return at
    }

    /**
     * A separate exact alarm, not [setAlarmClock]. setAlarmClock is one-per-app and would
     * replace the next real alarm. Request code is offset so it cannot collide with [schedule].
     */
    fun scheduleSnooze(alarmId: Int, atMillis: Long) {
        val operation = snoozePending(alarmId, atMillis)
        try {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, operation)
        }
    }

    fun cancelSnooze(alarmId: Int) {
        val existing = PendingIntent.getBroadcast(
            context, snoozeRequest(alarmId),
            Intent(context, AlarmReceiver::class.java).setAction(ACTION_SNOOZE),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    fun cancel(alarm: Alarm) {
        // FLAG_NO_CREATE: cancelling must never create a fresh PendingIntent nor overwrite
        // the trigger-time extras of one that is still scheduled.
        val existing = PendingIntent.getBroadcast(
            context, alarm.id,
            Intent(context, AlarmReceiver::class.java).setAction(ACTION_FIRE),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (existing != null) {
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    /**
     * "Alarm in 2 hours" and the closer leads. Not [AlarmManager.setAlarmClock]: that slot
     * is one per app and would replace the real ring.
     */
    fun scheduleReminders(alarmId: Int, triggerAt: Long) {
        cancelReminders(alarmId)
        val now = System.currentTimeMillis()
        for (lead in UpcomingReminders.scheduled(triggerAt, now)) {
            val operation = newReminder(alarmId, lead.index, triggerAt, lead.leadMs)
            try {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, lead.fireAt, operation)
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, lead.fireAt, operation)
            }
        }
    }

    fun cancelReminders(alarmId: Int) {
        for (index in 0 until UpcomingReminders.SLOTS) {
            val existing = existingReminder(alarmId, index) ?: continue
            alarmManager.cancel(existing)
            existing.cancel()
        }
    }

    private fun firePendingIntent(alarmId: Int, triggerAt: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_FIRE)
            .putExtra(EXTRA_ALARM_ID, alarmId)
            .putExtra(EXTRA_TRIGGER_AT, triggerAt)
        return PendingIntent.getBroadcast(
            context, alarmId, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun reminderIntent(alarmId: Int, triggerAt: Long, leadMs: Long): Intent =
        Intent(context, ReminderReceiver::class.java)
            .setAction(ReminderReceiver.ACTION)
            .putExtra(EXTRA_ALARM_ID, alarmId)
            .putExtra(EXTRA_TRIGGER_AT, triggerAt)
            .putExtra(ReminderReceiver.EXTRA_LEAD, leadMs)

    private fun newReminder(alarmId: Int, index: Int, triggerAt: Long, leadMs: Long): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            UpcomingReminders.requestCode(alarmId, index),
            reminderIntent(alarmId, triggerAt, leadMs),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun existingReminder(alarmId: Int, index: Int): PendingIntent? =
        PendingIntent.getBroadcast(
            context,
            UpcomingReminders.requestCode(alarmId, index),
            reminderIntent(alarmId, 0L, 0L),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )

    private fun snoozePending(alarmId: Int, atMillis: Long): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java)
            .setAction(ACTION_SNOOZE)
            .putExtra(EXTRA_ALARM_ID, alarmId)
            .putExtra(EXTRA_TRIGGER_AT, atMillis)
        return PendingIntent.getBroadcast(
            context, snoozeRequest(alarmId), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_FIRE = "com.aftab.curioalarm.ACTION_FIRE"
        const val ACTION_SNOOZE = "com.aftab.curioalarm.ACTION_SNOOZE"
        const val EXTRA_ALARM_ID = "alarm_id"
        const val EXTRA_TRIGGER_AT = "trigger_at"

        fun snoozeRequest(alarmId: Int): Int = 200_000 + alarmId
    }
}

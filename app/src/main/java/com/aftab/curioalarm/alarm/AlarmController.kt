package com.aftab.curioalarm.alarm

import android.content.Context
import com.aftab.curioalarm.data.Alarm
import com.aftab.curioalarm.data.AlarmRepository

/** The single place that keeps stored alarms and AlarmManager registrations consistent. */
class AlarmController(
    private val context: Context,
    private val repo: AlarmRepository,
    private val scheduler: AlarmScheduler
) {

    @Synchronized
    fun save(alarm: Alarm): Alarm {
        val stored = applySchedule(repo.upsert(alarm), announce = alarm.enabled)
        if (!stored.enabled || stored.snoozeMinutes == 0 || stored.hardMode) {
            SnoozeStore.clear(context, stored.id)
            scheduler.cancelSnooze(stored.id)
        }
        return stored
    }

    @Synchronized
    fun setEnabled(id: Int, enabled: Boolean) {
        val alarm = repo.get(id) ?: return
        if (!enabled) {
            SnoozeStore.clear(context, id)
            scheduler.cancelSnooze(id)
        }
        applySchedule(repo.upsert(alarm.copy(enabled = enabled)), announce = enabled)
        if (!enabled) StatusNotifier.showSoonest(context, repo.snapshot(), alert = false)
    }

    @Synchronized
    fun delete(id: Int) {
        repo.get(id)?.let { scheduler.cancel(it) }
        scheduler.cancelReminders(id)
        StatusNotifier.clearUpcoming(context, id)
        SnoozeStore.clear(context, id)
        scheduler.cancelSnooze(id)
        repo.delete(id)
        StatusNotifier.showSoonest(context, repo.snapshot(), alert = false)
    }

    @Synchronized
    fun restorePresets() = repo.addPresets()

    /**
     * Called by [AlarmReceiver]. Returns the alarm if it should ring now, or null when it was
     * disabled/deleted or this exact occurrence has already been handled (duplicate trigger).
     */
    @Synchronized
    fun onFired(id: Int, triggerAt: Long): Alarm? {
        val alarm = repo.get(id) ?: return null
        if (!alarm.enabled) return null
        if (triggerAt != 0L && alarm.lastFiredAt == triggerAt) return null
        val updated = repo.upsert(alarm.copy(lastFiredAt = triggerAt, enabled = alarm.isRepeating))
        if (updated.enabled) {
            applySchedule(updated, announce = false)
        } else {
            scheduler.cancelReminders(id)
            StatusNotifier.clearUpcoming(context, id)
            repo.upsert(updated.copy(scheduledAt = 0L))
        }
        return alarm
    }

    /** Re-registers every enabled alarm (boot, app update, time/timezone change). */
    @Synchronized
    fun restoreAll() {
        val now = System.currentTimeMillis()
        for (alarm in repo.snapshot()) {
            if (!alarm.enabled) {
                scheduler.cancel(alarm)
                scheduler.cancelReminders(alarm.id)
                StatusNotifier.clearUpcoming(context, alarm.id)
                continue
            }
            val missed = !alarm.isRepeating && alarm.scheduledAt in 1 until now &&
                alarm.lastFiredAt != alarm.scheduledAt
            if (missed) {
                scheduler.cancel(alarm)
                scheduler.cancelReminders(alarm.id)
                StatusNotifier.clearUpcoming(context, alarm.id)
                repo.upsert(alarm.copy(enabled = false, scheduledAt = 0L))
                Notifier.showMissed(context, alarm)
            } else {
                applySchedule(alarm, announce = false)
            }
        }
        StatusNotifier.showSoonest(context, repo.snapshot(), alert = false)
    }

    private fun applySchedule(alarm: Alarm, announce: Boolean): Alarm {
        val at = if (alarm.enabled) scheduler.schedule(alarm) else {
            scheduler.cancel(alarm)
            0L
        }
        val stored = repo.upsert(alarm.copy(scheduledAt = at))
        syncReminders(stored, announce)
        return stored
    }

    private fun syncReminders(alarm: Alarm, announce: Boolean) {
        if (!alarm.enabled || alarm.scheduledAt <= 0L) {
            scheduler.cancelReminders(alarm.id)
            StatusNotifier.clearUpcoming(context, alarm.id)
            return
        }
        scheduler.scheduleReminders(alarm.id, alarm.scheduledAt)
        val remaining = alarm.scheduledAt - System.currentTimeMillis()
        if (announce && remaining >= 15_000L) {
            StatusNotifier.showUpcoming(context, alarm, remaining, alert = false)
        } else {
            // Boot, a disable, and a reschedule must not keep a stale "in 30 mins".
            // restoreAll posts the soonest alarm once, after every alarm has been rescheduled.
            StatusNotifier.clearUpcoming(context, alarm.id)
        }
    }
}

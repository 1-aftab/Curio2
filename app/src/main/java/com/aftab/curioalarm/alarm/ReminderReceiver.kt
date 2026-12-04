package com.aftab.curioalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aftab.curioalarm.Graph

/** Posts "Alarm in 30 mins" and the other lead phrases. Does not ring. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION) return
        val id = intent.getIntExtra(AlarmScheduler.EXTRA_ALARM_ID, -1)
        val triggerAt = intent.getLongExtra(AlarmScheduler.EXTRA_TRIGGER_AT, 0L)
        val lead = intent.getLongExtra(EXTRA_LEAD, 0L)
        val alarm = Graph.repo.get(id) ?: return
        if (!alarm.enabled || alarm.scheduledAt != triggerAt) return
        val now = System.currentTimeMillis()
        if (now >= triggerAt - 5_000L) return
        val remaining = UpcomingReminders.phraseMillis(lead, triggerAt, now)
        StatusNotifier.showUpcoming(context, alarm, remaining, alert = true)
    }

    companion object {
        const val ACTION = "com.aftab.curioalarm.ACTION_REMIND"
        const val EXTRA_LEAD = "lead_ms"
    }
}

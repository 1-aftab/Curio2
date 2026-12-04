package com.aftab.curioalarm.alarm

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.aftab.curioalarm.Graph
import com.aftab.curioalarm.R
import com.aftab.curioalarm.data.Alarm
import com.aftab.curioalarm.tools.StopwatchController
import com.aftab.curioalarm.tools.TimerController
import com.aftab.curioalarm.ui.Fmt
import com.aftab.curioalarm.ui.MainActivity
import java.util.Date

/**
 * Shade entries that keep working after the app is left.
 *
 * Timer and stopwatch use the system chronometer, so the number keeps moving even if
 * this process is frozen. The timer's finish is already an AlarmManager trigger, so this
 * is not a foreground service. Upcoming alarms are ordinary reminders, never [android.app.AlarmManager.setAlarmClock],
 * which would replace the real ring.
 */
object StatusNotifier {
    const val TIMER_NOTIF = 50_001
    const val STOPWATCH_NOTIF = 50_002

    fun upcomingId(alarmId: Int): Int = 400_000 + alarmId

    fun refreshTools(context: Context) {
        showTimer(context, Graph.timer.state.value)
        showStopwatch(context, Graph.stopwatch.state.value)
    }

    /** Called when the last activity stops. Re-posts anything the shade may have dropped. */
    fun onAppBackground(context: Context) {
        refreshTools(context)
        // A ringing alarm already owns the shade. Don't cover it with "in 23 hours".
        if (AlarmService.ringing.value == null) {
            showSoonest(context, Graph.repo.snapshot(), alert = false)
        }
    }

    fun showSoonest(context: Context, alarms: List<Alarm>, alert: Boolean) {
        val now = System.currentTimeMillis()
        val next = alarms
            .filter { it.enabled && it.scheduledAt > now + 15_000L }
            .minByOrNull { it.scheduledAt }
            ?: return
        showUpcoming(context, next, next.scheduledAt - now, alert)
    }

    fun showTimer(context: Context, state: TimerController.State) {
        when (state.mode) {
            TimerController.Mode.IDLE, TimerController.Mode.RINGING -> cancel(context, TIMER_NOTIF)
            TimerController.Mode.RUNNING -> post(
                context,
                TIMER_NOTIF,
                running(
                    context,
                    title = state.label.ifBlank { "Timer" },
                    text = "Ends at " + clock(context, state.endWall),
                    whenMs = state.endWall,
                    countDown = true,
                    tab = MainActivity.TAB_TIMER,
                    actions = listOf(
                        action(context, "Pause", ToolActionReceiver.TIMER_PAUSE, REQ_TIMER_PAUSE),
                        action(context, "+1 min", ToolActionReceiver.TIMER_ADD, REQ_TIMER_ADD),
                        action(context, "Cancel", ToolActionReceiver.TIMER_STOP, REQ_TIMER_STOP)
                    )
                )
            )
            TimerController.Mode.PAUSED -> post(
                context,
                TIMER_NOTIF,
                paused(
                    context,
                    title = state.label.ifBlank { "Timer" },
                    text = "Paused · " + Fmt.countdown(state.remainingMillis),
                    tab = MainActivity.TAB_TIMER,
                    actions = listOf(
                        action(context, "Resume", ToolActionReceiver.TIMER_RESUME, REQ_TIMER_RESUME),
                        action(context, "+1 min", ToolActionReceiver.TIMER_ADD, REQ_TIMER_ADD),
                        action(context, "Cancel", ToolActionReceiver.TIMER_STOP, REQ_TIMER_STOP)
                    )
                )
            )
        }
    }

    fun showStopwatch(context: Context, state: StopwatchController.State) {
        when (state.mode) {
            StopwatchController.Mode.IDLE -> cancel(context, STOPWATCH_NOTIF)
            StopwatchController.Mode.RUNNING -> {
                val elapsed = state.accumulated +
                    (SystemClock.elapsedRealtime() - state.startElapsed).coerceAtLeast(0L)
                val laps = when (state.laps.size) {
                    0 -> "Running"
                    1 -> "1 lap"
                    else -> "${state.laps.size} laps"
                }
                post(
                    context,
                    STOPWATCH_NOTIF,
                    running(
                        context,
                        title = "Stopwatch",
                        text = laps,
                        whenMs = System.currentTimeMillis() - elapsed,
                        countDown = false,
                        tab = MainActivity.TAB_STOPWATCH,
                        actions = listOf(
                            action(context, "Pause", ToolActionReceiver.SW_PAUSE, REQ_SW_PAUSE),
                            action(context, "Lap", ToolActionReceiver.SW_LAP, REQ_SW_LAP),
                            action(context, "Reset", ToolActionReceiver.SW_RESET, REQ_SW_RESET)
                        )
                    )
                )
            }
            StopwatchController.Mode.PAUSED -> post(
                context,
                STOPWATCH_NOTIF,
                paused(
                    context,
                    title = "Stopwatch",
                    text = "Paused · " + Fmt.stopwatch(state.accumulated),
                    tab = MainActivity.TAB_STOPWATCH,
                    actions = listOf(
                        action(context, "Resume", ToolActionReceiver.SW_RESUME, REQ_SW_RESUME),
                        action(context, "Reset", ToolActionReceiver.SW_RESET, REQ_SW_RESET)
                    )
                )
            )
        }
    }

    fun showUpcoming(context: Context, alarm: Alarm, remainingMs: Long, alert: Boolean) {
        Notifier.ensureChannels(context)
        val id = upcomingId(alarm.id)
        val nm = NotificationManagerCompat.from(context)
        if (alert) nm.cancel(id)
        val name = alarm.label.ifBlank { "Alarm" }
        val whenText = if (alarm.scheduledAt > 0L) clock(context, alarm.scheduledAt) else ""
        val text = if (alarm.label.isBlank()) whenText else if (whenText.isBlank()) name else "$name · $whenText"
        val n = base(context, Notifier.CH_UPCOMING)
            .setContentTitle(UpcomingCopy.title(remainingMs))
            .setContentText(text)
            .setWhen(alarm.scheduledAt)
            .setShowWhen(true)
            .setUsesChronometer(alarm.scheduledAt > System.currentTimeMillis())
            .setChronometerCountDown(true)
            .setAutoCancel(true)
            .setOngoing(false)
            .setSilent(!alert)
            .setOnlyAlertOnce(!alert)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openTab(context, MainActivity.TAB_ALARMS))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()
        try {
            nm.notify(id, n)
        } catch (_: SecurityException) {
        }
    }

    fun clearUpcoming(context: Context, alarmId: Int) {
        cancel(context, upcomingId(alarmId))
    }

    private fun running(
        context: Context,
        title: String,
        text: String,
        whenMs: Long,
        countDown: Boolean,
        tab: Int,
        actions: List<NotificationCompat.Action>
    ): android.app.Notification {
        val b = base(context, Notifier.CH_TOOLS)
            .setContentTitle(title)
            .setContentText(text)
            .setWhen(whenMs)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(countDown)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openTab(context, tab))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        actions.forEach { b.addAction(it) }
        return b.build()
    }

    private fun paused(
        context: Context,
        title: String,
        text: String,
        tab: Int,
        actions: List<NotificationCompat.Action>
    ): android.app.Notification {
        val b = base(context, Notifier.CH_TOOLS)
            .setContentTitle(title)
            .setContentText(text)
            .setShowWhen(false)
            .setUsesChronometer(false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openTab(context, tab))
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        actions.forEach { b.addAction(it) }
        return b.build()
    }

    private fun base(context: Context, channel: String): NotificationCompat.Builder {
        Notifier.ensureChannels(context)
        return NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_stat_alarm)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
    }

    private fun post(context: Context, id: Int, notification: android.app.Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
        }
    }

    private fun cancel(context: Context, id: Int) {
        NotificationManagerCompat.from(context).cancel(id)
    }

    private fun openTab(context: Context, tab: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_TAB, tab)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context, 90_000 + tab, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun action(
        context: Context,
        label: String,
        action: String,
        request: Int
    ): NotificationCompat.Action {
        val intent = Intent(context, ToolActionReceiver::class.java).setAction(action)
        val pi = PendingIntent.getBroadcast(
            context, request, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Action(R.drawable.ic_stat_alarm, label, pi)
    }

    private fun clock(context: Context, atMillis: Long): String =
        DateFormat.getTimeFormat(context).format(Date(atMillis))

    private const val REQ_TIMER_PAUSE = 81_001
    private const val REQ_TIMER_RESUME = 81_002
    private const val REQ_TIMER_ADD = 81_003
    private const val REQ_TIMER_STOP = 81_004
    private const val REQ_SW_PAUSE = 81_011
    private const val REQ_SW_RESUME = 81_012
    private const val REQ_SW_LAP = 81_013
    private const val REQ_SW_RESET = 81_014
}

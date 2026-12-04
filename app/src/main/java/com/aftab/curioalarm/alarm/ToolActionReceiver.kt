package com.aftab.curioalarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aftab.curioalarm.Graph

/** Pause, resume, and stop from the timer or stopwatch notification. Does not dismiss a ring. */
class ToolActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            TIMER_PAUSE -> Graph.timer.pause()
            TIMER_RESUME -> Graph.timer.resume()
            TIMER_ADD -> Graph.timer.addMinute()
            TIMER_STOP -> Graph.timer.cancel()
            SW_PAUSE -> Graph.stopwatch.pause()
            SW_RESUME -> Graph.stopwatch.start()
            SW_LAP -> Graph.stopwatch.lap()
            SW_RESET -> Graph.stopwatch.reset()
        }
    }

    companion object {
        const val TIMER_PAUSE = "com.aftab.curioalarm.TIMER_PAUSE"
        const val TIMER_RESUME = "com.aftab.curioalarm.TIMER_RESUME"
        const val TIMER_ADD = "com.aftab.curioalarm.TIMER_ADD"
        const val TIMER_STOP = "com.aftab.curioalarm.TIMER_STOP"
        const val SW_PAUSE = "com.aftab.curioalarm.SW_PAUSE"
        const val SW_RESUME = "com.aftab.curioalarm.SW_RESUME"
        const val SW_LAP = "com.aftab.curioalarm.SW_LAP"
        const val SW_RESET = "com.aftab.curioalarm.SW_RESET"
    }
}

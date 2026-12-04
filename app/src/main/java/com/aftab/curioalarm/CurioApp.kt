package com.aftab.curioalarm

import android.app.Activity
import android.app.Application
import android.os.Bundle
import com.aftab.curioalarm.alarm.Notifier
import com.aftab.curioalarm.alarm.StatusNotifier
import java.util.concurrent.atomic.AtomicInteger

class CurioApp : Application() {
    private val startedActivities = AtomicInteger(0)

    override fun onCreate() {
        super.onCreate()
        Graph.init(this)
        Notifier.ensureChannels(this)
        StatusNotifier.refreshTools(this)
        Graph.ioScope.launchCleanup()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) {
                startedActivities.incrementAndGet()
            }

            override fun onActivityStopped(activity: Activity) {
                if (startedActivities.decrementAndGet() <= 0) {
                    startedActivities.set(0)
                    StatusNotifier.onAppBackground(this@CurioApp)
                }
            }

            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }
}

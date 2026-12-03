package com.icegps.multiclock

import android.app.Application
import android.content.ComponentCallbacks
import android.content.res.Configuration
import com.icegps.multiclock.timer.TimerRuntime
import com.icegps.multiclock.widget.DateRollScheduler
import com.icegps.multiclock.widget.WidgetUpdater

/**
 * Refreshes city names and date patterns when the system locale changes while
 * the process is alive. TextClock keeps the time itself; this only rewrites labels.
 */
class MultiClockApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppLocale.syncFromPlatform(this)
        DateRollScheduler.schedule(this)
        TimerRuntime.ensureScheduled(this)
        registerComponentCallbacks(object : ComponentCallbacks {
            override fun onConfigurationChanged(newConfig: Configuration) {
                AppLocale.syncFromPlatform(this@MultiClockApp)
                WidgetUpdater.refreshAll(this@MultiClockApp)
            }

            override fun onLowMemory() = Unit
        })
    }
}

package com.icegps.multiclock.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.icegps.multiclock.data.ClockPreferences
import com.icegps.multiclock.data.DateRoll
import com.icegps.multiclock.data.ZoneCatalog

object DateRollScheduler {
    const val ACTION_DATE_ROLL = "com.icegps.multiclock.action.DATE_ROLL"

    private const val TAG = "MultiClock"
    private const val REQUEST_CODE = 7

    fun schedule(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val settings = ClockPreferences.load(context)
        val systemZone = ZoneCatalog.systemZoneId()
        val zones = DateRoll.zonesOnDisplay(settings, systemZone)
        val triggerAt = DateRoll.earliestNextMidnightMillis(
            zones,
            System.currentTimeMillis(),
            systemZone,
        )
        val pending = pendingIntent(context)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (error: SecurityException) {
            Log.w(TAG, "Exact midnight alarm not allowed; using an inexact one", error)
            try {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } catch (again: SecurityException) {
                Log.w(TAG, "Midnight alarm was not scheduled", again)
            }
        }
    }

    private fun pendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, ClockWidgetProvider::class.java).apply {
            action = ACTION_DATE_ROLL
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}

package com.icegps.multiclock.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.icegps.multiclock.data.ClockPreferences
import com.icegps.multiclock.notify.ClockNotifier
import com.icegps.multiclock.timer.TimerRuntime

object WidgetUpdater {
    private const val TAG = "MultiClock"
    private const val MIUI_EDIT_URI = "miuiEditUri"

    fun refreshAll(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val component = ComponentName(context, ClockWidgetProvider::class.java)
        val ids = manager.getAppWidgetIds(component)
        for (id in ids) {
            update(context, manager, id, writeEditUri = false)
        }
        syncNotification(context)
        DateRollScheduler.schedule(context)
    }

    fun update(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        writeEditUri: Boolean,
        options: Bundle? = null,
    ) {
        try {
            TimerRuntime.reconcile(context)
            val span = options ?: manager.getAppWidgetOptions(appWidgetId)
            val views = ClockRemoteViews.build(context, span, appWidgetId)
            manager.updateAppWidget(appWidgetId, views)
            if (writeEditUri) {
                publishEditUri(manager, appWidgetId)
            }
            DateRollScheduler.schedule(context)
        } catch (error: RuntimeException) {
            Log.e(TAG, "Widget $appWidgetId update failed", error)
        }
    }

    fun syncNotification(context: Context) {
        val settings = ClockPreferences.load(context)
        if (settings.notificationEnabled) {
            ClockNotifier.show(context)
        } else {
            ClockNotifier.cancel(context)
        }
    }

    private fun publishEditUri(manager: AppWidgetManager, appWidgetId: Int) {
        val uri = "multiclock://edit?widgetId=$appWidgetId"
        val options = manager.getAppWidgetOptions(appWidgetId)
        if (options.getString(MIUI_EDIT_URI) == uri) return
        val updated = Bundle(options)
        updated.putString(MIUI_EDIT_URI, uri)
        manager.updateAppWidgetOptions(appWidgetId, updated)
    }
}

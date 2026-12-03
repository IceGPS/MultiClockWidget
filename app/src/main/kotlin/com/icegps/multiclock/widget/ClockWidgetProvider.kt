package com.icegps.multiclock.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.icegps.multiclock.AppLocale
import com.icegps.multiclock.timer.TimerIntents
import com.icegps.multiclock.timer.TimerRuntime

/**
 * Class name is the widget's identity on the launcher. Do not rename it.
 */
class ClockWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        for (id in appWidgetIds) {
            WidgetUpdater.update(context, appWidgetManager, id, writeEditUri = true)
        }
        WidgetUpdater.syncNotification(context)
        DateRollScheduler.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        WidgetUpdater.update(
            context,
            appWidgetManager,
            appWidgetId,
            writeEditUri = false,
            options = newOptions,
        )
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            -> WidgetUpdater.refreshAll(context)
            Intent.ACTION_LOCALE_CHANGED -> {
                AppLocale.syncFromPlatform(context)
                WidgetUpdater.refreshAll(context)
            }
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            DateRollScheduler.ACTION_DATE_ROLL,
            -> WidgetUpdater.refreshAll(context)
            TimerIntents.ACTION -> TimerRuntime.onIntent(context, intent)
            MIUI_APPWIDGET_UPDATE -> {
                val ids = intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                if (ids != null && ids.isNotEmpty()) {
                    onUpdate(context, AppWidgetManager.getInstance(context), ids)
                } else {
                    WidgetUpdater.refreshAll(context)
                }
            }
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        const val MIUI_APPWIDGET_UPDATE = "miui.appwidget.action.APPWIDGET_UPDATE"
    }
}

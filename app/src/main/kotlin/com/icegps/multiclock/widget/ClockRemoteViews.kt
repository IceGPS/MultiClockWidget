package com.icegps.multiclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.icegps.multiclock.MainActivity
import com.icegps.multiclock.R
import com.icegps.multiclock.data.ClockFormats
import com.icegps.multiclock.data.ClockPreferences
import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.data.ZoneCatalog
import java.util.Locale

object ClockRemoteViews {
    fun build(context: Context, options: Bundle, appWidgetId: Int): RemoteViews {
        val settings = ClockPreferences.load(context)
        val (widthDp, heightDp) = spanDp(context, options)
        val arrangement = LayoutPolicy.arrangement(settings.clockCount, widthDp, heightDp)
        val sizes = LayoutPolicy.textSizes(settings.clockCount, arrangement, widthDp, heightDp)
        val locale = localeOf(context)
        val systemZone = ZoneCatalog.systemZoneId()
        val timePattern = ClockFormats.timePattern(context, settings.use24Hour)
        val datePattern = ClockFormats.datePattern(context)
        val pending = openSettings(context, appWidgetId)

        val layout = when (arrangement) {
            LayoutPolicy.Arrangement.ROW -> R.layout.widget_row
            LayoutPolicy.Arrangement.GRID -> R.layout.widget_grid
            LayoutPolicy.Arrangement.STACK -> R.layout.widget_stack
        }
        val root = RemoteViews(context.packageName, layout)
        val slots = intArrayOf(R.id.slot0, R.id.slot1, R.id.slot2, R.id.slot3)
        for (index in 0 until settings.clockCount) {
            val explicitZone = if (index == 0) null else settings.zoneIdForClock(index, systemZone)
            val labelZone = explicitZone ?: systemZone
            val city = ZoneCatalog.cityName(labelZone, locale)
            root.addView(
                slots[index],
                cell(
                    context = context,
                    city = city,
                    zoneId = explicitZone,
                    timePattern = timePattern,
                    datePattern = datePattern,
                    sizes = sizes,
                    pending = pending,
                ),
            )
        }
        if (arrangement == LayoutPolicy.Arrangement.STACK &&
            settings.clockCount == ClockSettings.COUNT_TWO
        ) {
            root.setViewVisibility(R.id.slot2, View.GONE)
            root.setViewVisibility(R.id.slot3, View.GONE)
            root.setViewVisibility(R.id.div2, View.GONE)
            root.setViewVisibility(R.id.div3, View.GONE)
        }
        root.setOnClickPendingIntent(android.R.id.background, pending)
        return root
    }

    private fun cell(
        context: Context,
        city: String,
        zoneId: String?,
        timePattern: String,
        datePattern: String,
        sizes: LayoutPolicy.TextSizes,
        pending: PendingIntent,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_cell)
        views.setTextViewText(R.id.city, city)
        views.setTextViewTextSize(R.id.city, TypedValue.COMPLEX_UNIT_SP, sizes.citySp)
        views.setTextViewTextSize(R.id.time, TypedValue.COMPLEX_UNIT_SP, sizes.timeSp)
        views.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_SP, sizes.dateSp)
        views.setCharSequence(R.id.time, "setFormat12Hour", timePattern)
        views.setCharSequence(R.id.time, "setFormat24Hour", timePattern)
        views.setCharSequence(R.id.date, "setFormat12Hour", datePattern)
        views.setCharSequence(R.id.date, "setFormat24Hour", datePattern)
        if (zoneId != null) {
            views.setString(R.id.time, "setTimeZone", zoneId)
            views.setString(R.id.date, "setTimeZone", zoneId)
        }
        views.setContentDescription(R.id.cell, context.getString(R.string.cell_description, city))
        views.setOnClickPendingIntent(R.id.cell, pending)
        return views
    }

    fun openSettings(context: Context, appWidgetId: Int): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        return PendingIntent.getActivity(context, appWidgetId, intent, flags)
    }

    private fun spanDp(context: Context, options: Bundle): Pair<Int, Int> {
        val minWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
        val maxWidth = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
        val minHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
        val maxHeight = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0)
        val portrait = context.resources.configuration.orientation !=
            android.content.res.Configuration.ORIENTATION_LANDSCAPE
        val width = (if (portrait) minWidth else maxWidth).takeIf { it > 0 }
            ?: maxOf(minWidth, maxWidth).takeIf { it > 0 }
            ?: 300
        val height = (if (portrait) maxHeight else minHeight).takeIf { it > 0 }
            ?: maxOf(minHeight, maxHeight).takeIf { it > 0 }
            ?: 110
        return width to height
    }

    private fun localeOf(context: Context): Locale {
        val locales = context.resources.configuration.locales
        return if (locales.isEmpty) Locale.getDefault() else locales[0]
    }
}

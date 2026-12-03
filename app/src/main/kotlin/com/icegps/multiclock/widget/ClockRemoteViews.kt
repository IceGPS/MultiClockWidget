package com.icegps.multiclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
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
import com.icegps.multiclock.data.resolvedClockLocale
import com.icegps.multiclock.data.withClockLanguage

object ClockRemoteViews {
    fun build(context: Context, options: Bundle, appWidgetId: Int): RemoteViews {
        val settings = ClockPreferences.load(context)
        val localized = context.withClockLanguage(settings.languageTag)
        val locale = context.resolvedClockLocale(settings.languageTag)
        val (widthDp, heightDp) = spanDp(context, options)
        val arrangement = LayoutPolicy.arrangement(settings.clockCount, widthDp, heightDp)
        val sizes = LayoutPolicy.textSizes(
            settings.clockCount,
            arrangement,
            widthDp,
            heightDp,
            settings.showSeconds,
        )
        val systemZone = ZoneCatalog.systemZoneId()
        val timePattern = ClockFormats.timePattern(locale, settings.use24Hour, settings.showSeconds)
        val datePattern = ClockFormats.datePattern(locale, settings.dateStyle)
        val pending = openSettings(context, appWidgetId)
        val liftDate = settings.clockCount == ClockSettings.COUNT_FOUR

        val layout = when (arrangement) {
            LayoutPolicy.Arrangement.ROW -> R.layout.widget_row
            LayoutPolicy.Arrangement.GRID -> R.layout.widget_grid
            LayoutPolicy.Arrangement.STACK -> R.layout.widget_stack
        }
        val root = RemoteViews(context.packageName, layout)
        val slots = intArrayOf(R.id.slot0, R.id.slot1, R.id.slot2, R.id.slot3)
        // The launcher reapplies this RemoteViews onto the existing tree when the
        // layout id is unchanged. addView would then append a new cell under the
        // old one; the new cell is clipped and the old settings stay visible
        // until the host inflates again (for example on fold). Clear every slot
        // in this layout first, including slots this update will not refill.
        val slotCount = if (arrangement == LayoutPolicy.Arrangement.ROW) 2 else slots.size
        for (slot in slots.take(slotCount)) {
            root.removeAllViews(slot)
        }
        for (index in 0 until settings.clockCount) {
            val explicitZone = if (index == 0) null else settings.zoneIdForClock(index, systemZone)
            val labelZone = explicitZone ?: systemZone
            val city = ZoneCatalog.cityName(labelZone, locale)
            val dateText = ClockFormats.formatZoned(
                locale,
                datePattern,
                labelZone,
                System.currentTimeMillis(),
            )
            root.addView(
                slots[index],
                cell(
                    context = localized,
                    city = city,
                    zoneId = explicitZone,
                    timePattern = timePattern,
                    dateText = dateText,
                    sizes = sizes,
                    pending = pending,
                    liftDate = liftDate,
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
        dateText: String,
        sizes: LayoutPolicy.TextSizes,
        pending: PendingIntent,
        liftDate: Boolean,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_cell)
        views.setTextViewText(R.id.city, city)
        views.setTextViewTextSize(R.id.city, TypedValue.COMPLEX_UNIT_SP, sizes.citySp)
        views.setTextViewTextSize(R.id.time, TypedValue.COMPLEX_UNIT_SP, sizes.timeSp)
        views.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_SP, sizes.dateSp)
        views.setTextViewText(R.id.date, dateText)
        views.setCharSequence(R.id.time, "setFormat12Hour", timePattern)
        views.setCharSequence(R.id.time, "setFormat24Hour", timePattern)
        if (zoneId != null) {
            views.setString(R.id.time, "setTimeZone", zoneId)
        }
        if (liftDate) {
            liftDateLine(views, sizes.dateSp)
        }
        views.setContentDescription(R.id.cell, context.getString(R.string.cell_description, city))
        views.setOnClickPendingIntent(R.id.cell, pending)
        return views
    }

    /**
     * Four-clock cells only. Negative top margins pull the time up by H/2 and the
     * date up by H. The date's bottom margin of +H keeps the block the same height,
     * so the centered city does not move. No-op before API 31.
     */
    private fun liftDateLine(views: RemoteViews, dateSp: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val h = LayoutPolicy.dateLiftDp(dateSp)
        views.setViewLayoutMargin(R.id.time, RemoteViews.MARGIN_TOP, -h / 2f, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutMargin(R.id.date, RemoteViews.MARGIN_TOP, -h / 2f, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutMargin(R.id.date, RemoteViews.MARGIN_BOTTOM, h, TypedValue.COMPLEX_UNIT_DIP)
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

}

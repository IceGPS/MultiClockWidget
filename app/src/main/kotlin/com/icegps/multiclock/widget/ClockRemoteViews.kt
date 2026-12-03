package com.icegps.multiclock.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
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
import com.icegps.multiclock.timer.TimerEngine
import com.icegps.multiclock.timer.TimerIntents
import com.icegps.multiclock.timer.TimerMode
import com.icegps.multiclock.timer.TimerState
import com.icegps.multiclock.timer.TimerStatus
import com.icegps.multiclock.timer.TimerStore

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
        val tools = settings.timerToolsEnabled
        val timer = if (tools) TimerStore.load(context) else null
        val timerSlot = settings.clockCount - 1

        val layout = when (arrangement) {
            LayoutPolicy.Arrangement.ROW -> if (tools) R.layout.widget_row_tools else R.layout.widget_row
            LayoutPolicy.Arrangement.GRID -> if (tools) R.layout.widget_grid_tools else R.layout.widget_grid
            LayoutPolicy.Arrangement.STACK -> if (tools) R.layout.widget_stack_tools else R.layout.widget_stack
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
            val timerState = timer?.takeIf { index == timerSlot && it.mode != TimerMode.NONE }
            val child = if (timerState != null) {
                timerCell(
                    context = localized,
                    appWidgetId = appWidgetId,
                    state = timerState,
                    sizes = sizes,
                    clockCount = settings.clockCount,
                    arrangement = arrangement,
                    widthDp = widthDp,
                    heightDp = heightDp,
                    showSeconds = settings.showSeconds,
                    liftDate = liftDate,
                )
            } else {
                val explicitZone = if (index == 0) null else settings.zoneIdForClock(index, systemZone)
                val labelZone = explicitZone ?: systemZone
                val city = ZoneCatalog.cityName(labelZone, locale)
                val dateText = ClockFormats.formatZoned(
                    locale,
                    datePattern,
                    labelZone,
                    System.currentTimeMillis(),
                )
                cell(
                    context = localized,
                    city = city,
                    zoneId = explicitZone,
                    timePattern = timePattern,
                    dateText = dateText,
                    sizes = sizes,
                    pending = pending,
                    liftDate = liftDate,
                )
            }
            root.addView(slots[index], child)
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
        if (tools) {
            root.setOnClickPendingIntent(
                R.id.tool_stopwatch,
                TimerIntents.widget(context, appWidgetId, TimerIntents.OP_STOPWATCH),
            )
            root.setOnClickPendingIntent(
                R.id.tool_countdown,
                TimerIntents.widget(context, appWidgetId, TimerIntents.OP_COUNTDOWN),
            )
            root.setOnClickPendingIntent(
                R.id.tool_pomodoro,
                TimerIntents.widget(context, appWidgetId, TimerIntents.OP_POMODORO),
            )
            root.setOnClickPendingIntent(R.id.tool_settings, pending)
        }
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

    private fun timerCell(
        context: Context,
        appWidgetId: Int,
        state: TimerState,
        sizes: LayoutPolicy.TextSizes,
        clockCount: Int,
        arrangement: LayoutPolicy.Arrangement,
        widthDp: Int,
        heightDp: Int,
        showSeconds: Boolean,
        liftDate: Boolean,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_timer_cell)
        val nowWall = System.currentTimeMillis()
        val shown = TimerEngine.shownMillis(state, nowWall)
        val wide = shown >= 3_600_000L || state.durationMillis >= 3_600_000L
        val timeSp = if (wide && !showSeconds) {
            LayoutPolicy.textSizes(clockCount, arrangement, widthDp, heightDp, showSeconds = true).timeSp
        } else {
            sizes.timeSp
        }
        views.setTextViewText(R.id.city, timerTitle(context, state))
        views.setTextViewText(R.id.date, timerStatus(context, state))
        views.setTextViewTextSize(R.id.city, TypedValue.COMPLEX_UNIT_SP, sizes.citySp)
        views.setTextViewTextSize(R.id.time, TypedValue.COMPLEX_UNIT_SP, timeSp)
        views.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_SP, sizes.dateSp)
        val countDown = when (state.mode) {
            TimerMode.COUNTDOWN -> true
            TimerMode.POMODORO -> state.everStarted
            else -> false
        }
        val base = TimerEngine.chronometerBase(shown, SystemClock.elapsedRealtime(), countDown)
        views.setChronometer(R.id.time, base, "%s", state.running && !state.finished)
        views.setChronometerCountDown(R.id.time, countDown)
        if (liftDate) liftDateLine(views, sizes.dateSp)
        val digits = TimerIntents.widget(context, appWidgetId, TimerIntents.OP_DIGITS)
        views.setOnClickPendingIntent(R.id.cell, digits)
        views.setOnClickPendingIntent(R.id.city, digits)
        views.setOnClickPendingIntent(R.id.time, digits)
        views.setOnClickPendingIntent(R.id.date, digits)
        views.setOnClickPendingIntent(
            R.id.timer_close,
            TimerIntents.widget(context, appWidgetId, TimerIntents.OP_DISMISS),
        )
        val adjusters = if (TimerEngine.showsAdjusters(state)) View.VISIBLE else View.GONE
        views.setViewVisibility(R.id.timer_minus, adjusters)
        views.setViewVisibility(R.id.timer_plus, adjusters)
        views.setOnClickPendingIntent(
            R.id.timer_minus,
            TimerIntents.widget(context, appWidgetId, TimerIntents.OP_MINUS),
        )
        views.setOnClickPendingIntent(
            R.id.timer_plus,
            TimerIntents.widget(context, appWidgetId, TimerIntents.OP_PLUS),
        )
        views.setContentDescription(R.id.cell, timerTitle(context, state))
        return views
    }

    private fun timerTitle(context: Context, state: TimerState): String = when (state.mode) {
        TimerMode.STOPWATCH -> context.getString(R.string.title_stopwatch)
        TimerMode.COUNTDOWN -> context.getString(R.string.title_countdown)
        TimerMode.POMODORO -> context.getString(R.string.title_pomodoro, state.round)
        TimerMode.NONE -> ""
    }

    private fun timerStatus(context: Context, state: TimerState): String {
        val minutes = (state.durationMillis / 60_000L).toInt().coerceAtLeast(1)
        return when (TimerEngine.status(state)) {
            TimerStatus.TAP_TO_START -> context.getString(R.string.status_tap)
            TimerStatus.PAUSED -> context.getString(R.string.status_paused)
            TimerStatus.RUNNING -> context.getString(R.string.status_running)
            TimerStatus.FOCUS -> context.getString(R.string.status_focus)
            TimerStatus.BREAK -> context.getString(R.string.status_break, minutes)
            TimerStatus.LONG_BREAK -> context.getString(R.string.status_long, minutes)
            TimerStatus.TIMES_UP -> context.getString(R.string.status_done)
        }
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

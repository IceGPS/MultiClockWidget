package com.icegps.multiclock.timer

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import com.icegps.multiclock.MainActivity
import com.icegps.multiclock.R
import com.icegps.multiclock.data.ClockPreferences
import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.data.withClockLanguage
import com.icegps.multiclock.widget.WidgetUpdater

/**
 * One timer for every widget. The last clock becomes the timer; clock 1 stays
 * on the phone's zone. There is no 1-clock layout. ＋ and － change this run
 * only. The settings default is a different file.
 */
object TimerRuntime {
    const val EXTRA_REQUEST_NOTIFICATION = "com.icegps.multiclock.extra.TIMER_NOTIFICATION"

    private const val TAG = "MultiClock"

    fun onIntent(context: Context, intent: Intent) {
        val op = intent.getIntExtra(TimerIntents.EXTRA_OP, 0)
        when (op) {
            TimerIntents.OP_ALARM, TimerIntents.OP_REVERT -> WidgetUpdater.refreshAll(context)
            TimerIntents.OP_STOP_ALERT -> TimerAlertService.stop(context)
            else -> {
                applyUser(context, op)
                WidgetUpdater.refreshAll(context)
            }
        }
    }

    /** Catch up a phase that ended while the process was dead, then arm the next alarm. */
    fun reconcile(context: Context) {
        val settings = ClockPreferences.load(context)
        val before = TimerStore.load(context)
        if (!settings.timerToolsEnabled) {
            if (before.mode != TimerMode.NONE) {
                TimerStore.save(context, TimerEngine.cleared())
                cancelAlarms(context)
                TimerAlertService.stop(context)
            }
            return
        }
        val now = System.currentTimeMillis()
        val config = settings.toTimerConfig()
        val caught = TimerEngine.catchUp(before, config, now)
        val revert = TimerEngine.shouldRevert(caught, now)
        val next = if (revert) TimerEngine.cleared() else caught
        if (next != before) TimerStore.save(context, next)
        schedule(context, next)
        if (!revert && next != before) {
            val kind = TimerEngine.alertKind(before, caught)
            if (kind != AlertKind.NONE) alert(context, before, kind)
        }
    }

    /** Restores alarms after process start without ringing. A due alarm is delivered immediately. */
    fun ensureScheduled(context: Context) {
        val settings = ClockPreferences.load(context)
        if (!settings.timerToolsEnabled) return
        schedule(context, TimerStore.load(context))
    }

    private fun applyUser(context: Context, op: Int) {
        val settings = ClockPreferences.load(context)
        if (!settings.timerToolsEnabled && op != TimerIntents.OP_DISMISS) return
        if (op == TimerIntents.OP_STOPWATCH || op == TimerIntents.OP_COUNTDOWN || op == TimerIntents.OP_POMODORO) {
            maybeAskNotification(context)
        }
        val config = settings.toTimerConfig()
        val now = System.currentTimeMillis()
        val before = TimerStore.load(context)
        val after = when (op) {
            TimerIntents.OP_STOPWATCH -> select(before, TimerMode.STOPWATCH, config)
            TimerIntents.OP_COUNTDOWN -> select(before, TimerMode.COUNTDOWN, config)
            TimerIntents.OP_POMODORO -> select(before, TimerMode.POMODORO, config)
            TimerIntents.OP_DIGITS -> TimerEngine.onDigits(before, config, now)
            TimerIntents.OP_PLUS -> TimerEngine.adjustCountdown(before, TimerEngine.STEP_MILLIS, now)
            TimerIntents.OP_MINUS -> TimerEngine.adjustCountdown(before, -TimerEngine.STEP_MILLIS, now)
            TimerIntents.OP_DISMISS -> TimerEngine.cleared()
            else -> return
        }
        if (after == before) return
        TimerStore.save(context, after)
        val kind = TimerEngine.alertKind(before, after)
        val replaced = after.mode == TimerMode.NONE || after.mode != before.mode || (before.finished && !after.finished)
        if (kind != AlertKind.NONE) {
            alert(context, before, kind)
        } else if (replaced) {
            TimerAlertService.stop(context)
        }
    }

    private fun select(current: TimerState, mode: TimerMode, config: TimerConfig): TimerState {
        if (current.mode == mode && !current.finished) return current
        return TimerEngine.arm(mode, config)
    }

    private fun alert(context: Context, before: TimerState, kind: AlertKind) {
        val localized = context.withClockLanguage(ClockPreferences.load(context).languageTag)
        val (title, text) = when {
            kind == AlertKind.BREAK_CUE -> {
                localized.getString(R.string.alert_break_title) to localized.getString(R.string.alert_break_text)
            }
            before.mode == TimerMode.COUNTDOWN -> {
                localized.getString(R.string.alert_countdown_title) to localized.getString(R.string.alert_countdown_text)
            }
            else -> {
                localized.getString(R.string.alert_focus_title) to localized.getString(R.string.alert_focus_text)
            }
        }
        TimerAlertService.start(context, kind, title, text)
    }

    private fun maybeAskNotification(context: Context) {
        if (Build.VERSION.SDK_INT < 33) return
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (granted || TimerStore.notificationAsked(context)) return
        TimerStore.markNotificationAsked(context)
        val open = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_REQUEST_NOTIFICATION, true)
        }
        runCatching { context.startActivity(open) }
            .onFailure { Log.w(TAG, "Notification permission screen did not open", it) }
    }

    private fun schedule(context: Context, state: TimerState) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        cancelAlarms(context)
        TimerEngine.endWall(state)?.let { at ->
            arm(alarmManager, at, TimerIntents.alarm(context, TimerIntents.OP_ALARM))
        }
        TimerEngine.revertWall(state)?.let { at ->
            arm(alarmManager, at, TimerIntents.alarm(context, TimerIntents.OP_REVERT))
        }
    }

    private fun arm(alarmManager: AlarmManager, triggerAt: Long, pending: android.app.PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        } catch (error: SecurityException) {
            Log.w(TAG, "Exact timer alarm not allowed; using an inexact one", error)
            runCatching { alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending) }
        }
    }

    private fun cancelAlarms(context: Context) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        alarmManager.cancel(TimerIntents.alarm(context, TimerIntents.OP_ALARM))
        alarmManager.cancel(TimerIntents.alarm(context, TimerIntents.OP_REVERT))
    }
}

fun ClockSettings.toTimerConfig(): TimerConfig = TimerConfig(
    countdownMillis = (countdownMinutes * 60_000L + countdownSeconds * 1_000L)
        .coerceAtLeast(TimerEngine.MIN_COUNTDOWN_MILLIS),
    focusMillis = pomodoroWorkMinutes.coerceAtLeast(1) * 60_000L,
    breakMillis = pomodoroBreakMinutes.coerceAtLeast(1) * 60_000L,
    longBreakMillis = pomodoroLongBreakMinutes.coerceAtLeast(1) * 60_000L,
)

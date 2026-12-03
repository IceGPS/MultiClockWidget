package com.icegps.multiclock.timer

import android.content.Context

/** Run state, separate from the settings file so saving a city does not clear it. */
object TimerStore {
    const val FILE = "multiclock_timer"

    private const val KEY_MODE = "mode"
    private const val KEY_RUNNING = "running"
    private const val KEY_FINISHED = "finished"
    private const val KEY_PHASE = "phase"
    private const val KEY_ROUND = "round"
    private const val KEY_START = "start_wall"
    private const val KEY_PAUSE_ACC = "pause_accum"
    private const val KEY_PAUSE_WALL = "pause_wall"
    private const val KEY_DURATION = "duration"
    private const val KEY_FINISHED_WALL = "finished_wall"
    private const val KEY_EVER = "ever_started"
    private const val KEY_NOTIF_ASKED = "notification_asked"

    fun load(context: Context): TimerState {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_MODE)) return TimerState()
        val mode = prefs.getString(KEY_MODE, null).toMode()
        val phase = prefs.getString(KEY_PHASE, null).toPhase()
        return TimerState(
            mode = mode,
            running = prefs.getBoolean(KEY_RUNNING, false),
            finished = prefs.getBoolean(KEY_FINISHED, false),
            phase = phase,
            round = prefs.getInt(KEY_ROUND, 1).coerceAtLeast(1),
            startWallMillis = prefs.getLong(KEY_START, 0L),
            accumulatedPauseMillis = prefs.getLong(KEY_PAUSE_ACC, 0L),
            pauseWallMillis = prefs.getLong(KEY_PAUSE_WALL, 0L),
            durationMillis = prefs.getLong(KEY_DURATION, 0L),
            finishedWallMillis = prefs.getLong(KEY_FINISHED_WALL, 0L),
            everStarted = prefs.getBoolean(KEY_EVER, false),
        )
    }

    fun save(context: Context, state: TimerState) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_MODE, state.mode.name)
            .putBoolean(KEY_RUNNING, state.running)
            .putBoolean(KEY_FINISHED, state.finished)
            .putString(KEY_PHASE, state.phase.name)
            .putInt(KEY_ROUND, state.round)
            .putLong(KEY_START, state.startWallMillis)
            .putLong(KEY_PAUSE_ACC, state.accumulatedPauseMillis)
            .putLong(KEY_PAUSE_WALL, state.pauseWallMillis)
            .putLong(KEY_DURATION, state.durationMillis)
            .putLong(KEY_FINISHED_WALL, state.finishedWallMillis)
            .putBoolean(KEY_EVER, state.everStarted)
            .commit()
    }

    fun notificationAsked(context: Context): Boolean {
        return context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getBoolean(KEY_NOTIF_ASKED, false)
    }

    fun markNotificationAsked(context: Context) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_NOTIF_ASKED, true)
            .commit()
    }

    private fun String?.toMode(): TimerMode {
        return runCatching { TimerMode.valueOf(this ?: return TimerMode.NONE) }.getOrDefault(TimerMode.NONE)
    }

    private fun String?.toPhase(): PomodoroPhase {
        return runCatching { PomodoroPhase.valueOf(this ?: return PomodoroPhase.FOCUS) }
            .getOrDefault(PomodoroPhase.FOCUS)
    }
}

package com.icegps.multiclock.timer

/**
 * One global timer. The app only places 2 or 4 clocks, so the timer occupies
 * the last slot (clock 2 or clock 4). Clock 1 stays on the phone's time zone.
 * There is no 1-clock layout.
 *
 * Pomodoro rings at each phase boundary and the next phase starts immediately.
 * A finished countdown returns to the city [REVERT_AFTER_MILLIS] later unless
 * it is dismissed first. ＋ and － change only this run.
 */
enum class TimerMode { NONE, STOPWATCH, COUNTDOWN, POMODORO }

enum class PomodoroPhase { FOCUS, BREAK, LONG_BREAK }

enum class TimerStatus {
    TAP_TO_START,
    PAUSED,
    RUNNING,
    FOCUS,
    BREAK,
    LONG_BREAK,
    TIMES_UP,
}

/** What just ended. Playback decides the ringtone; vibrate-only still uses the kind. */
enum class AlertKind { NONE, ALARM, BREAK_CUE }

data class TimerConfig(
    val countdownMillis: Long,
    val focusMillis: Long,
    val breakMillis: Long,
    val longBreakMillis: Long,
    val roundsBeforeLongBreak: Int = 4,
)

data class TimerState(
    val mode: TimerMode = TimerMode.NONE,
    val running: Boolean = false,
    val finished: Boolean = false,
    val phase: PomodoroPhase = PomodoroPhase.FOCUS,
    val round: Int = 1,
    val startWallMillis: Long = 0,
    val accumulatedPauseMillis: Long = 0,
    val pauseWallMillis: Long = 0,
    val durationMillis: Long = 0,
    val finishedWallMillis: Long = 0,
    val everStarted: Boolean = false,
)

object TimerEngine {
    const val REVERT_AFTER_MILLIS = 60_000L
    const val MIN_COUNTDOWN_MILLIS = 60_000L
    const val STEP_MILLIS = 60_000L

    fun cleared(): TimerState = TimerState()

    fun arm(mode: TimerMode, config: TimerConfig): TimerState {
        val duration = when (mode) {
            TimerMode.COUNTDOWN -> config.countdownMillis.coerceAtLeast(MIN_COUNTDOWN_MILLIS)
            TimerMode.POMODORO -> config.focusMillis.coerceAtLeast(MIN_COUNTDOWN_MILLIS)
            else -> 0L
        }
        return TimerState(mode = mode, phase = PomodoroPhase.FOCUS, round = 1, durationMillis = duration)
    }

    fun onDigits(state: TimerState, config: TimerConfig, nowWall: Long): TimerState {
        if (state.mode == TimerMode.NONE || state.finished) return state
        if (!state.everStarted) {
            return state.copy(
                running = true,
                everStarted = true,
                startWallMillis = nowWall,
                accumulatedPauseMillis = 0,
                pauseWallMillis = 0,
            )
        }
        if (state.mode == TimerMode.POMODORO) return advance(state, config, nowWall)
        if (state.running) return state.copy(running = false, pauseWallMillis = nowWall)
        val pausedFor = (nowWall - state.pauseWallMillis).coerceAtLeast(0)
        return state.copy(
            running = true,
            accumulatedPauseMillis = state.accumulatedPauseMillis + pausedFor,
            pauseWallMillis = 0,
        )
    }

    /** Phase or countdown reached its end. The next pomodoro phase starts at [nowWall]. */
    fun catchUp(state: TimerState, config: TimerConfig, nowWall: Long): TimerState {
        if (!state.running || state.mode == TimerMode.NONE || state.mode == TimerMode.STOPWATCH) return state
        val end = endWall(state) ?: return state
        if (nowWall < end) return state
        return if (state.mode == TimerMode.COUNTDOWN) finish(state, end) else advance(state, config, nowWall)
    }

    fun adjustCountdown(state: TimerState, deltaMillis: Long, nowWall: Long): TimerState {
        if (state.mode != TimerMode.COUNTDOWN || state.running || state.finished) return state
        if (!state.everStarted) {
            return state.copy(durationMillis = (state.durationMillis + deltaMillis).coerceAtLeast(MIN_COUNTDOWN_MILLIS))
        }
        val ran = ranMillis(state, nowWall)
        val remaining = (state.durationMillis - ran).coerceAtLeast(0)
        val adjusted = (remaining + deltaMillis).coerceAtLeast(MIN_COUNTDOWN_MILLIS)
        return state.copy(durationMillis = ran + adjusted)
    }

    fun elapsed(state: TimerState, nowWall: Long): Long {
        if (state.mode != TimerMode.STOPWATCH || !state.everStarted) return 0
        return ranMillis(state, nowWall)
    }

    fun remaining(state: TimerState, nowWall: Long): Long {
        if (state.mode == TimerMode.STOPWATCH || state.mode == TimerMode.NONE || state.finished) return 0
        if (!state.everStarted) return state.durationMillis
        return (state.durationMillis - ranMillis(state, nowWall)).coerceAtLeast(0)
    }

    fun shownMillis(state: TimerState, nowWall: Long): Long = when {
        state.mode == TimerMode.POMODORO && !state.everStarted -> 0L
        state.mode == TimerMode.STOPWATCH -> elapsed(state, nowWall)
        state.mode == TimerMode.COUNTDOWN || state.mode == TimerMode.POMODORO -> remaining(state, nowWall)
        else -> 0L
    }

    /**
     * One cue for the boundary that just happened. Countdown completion and the
     * end of a focus phase use [AlertKind.ALARM]. The end of a short or long
     * break uses [AlertKind.BREAK_CUE]. Stopwatch has no alert.
     */
    fun alertKind(before: TimerState, after: TimerState): AlertKind {
        if (before.mode == TimerMode.COUNTDOWN && !before.finished && after.finished) {
            return AlertKind.ALARM
        }
        if (before.mode == TimerMode.POMODORO &&
            after.mode == TimerMode.POMODORO &&
            before.phase != after.phase
        ) {
            return if (before.phase == PomodoroPhase.FOCUS) AlertKind.ALARM else AlertKind.BREAK_CUE
        }
        return AlertKind.NONE
    }

    fun countsDown(state: TimerState): Boolean = state.mode == TimerMode.COUNTDOWN || state.mode == TimerMode.POMODORO

    fun chronometerBase(shownMillis: Long, nowElapsedRealtime: Long, countDown: Boolean): Long {
        return if (countDown) nowElapsedRealtime + shownMillis else nowElapsedRealtime - shownMillis
    }

    fun endWall(state: TimerState): Long? {
        if (!state.running || !state.everStarted) return null
        if (state.mode == TimerMode.NONE || state.mode == TimerMode.STOPWATCH) return null
        return state.startWallMillis + state.accumulatedPauseMillis + state.durationMillis
    }

    fun revertWall(state: TimerState): Long? {
        if (!state.finished || state.mode != TimerMode.COUNTDOWN) return null
        return state.finishedWallMillis + REVERT_AFTER_MILLIS
    }

    fun shouldRevert(state: TimerState, nowWall: Long): Boolean {
        val at = revertWall(state) ?: return false
        return nowWall >= at
    }

    fun status(state: TimerState): TimerStatus = when {
        state.mode == TimerMode.NONE -> TimerStatus.TAP_TO_START
        state.finished -> TimerStatus.TIMES_UP
        !state.everStarted -> TimerStatus.TAP_TO_START
        !state.running -> TimerStatus.PAUSED
        state.mode == TimerMode.STOPWATCH -> TimerStatus.RUNNING
        state.mode == TimerMode.COUNTDOWN -> TimerStatus.RUNNING
        state.phase == PomodoroPhase.BREAK -> TimerStatus.BREAK
        state.phase == PomodoroPhase.LONG_BREAK -> TimerStatus.LONG_BREAK
        else -> TimerStatus.FOCUS
    }

    fun showsAdjusters(state: TimerState): Boolean {
        return state.mode == TimerMode.COUNTDOWN && !state.running && !state.finished
    }

    private fun finish(state: TimerState, atWall: Long): TimerState {
        return state.copy(running = false, finished = true, finishedWallMillis = atWall, pauseWallMillis = 0)
    }

    private fun advance(state: TimerState, config: TimerConfig, nowWall: Long): TimerState {
        val next = nextPhase(state, config)
        return state.copy(
            phase = next.phase,
            round = next.round,
            durationMillis = next.durationMillis.coerceAtLeast(MIN_COUNTDOWN_MILLIS),
            running = true,
            everStarted = true,
            finished = false,
            startWallMillis = nowWall,
            accumulatedPauseMillis = 0,
            pauseWallMillis = 0,
        )
    }

    private fun nextPhase(state: TimerState, config: TimerConfig): TimerState {
        if (state.phase == PomodoroPhase.FOCUS) {
            val longBreak = state.round % config.roundsBeforeLongBreak == 0
            return if (longBreak) {
                state.copy(phase = PomodoroPhase.LONG_BREAK, durationMillis = config.longBreakMillis)
            } else {
                state.copy(phase = PomodoroPhase.BREAK, durationMillis = config.breakMillis)
            }
        }
        return state.copy(
            phase = PomodoroPhase.FOCUS,
            round = state.round + 1,
            durationMillis = config.focusMillis,
        )
    }

    private fun ranMillis(state: TimerState, nowWall: Long): Long {
        if (!state.everStarted) return 0
        val end = if (state.running) nowWall else state.pauseWallMillis
        return ((end - state.startWallMillis) - state.accumulatedPauseMillis).coerceAtLeast(0)
    }
}

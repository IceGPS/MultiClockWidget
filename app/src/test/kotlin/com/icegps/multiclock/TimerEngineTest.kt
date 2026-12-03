package com.icegps.multiclock

import com.icegps.multiclock.timer.AlertKind
import com.icegps.multiclock.timer.PomodoroPhase
import com.icegps.multiclock.timer.TimerConfig
import com.icegps.multiclock.timer.TimerEngine
import com.icegps.multiclock.timer.TimerMode
import com.icegps.multiclock.timer.TimerStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimerEngineTest {
    private val config = TimerConfig(
        countdownMillis = 5 * 60_000L,
        focusMillis = 25 * 60_000L,
        breakMillis = 5 * 60_000L,
        longBreakMillis = 15 * 60_000L,
    )

    @Test
    fun stopwatchStartsPausesAndResumesFromWallClock() {
        val armed = TimerEngine.arm(TimerMode.STOPWATCH, config)
        assertEquals(0L, TimerEngine.elapsed(armed, 10_000))
        val started = TimerEngine.onDigits(armed, config, 1_000)
        assertEquals(3_000L, TimerEngine.elapsed(started, 4_000))
        val paused = TimerEngine.onDigits(started, config, 4_000)
        assertFalse(paused.running)
        assertEquals(3_000L, TimerEngine.elapsed(paused, 9_000))
        val resumed = TimerEngine.onDigits(paused, config, 9_000)
        assertEquals(4_000L, TimerEngine.elapsed(resumed, 10_000))
        assertEquals(TimerStatus.RUNNING, TimerEngine.status(resumed))
        assertEquals(TimerStatus.PAUSED, TimerEngine.status(paused))
    }

    @Test
    fun countdownRemainingFreezesWhilePaused() {
        val started = TimerEngine.onDigits(TimerEngine.arm(TimerMode.COUNTDOWN, config), config, 0)
        assertEquals(4 * 60_000L, TimerEngine.remaining(started, 60_000))
        val paused = TimerEngine.onDigits(started, config, 60_000)
        assertEquals(4 * 60_000L, TimerEngine.remaining(paused, 120_000))
        val resumed = TimerEngine.onDigits(paused, config, 90_000)
        assertEquals(3 * 60_000L, TimerEngine.remaining(resumed, 150_000))
    }

    @Test
    fun pomodoroTakesALongBreakAfterFourFocusRoundsThenContinues() {
        var state = TimerEngine.onDigits(TimerEngine.arm(TimerMode.POMODORO, config), config, 0)
        assertEquals(PomodoroPhase.FOCUS, state.phase)
        assertEquals(1, state.round)
        repeat(4) { index ->
            val focusEnd = TimerEngine.endWall(state)!!
            state = TimerEngine.catchUp(state, config, focusEnd)
            if (index < 3) {
                assertEquals(PomodoroPhase.BREAK, state.phase)
                assertEquals(index + 1, state.round)
            } else {
                assertEquals(PomodoroPhase.LONG_BREAK, state.phase)
                assertEquals(4, state.round)
            }
            assertTrue(state.running)
            val breakEnd = TimerEngine.endWall(state)!!
            state = TimerEngine.catchUp(state, config, breakEnd)
            assertEquals(PomodoroPhase.FOCUS, state.phase)
            assertEquals(index + 2, state.round)
        }
        assertEquals(5, state.round)
    }

    @Test
    fun pomodoroTapEndsTheRoundAndStartsTheNextPhase() {
        val started = TimerEngine.onDigits(TimerEngine.arm(TimerMode.POMODORO, config), config, 0)
        val skipped = TimerEngine.onDigits(started, config, 1_000)
        assertEquals(PomodoroPhase.BREAK, skipped.phase)
        assertTrue(skipped.running)
        assertEquals(0L, TimerEngine.elapsed(skipped, 1_000))
        assertEquals(config.breakMillis, skipped.durationMillis)
    }

    @Test
    fun countdownRevertsOneMinuteAfterItFinishes() {
        val started = TimerEngine.onDigits(TimerEngine.arm(TimerMode.COUNTDOWN, config), config, 0)
        val done = TimerEngine.catchUp(started, config, config.countdownMillis)
        assertTrue(done.finished)
        assertEquals(TimerStatus.TIMES_UP, TimerEngine.status(done))
        assertFalse(TimerEngine.shouldRevert(done, config.countdownMillis + 59_999))
        assertTrue(TimerEngine.shouldRevert(done, config.countdownMillis + 60_000))
    }

    @Test
    fun rebootUsesWallClockSoElapsedDoesNotDependOnElapsedRealtime() {
        val started = TimerEngine.onDigits(TimerEngine.arm(TimerMode.STOPWATCH, config), config, 5_000)
        val afterReboot = 5_000L + 80_000L
        assertEquals(80_000L, TimerEngine.elapsed(started, afterReboot))
        val base = TimerEngine.chronometerBase(
            shownMillis = 80_000L,
            nowElapsedRealtime = 12_000L,
            countDown = false,
        )
        assertEquals(12_000 - 80_000L, base)
        val countdown = TimerEngine.onDigits(TimerEngine.arm(TimerMode.COUNTDOWN, config), config, 0)
        val remaining = TimerEngine.remaining(countdown, 30_000)
        assertEquals(12_000 + remaining, TimerEngine.chronometerBase(remaining, 12_000, countDown = true))
    }

    @Test
    fun countdownAdjustClampsAtOneMinuteAndDoesNotChangeTheDefault() {
        val armed = TimerEngine.arm(TimerMode.COUNTDOWN, config)
        assertEquals(5 * 60_000L, armed.durationMillis)
        val longer = TimerEngine.adjustCountdown(armed, TimerEngine.STEP_MILLIS, 0)
        val shortest = TimerEngine.adjustCountdown(armed, -TimerEngine.STEP_MILLIS * 10, 0)
        assertEquals(6 * 60_000L, longer.durationMillis)
        assertEquals(TimerEngine.MIN_COUNTDOWN_MILLIS, shortest.durationMillis)
        assertEquals(5 * 60_000L, config.countdownMillis)

        val started = TimerEngine.onDigits(armed, config, 0)
        val paused = TimerEngine.onDigits(started, config, 4 * 60_000L)
        assertEquals(60_000L, TimerEngine.remaining(paused, 4 * 60_000L))
        val stillOne = TimerEngine.adjustCountdown(paused, -TimerEngine.STEP_MILLIS, 9 * 60_000L)
        assertEquals(60_000L, TimerEngine.remaining(stillOne, 9 * 60_000L))
        val two = TimerEngine.adjustCountdown(paused, TimerEngine.STEP_MILLIS, 9 * 60_000L)
        assertEquals(2 * 60_000L, TimerEngine.remaining(two, 9 * 60_000L))
        assertFalse(TimerEngine.showsAdjusters(started))
        assertTrue(TimerEngine.showsAdjusters(paused))
        assertEquals(5 * 60_000L, config.countdownMillis)
        assertEquals(started.durationMillis, TimerEngine.adjustCountdown(started, TimerEngine.STEP_MILLIS, 1_000).durationMillis)
    }

    @Test
    fun pomodoroIdleShowsZeroUntilStarted() {
        val armed = TimerEngine.arm(TimerMode.POMODORO, config)
        assertEquals(0L, TimerEngine.shownMillis(armed, 0))
        val started = TimerEngine.onDigits(armed, config, 0)
        assertEquals(config.focusMillis, TimerEngine.shownMillis(started, 0))
    }

    @Test
    fun alertKindFollowsThePhaseThatEnded() {
        val countdown = TimerEngine.onDigits(TimerEngine.arm(TimerMode.COUNTDOWN, config), config, 0)
        val done = TimerEngine.catchUp(countdown, config, config.countdownMillis)
        assertEquals(AlertKind.ALARM, TimerEngine.alertKind(countdown, done))

        val focus = TimerEngine.onDigits(TimerEngine.arm(TimerMode.POMODORO, config), config, 0)
        val brk = TimerEngine.onDigits(focus, config, 1_000)
        assertEquals(AlertKind.ALARM, TimerEngine.alertKind(focus, brk))
        val nextFocus = TimerEngine.catchUp(brk, config, TimerEngine.endWall(brk)!!)
        assertEquals(AlertKind.BREAK_CUE, TimerEngine.alertKind(brk, nextFocus))

        var round = focus
        repeat(3) {
            round = TimerEngine.catchUp(round, config, TimerEngine.endWall(round)!!)
            round = TimerEngine.catchUp(round, config, TimerEngine.endWall(round)!!)
        }
        val longBreak = TimerEngine.catchUp(round, config, TimerEngine.endWall(round)!!)
        assertEquals(PomodoroPhase.LONG_BREAK, longBreak.phase)
        assertEquals(AlertKind.ALARM, TimerEngine.alertKind(round, longBreak))
        val afterLong = TimerEngine.catchUp(longBreak, config, TimerEngine.endWall(longBreak)!!)
        assertEquals(AlertKind.BREAK_CUE, TimerEngine.alertKind(longBreak, afterLong))

        val watch = TimerEngine.onDigits(TimerEngine.arm(TimerMode.STOPWATCH, config), config, 0)
        val paused = TimerEngine.onDigits(watch, config, 1_000)
        assertEquals(AlertKind.NONE, TimerEngine.alertKind(watch, paused))
        assertEquals(AlertKind.NONE, TimerEngine.alertKind(done, done))
    }
}

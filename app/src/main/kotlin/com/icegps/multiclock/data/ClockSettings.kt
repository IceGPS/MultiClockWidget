package com.icegps.multiclock.data

/**
 * Shared clock configuration. Clock 1 is always the phone's current zone and is
 * not stored here. [extraZoneIds] holds clocks 2, 3, and 4, in that order.
 */
data class ClockSettings(
    val clockCount: Int,
    val use24Hour: Boolean,
    val extraZoneIds: List<String>,
    val notificationEnabled: Boolean,
    val languageTag: String = AppLanguages.FOLLOW_SYSTEM,
    val dateStyle: DateStyle = DateStyle.ABBREVIATED,
    val showSeconds: Boolean = false,
    val timerToolsEnabled: Boolean = true,
    val countdownMinutes: Int = 5,
    val countdownSeconds: Int = 0,
    val pomodoroWorkMinutes: Int = 25,
    val pomodoroBreakMinutes: Int = 5,
    val pomodoroLongBreakMinutes: Int = 15,
    val timerSoundEnabled: Boolean = true,
    val alarmRingtoneUri: String = "",
) {
    fun zoneIdForClock(index: Int, systemZoneId: String): String {
        if (index <= 0) return systemZoneId
        val fallback = DEFAULT_EXTRA_ZONES[(index - 1) % DEFAULT_EXTRA_ZONES.size]
        return extraZoneIds.getOrElse(index - 1) { fallback }
    }

    companion object {
        const val COUNT_TWO = 2
        const val COUNT_FOUR = 4

        val DEFAULT_EXTRA_ZONES: List<String> = listOf(
            "America/New_York",
            "Europe/London",
            "Asia/Tokyo",
        )

        fun normalizeCount(count: Int): Int = if (count >= COUNT_FOUR) COUNT_FOUR else COUNT_TWO

        fun normalizeMinutes(minutes: Int): Int = minutes.coerceIn(1, 180)

        fun normalizeSeconds(seconds: Int): Int = seconds.coerceIn(0, 59)
    }
}

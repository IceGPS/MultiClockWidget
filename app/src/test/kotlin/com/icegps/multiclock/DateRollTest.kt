package com.icegps.multiclock

import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.data.DateRoll
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class DateRollTest {
    @Test
    fun alarmIsTheEarliestLocalMidnightPlusAFewSeconds() {
        val now = Instant.parse("2026-12-03T15:00:00Z").toEpochMilli()
        val shanghaiMidnight = Instant.parse("2026-12-03T16:00:00Z").toEpochMilli()
        val trigger = DateRoll.earliestNextMidnightMillis(
            zoneIds = listOf("Asia/Shanghai", "America/New_York", "Not/AZone"),
            nowMillis = now,
            fallbackZoneId = "UTC",
        )
        assertEquals(shanghaiMidnight + DateRoll.SLACK_MILLIS, trigger)
        assertEquals(5_000L, DateRoll.SLACK_MILLIS)
    }

    @Test
    fun twoClocksOnlyIncludeTheSystemZoneAndTheSecondCity() {
        val settings = ClockSettings(
            clockCount = ClockSettings.COUNT_TWO,
            use24Hour = true,
            extraZoneIds = listOf("Europe/London", "Asia/Tokyo", "America/New_York"),
            notificationEnabled = false,
        )
        assertEquals(
            listOf("Asia/Shanghai", "Europe/London"),
            DateRoll.zonesOnDisplay(settings, "Asia/Shanghai"),
        )
    }
}

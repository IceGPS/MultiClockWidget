package com.icegps.multiclock

import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.data.ZoneEntry
import com.icegps.multiclock.data.ZoneSearch
import com.icegps.multiclock.data.offsetLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ZoneAndSettingsTest {
    private val shanghai = ZoneEntry(
        id = "Asia/Shanghai",
        city = "上海",
        cityEn = "Shanghai",
        region = "中国",
        offsetLabel = "GMT+8",
    )

    @Test
    fun searchMatchesCityInEitherLanguageAndTheZoneId() {
        assertTrue(ZoneSearch.matches("上海", shanghai))
        assertTrue(ZoneSearch.matches("shang", shanghai))
        assertTrue(ZoneSearch.matches("Asia/Shang", shanghai))
        assertTrue(ZoneSearch.matches("中国", shanghai))
        assertTrue(ZoneSearch.matches("gmt+8", shanghai))
        assertTrue(ZoneSearch.matches("  ", shanghai))
        assertFalse(ZoneSearch.matches("Tokyo", shanghai))
    }

    @Test
    fun offsetLabelsUseGmt() {
        assertEquals("GMT+8", offsetLabel(8 * 3600))
        assertEquals("GMT-5", offsetLabel(-5 * 3600))
        assertEquals("GMT+5:30", offsetLabel(5 * 3600 + 30 * 60))
        assertEquals("GMT-3:30", offsetLabel(-(3 * 3600 + 30 * 60)))
        assertEquals("GMT+0", offsetLabel(0))
    }

    @Test
    fun clockCountIsOnlyTwoOrFour() {
        assertEquals(2, ClockSettings.normalizeCount(0))
        assertEquals(2, ClockSettings.normalizeCount(1))
        assertEquals(2, ClockSettings.normalizeCount(2))
        assertEquals(2, ClockSettings.normalizeCount(3))
        assertEquals(4, ClockSettings.normalizeCount(4))
        assertEquals(4, ClockSettings.normalizeCount(9))
    }

    @Test
    fun firstClockIsTheSystemZoneAndTheOthersUseStoredIds() {
        val settings = ClockSettings(
            clockCount = 4,
            use24Hour = true,
            extraZoneIds = listOf("Europe/London"),
            notificationEnabled = false,
        )
        assertEquals("Asia/Shanghai", settings.zoneIdForClock(0, "Asia/Shanghai"))
        assertEquals("Europe/London", settings.zoneIdForClock(1, "Asia/Shanghai"))
        assertEquals("Europe/London", settings.zoneIdForClock(2, "Asia/Shanghai"))
        assertEquals("Asia/Tokyo", settings.zoneIdForClock(3, "Asia/Shanghai"))
    }
}

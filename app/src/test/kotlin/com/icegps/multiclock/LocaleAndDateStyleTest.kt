package com.icegps.multiclock

import com.icegps.multiclock.data.AppLanguages
import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.data.DateStyle
import org.junit.Assert.assertEquals
import org.junit.Test

class LocaleAndDateStyleTest {
    @Test
    fun dateSkeletonsAreAbbreviatedOrFull() {
        assertEquals("EEEMMMd", DateStyle.ABBREVIATED.skeleton())
        assertEquals("EEEEMMMMd", DateStyle.FULL.skeleton())
    }

    @Test
    fun missingPreferencesFollowTheSystemAndUseAbbreviatedDates() {
        val fresh = ClockSettings(
            clockCount = ClockSettings.COUNT_TWO,
            use24Hour = true,
            extraZoneIds = ClockSettings.DEFAULT_EXTRA_ZONES,
            notificationEnabled = false,
        )
        assertEquals(AppLanguages.FOLLOW_SYSTEM, fresh.languageTag)
        assertEquals(DateStyle.ABBREVIATED, fresh.dateStyle)
        assertEquals(false, fresh.showSeconds)
        assertEquals(AppLanguages.FOLLOW_SYSTEM, AppLanguages.normalize(null))
        assertEquals(AppLanguages.FOLLOW_SYSTEM, AppLanguages.normalize("  "))
        assertEquals(DateStyle.ABBREVIATED, DateStyle.fromStored(null))
        assertEquals(DateStyle.ABBREVIATED, DateStyle.fromStored("abbreviated"))
        assertEquals("abbreviated", DateStyle.ABBREVIATED.stored())
    }

    @Test
    fun fullDateStyleRoundTripsAndUnknownValuesStayAbbreviated() {
        assertEquals(DateStyle.FULL, DateStyle.fromStored("full"))
        assertEquals("full", DateStyle.FULL.stored())
        assertEquals(DateStyle.ABBREVIATED, DateStyle.fromStored("wide"))
    }

    @Test
    fun manualLanguagesAreEnglishAndSimplifiedChineseInTheirOwnNames() {
        assertEquals(
            listOf("en" to "English", "zh-CN" to "简体中文"),
            AppLanguages.manual.map { it.tag to it.nativeName },
        )
        assertEquals("en", AppLanguages.normalize("en"))
        assertEquals("en", AppLanguages.normalize("en-GB"))
        assertEquals("zh-CN", AppLanguages.normalize("zh"))
        assertEquals("zh-CN", AppLanguages.normalize("zh-Hans"))
        assertEquals("zh-CN", AppLanguages.normalize("zh_CN"))
        assertEquals(AppLanguages.FOLLOW_SYSTEM, AppLanguages.normalize("fr"))
    }

    @Test
    fun chosenLanguageWinsOverTheSystemLocale() {
        val system = java.util.Locale.ENGLISH
        assertEquals(system, AppLanguages.localeFor(null, system))
        assertEquals(system, AppLanguages.localeFor("", system))
        assertEquals(java.util.Locale.forLanguageTag("zh-CN"), AppLanguages.localeFor("zh-CN", system))
        assertEquals(java.util.Locale.ENGLISH, AppLanguages.localeFor("en", java.util.Locale.forLanguageTag("zh-CN")))
    }

    @Test
    fun followSystemUsesThePhoneLocaleNotTheStaleAppLocale() {
        val system = java.util.Locale.ENGLISH
        val app = java.util.Locale.forLanguageTag("zh-CN")
        assertEquals(system, AppLanguages.resolveClockLocale("", system, app))
        assertEquals(java.util.Locale.ENGLISH, AppLanguages.resolveClockLocale("en", system, app))
        assertEquals(app, AppLanguages.resolveClockLocale("zh-CN", system, system))
    }

    @Test
    fun stalePlatformLocaleDoesNotReplaceTheNewChoice() {
        assertEquals(null, AppLanguages.adoptedPlatformTag("en", "zh-CN", "zh-CN"))
        assertEquals(null, AppLanguages.adoptedPlatformTag("", "zh-CN", "zh-CN"))
        assertEquals(null, AppLanguages.adoptedPlatformTag("en", null, "zh-CN"))
        assertEquals("en", AppLanguages.adoptedPlatformTag("zh-CN", "zh-CN", "en"))
    }
}

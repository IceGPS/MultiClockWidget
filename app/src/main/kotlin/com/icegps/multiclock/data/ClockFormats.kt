package com.icegps.multiclock.data

import android.text.format.DateFormat
import java.util.Locale

object ClockFormats {
    fun timePattern(locale: Locale, use24Hour: Boolean): String {
        val skeleton = if (use24Hour) "Hm" else "hma"
        return DateFormat.getBestDateTimePattern(locale, skeleton).ifBlank {
            if (use24Hour) "HH:mm" else "h:mm a"
        }
    }

    fun datePattern(locale: Locale, style: DateStyle): String {
        return DateFormat.getBestDateTimePattern(locale, style.skeleton()).ifBlank {
            if (style == DateStyle.FULL) "EEEE, MMMM d" else "EEE, MMM d"
        }
    }

    /** Weekday and month names come from [locale], not from the device default. */
    fun formatZoned(locale: Locale, pattern: String, zoneId: String, nowMillis: Long): String {
        val formatter = android.icu.text.SimpleDateFormat(pattern, locale)
        formatter.timeZone = android.icu.util.TimeZone.getTimeZone(zoneId)
        return formatter.format(nowMillis)
    }
}

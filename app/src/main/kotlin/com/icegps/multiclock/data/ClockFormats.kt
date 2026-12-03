package com.icegps.multiclock.data

import android.text.format.DateFormat
import java.util.Locale

object ClockFormats {
    fun timePattern(locale: Locale, use24Hour: Boolean, showSeconds: Boolean = false): String {
        val skeleton = when {
            use24Hour && showSeconds -> "Hms"
            use24Hour -> "Hm"
            showSeconds -> "hmsa"
            else -> "hma"
        }
        return DateFormat.getBestDateTimePattern(locale, skeleton).ifBlank {
            when {
                use24Hour && showSeconds -> "HH:mm:ss"
                use24Hour -> "HH:mm"
                showSeconds -> "h:mm:ss a"
                else -> "h:mm a"
            }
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

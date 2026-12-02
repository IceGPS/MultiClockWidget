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
}

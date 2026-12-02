package com.icegps.multiclock.data

import android.content.Context
import android.text.format.DateFormat
import java.util.Locale

object ClockFormats {
    fun timePattern(context: Context, use24Hour: Boolean): String {
        val locale = localeOf(context)
        val skeleton = if (use24Hour) "Hm" else "hma"
        return DateFormat.getBestDateTimePattern(locale, skeleton).ifBlank {
            if (use24Hour) "HH:mm" else "h:mm a"
        }
    }

    fun datePattern(context: Context): String {
        val locale = localeOf(context)
        return DateFormat.getBestDateTimePattern(locale, "EMMMd").ifBlank { "EEE, MMM d" }
    }

    private fun localeOf(context: Context): Locale {
        val locales = context.resources.configuration.locales
        return if (locales.isEmpty) Locale.getDefault() else locales[0]
    }
}

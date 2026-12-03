package com.icegps.multiclock.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import java.util.Locale

/** Phone locale. AppCompat does not overlay [Resources.getSystem], and it does overwrite [Locale.getDefault]. */
fun systemLocale(): Locale {
    val locales = Resources.getSystem().configuration.locales
    return if (locales.isEmpty) Locale.ENGLISH else locales[0]
}

fun Context.resolvedClockLocale(languageTag: String): Locale {
    val appLocales = resources.configuration.locales
    val appLocale = if (appLocales.isEmpty) systemLocale() else appLocales[0]
    return AppLanguages.resolveClockLocale(languageTag, systemLocale(), appLocale)
}

fun Context.withClockLanguage(languageTag: String): Context {
    val locale = resolvedClockLocale(languageTag)
    val config = Configuration(resources.configuration)
    config.setLocales(LocaleList(locale))
    config.setLayoutDirection(locale)
    return createConfigurationContext(config)
}

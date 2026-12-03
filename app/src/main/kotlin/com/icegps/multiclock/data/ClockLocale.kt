package com.icegps.multiclock.data

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

fun Context.withClockLanguage(languageTag: String): Context {
    val tag = AppLanguages.normalize(languageTag)
    if (tag.isEmpty()) return this
    val locale = Locale.forLanguageTag(tag)
    val config = Configuration(resources.configuration)
    config.setLocales(LocaleList(locale))
    config.setLayoutDirection(locale)
    return createConfigurationContext(config)
}

fun Context.clockLocale(): Locale {
    val locales = resources.configuration.locales
    return if (locales.isEmpty) Locale.getDefault() else locales[0]
}

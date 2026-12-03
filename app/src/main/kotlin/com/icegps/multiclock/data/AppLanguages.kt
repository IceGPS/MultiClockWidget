package com.icegps.multiclock.data

import java.util.Locale

/**
 * Languages this app has string resources for. Each manual choice is named in
 * that language. An empty tag means follow the system locale.
 */
object AppLanguages {
    const val FOLLOW_SYSTEM = ""

    data class Choice(val tag: String, val nativeName: String)

    val manual: List<Choice> = listOf(
        Choice("en", "English"),
        Choice("zh-CN", "简体中文"),
    )

    fun localeFor(tag: String?, system: Locale): Locale {
        return resolveClockLocale(tag, system, system)
    }

    /**
     * Follow system uses [systemLocale]. [appLocale] is the process configuration,
     * which can still be the previous per-app locale, so it is never the result.
     * An explicit tag is used as stored.
     */
    @Suppress("UNUSED_PARAMETER")
    fun resolveClockLocale(storedTag: String?, systemLocale: Locale, appLocale: Locale): Locale {
        val normalized = normalize(storedTag)
        if (normalized.isEmpty()) return systemLocale
        return Locale.forLanguageTag(normalized)
    }

    /**
     * The in-app preference wins while Android is still catching up. A platform
     * tag is adopted only when it is neither the preference nor the last tag
     * that actually landed in LocaleManager, which is a change from the system
     * per-app language page.
     */
    fun adoptedPlatformTag(pref: String, lastApplied: String?, platform: String): String? {
        if (lastApplied != null && platform != lastApplied && platform != pref) return platform
        return null
    }

    fun normalize(tag: String?): String {
        if (tag.isNullOrBlank()) return FOLLOW_SYSTEM
        val locale = Locale.forLanguageTag(tag.replace('_', '-'))
        return when (locale.language.lowercase(Locale.ROOT)) {
            "en" -> "en"
            "zh" -> "zh-CN"
            else -> FOLLOW_SYSTEM
        }
    }
}

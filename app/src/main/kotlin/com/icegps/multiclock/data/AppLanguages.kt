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
        val normalized = normalize(tag)
        return if (normalized.isEmpty()) system else Locale.forLanguageTag(normalized)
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

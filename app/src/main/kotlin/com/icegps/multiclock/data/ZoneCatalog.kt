package com.icegps.multiclock.data

import android.icu.text.TimeZoneNames
import android.icu.util.TimeZone
import java.time.Instant
import java.time.ZoneId
import java.util.Locale

object ZoneCatalog {
    @Volatile private var cacheKey: String? = null
    @Volatile private var cache: List<ZoneEntry> = emptyList()

    fun load(locale: Locale): List<ZoneEntry> {
        val key = locale.toLanguageTag()
        val cached = cache
        if (cacheKey == key && cached.isNotEmpty()) return cached
        val built = build(locale)
        cacheKey = key
        cache = built
        return built
    }

    fun cityName(zoneId: String, locale: Locale): String {
        val names = TimeZoneNames.getInstance(locale)
        val exemplar = names.getExemplarLocationName(zoneId)
        if (!exemplar.isNullOrBlank()) return exemplar
        val generic = names.getDisplayName(
            zoneId,
            TimeZoneNames.NameType.LONG_GENERIC,
            System.currentTimeMillis(),
        )
        if (!generic.isNullOrBlank()) return generic
        val tail = zoneId.substringAfterLast('/').replace('_', ' ')
        return tail.ifBlank { zoneId }
    }

    fun systemZoneId(): String = ZoneId.systemDefault().id

    private fun build(locale: Locale): List<ZoneEntry> {
        val names = TimeZoneNames.getInstance(locale)
        val namesEn = TimeZoneNames.getInstance(Locale.ENGLISH)
        val instant = Instant.now()
        val collator = java.text.Collator.getInstance(locale)
        val zones = ZoneId.getAvailableZoneIds()
            .asSequence()
            .filter { it.contains('/') && !it.startsWith("SystemV/") && !it.startsWith("Etc/") }
            .mapNotNull { id -> entryOrNull(id, names, namesEn, locale, instant) }
            .toMutableList()
        if (zones.none { it.id == "UTC" }) {
            zones += ZoneEntry(
                id = "UTC",
                city = cityName("UTC", locale),
                cityEn = "UTC",
                region = "UTC",
                offsetLabel = "GMT+0",
            )
        }
        return zones.sortedWith { left, right ->
            val byCity = collator.compare(left.city, right.city)
            if (byCity != 0) byCity else left.id.compareTo(right.id)
        }
    }

    private fun entryOrNull(
        id: String,
        names: TimeZoneNames,
        namesEn: TimeZoneNames,
        locale: Locale,
        instant: Instant,
    ): ZoneEntry? {
        val city = names.getExemplarLocationName(id)?.takeIf { it.isNotBlank() } ?: return null
        val cityEn = namesEn.getExemplarLocationName(id)?.takeIf { it.isNotBlank() } ?: city
        val region = regionName(id, locale)
        val offset = try {
            ZoneId.of(id).rules.getOffset(instant).totalSeconds
        } catch (_: RuntimeException) {
            return null
        }
        return ZoneEntry(
            id = id,
            city = city,
            cityEn = cityEn,
            region = region,
            offsetLabel = offsetLabel(offset),
        )
    }

    private fun regionName(zoneId: String, locale: Locale): String {
        val code = try {
            TimeZone.getRegion(zoneId)
        } catch (_: RuntimeException) {
            ""
        }
        if (!code.isNullOrBlank() && code != "001" && code.length == 2) {
            val country = Locale.Builder().setRegion(code).build().getDisplayCountry(locale)
            if (country.isNotBlank()) return country
        }
        return zoneId.substringBefore('/')
    }
}

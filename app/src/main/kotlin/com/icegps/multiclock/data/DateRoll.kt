package com.icegps.multiclock.data

import java.time.Instant
import java.time.ZoneId

object DateRoll {
    /** Fired a few seconds after midnight so the local date has already changed. */
    const val SLACK_MILLIS = 5_000L

    fun zonesOnDisplay(settings: ClockSettings, systemZoneId: String): List<String> {
        return (0 until settings.clockCount)
            .map { index -> settings.zoneIdForClock(index, systemZoneId) }
            .distinct()
    }

    /**
     * Earliest upcoming local midnight among [zoneIds], plus [SLACK_MILLIS].
     * Unknown ids are skipped. An empty or all-invalid list uses [fallbackZoneId].
     */
    fun earliestNextMidnightMillis(
        zoneIds: Collection<String>,
        nowMillis: Long,
        fallbackZoneId: String,
    ): Long {
        var soonest = Long.MAX_VALUE
        for (id in zoneIds) {
            val midnight = nextMidnightMillis(id, nowMillis) ?: continue
            if (midnight < soonest) soonest = midnight
        }
        if (soonest == Long.MAX_VALUE) {
            soonest = nextMidnightMillis(fallbackZoneId, nowMillis)
                ?: nextMidnightMillis(ZoneId.systemDefault().id, nowMillis)
                ?: nowMillis + 24L * 60L * 60L * 1000L
        }
        return soonest + SLACK_MILLIS
    }

    private fun nextMidnightMillis(zoneId: String, nowMillis: Long): Long? {
        val zone = try {
            ZoneId.of(zoneId)
        } catch (_: RuntimeException) {
            return null
        }
        val local = Instant.ofEpochMilli(nowMillis).atZone(zone)
        return local.toLocalDate().plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    }
}

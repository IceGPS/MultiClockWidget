package com.icegps.multiclock.data

data class ZoneEntry(
    val id: String,
    val city: String,
    val cityEn: String,
    val region: String,
    val offsetLabel: String,
)

object ZoneSearch {
    fun matches(query: String, entry: ZoneEntry): Boolean {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return true
        val idSpaced = entry.id.replace('_', ' ')
        return entry.city.contains(trimmed, ignoreCase = true) ||
            entry.cityEn.contains(trimmed, ignoreCase = true) ||
            entry.region.contains(trimmed, ignoreCase = true) ||
            entry.id.contains(trimmed, ignoreCase = true) ||
            idSpaced.contains(trimmed, ignoreCase = true) ||
            entry.offsetLabel.contains(trimmed, ignoreCase = true)
    }
}

fun offsetLabel(totalSeconds: Int): String {
    val sign = if (totalSeconds < 0) "-" else "+"
    val absolute = kotlin.math.abs(totalSeconds)
    val hours = absolute / 3600
    val minutes = (absolute % 3600) / 60
    return if (minutes == 0) {
        "GMT$sign$hours"
    } else {
        "GMT$sign$hours:${minutes.toString().padStart(2, '0')}"
    }
}

package com.icegps.multiclock.data

enum class DateStyle {
    ABBREVIATED,
    FULL,
    ;

    fun skeleton(): String = when (this) {
        ABBREVIATED -> "EEEMMMd"
        FULL -> "EEEEMMMMd"
    }

    fun stored(): String = when (this) {
        ABBREVIATED -> "abbreviated"
        FULL -> "full"
    }

    companion object {
        fun fromStored(value: String?): DateStyle = when (value) {
            "full" -> FULL
            else -> ABBREVIATED
        }
    }
}

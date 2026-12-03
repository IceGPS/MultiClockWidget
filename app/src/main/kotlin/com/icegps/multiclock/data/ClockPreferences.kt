package com.icegps.multiclock.data

import android.content.Context
import java.time.ZoneId

object ClockPreferences {
    private const val FILE = "multiclock_settings"
    private const val KEY_COUNT = "clock_count"
    private const val KEY_USE_24 = "use_24_hour"
    private const val KEY_ZONE_2 = "zone_2"
    private const val KEY_ZONE_3 = "zone_3"
    private const val KEY_ZONE_4 = "zone_4"
    private const val KEY_NOTIFICATION = "notification"
    private const val KEY_LANGUAGE = "language_tag"
    private const val KEY_LANGUAGE_APPLIED = "language_tag_applied"
    private const val KEY_DATE_STYLE = "date_style"
    private const val KEY_SHOW_SECONDS = "show_seconds"
    private const val KEY_TIMER_TOOLS = "timer_tools"
    private const val KEY_COUNTDOWN_MINUTES = "countdown_minutes"
    private const val KEY_COUNTDOWN_SECONDS = "countdown_seconds"
    private const val KEY_POMODORO_WORK = "pomodoro_work_minutes"
    private const val KEY_POMODORO_BREAK = "pomodoro_break_minutes"
    private const val KEY_POMODORO_LONG = "pomodoro_long_break_minutes"
    private const val KEY_TIMER_SOUND = "timer_sound"
    private const val KEY_ALARM_RINGTONE = "alarm_ringtone_uri"

    fun load(context: Context): ClockSettings {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val defaults = ClockSettings.DEFAULT_EXTRA_ZONES
        val zones = listOf(
            sanitize(prefs.getString(KEY_ZONE_2, null), defaults[0]),
            sanitize(prefs.getString(KEY_ZONE_3, null), defaults[1]),
            sanitize(prefs.getString(KEY_ZONE_4, null), defaults[2]),
        )
        return ClockSettings(
            clockCount = ClockSettings.normalizeCount(prefs.getInt(KEY_COUNT, ClockSettings.COUNT_TWO)),
            use24Hour = prefs.getBoolean(KEY_USE_24, true),
            extraZoneIds = zones,
            notificationEnabled = prefs.getBoolean(KEY_NOTIFICATION, false),
            languageTag = AppLanguages.normalize(prefs.getString(KEY_LANGUAGE, null)),
            dateStyle = DateStyle.fromStored(prefs.getString(KEY_DATE_STYLE, null)),
            showSeconds = prefs.getBoolean(KEY_SHOW_SECONDS, false),
            timerToolsEnabled = prefs.getBoolean(KEY_TIMER_TOOLS, true),
            countdownMinutes = ClockSettings.normalizeMinutes(prefs.getInt(KEY_COUNTDOWN_MINUTES, 5)),
            countdownSeconds = ClockSettings.normalizeSeconds(prefs.getInt(KEY_COUNTDOWN_SECONDS, 0)),
            pomodoroWorkMinutes = ClockSettings.normalizeMinutes(prefs.getInt(KEY_POMODORO_WORK, 25)),
            pomodoroBreakMinutes = ClockSettings.normalizeMinutes(prefs.getInt(KEY_POMODORO_BREAK, 5)),
            pomodoroLongBreakMinutes = ClockSettings.normalizeMinutes(prefs.getInt(KEY_POMODORO_LONG, 15)),
            timerSoundEnabled = prefs.getBoolean(KEY_TIMER_SOUND, true),
            alarmRingtoneUri = prefs.getString(KEY_ALARM_RINGTONE, "").orEmpty(),
        )
    }

    fun save(context: Context, settings: ClockSettings) {
        val defaults = ClockSettings.DEFAULT_EXTRA_ZONES
        val zones = List(3) { index ->
            sanitize(settings.extraZoneIds.getOrNull(index), defaults[index])
        }
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_COUNT, ClockSettings.normalizeCount(settings.clockCount))
            .putBoolean(KEY_USE_24, settings.use24Hour)
            .putString(KEY_ZONE_2, zones[0])
            .putString(KEY_ZONE_3, zones[1])
            .putString(KEY_ZONE_4, zones[2])
            .putBoolean(KEY_NOTIFICATION, settings.notificationEnabled)
            .putString(KEY_LANGUAGE, AppLanguages.normalize(settings.languageTag))
            .putString(KEY_DATE_STYLE, settings.dateStyle.stored())
            .putBoolean(KEY_SHOW_SECONDS, settings.showSeconds)
            .putBoolean(KEY_TIMER_TOOLS, settings.timerToolsEnabled)
            .putInt(KEY_COUNTDOWN_MINUTES, ClockSettings.normalizeMinutes(settings.countdownMinutes))
            .putInt(KEY_COUNTDOWN_SECONDS, ClockSettings.normalizeSeconds(settings.countdownSeconds))
            .putInt(KEY_POMODORO_WORK, ClockSettings.normalizeMinutes(settings.pomodoroWorkMinutes))
            .putInt(KEY_POMODORO_BREAK, ClockSettings.normalizeMinutes(settings.pomodoroBreakMinutes))
            .putInt(KEY_POMODORO_LONG, ClockSettings.normalizeMinutes(settings.pomodoroLongBreakMinutes))
            .putBoolean(KEY_TIMER_SOUND, settings.timerSoundEnabled)
            .putString(KEY_ALARM_RINGTONE, settings.alarmRingtoneUri)
            .commit()
    }

    /** Null until a locale has been seen on LocaleManager. Missing means "do not adopt". */
    fun loadLastApplied(context: Context): String? {
        val prefs = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        if (!prefs.contains(KEY_LANGUAGE_APPLIED)) return null
        return AppLanguages.normalize(prefs.getString(KEY_LANGUAGE_APPLIED, null))
    }

    fun saveLastApplied(context: Context, tag: String) {
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE_APPLIED, AppLanguages.normalize(tag))
            .commit()
    }

    private fun sanitize(id: String?, fallback: String): String {
        if (id != null && ZoneId.getAvailableZoneIds().contains(id)) return id
        return fallback
    }
}

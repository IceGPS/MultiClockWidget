package com.icegps.multiclock

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.icegps.multiclock.data.AppLanguages
import com.icegps.multiclock.data.ClockPreferences
import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.widget.WidgetUpdater

object AppLocale {
    fun apply(tag: String) {
        val normalized = AppLanguages.normalize(tag)
        val current = AppLanguages.normalize(AppCompatDelegate.getApplicationLocales().toLanguageTags())
        if (current == normalized) return
        val locales = if (normalized.isEmpty()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(normalized)
        }
        AppCompatDelegate.setApplicationLocales(locales)
    }

    /**
     * On Android 13 and later the system per-app language page writes
     * LocaleManager directly. Adopt that value so the widget matches it.
     * On older releases the in-app preference is the only source.
     */
    fun syncFromPlatform(context: Context) {
        val settings = ClockPreferences.load(context)
        if (Build.VERSION.SDK_INT >= 33) {
            val platform = AppLanguages.normalize(
                context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags(),
            )
            if (platform != settings.languageTag) {
                ClockPreferences.save(context, settings.copy(languageTag = platform))
                WidgetUpdater.refreshAll(context)
                return
            }
        }
        apply(settings.languageTag)
    }

    fun persist(context: Context, settings: ClockSettings) {
        val normalized = settings.copy(languageTag = AppLanguages.normalize(settings.languageTag))
        ClockPreferences.save(context, normalized)
        apply(normalized.languageTag)
        WidgetUpdater.refreshAll(context)
    }
}

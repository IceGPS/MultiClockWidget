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
    /**
     * Pushes [tag] to AppCompat and, on Android 13+, LocaleManager.
     * Returns without calling through only when both already match, so a
     * delegate that already looks empty cannot hide a LocaleManager value
     * left over from the previous language.
     */
    fun apply(context: Context, tag: String) {
        val normalized = AppLanguages.normalize(tag)
        val desired = if (normalized.isEmpty()) {
            LocaleListCompat.getEmptyLocaleList()
        } else {
            LocaleListCompat.forLanguageTags(normalized)
        }
        val delegate = AppLanguages.normalize(AppCompatDelegate.getApplicationLocales().toLanguageTags())
        val platform = platformTag(context)
        if (delegate == normalized && platform == normalized) return
        AppCompatDelegate.setApplicationLocales(desired)
    }

    /**
     * The saved preference is the source of truth. LocaleManager is copied
     * into that preference only when it differs from both the preference and
     * the last tag that had already landed there, which is a change made on
     * the system per-app language page. A stale LocaleManager value from
     * before [setApplicationLocales][androidx.appcompat.app.AppCompatDelegate.setApplicationLocales]
     * finishes does not match that test, so it cannot revert the new choice.
     */
    fun syncFromPlatform(context: Context) {
        val settings = ClockPreferences.load(context)
        val pref = settings.languageTag
        if (Build.VERSION.SDK_INT >= 33) {
            val platform = platformTag(context)
            val adopted = AppLanguages.adoptedPlatformTag(
                pref,
                ClockPreferences.loadLastApplied(context),
                platform,
            )
            if (adopted != null) {
                ClockPreferences.save(context, settings.copy(languageTag = adopted))
                ClockPreferences.saveLastApplied(context, adopted)
                WidgetUpdater.refreshAll(context)
                return
            }
            if (platform == pref) {
                if (ClockPreferences.loadLastApplied(context) != pref) {
                    ClockPreferences.saveLastApplied(context, pref)
                }
            } else {
                apply(context, pref)
                if (platformTag(context) == pref) {
                    ClockPreferences.saveLastApplied(context, pref)
                }
            }
            return
        }
        apply(context, pref)
    }

    fun persist(context: Context, settings: ClockSettings) {
        val normalized = settings.copy(languageTag = AppLanguages.normalize(settings.languageTag))
        ClockPreferences.save(context, normalized)
        apply(context, normalized.languageTag)
        if (platformTag(context) == normalized.languageTag) {
            ClockPreferences.saveLastApplied(context, normalized.languageTag)
        }
        WidgetUpdater.refreshAll(context)
    }

    private fun platformTag(context: Context): String {
        val tags = if (Build.VERSION.SDK_INT >= 33) {
            context.getSystemService(LocaleManager::class.java).applicationLocales.toLanguageTags()
        } else {
            AppCompatDelegate.getApplicationLocales().toLanguageTags()
        }
        return AppLanguages.normalize(tags)
    }
}

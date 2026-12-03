package com.icegps.multiclock

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.icegps.multiclock.data.ClockPreferences
import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.timer.TimerRuntime
import com.icegps.multiclock.ui.MultiClockTheme
import com.icegps.multiclock.ui.SettingsScreen
import com.icegps.multiclock.widget.WidgetUpdater

class MainActivity : AppCompatActivity() {
    private var onPermissionResult: (Boolean) -> Unit = {}

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        onPermissionResult(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        publishConfigureResult(intent)
        val activity = this
        setContent {
            MultiClockTheme {
                var settings by remember { mutableStateOf(ClockPreferences.load(activity)) }
                var denialSignal by remember { mutableIntStateOf(0) }
                SettingsScreen(
                    settings = settings,
                    onSettings = { updated ->
                        settings = apply(updated)
                    },
                    onNotification = { enabled ->
                        if (!enabled) {
                            settings = apply(settings.copy(notificationEnabled = false))
                            return@SettingsScreen
                        }
                        if (needsNotificationPermission() && !hasNotificationPermission()) {
                            onPermissionResult = { granted ->
                                val current = ClockPreferences.load(activity)
                                settings = apply(current.copy(notificationEnabled = granted))
                                if (!granted) denialSignal += 1
                            }
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            settings = apply(settings.copy(notificationEnabled = true))
                        }
                    },
                    denialSignal = denialSignal,
                )
            }
        }
        consumeTimerNotificationPrompt(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        publishConfigureResult(intent)
        consumeTimerNotificationPrompt(intent)
    }

    override fun onResume() {
        super.onResume()
        AppLocale.syncFromPlatform(this)
        if (needsNotificationPermission() && !hasNotificationPermission()) {
            val current = ClockPreferences.load(this)
            if (current.notificationEnabled) {
                ClockPreferences.save(this, current.copy(notificationEnabled = false))
            }
        }
        WidgetUpdater.refreshAll(this)
    }

    private fun apply(settings: ClockSettings): ClockSettings {
        AppLocale.persist(this, settings)
        return ClockPreferences.load(this)
    }

    private fun needsNotificationPermission(): Boolean = Build.VERSION.SDK_INT >= 33

    private fun hasNotificationPermission(): Boolean {
        if (!needsNotificationPermission()) return true
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun consumeTimerNotificationPrompt(intent: Intent) {
        if (!intent.getBooleanExtra(TimerRuntime.EXTRA_REQUEST_NOTIFICATION, false)) return
        intent.removeExtra(TimerRuntime.EXTRA_REQUEST_NOTIFICATION)
        if (needsNotificationPermission() && !hasNotificationPermission()) {
            onPermissionResult = {}
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun publishConfigureResult(intent: Intent) {
        val id = widgetIdFrom(intent) ?: return
        setResult(
            RESULT_OK,
            Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id),
        )
    }

    private fun widgetIdFrom(intent: Intent): Int? {
        val extra = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        )
        if (extra != AppWidgetManager.INVALID_APPWIDGET_ID) return extra
        return intent.data?.getQueryParameter("widgetId")?.toIntOrNull()
    }
}

package com.icegps.multiclock.notify

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.icegps.multiclock.MainActivity
import com.icegps.multiclock.R
import com.icegps.multiclock.data.ClockFormats
import com.icegps.multiclock.data.ClockPreferences
import com.icegps.multiclock.data.ZoneCatalog
import com.icegps.multiclock.data.resolvedClockLocale
import com.icegps.multiclock.data.withClockLanguage

object ClockNotifier {
    private const val CHANNEL_ID = "world_clocks"
    private const val NOTIFICATION_ID = 42

    fun show(context: Context) {
        if (!canPost(context)) return
        ensureChannel(context.withClockLanguage(ClockPreferences.load(context).languageTag))
        val settings = ClockPreferences.load(context)
        val localized = context.withClockLanguage(settings.languageTag)
        val systemZone = ZoneCatalog.systemZoneId()
        val locale = context.resolvedClockLocale(settings.languageTag)
        val pattern = ClockFormats.timePattern(locale, settings.use24Hour, settings.showSeconds)
        val clocks = (0 until settings.clockCount).map { index ->
            val zone = if (index == 0) null else settings.zoneIdForClock(index, systemZone)
            val labelZone = zone ?: systemZone
            ZoneCatalog.cityName(labelZone, locale) to zone
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_clock)
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(lines(localized, clocks.take(2), pattern))
            .setCustomBigContentView(lines(localized, clocks, pattern))
            .setContentTitle(localized.getString(R.string.app_name))
            .setContentText(clocks.joinToString(" · ") { it.first })
            .setContentIntent(openApp(context))
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
    }

    private fun lines(
        context: Context,
        clocks: List<Pair<String, String?>>,
        pattern: String,
    ): RemoteViews {
        val root = RemoteViews(context.packageName, R.layout.notification_list)
        // Same reapply rule as the widget: without this, each update appends
        // another row under the previous ones.
        root.removeAllViews(R.id.lines)
        for ((city, zone) in clocks) {
            val line = RemoteViews(context.packageName, R.layout.notification_line)
            line.setTextViewText(R.id.city, city)
            line.setTextViewTextSize(R.id.time, TypedValue.COMPLEX_UNIT_SP, 16f)
            line.setCharSequence(R.id.time, "setFormat12Hour", pattern)
            line.setCharSequence(R.id.time, "setFormat24Hour", pattern)
            if (zone != null) {
                line.setString(R.id.time, "setTimeZone", zone)
            }
            root.addView(R.id.lines, line)
        }
        return root
    }

    private fun openApp(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun canPost(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notification_channel_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }
}

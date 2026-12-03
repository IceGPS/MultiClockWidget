package com.icegps.multiclock.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.icegps.multiclock.R
import com.icegps.multiclock.data.ClockPreferences
import com.icegps.multiclock.data.withClockLanguage

/**
 * Plays the timer cue. A receiver is not kept alive for the length of the tone,
 * so the ringtone and vibration run here and stop on their own after a few seconds.
 * The notification channel is silent; this service is the only thing that makes sound.
 */
class TimerAlertService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private var focus: AudioFocusRequest? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        running = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            silenceAndStop()
            return START_NOT_STICKY
        }
        val kind = runCatching {
            AlertKind.valueOf(intent?.getStringExtra(EXTRA_KIND) ?: "")
        }.getOrDefault(AlertKind.NONE)
        if (kind == AlertKind.NONE) {
            silenceAndStop()
            return START_NOT_STICKY
        }
        begin(
            kind,
            intent?.getStringExtra(EXTRA_TITLE).orEmpty(),
            intent?.getStringExtra(EXTRA_TEXT).orEmpty(),
        )
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        stopTone()
        releaseWake()
        if (running === this) running = null
        super.onDestroy()
    }

    private fun begin(kind: AlertKind, title: String, text: String) {
        handler.removeCallbacksAndMessages(null)
        stopTone()
        val notification = buildNotification(title, text)
        try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SHORT_SERVICE)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (error: Exception) {
            Log.w(TAG, "Timer alert could not enter the foreground", error)
            stopSelf()
            return
        }
        acquireWake()
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val settings = ClockPreferences.load(this)
        if (settings.timerSoundEnabled) {
            requestFocus(attrs)
            val uri = toneUri(settings.alarmRingtoneUri, kind)
            if (uri != null) playTone(uri, attrs, loop = kind == AlertKind.ALARM)
        }
        vibrate(kind, attrs)
        val hold = if (kind == AlertKind.BREAK_CUE) BREAK_MS else ALARM_MS
        handler.postDelayed({ finishPlayback() }, hold)
    }

    private fun finishPlayback() {
        stopTone()
        releaseWake()
        if (Build.VERSION.SDK_INT >= 24) {
            stopForeground(STOP_FOREGROUND_DETACH)
        }
        stopSelf()
    }

    private fun silenceAndStop() {
        handler.removeCallbacksAndMessages(null)
        stopTone()
        releaseWake()
        runCatching { stopForeground(STOP_FOREGROUND_REMOVE) }
        NotificationManagerCompatCancel()
        stopSelf()
    }

    private fun NotificationManagerCompatCancel() {
        getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
    }

    private fun toneUri(stored: String, kind: AlertKind): Uri? {
        if (kind == AlertKind.BREAK_CUE) {
            return RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        val custom = stored.takeIf { it.isNotBlank() }?.let { runCatching { Uri.parse(it) }.getOrNull() }
        return custom ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
    }

    private fun playTone(uri: Uri, attrs: AudioAttributes, loop: Boolean) {
        val tone = runCatching { RingtoneManager.getRingtone(this, uri) }.getOrNull() ?: return
        tone.audioAttributes = attrs
        if (Build.VERSION.SDK_INT >= 28) tone.isLooping = loop
        runCatching { tone.play() }
            .onFailure { Log.w(TAG, "Alarm tone did not start", it) }
        ringtone = tone
    }

    private fun vibrate(kind: AlertKind, attrs: AudioAttributes) {
        val motor = vibrator() ?: return
        vibrator = motor
        val effect = if (kind == AlertKind.BREAK_CUE) {
            VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE)
        } else {
            VibrationEffect.createWaveform(longArrayOf(0, 450, 180, 450, 180, 700), -1)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) {
                motor.vibrate(effect, android.os.VibrationAttributes.createForUsage(
                    android.os.VibrationAttributes.USAGE_ALARM,
                ))
            } else {
                @Suppress("DEPRECATION")
                motor.vibrate(effect, attrs)
            }
        }.onFailure { Log.w(TAG, "Timer vibration failed", it) }
    }

    private fun vibrator(): Vibrator? {
        val motor = if (Build.VERSION.SDK_INT >= 31) {
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
        return motor?.takeIf { it.hasVibrator() }
    }

    private fun requestFocus(attrs: AudioAttributes) {
        val manager = getSystemService(AudioManager::class.java) ?: return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(attrs)
            .setOnAudioFocusChangeListener { }
            .build()
        focus = request
        manager.requestAudioFocus(request)
    }

    private fun stopTone() {
        vibrator?.cancel()
        vibrator = null
        ringtone?.stop()
        ringtone = null
        val request = focus ?: return
        getSystemService(AudioManager::class.java)?.abandonAudioFocusRequest(request)
        focus = null
    }

    private fun acquireWake() {
        val power = getSystemService(PowerManager::class.java) ?: return
        val lock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "multiclock:timer-alert")
        lock.setReferenceCounted(false)
        lock.acquire(20_000L)
        wakeLock = lock
    }

    private fun releaseWake() {
        val lock = wakeLock ?: return
        if (lock.isHeld) lock.release()
        wakeLock = null
    }

    private fun buildNotification(title: String, text: String): Notification {
        ensureChannel()
        val stop = TimerIntents.stopAlert(this)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_clock)
            .setContentTitle(title.ifBlank { getString(R.string.alert_countdown_title) })
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setSound(null)
            .setVibrate(null)
            .setOnlyAlertOnce(true)
            .setContentIntent(stop)
            .setDeleteIntent(stop)
            .build()
    }

    private fun ensureChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val localized = withClockLanguage(ClockPreferences.load(this).languageTag)
        val channel = NotificationChannel(
            CHANNEL_ID,
            localized.getString(R.string.alert_channel),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = localized.getString(R.string.alert_channel_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "MultiClock"
        private const val CHANNEL_ID = "timer_alerts"
        const val NOTIFICATION_ID = 77
        private const val ALARM_MS = 7_000L
        private const val BREAK_MS = 1_000L
        private const val ACTION_STOP = "com.icegps.multiclock.timer.STOP"
        private const val EXTRA_KIND = "kind"
        private const val EXTRA_TITLE = "title"
        private const val EXTRA_TEXT = "text"

        @Volatile
        private var running: TimerAlertService? = null

        fun start(context: Context, kind: AlertKind, title: String, text: String) {
            val intent = Intent(context, TimerAlertService::class.java).apply {
                action = ACTION_PLAY
                putExtra(EXTRA_KIND, kind.name)
                putExtra(EXTRA_TITLE, title)
                putExtra(EXTRA_TEXT, text)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (error: Exception) {
                Log.w(TAG, "Timer alert service was not started", error)
            }
        }

        fun stop(context: Context) {
            val current = running
            if (current != null) {
                current.silenceAndStop()
            } else {
                context.applicationContext.stopService(Intent(context, TimerAlertService::class.java))
                context.getSystemService(NotificationManager::class.java)?.cancel(NOTIFICATION_ID)
            }
        }

        private const val ACTION_PLAY = "com.icegps.multiclock.timer.PLAY"
    }
}

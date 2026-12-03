package com.icegps.multiclock.ui

import android.app.Activity
import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.icegps.multiclock.R
import com.icegps.multiclock.data.ClockSettings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerSettings(
    settings: ClockSettings,
    onSettings: (ClockSettings) -> Unit,
    snackbarHostState: SnackbarHostState,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val unavailable = stringResource(R.string.ringtone_unavailable)
    var exactAllowed by remember { mutableStateOf(canScheduleExactAlarms(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                exactAllowed = canScheduleExactAlarms(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    val ringtonePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val picked = result.data?.pickedRingtone()
        onSettings(settings.copy(alarmRingtoneUri = picked?.toString().orEmpty()))
    }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.timer_tools))
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            ListItem(
                supportingContent = { Text(stringResource(R.string.timer_tools_hint)) },
                trailingContent = {
                    Switch(
                        checked = settings.timerToolsEnabled,
                        onCheckedChange = { onSettings(settings.copy(timerToolsEnabled = it)) },
                    )
                },
            ) {
                Text(stringResource(R.string.timer_tools))
            }
        }
        if (settings.timerToolsEnabled) {
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.countdown_default),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth()) {
            NumberField(
                label = stringResource(R.string.minutes_label),
                value = settings.countdownMinutes,
                min = 1,
                max = 180,
                onValue = { onSettings(settings.copy(countdownMinutes = it)) },
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.padding(horizontal = 6.dp))
            NumberField(
                label = stringResource(R.string.seconds_label),
                value = settings.countdownSeconds,
                min = 0,
                max = 59,
                onValue = { onSettings(settings.copy(countdownSeconds = it)) },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(12.dp))
        NumberField(
            label = stringResource(R.string.pomodoro_minutes, stringResource(R.string.pomodoro_work)),
            value = settings.pomodoroWorkMinutes,
            min = 1,
            max = 180,
            onValue = { onSettings(settings.copy(pomodoroWorkMinutes = it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        NumberField(
            label = stringResource(R.string.pomodoro_minutes, stringResource(R.string.pomodoro_break)),
            value = settings.pomodoroBreakMinutes,
            min = 1,
            max = 180,
            onValue = { onSettings(settings.copy(pomodoroBreakMinutes = it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        NumberField(
            label = stringResource(R.string.pomodoro_minutes, stringResource(R.string.pomodoro_long)),
            value = settings.pomodoroLongBreakMinutes,
            min = 1,
            max = 180,
            onValue = { onSettings(settings.copy(pomodoroLongBreakMinutes = it)) },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.alert_mode),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = settings.timerSoundEnabled,
                onClick = { onSettings(settings.copy(timerSoundEnabled = true)) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                label = { Text(stringResource(R.string.alert_ringtone), maxLines = 1) },
            )
            SegmentedButton(
                selected = !settings.timerSoundEnabled,
                onClick = { onSettings(settings.copy(timerSoundEnabled = false)) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                label = { Text(stringResource(R.string.alert_vibrate), maxLines = 1) },
            )
        }
        if (!settings.timerSoundEnabled) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.alert_vibrate_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.height(8.dp))
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            ListItem(
                onClick = {
                    val existing = settings.alarmRingtoneUri.takeIf { it.isNotBlank() }?.let(Uri::parse)
                        ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
                    }
                    try {
                        ringtonePicker.launch(intent)
                    } catch (_: ActivityNotFoundException) {
                        scope.launch { snackbarHostState.showSnackbar(unavailable) }
                    }
                },
                supportingContent = { Text(ringtoneTitle(settings.alarmRingtoneUri)) },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            ) {
                Text(stringResource(R.string.pick_ringtone))
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !exactAllowed) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.exact_alarm_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = { openExactAlarmSettings(context) },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(stringResource(R.string.exact_alarm_button))
            }
        }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

@Composable
private fun NumberField(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    onValue: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(3)
            text = digits
            val parsed = digits.toIntOrNull()
            if (parsed != null && parsed in min..max) onValue(parsed)
        },
        modifier = modifier,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
    )
}

@Composable
private fun ringtoneTitle(uri: String): String {
    if (uri.isBlank()) return stringResource(R.string.default_ringtone)
    val context = LocalContext.current
    val title = remember(uri) {
        runCatching { RingtoneManager.getRingtone(context, Uri.parse(uri))?.getTitle(context) }.getOrNull()
    }
    return title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.default_ringtone)
}

private fun canScheduleExactAlarms(context: android.content.Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
    val manager = context.getSystemService(AlarmManager::class.java) ?: return true
    return manager.canScheduleExactAlarms()
}

private fun openExactAlarmSettings(context: android.content.Context) {
    val packageUri = Uri.parse("package:${context.packageName}")
    val request = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).setData(packageUri)
    val details = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).setData(packageUri)
    try {
        context.startActivity(request)
    } catch (_: ActivityNotFoundException) {
        runCatching { context.startActivity(details) }
    }
}

private fun Intent.pickedRingtone(): Uri? {
    return if (Build.VERSION.SDK_INT >= 33) {
        getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
    } else {
        @Suppress("DEPRECATION")
        getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
    }
}

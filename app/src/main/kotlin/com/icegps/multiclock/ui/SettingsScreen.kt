package com.icegps.multiclock.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.icegps.multiclock.BuildConfig
import com.icegps.multiclock.R
import com.icegps.multiclock.data.AppLanguages
import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.data.DateStyle
import com.icegps.multiclock.data.ZoneCatalog
import com.icegps.multiclock.data.resolvedClockLocale
import com.icegps.multiclock.widget.ClockWidgetProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: ClockSettings,
    onSettings: (ClockSettings) -> Unit,
    onNotification: (Boolean) -> Unit,
    denialSignal: Int,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val deniedText = stringResource(R.string.notification_denied)
    var picking by rememberSaveable { mutableIntStateOf(-1) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }
    LaunchedEffect(denialSignal) {
        if (denialSignal > 0) snackbarHostState.showSnackbar(deniedText)
    }
    val locale = context.resolvedClockLocale(settings.languageTag)
    val systemZone = ZoneCatalog.systemZoneId()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { padding ->
        if (picking >= 1) {
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentAlignment = Alignment.TopCenter,
            ) {
                ZonePicker(
                    clockNumber = picking + 1,
                    selectedZoneId = settings.zoneIdForClock(picking, systemZone),
                    languageTag = settings.languageTag,
                    onBack = { picking = -1 },
                    onSelect = { zoneId ->
                        onSettings(settings.withZone(picking, zoneId))
                        picking = -1
                    },
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxHeight(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                ) {
                    ClockBoard(settings = settings, nowMillis = now)
                    Spacer(Modifier.height(24.dp))
                    SectionLabel(stringResource(R.string.clock_count))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = settings.clockCount == ClockSettings.COUNT_TWO,
                            onClick = { onSettings(settings.copy(clockCount = ClockSettings.COUNT_TWO)) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text(stringResource(R.string.count_2)) },
                        )
                        SegmentedButton(
                            selected = settings.clockCount == ClockSettings.COUNT_FOUR,
                            onClick = { onSettings(settings.copy(clockCount = ClockSettings.COUNT_FOUR)) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text(stringResource(R.string.count_4)) },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    SectionLabel(stringResource(R.string.hour_format))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = settings.use24Hour,
                            onClick = { onSettings(settings.copy(use24Hour = true)) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text(stringResource(R.string.format_24)) },
                        )
                        SegmentedButton(
                            selected = !settings.use24Hour,
                            onClick = { onSettings(settings.copy(use24Hour = false)) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text(stringResource(R.string.format_12)) },
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        ListItem(
                            trailingContent = {
                                Switch(
                                    checked = settings.showSeconds,
                                    onCheckedChange = { onSettings(settings.copy(showSeconds = it)) },
                                )
                            },
                        ) {
                            Text(stringResource(R.string.show_seconds))
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    SectionLabel(stringResource(R.string.language))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column {
                            LanguageChoice(
                                label = stringResource(R.string.language_system),
                                selected = settings.languageTag.isEmpty(),
                                onClick = {
                                    onSettings(settings.copy(languageTag = AppLanguages.FOLLOW_SYSTEM))
                                },
                            )
                            for (choice in AppLanguages.manual) {
                                LanguageChoice(
                                    label = choice.nativeName,
                                    selected = settings.languageTag == choice.tag,
                                    onClick = { onSettings(settings.copy(languageTag = choice.tag)) },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    SectionLabel(stringResource(R.string.date_style))
                    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = settings.dateStyle == DateStyle.ABBREVIATED,
                            onClick = { onSettings(settings.copy(dateStyle = DateStyle.ABBREVIATED)) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            label = { Text(stringResource(R.string.date_style_abbreviated), maxLines = 1) },
                        )
                        SegmentedButton(
                            selected = settings.dateStyle == DateStyle.FULL,
                            onClick = { onSettings(settings.copy(dateStyle = DateStyle.FULL)) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            label = { Text(stringResource(R.string.date_style_full), maxLines = 1) },
                        )
                    }
                    Spacer(Modifier.height(20.dp))
                    SectionLabel(stringResource(R.string.clocks_section))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column {
                            for (index in 0 until settings.clockCount) {
                                val zoneId = settings.zoneIdForClock(index, systemZone)
                                val city = ZoneCatalog.cityName(zoneId, locale)
                                val editable = index > 0
                                val supporting = @Composable {
                                    Text(
                                        if (editable) {
                                            stringResource(R.string.zone_detail, zoneId)
                                        } else {
                                            stringResource(R.string.device_zone_hint)
                                        },
                                    )
                                }
                                val leading = @Composable {
                                    Text(
                                        text = stringResource(R.string.clock_number, index + 1),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                if (editable) {
                                    ListItem(
                                        onClick = { picking = index },
                                        supportingContent = supporting,
                                        leadingContent = leading,
                                    ) {
                                        Text(city)
                                    }
                                } else {
                                    ListItem(
                                        supportingContent = supporting,
                                        leadingContent = leading,
                                    ) {
                                        Text(city)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        ListItem(
                            supportingContent = { Text(stringResource(R.string.notification_hint)) },
                            trailingContent = {
                                Switch(
                                    checked = settings.notificationEnabled,
                                    onCheckedChange = onNotification,
                                )
                            },
                        ) {
                            Text(stringResource(R.string.notification))
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    TimerSettings(settings = settings, onSettings = onSettings, snackbarHostState = snackbarHostState)
                    Spacer(Modifier.height(24.dp))
                    SectionLabel(stringResource(R.string.home_screen_heading))
                    Text(
                        text = stringResource(R.string.how_to_add),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val unsupported = stringResource(R.string.add_widget_unsupported)
                    Button(
                        onClick = {
                            val manager = AppWidgetManager.getInstance(context)
                            val provider = ComponentName(context, ClockWidgetProvider::class.java)
                            if (manager.isRequestPinAppWidgetSupported) {
                                manager.requestPinAppWidget(provider, null, null)
                            } else {
                                scope.launch { snackbarHostState.showSnackbar(unsupported) }
                            }
                        },
                        modifier = Modifier.padding(top = 12.dp),
                    ) {
                        Text(stringResource(R.string.add_widget))
                    }
                    Spacer(Modifier.height(16.dp))
                    SectionLabel(stringResource(R.string.limits_heading))
                    Text(
                        text = stringResource(R.string.cover_note),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(28.dp))
                    Text(
                        text = stringResource(R.string.version_footer, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LanguageChoice(label: String, selected: Boolean, onClick: () -> Unit) {
    ListItem(
        onClick = onClick,
        trailingContent = if (selected) {
            { Text(stringResource(R.string.selected_mark)) }
        } else {
            null
        },
        colors = ListItemDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
        ),
    ) {
        Text(
            text = label,
            color = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            },
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

private fun ClockSettings.withZone(index: Int, zoneId: String): ClockSettings {
    val zones = extraZoneIds.toMutableList()
    while (zones.size < 3) {
        zones += ClockSettings.DEFAULT_EXTRA_ZONES[zones.size]
    }
    if (index in 1..3) zones[index - 1] = zoneId
    return copy(extraZoneIds = zones)
}

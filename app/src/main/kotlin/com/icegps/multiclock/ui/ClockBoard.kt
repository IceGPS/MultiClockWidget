package com.icegps.multiclock.ui

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.icegps.multiclock.data.ClockFormats
import com.icegps.multiclock.data.ClockSettings
import com.icegps.multiclock.data.ZoneCatalog
import java.util.Calendar
import java.util.TimeZone

@Composable
fun ClockBoard(settings: ClockSettings, nowMillis: Long, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales.let { list ->
        if (list.isEmpty) java.util.Locale.getDefault() else list[0]
    }
    val timePattern = ClockFormats.timePattern(context, settings.use24Hour)
    val datePattern = ClockFormats.datePattern(context)
    val systemZone = ZoneCatalog.systemZoneId()
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        if (settings.clockCount == ClockSettings.COUNT_FOUR) {
            Column(Modifier.padding(horizontal = 8.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BoardCell(0, settings, systemZone, locale, timePattern, datePattern, nowMillis, Modifier.weight(1f))
                    BoardCell(1, settings, systemZone, locale, timePattern, datePattern, nowMillis, Modifier.weight(1f))
                }
                HorizontalDivider(Modifier.padding(vertical = 8.dp, horizontal = 12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BoardCell(2, settings, systemZone, locale, timePattern, datePattern, nowMillis, Modifier.weight(1f))
                    BoardCell(3, settings, systemZone, locale, timePattern, datePattern, nowMillis, Modifier.weight(1f))
                }
            }
        } else {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BoardCell(0, settings, systemZone, locale, timePattern, datePattern, nowMillis, Modifier.weight(1f))
                VerticalDivider(Modifier.padding(vertical = 8.dp))
                BoardCell(1, settings, systemZone, locale, timePattern, datePattern, nowMillis, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BoardCell(
    index: Int,
    settings: ClockSettings,
    systemZone: String,
    locale: java.util.Locale,
    timePattern: String,
    datePattern: String,
    nowMillis: Long,
    modifier: Modifier = Modifier,
) {
    val zoneId = if (index == 0) systemZone else settings.zoneIdForClock(index, systemZone)
    val city = ZoneCatalog.cityName(zoneId, locale)
    val time = formatAt(zoneId, timePattern, nowMillis)
    val date = formatAt(zoneId, datePattern, nowMillis)
    val timeStyle = if (settings.clockCount == ClockSettings.COUNT_FOUR) {
        MaterialTheme.typography.headlineMedium
    } else {
        MaterialTheme.typography.displaySmall
    }
    Column(
        modifier = modifier
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .semantics { contentDescription = "$city $time $date" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = city,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = time,
            style = timeStyle.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = "tnum"),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
        Text(
            text = date,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatAt(zoneId: String, pattern: String, nowMillis: Long): String {
    val calendar = Calendar.getInstance(TimeZone.getTimeZone(zoneId))
    calendar.timeInMillis = nowMillis
    return DateFormat.format(pattern, calendar).toString()
}

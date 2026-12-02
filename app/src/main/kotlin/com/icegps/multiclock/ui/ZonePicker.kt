package com.icegps.multiclock.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.icegps.multiclock.R
import com.icegps.multiclock.data.ZoneCatalog
import com.icegps.multiclock.data.ZoneEntry
import com.icegps.multiclock.data.ZoneSearch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ZonePicker(
    clockNumber: Int,
    selectedZoneId: String,
    onBack: () -> Unit,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales.let { list ->
        if (list.isEmpty) java.util.Locale.getDefault() else list[0]
    }
    var query by rememberSaveable { mutableStateOf("") }
    var zones by remember { mutableStateOf<List<ZoneEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var failed by remember { mutableStateOf(false) }
    LaunchedEffect(locale.toLanguageTag()) {
        loading = true
        failed = false
        try {
            zones = withContext(Dispatchers.Default) { ZoneCatalog.load(locale) }
        } catch (_: RuntimeException) {
            failed = true
        } finally {
            loading = false
        }
    }
    val filtered = remember(query, zones) { zones.filter { ZoneSearch.matches(query, it) } }
    Column(modifier.fillMaxWidth().fillMaxHeight()) {
        TextButton(onClick = onBack, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Text(stringResource(R.string.back))
        }
        Text(
            text = stringResource(R.string.choose_for_clock, clockNumber),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
        )
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            singleLine = true,
            placeholder = { Text(stringResource(R.string.search_zones)) },
        )
        when {
            loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            failed -> Text(
                text = stringResource(R.string.zone_load_failed),
                modifier = Modifier.padding(20.dp),
                color = MaterialTheme.colorScheme.error,
            )
            filtered.isEmpty() -> Text(
                text = stringResource(R.string.no_matches),
                modifier = Modifier.padding(20.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                items(filtered, key = { it.id }) { entry ->
                    ListItem(
                        onClick = { onSelect(entry.id) },
                        supportingContent = {
                            Text("${entry.region} · ${entry.offsetLabel} · ${entry.id}")
                        },
                        trailingContent = if (entry.id == selectedZoneId) {
                            {
                                Text(
                                    text = stringResource(R.string.selected_mark),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                    ) {
                        Text(entry.city)
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

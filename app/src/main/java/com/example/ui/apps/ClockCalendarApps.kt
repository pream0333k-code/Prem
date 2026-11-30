package com.example.ui.apps

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.RegionFormatter
import com.example.data.UserDeviceProfile
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.ProEduViewModel
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Locale

// --- CLOCK APP (World Clock, Alarms, Stopwatch, Timer) ---
@Composable
fun ClockApp(viewModel: ProEduViewModel) {
    val profileUi by viewModel.profileState.collectAsStateWithLifecycle()
    val alarmsUi by viewModel.alarmsState.collectAsStateWithLifecycle()
    val profile = (profileUi as? UiState.Success)?.data ?: UserDeviceProfile()
    val alarms = (alarmsUi as? UiState.Success)?.data.orEmpty()

    var tab by remember { mutableIntStateOf(0) }
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var showAddAlarm by remember { mutableStateOf(false) }

    // Stopwatch state
    var swRunning by remember { mutableStateOf(false) }
    var swElapsedMs by remember { mutableLongStateOf(0L) }
    var swLaps by remember { mutableStateOf<List<String>>(emptyList()) }

    // Timer state
    var timerRemainingSec by remember { mutableIntStateOf(300) }
    var timerRunning by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMs = System.currentTimeMillis()
            delay(1000L)
        }
    }

    LaunchedEffect(swRunning) {
        while (swRunning) {
            delay(50L)
            swElapsedMs += 50L
        }
    }

    LaunchedEffect(timerRunning) {
        while (timerRunning && timerRemainingSec > 0) {
            delay(1000L)
            timerRemainingSec -= 1
            if (timerRemainingSec == 0) {
                timerRunning = false
                viewModel.showFeedback("Countdown timer finished!")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("World") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Alarms") })
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Stopwatch") })
            Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Timer") })
        }

        when (tab) {
            0 -> {
                val worldZones = listOf(
                    "Device Region (${profile.timeZoneId})" to profile.timeZoneId,
                    "Sydney, Australia" to "Australia/Sydney",
                    "New York, USA" to "America/New_York",
                    "Los Angeles, USA" to "America/Los_Angeles",
                    "London, UK" to "Europe/London",
                    "Tokyo, Japan" to "Asia/Tokyo"
                )
                LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = RegionFormatter.formatTime(nowMs, profile.timeZoneId, profile.use24Hour, includeSeconds = true),
                                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily)
                                )
                                Text(RegionFormatter.formatDate(nowMs, profile.timeZoneId, profile.dateFormat))
                            }
                        }
                    }
                    items(worldZones) { (label, tz) ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column {
                                    Text(label, style = MaterialTheme.typography.titleMedium)
                                    Text(tz, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    text = RegionFormatter.formatTime(nowMs, tz, profile.use24Hour),
                                    style = MaterialTheme.typography.titleLarge.copy(fontFamily = MonoFontFamily)
                                )
                            }
                        }
                    }
                }
            }
            1 -> {
                Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Alarms (${alarms.size})", style = MaterialTheme.typography.titleLarge)
                        Button(onClick = { showAddAlarm = true }, modifier = Modifier.testTag("clock_add_alarm")) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Add Alarm")
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(alarms, key = { it.id }) { alarm ->
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(
                                            text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                                            style = MaterialTheme.typography.headlineMedium.copy(fontFamily = MonoFontFamily)
                                        )
                                        Text(alarm.label.ifBlank { "Alarm" }, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Switch(checked = alarm.enabled, onCheckedChange = { viewModel.toggleAlarm(alarm.id, it) })
                                        IconButton(onClick = { viewModel.deleteAlarm(alarm.id) }) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete alarm")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                val mins = (swElapsedMs / 60000)
                val secs = (swElapsedMs / 1000) % 60
                val centis = (swElapsedMs % 1000) / 10
                val formattedSw = String.format(Locale.US, "%02d:%02d.%02d", mins, secs, centis)

                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(formattedSw, style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoFontFamily))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { swRunning = !swRunning }, modifier = Modifier.testTag("stopwatch_start_pause")) {
                            Icon(if (swRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (swRunning) "Pause" else "Start")
                        }
                        OutlinedButton(onClick = { if (swElapsedMs > 0) swLaps = listOf("Lap ${swLaps.size + 1}: $formattedSw") + swLaps }) {
                            Icon(Icons.Default.Flag, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text("Lap")
                        }
                        OutlinedButton(onClick = { swRunning = false; swElapsedMs = 0L; swLaps = emptyList() }) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                        }
                    }
                    LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(swLaps) { lap ->
                            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Text(lap, modifier = Modifier.padding(10.dp), fontFamily = MonoFontFamily)
                            }
                        }
                    }
                }
            }
            3 -> {
                val m = timerRemainingSec / 60
                val s = timerRemainingSec % 60
                Column(
                    modifier = Modifier.fillMaxSize().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", m, s),
                        style = MaterialTheme.typography.displayLarge.copy(fontFamily = MonoFontFamily)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(60 to "1m", 300 to "5m", 600 to "10m", 1500 to "25m").forEach { (sec, label) ->
                            OutlinedButton(onClick = { timerRunning = false; timerRemainingSec = sec }) {
                                Text(label)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(onClick = { if (timerRemainingSec > 0) timerRunning = !timerRunning }, modifier = Modifier.testTag("timer_toggle")) {
                            Text(if (timerRunning) "Pause" else "Start Timer")
                        }
                        OutlinedButton(onClick = { timerRunning = false; timerRemainingSec = 300 }) { Text("Reset") }
                    }
                }
            }
        }
    }

    if (showAddAlarm) {
        var hourStr by remember { mutableStateOf("07") }
        var minStr by remember { mutableStateOf("30") }
        var label by remember { mutableStateOf("Wake Up") }
        AlertDialog(
            onDismissRequest = { showAddAlarm = false },
            title = { Text("Add Alarm") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = hourStr, onValueChange = { hourStr = it.filter(Char::isDigit).take(2) }, label = { Text("Hour (0-23)") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = minStr, onValueChange = { minStr = it.filter(Char::isDigit).take(2) }, label = { Text("Min (0-59)") }, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val h = (hourStr.toIntOrNull() ?: 7).coerceIn(0, 23)
                    val m = (minStr.toIntOrNull() ?: 0).coerceIn(0, 59)
                    viewModel.addAlarm(h, m, label)
                    showAddAlarm = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddAlarm = false }) { Text("Cancel") } }
        )
    }
}

// --- CALENDAR APP ---
@Composable
fun CalendarApp(viewModel: ProEduViewModel) {
    val eventsUi by viewModel.eventsState.collectAsStateWithLifecycle()
    val events = (eventsUi as? UiState.Success)?.data.orEmpty()

    val todayCal = remember { Calendar.getInstance() }
    var displayYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var displayMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) } // 0-based
    var selectedDay by remember { mutableIntStateOf(todayCal.get(Calendar.DAY_OF_MONTH)) }
    var showCreateEvent by remember { mutableStateOf(false) }

    val selectedDateIso = String.format(Locale.US, "%04d-%02d-%02d", displayYear, displayMonth + 1, selectedDay)
    val dayEvents = remember(events, selectedDateIso) { events.filter { it.dateIso == selectedDateIso } }

    val monthCal = remember(displayYear, displayMonth) {
        Calendar.getInstance().apply { set(displayYear, displayMonth, 1) }
    }
    val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val firstDayOfWeekOffset = monthCal.get(Calendar.DAY_OF_WEEK) - 1
    val monthTitle = monthCal.getDisplayName(Calendar.MONTH, Calendar.LONG, Locale.US) + " $displayYear"

    Column(modifier = Modifier.fillMaxSize().padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = {
                    if (displayMonth == 0) { displayMonth = 11; displayYear-- } else displayMonth--
                    selectedDay = 1
                }) { Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month") }
                Text(monthTitle, style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = {
                    if (displayMonth == 11) { displayMonth = 0; displayYear++ } else displayMonth++
                    selectedDay = 1
                }) { Icon(Icons.Default.ChevronRight, contentDescription = "Next Month") }
            }
            OutlinedButton(onClick = { viewModel.openUrlInChrome("https://calendar.google.com", openNewTab = true) }) {
                Text("Google Cal")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
            }
        }

        // Weekday header
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("S", "M", "T", "W", "T", "F", "S").forEach { d ->
                Text(d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        // Month Day Grid
        val cells = List(firstDayOfWeekOffset) { 0 } + (1..daysInMonth).toList()
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            cells.chunked(7).forEach { week ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (i in 0 until 7) {
                        val dayNum = week.getOrNull(i) ?: 0
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1.15f)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        dayNum == 0 -> Color.Transparent
                                        dayNum == selectedDay -> MaterialTheme.colorScheme.primary
                                        else -> Color.Transparent
                                    }
                                )
                                .clickable(enabled = dayNum > 0) { selectedDay = dayNum },
                            contentAlignment = Alignment.Center
                        ) {
                            if (dayNum > 0) {
                                val iso = String.format(Locale.US, "%04d-%02d-%02d", displayYear, displayMonth + 1, dayNum)
                                val hasEvent = events.any { it.dateIso == iso }
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = dayNum.toString(),
                                        color = if (dayNum == selectedDay) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = if (hasEvent) FontWeight.Bold else FontWeight.Normal
                                    )
                                    if (hasEvent) {
                                        Box(
                                            modifier = Modifier
                                                .height(4.dp)
                                                .width(4.dp)
                                                .clip(CircleShape)
                                                .background(if (dayNum == selectedDay) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.tertiary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Events on $selectedDateIso", style = MaterialTheme.typography.titleMedium)
            Button(onClick = { showCreateEvent = true }, modifier = Modifier.testTag("calendar_add_event")) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Add Event")
            }
        }

        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (dayEvents.isEmpty()) {
                item { Text("No events scheduled for this day.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(dayEvents, key = { it.id }) { ev ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, style = MaterialTheme.typography.titleMedium)
                                Text("${ev.timeLabel} • Reminder ${ev.reminderMinutes}m prior", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                if (ev.description.isNotBlank()) Text(ev.description, style = MaterialTheme.typography.bodyMedium)
                            }
                            IconButton(onClick = { viewModel.deleteCalendarEvent(ev.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete event")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateEvent) {
        var title by remember { mutableStateOf("") }
        var timeLabel by remember { mutableStateOf("10:00 AM") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateEvent = false },
            title = { Text("New Event ($selectedDateIso)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true)
                    OutlinedTextField(value = timeLabel, onValueChange = { timeLabel = it }, label = { Text("Time") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addCalendarEvent(title, selectedDateIso, timeLabel, desc, 15)
                        showCreateEvent = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCreateEvent = false }) { Text("Cancel") } }
        )
    }
}

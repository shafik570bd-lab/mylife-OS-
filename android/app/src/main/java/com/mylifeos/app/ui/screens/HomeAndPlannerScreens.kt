package com.mylifeos.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.mylifeos.app.R
import com.mylifeos.app.ui.MyLifeViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: MyLifeViewModel,
    onOpenPlanner: () -> Unit,
    onOpenStudy: () -> Unit
) {
    val tasks by viewModel.allTasks.collectAsState()
    val sessions by viewModel.studySessions.collectAsState()
    val waterToday by viewModel.waterToday.collectAsState()
    val prayerLogs by viewModel.prayerLogsToday.collectAsState()
    val captures by viewModel.quickCaptures.collectAsState()
    val journal by viewModel.journalEntries.collectAsState()

    var captureText by remember { mutableStateOf("") }

    val openTasks = tasks.count { !it.done }
    val doneToday = tasks.count { it.done && it.dateIso == viewModel.todayIso }
    val studyMinutesToday = sessions.filter { it.dateIso == viewModel.todayIso }.sumOf { it.durationMinutes }
    val waterMlToday = waterToday.sumOf { it.amountMl }
    val prayersChecked = prayerLogs.count { it.checked }

    val defaultPrayers = listOf(
        "fajr" to "05:00",
        "dhuhr" to "12:15",
        "asr" to "15:45",
        "maghrib" to "18:05",
        "isha" to "19:30"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.home_heading),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = viewModel.todayIso,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    label = stringResource(R.string.metric_open_tasks),
                    value = "$openTasks",
                    sublabel = "$doneToday done today",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenPlanner
                )
                MetricCard(
                    label = stringResource(R.string.metric_study),
                    value = "${studyMinutesToday}m",
                    sublabel = "today",
                    modifier = Modifier.weight(1f),
                    onClick = onOpenStudy
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MetricCard(
                    label = stringResource(R.string.metric_water),
                    value = "${waterMlToday} ml",
                    sublabel = "logged locally",
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    label = stringResource(R.string.metric_journal),
                    value = "${journal.size}",
                    sublabel = "saved entries",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.prayer_checkins_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "$prayersChecked / 5 checked today (private check-ins only)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        defaultPrayers.forEach { (key, time) ->
                            val checked = prayerLogs.any { it.prayerKey == key && it.checked }
                            FilterChip(
                                selected = checked,
                                onClick = { viewModel.togglePrayerToday(key, time) },
                                label = { Text(key.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.quick_capture_title),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = captureText,
                            onValueChange = { captureText = it },
                            label = { Text(stringResource(R.string.quick_capture_hint)) },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(
                            onClick = {
                                viewModel.addQuickCapture(captureText)
                                captureText = ""
                            }
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.action_save))
                        }
                    }
                }
            }
        }

        if (captures.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.empty_quick_captures),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(captures, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.content,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { viewModel.deleteQuickCapture(item.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    sublabel: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier) {
            MetricCardContent(label, value, sublabel)
        }
    } else {
        Card(modifier = modifier) {
            MetricCardContent(label, value, sublabel)
        }
    }
}

@Composable
private fun MetricCardContent(label: String, value: String, sublabel: String) {
    Column(modifier = Modifier.padding(14.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.height(4.dp))
        Text(text = value, style = MaterialTheme.typography.headlineSmall)
        Text(text = sublabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlannerScreen(viewModel: MyLifeViewModel) {
    val allTasks by viewModel.allTasks.collectAsState()
    val overdue by viewModel.carryForwardCandidates.collectAsState()

    var title by remember { mutableStateOf("") }
    var dueTime by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Personal") }
    var selectedPriority by remember { mutableStateOf("medium") }
    var isReminder by remember { mutableStateOf(false) }
    var filter by remember { mutableStateOf("all") }

    val categories = listOf("Personal", "Study", "Health", "Tutoring", "Finance")
    val priorities = listOf("low", "medium", "high")

    val filtered = when (filter) {
        "open" -> allTasks.filter { !it.done }
        "done" -> allTasks.filter { it.done }
        else -> allTasks
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(text = stringResource(R.string.nav_planner), style = MaterialTheme.typography.headlineSmall)
        }

        if (overdue.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${overdue.size} overdue task(s) from previous days",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = { viewModel.carryForwardAllOverdue() }) {
                            Text("Carry to today")
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.planner_add_task_hint)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dueTime,
                        onValueChange = { dueTime = it },
                        label = { Text("Time (optional, HH:mm)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        priorities.forEach { p ->
                            FilterChip(
                                selected = selectedPriority == p,
                                onClick = { selectedPriority = p },
                                label = { Text(p.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Request reminder alarm", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isReminder, onCheckedChange = { isReminder = it })
                    }
                    Button(
                        onClick = {
                            viewModel.addTask(
                                title = title,
                                category = selectedCategory,
                                priority = selectedPriority,
                                dueTime = dueTime,
                                isReminder = isReminder
                            )
                            title = ""
                            dueTime = ""
                            isReminder = false
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.action_save))
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "All", "open" to "Open", "done" to "Done").forEach { (key, label) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Text(
                    text = stringResource(R.string.empty_planner_tasks),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(filtered, key = { it.id }) { task ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.toggleTaskDone(task.id, !task.done) }) {
                            Icon(
                                imageVector = if (task.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = "Toggle task"
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None
                            )
                            val meta = buildString {
                                append(task.dateIso)
                                task.dueTime?.let { append(" • $it") }
                                append(" • ${task.category}")
                                append(" • ${task.priority}")
                                if (task.kind == "reminder") append(" • reminder")
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteTask(task.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete task")
                        }
                    }
                }
            }
        }
    }
}

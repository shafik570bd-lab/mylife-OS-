package com.mylifeos.app.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.mylifeos.app.R
import com.mylifeos.app.data.local.DashboardSectionEntity
import com.mylifeos.app.data.local.PlannerTaskEntity
import com.mylifeos.app.planner.ReminderDeliveryStatus
import com.mylifeos.app.ui.MyLifeViewModel
import java.time.LocalDate

private fun dashboardSectionLabel(key: String): String = when (key) {
    "overview" -> "Today's overview"
    "priority_tasks" -> "Priority tasks"
    "upcoming_events" -> "Upcoming events & reminders"
    "study" -> "Study activity"
    "habits_goals" -> "Habits & goals"
    "health" -> "Health highlights"
    "prayer" -> "Private prayer check-ins"
    "quick_capture" -> "Quick Capture"
    else -> key.replace("_", " ").replaceFirstChar { it.uppercase() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    viewModel: MyLifeViewModel,
    onOpenPlanner: () -> Unit,
    onOpenStudy: () -> Unit,
    onOpenAnalytics: () -> Unit = {}
) {
    val tasks by viewModel.allTasks.collectAsState()
    val sessions by viewModel.studySessions.collectAsState()
    val courses by viewModel.courses.collectAsState()
    val flashcards by viewModel.flashcards.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val goals by viewModel.lifeGoals.collectAsState()
    val waterToday by viewModel.waterToday.collectAsState()
    val sleepRecords by viewModel.sleepRecords.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val prayerLogs by viewModel.prayerLogsToday.collectAsState()
    val captures by viewModel.quickCaptures.collectAsState()
    val journal by viewModel.journalEntries.collectAsState()
    val prefs by viewModel.preferences.collectAsState()
    val storedSections by viewModel.dashboardSections.collectAsState()

    var captureText by remember { mutableStateOf("") }
    var showCustomize by remember { mutableStateOf(false) }

    val orderedSections = remember(storedSections) {
        if (storedSections.isNotEmpty()) {
            storedSections.sortedBy { it.displayOrder }
        } else {
            MyLifeViewModel.DEFAULT_DASHBOARD_SECTION_KEYS.mapIndexed { idx, key ->
                DashboardSectionEntity(sectionKey = key, displayOrder = idx, isVisible = true)
            }
        }
    }

    val openTasks = tasks.count { !it.done }
    val doneToday = tasks.count { it.done && it.dateIso == viewModel.todayIso }
    val priorityTasks = tasks.filter { !it.done && it.priority == "high" }.take(5)
    val upcomingEvents = tasks
        .filter { !it.done && (it.kind == "appointment" || it.kind == "event" || it.kind == "reminder") && it.dateIso >= viewModel.todayIso }
        .sortedWith(compareBy({ it.dateIso }, { it.dueTime ?: "99:99" }))
        .take(5)
    val studyMinutesToday = sessions.filter { it.dateIso == viewModel.todayIso }.sumOf { it.durationMinutes }
    val dueFlashcards = flashcards.count { it.nextReviewDateIso <= viewModel.todayIso }
    val waterMlToday = waterToday.sumOf { it.amountMl }
    val exerciseMinutesToday = exercises.filter { it.dateIso == viewModel.todayIso }.sumOf { it.durationMinutes }
    val latestSleep = sleepRecords.firstOrNull()
    val prayersChecked = prayerLogs.count { it.checked }
    val habitsDoneToday = habits.count { h ->
        h.completedDatesCsv.split(",").any { it.trim() == viewModel.todayIso }
    }
    val avgGoalPct = if (goals.isEmpty()) null else goals.map { it.progressPct }.average().toInt()
    val spacing = if (prefs.dashboardCompactMode) 8.dp else 12.dp

    val defaultPrayers = listOf(
        Triple("fajr", "05:00", R.string.prayer_fajr),
        Triple("dhuhr", "12:15", R.string.prayer_dhuhr),
        Triple("asr", "15:45", R.string.prayer_asr),
        Triple("maghrib", "18:05", R.string.prayer_maghrib),
        Triple("isha", "19:30", R.string.prayer_isha)
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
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
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = onOpenAnalytics) {
                        Icon(Icons.Outlined.Analytics, contentDescription = "Open analytics")
                    }
                    IconButton(onClick = { showCustomize = !showCustomize }) {
                        Icon(Icons.Outlined.Tune, contentDescription = "Customize dashboard")
                    }
                }
            }
        }

        if (showCustomize) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Customize dashboard widgets", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Show, hide, or reorder widgets. Saved locally on this device.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        orderedSections.forEachIndexed { idx, section ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dashboardSectionLabel(section.sectionKey),
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = { viewModel.moveDashboardSection(section.sectionKey, -1) }
                                ) {
                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up")
                                }
                                IconButton(
                                    enabled = idx < orderedSections.lastIndex,
                                    onClick = { viewModel.moveDashboardSection(section.sectionKey, 1) }
                                ) {
                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down")
                                }
                                Switch(
                                    checked = section.isVisible,
                                    onCheckedChange = { viewModel.toggleDashboardSection(section.sectionKey, it) }
                                )
                            }
                        }
                    }
                }
            }
        }

        orderedSections.filter { it.isVisible }.forEach { section ->
            when (section.sectionKey) {
                "overview" -> item(key = "sec_overview") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricCard(
                                label = stringResource(R.string.metric_open_tasks),
                                value = "$openTasks",
                                sublabel = "$doneToday ${stringResource(R.string.metric_done_today)}",
                                modifier = Modifier.weight(1f),
                                onClick = onOpenPlanner
                            )
                            MetricCard(
                                label = stringResource(R.string.metric_study),
                                value = "${studyMinutesToday}m",
                                sublabel = stringResource(R.string.metric_today),
                                modifier = Modifier.weight(1f),
                                onClick = onOpenStudy
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MetricCard(
                                label = stringResource(R.string.metric_water),
                                value = "${waterMlToday} ml",
                                sublabel = stringResource(R.string.metric_logged_locally),
                                modifier = Modifier.weight(1f)
                            )
                            MetricCard(
                                label = stringResource(R.string.metric_journal),
                                value = "${journal.size}",
                                sublabel = stringResource(R.string.metric_saved_entries),
                                modifier = Modifier.weight(1f),
                                onClick = onOpenAnalytics
                            )
                        }
                        OutlinedButton(onClick = onOpenAnalytics, modifier = Modifier.fillMaxWidth()) {
                            Text("Open Progress Analytics (7d / 30d / 12m)")
                        }
                    }
                }

                "priority_tasks" -> item(key = "sec_priority_tasks") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Priority tasks", style = MaterialTheme.typography.titleMedium)
                                TextButton(onClick = onOpenPlanner) { Text("Planner") }
                            }
                            if (priorityTasks.isEmpty()) {
                                Text(
                                    "No open high-priority tasks.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                priorityTasks.forEach { task ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        IconButton(onClick = { viewModel.toggleTaskDone(task.id, !task.done) }) {
                                            Icon(
                                                if (task.done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                                contentDescription = "Toggle task"
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(task.title, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                "${task.dateIso}${task.dueTime?.let { " • $it" } ?: ""} • ${task.category}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "upcoming_events" -> item(key = "sec_upcoming_events") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Upcoming events & reminders", style = MaterialTheme.typography.titleMedium)
                            if (upcomingEvents.isEmpty()) {
                                Text(
                                    "No upcoming appointments, events, or reminders.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                upcomingEvents.forEach { ev ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(ev.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                        Text(
                                            "${ev.dateIso}${ev.dueTime?.let { " $it" } ?: ""}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "study" -> item(key = "sec_study") {
                    Card(onClick = onOpenStudy, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Study activity", style = MaterialTheme.typography.titleMedium)
                            Text(
                                "Today: ${studyMinutesToday} min • Due flashcards: $dueFlashcards • Courses: ${courses.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                "habits_goals" -> item(key = "sec_habits_goals") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Habits & goals", style = MaterialTheme.typography.titleMedium)
                            val goalSummary = avgGoalPct?.let { "$it% avg across ${goals.size} goal(s)" } ?: "No goals yet"
                            Text(
                                "Habits today: $habitsDoneToday / ${habits.size} • Goals: $goalSummary",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (habits.isNotEmpty()) {
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    habits.take(6).forEach { h ->
                                        val done = h.completedDatesCsv.split(",").any { it.trim() == viewModel.todayIso }
                                        FilterChip(
                                            selected = done,
                                            onClick = { viewModel.toggleHabitToday(h) },
                                            label = { Text(h.name) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "health" -> item(key = "sec_health") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Health highlights", style = MaterialTheme.typography.titleMedium)
                            val sleepLabel = latestSleep?.let {
                                "${it.durationMinutes / 60}h ${it.durationMinutes % 60}m (quality ${it.quality}/5)"
                            } ?: "No sleep logged"
                            Text(
                                "Water today: ${waterMlToday} ml • Exercise today: ${exerciseMinutesToday} min",
                                style = MaterialTheme.typography.bodySmall
                            )
                            Text(
                                "Latest sleep: $sleepLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                "prayer" -> if (prefs.dashboardShowPrayerCard) {
                    item(key = "sec_prayer") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = stringResource(R.string.prayer_checkins_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "$prayersChecked / 5 (${stringResource(R.string.prayer_checkins_subtitle)})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    defaultPrayers.forEach { (key, time, labelRes) ->
                                        val checked = prayerLogs.any { it.prayerKey == key && it.checked }
                                        FilterChip(
                                            selected = checked,
                                            onClick = { viewModel.togglePrayerToday(key, time) },
                                            label = { Text(stringResource(labelRes)) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                "quick_capture" -> if (prefs.dashboardShowQuickCapture) {
                    item(key = "sec_quick_capture") {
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
                                        enabled = captureText.isNotBlank(),
                                        onClick = {
                                            viewModel.addQuickCapture(captureText)
                                            captureText = ""
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Add, contentDescription = stringResource(R.string.action_save))
                                    }
                                }
                                if (captures.isEmpty()) {
                                    Text(
                                        text = stringResource(R.string.empty_quick_captures),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else {
                                    captures.take(5).forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = item.content,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(onClick = { viewModel.deleteQuickCapture(item.id) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
                                            }
                                        }
                                    }
                                }
                            }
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
    val tabs = listOf("Daily", "Weekly", "Monthly", "Yearly", "Routines", "Milestones")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.nav_planner),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        ScrollableTabRow(selectedTabIndex = selectedTab) {
            tabs.forEachIndexed { index, label ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(label) }
                )
            }
        }

        when (selectedTab) {
            0, 1, 2, 3 -> PlannerTasksTab(viewModel, mode = tabs[selectedTab])
            4 -> RoutinesTab(viewModel)
            5 -> MilestonesTab(viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlannerTasksTab(viewModel: MyLifeViewModel, mode: String) {
    val context = LocalContext.current
    val allTasks by viewModel.allTasks.collectAsState()
    val overdue by viewModel.carryForwardCandidates.collectAsState()
    val reminderStatuses by viewModel.reminderStatuses.collectAsState()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.refreshReminderStatuses()
    }

    val activeReminders = remember(allTasks) {
        allTasks.filter { !it.done && (it.kind == "reminder" || it.exactAlarmRequested) && !it.dueTime.isNullOrBlank() }
    }
    val hasActiveExactReminders = remember(activeReminders) {
        activeReminders.any { it.exactAlarmRequested }
    }
    val canPostNotifications = remember(reminderStatuses, activeReminders) {
        viewModel.canPostNotifications()
    }
    val canScheduleExactAlarms = remember(reminderStatuses, activeReminders) {
        viewModel.canScheduleExactAlarms()
    }

    val today = remember(viewModel.todayIso) { LocalDate.parse(viewModel.todayIso) }
    val weekEndIso = remember(today) { today.plusDays(6).toString() }
    val monthPrefix = remember(viewModel.todayIso) { viewModel.todayIso.take(7) }
    val yearPrefix = remember(viewModel.todayIso) { viewModel.todayIso.take(4) }

    var title by remember { mutableStateOf("") }
    var dateIso by remember { mutableStateOf(viewModel.todayIso) }
    var dueTime by remember { mutableStateOf("") }
    var durationText by remember { mutableStateOf("") }
    var notesText by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Personal") }
    var selectedPriority by remember { mutableStateOf("medium") }
    var selectedKind by remember { mutableStateOf("task") }
    var selectedRecurrence by remember { mutableStateOf("none") }
    var filter by remember { mutableStateOf("all") }

    var editingTask by remember { mutableStateOf<PlannerTaskEntity?>(null) }
    var deleteTaskId by remember { mutableStateOf<String?>(null) }

    val categories = listOf("Personal", "Study", "Health", "Tutoring", "Finance", "Work")
    val priorities = listOf("low", "medium", "high")
    val kinds = listOf("task", "appointment", "event", "reminder")
    val recurrences = listOf("none", "daily", "weekly", "monthly")

    val inPeriod = remember(allTasks, mode, viewModel.todayIso) {
        when (mode) {
            "Daily" -> allTasks.filter { it.dateIso == viewModel.todayIso || it.recurrence == "daily" }
            "Weekly" -> allTasks.filter { it.dateIso in viewModel.todayIso..weekEndIso || it.recurrence == "daily" || it.recurrence == "weekly" }
            "Monthly" -> allTasks.filter { it.dateIso.startsWith(monthPrefix) || it.recurrence != "none" }
            else -> allTasks.filter { it.dateIso.startsWith(yearPrefix) || it.recurrence != "none" }
        }
    }

    val filtered = when (filter) {
        "open" -> inPeriod.filter { !it.done }
        "done" -> inPeriod.filter { it.done }
        else -> inPeriod
    }

    val completedCount = inPeriod.count { it.done }
    val openCount = inPeriod.count { !it.done }
    val highCount = inPeriod.count { !it.done && it.priority == "high" }

    if (deleteTaskId != null) {
        AlertDialog(
            onDismissRequest = { deleteTaskId = null },
            title = { Text("Delete item?") },
            text = { Text("This removes the planner record from local storage.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteTaskId?.let { viewModel.deleteTask(it) }
                    deleteTaskId = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteTaskId = null }) { Text("Cancel") }
            }
        )
    }

    editingTask?.let { target ->
        var editTitle by remember(target.id) { mutableStateOf(target.title) }
        var editDate by remember(target.id) { mutableStateOf(target.dateIso) }
        var editTime by remember(target.id) { mutableStateOf(target.dueTime ?: "") }
        var editNotes by remember(target.id) { mutableStateOf(target.notes ?: "") }
        var editCategory by remember(target.id) { mutableStateOf(target.category) }
        var editPriority by remember(target.id) { mutableStateOf(target.priority) }
        var editKind by remember(target.id) { mutableStateOf(target.kind) }
        var editRecurrence by remember(target.id) { mutableStateOf(target.recurrence) }

        AlertDialog(
            onDismissRequest = { editingTask = null },
            title = { Text("Edit planner item") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(editTitle, { editTitle = it }, label = { Text("Title") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(editDate, { editDate = it }, label = { Text("YYYY-MM-DD") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(editTime, { editTime = it }, label = { Text("HH:mm") }, modifier = Modifier.weight(0.7f), singleLine = true)
                    }
                    OutlinedTextField(editNotes, { editNotes = it }, label = { Text("Notes") })
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        priorities.forEach { p ->
                            FilterChip(selected = editPriority == p, onClick = { editPriority = p }, label = { Text(p) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        kinds.forEach { k ->
                            FilterChip(selected = editKind == k, onClick = { editKind = k }, label = { Text(k) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        recurrences.forEach { r ->
                            FilterChip(selected = editRecurrence == r, onClick = { editRecurrence = r }, label = { Text(r) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = editTitle.isNotBlank(),
                    onClick = {
                        val validDate = editDate.trim().takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: target.dateIso
                        viewModel.updateTask(
                            target.copy(
                                title = editTitle,
                                dateIso = validDate,
                                dueTime = editTime.trim().takeIf { it.isNotEmpty() },
                                notes = editNotes.trim().takeIf { it.isNotEmpty() },
                                category = editCategory,
                                priority = editPriority,
                                kind = editKind,
                                recurrence = editRecurrence,
                                exactAlarmRequested = editKind == "reminder"
                            )
                        )
                        editingTask = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingTask = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (activeReminders.isNotEmpty() && !canPostNotifications) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Notifications are disabled",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Allow notifications so your scheduled reminders can appear. Delivery still depends on Android battery settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                runCatching { context.startActivity(viewModel.appNotificationSettingsIntent()) }
                            }
                        }) {
                            Text("Enable notifications")
                        }
                    }
                }
            }
        } else if (hasActiveExactReminders && !canScheduleExactAlarms) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Exact alarms unavailable",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = "Reminders are scheduled approximately as a fallback. You can allow exact alarms in system settings for tighter timing, though battery restrictions may still delay delivery.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(onClick = {
                            viewModel.exactAlarmSettingsIntent()?.let { intent ->
                                runCatching { context.startActivity(intent) }
                            }
                        }) {
                            Text("Alarm settings")
                        }
                    }
                }
            }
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
                            Text(stringResource(R.string.planner_carry_to_today))
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (mode == "Daily") "Daily review (${viewModel.todayIso})" else "$mode overview",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Text(
                        text = "Completed: $completedCount • Open: $openCount • High priority: $highCount • Overdue: ${overdue.size}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = dateIso,
                            onValueChange = { dateIso = it },
                            label = { Text("Date (YYYY-MM-DD)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = dueTime,
                            onValueChange = { dueTime = it },
                            label = { Text("Time (HH:mm)") },
                            modifier = Modifier.weight(0.75f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = durationText,
                            onValueChange = { durationText = it },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.55f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = notesText,
                        onValueChange = { notesText = it },
                        label = { Text("Notes (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        kinds.forEach { k ->
                            FilterChip(
                                selected = selectedKind == k,
                                onClick = { selectedKind = k },
                                label = { Text(k.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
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
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        recurrences.forEach { r ->
                            FilterChip(
                                selected = selectedRecurrence == r,
                                onClick = { selectedRecurrence = r },
                                label = { Text(if (r == "none") "Once" else r.replaceFirstChar { it.uppercase() }) }
                            )
                        }
                    }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            val isReminder = selectedKind == "reminder"
                            viewModel.addTask(
                                title = title,
                                category = selectedCategory,
                                priority = selectedPriority,
                                dueTime = dueTime,
                                isReminder = isReminder,
                                dateIso = dateIso,
                                kind = selectedKind,
                                recurrence = selectedRecurrence,
                                durationMinutes = durationText.toIntOrNull(),
                                notes = notesText
                            )
                            if (isReminder && dueTime.isNotBlank() && !canPostNotifications &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            title = ""
                            dueTime = ""
                            durationText = ""
                            notesText = ""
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
                listOf(
                    "all" to R.string.filter_all,
                    "open" to R.string.filter_open,
                    "done" to R.string.filter_done
                ).forEach { (key, labelRes) ->
                    FilterChip(
                        selected = filter == key,
                        onClick = { filter = key },
                        label = { Text(stringResource(labelRes)) }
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
                val isOverdue = !task.done && task.recurrence == "none" && task.dateIso < viewModel.todayIso
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = if (isOverdue) {
                        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))
                    } else {
                        CardDefaults.cardColors()
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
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
                                task.durationMinutes?.let { append(" (${it}m)") }
                                append(" • ${task.category}")
                                append(" • ${task.priority}")
                                if (task.kind != "task") append(" • ${task.kind}")
                                if (task.recurrence != "none") append(" • ${task.recurrence}")
                                if (isOverdue) append(" • overdue")
                            }
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            task.notes?.takeIf { it.isNotBlank() }?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall)
                            }
                            if (!task.done && (task.kind == "reminder" || task.exactAlarmRequested) && !task.dueTime.isNullOrBlank()) {
                                val scheduleResult = reminderStatuses[task.id]
                                if (scheduleResult != null) {
                                    val statusColor = when (scheduleResult.status) {
                                        ReminderDeliveryStatus.SCHEDULED_EXACT -> MaterialTheme.colorScheme.primary
                                        ReminderDeliveryStatus.FAILED,
                                        ReminderDeliveryStatus.WAITING_FOR_PERMISSION -> MaterialTheme.colorScheme.error
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Text(
                                        text = scheduleResult.status.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { editingTask = task }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit task")
                        }
                        IconButton(onClick = { deleteTaskId = task.id }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.action_delete))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoutinesTab(viewModel: MyLifeViewModel) {
    val routines by viewModel.routines.collectAsState()
    var name by remember { mutableStateOf("") }
    var recurrence by remember { mutableStateOf("daily") }
    var stepTitle by remember { mutableStateOf("") }
    var startTime by remember { mutableStateOf("07:00") }
    var duration by remember { mutableStateOf("20") }
    var deleteRoutineId by remember { mutableStateOf<String?>(null) }

    if (deleteRoutineId != null) {
        AlertDialog(
            onDismissRequest = { deleteRoutineId = null },
            title = { Text("Delete routine?") },
            text = { Text("This deletes the routine and its linked steps.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteRoutineId?.let { viewModel.deleteRoutine(it) }
                    deleteRoutineId = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleteRoutineId = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Custom routine builder", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(name, { name = it }, label = { Text("Routine name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("daily", "weekdays", "weekly").forEach { r ->
                            FilterChip(selected = recurrence == r, onClick = { recurrence = r }, label = { Text(r.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    OutlinedTextField(stepTitle, { stepTitle = it }, label = { Text("First step title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(startTime, { startTime = it }, label = { Text("Start (HH:mm)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(
                            duration,
                            { duration = it },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.6f),
                            singleLine = true
                        )
                    }
                    Button(
                        enabled = name.isNotBlank(),
                        onClick = {
                            viewModel.addRoutine(
                                name = name,
                                recurrence = recurrence,
                                firstStepTitle = stepTitle,
                                startTime = startTime,
                                durationMinutes = duration.toIntOrNull() ?: 20
                            )
                            name = ""
                            stepTitle = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save routine") }
                }
            }
        }
        if (routines.isEmpty()) {
            item { Text("No custom routines created yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(routines, key = { it.id }) { routine ->
                val steps by viewModel.observeRoutineSteps(routine.id).collectAsState(initial = emptyList())
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(routine.name, style = MaterialTheme.typography.titleSmall)
                            Text("Recurrence: ${routine.recurrence}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            steps.forEach { st ->
                                Text("• ${st.startTime} — ${st.title} (${st.durationMinutes} min)", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = { deleteRoutineId = routine.id }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete routine")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MilestonesTab(viewModel: MyLifeViewModel) {
    val milestones by viewModel.goalMilestones.collectAsState()
    var title by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("monthly") }
    var period by remember { mutableStateOf(viewModel.todayIso.take(7)) }
    var category by remember { mutableStateOf("Personal") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Goal milestones", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(title, { title = it }, label = { Text("Milestone title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(period, { period = it }, label = { Text("Period (e.g., 2026-Q1)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(category, { category = it }, label = { Text("Category") }, modifier = Modifier.weight(0.8f), singleLine = true)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("yearly", "quarterly", "monthly", "weekly", "daily").forEach { lvl ->
                            FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(lvl.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            viewModel.addGoalMilestone(level, title, period, category)
                            title = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add milestone") }
                }
            }
        }
        if (milestones.isEmpty()) {
            item { Text("No goal milestones added yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(milestones, key = { it.id }) { m ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.title, style = MaterialTheme.typography.bodyLarge)
                            Text("${m.level} • ${m.periodLabel} • ${m.category} • ${m.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { viewModel.cycleMilestoneStatus(m) }) {
                            Text("Next")
                        }
                        IconButton(onClick = { viewModel.deleteMilestone(m.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete milestone")
                        }
                    }
                }
            }
        }
    }
}

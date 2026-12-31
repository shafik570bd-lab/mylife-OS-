package com.mylifeos.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mylifeos.app.analytics.AnalyticsAggregationEngine
import com.mylifeos.app.ui.MyLifeViewModel
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(viewModel: MyLifeViewModel) {
    val tasks by viewModel.allTasks.collectAsState()
    val sessions by viewModel.studySessions.collectAsState()
    val sleepRecords by viewModel.sleepRecords.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val waterLogs by viewModel.allWaterLogs.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val journalEntries by viewModel.journalEntries.collectAsState()
    val habits by viewModel.habits.collectAsState()
    val goals by viewModel.lifeGoals.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    var selectedPeriod by remember { mutableStateOf("7d") }
    var timelineDomain by remember { mutableStateOf("All") }

    val endDate = remember(viewModel.todayIso) { LocalDate.parse(viewModel.todayIso) }
    val startDateIso = remember(endDate, selectedPeriod) {
        when (selectedPeriod) {
            "30d" -> endDate.minusDays(29).toString()
            "12m" -> endDate.minusMonths(12).plusDays(1).toString()
            else -> endDate.minusDays(6).toString()
        }
    }

    val snapshot = remember(
        startDateIso,
        viewModel.todayIso,
        tasks,
        sessions,
        sleepRecords,
        exercises,
        waterLogs,
        transactions,
        journalEntries,
        habits,
        goals
    ) {
        AnalyticsAggregationEngine.summarizePeriod(
            startDateIso = startDateIso,
            endDateIso = viewModel.todayIso,
            tasks = tasks,
            studySessions = sessions,
            sleepRecords = sleepRecords,
            exercises = exercises,
            waterLogs = waterLogs,
            transactions = transactions,
            journalEntries = journalEntries,
            habits = habits,
            goals = goals
        )
    }

    val timeline = remember(
        tasks,
        sessions,
        sleepRecords,
        exercises,
        transactions,
        journalEntries,
        prefs.currency,
        timelineDomain,
        startDateIso
    ) {
        AnalyticsAggregationEngine.buildUnifiedTimeline(
            tasks = tasks,
            studySessions = sessions,
            sleepRecords = sleepRecords,
            exercises = exercises,
            transactions = transactions,
            journalEntries = journalEntries,
            currency = prefs.currency
        )
            .filter { it.dateIso in startDateIso..viewModel.todayIso }
            .filter { timelineDomain == "All" || it.domain == timelineDomain }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Progress Analytics", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Independent offline summaries ($startDateIso to ${viewModel.todayIso}). Missing days are excluded from averages. No overall life score.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("7d" to "7 Days", "30d" to "30 Days", "12m" to "12 Months").forEach { (key, label) ->
                    FilterChip(
                        selected = selectedPeriod == key,
                        onClick = { selectedPeriod = key },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Tasks & Study
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsCard(
                    title = "Tasks",
                    primary = "${snapshot.tasksCompleted} done",
                    detail = "${snapshot.tasksOpen} open in period",
                    modifier = Modifier.weight(1f)
                )
                AnalyticsCard(
                    title = "Study",
                    primary = "${snapshot.study.totalMinutes} min",
                    detail = "${snapshot.study.sessionCount} session(s)",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (snapshot.study.minutesByMode.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Study mode breakdown", style = MaterialTheme.typography.titleSmall)
                        snapshot.study.minutesByMode.entries.sortedByDescending { it.value }.forEach { (mode, mins) ->
                            Text("• ${mode.replaceFirstChar { it.uppercase() }}: $mins min", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        // Habits & Goals
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnalyticsCard(
                    title = "Habits (gentle)",
                    primary = "${snapshot.habits.totalCheckInsInRange}",
                    detail = "${snapshot.habits.activeDaysCount} active day(s) • ${snapshot.habits.totalHabits} tracked",
                    modifier = Modifier.weight(1f)
                )
                AnalyticsCard(
                    title = "Goals",
                    primary = snapshot.goals.avgProgressPct?.let { "$it%" } ?: "—",
                    detail = "${snapshot.goals.totalGoals} goal(s) tracked",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Health (descriptive, non-diagnostic)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Health & Recovery (logged days only)", style = MaterialTheme.typography.titleSmall)
                    val sleepAvgText = snapshot.sleep.avgDurationMinutes?.let {
                        "${it / 60}h ${it % 60}m avg"
                    } ?: "—"
                    val sleepQualText = snapshot.sleep.avgQuality?.let { "$it/5" } ?: "—"
                    val waterAvgText = snapshot.hydration.avgDailyWaterMl?.let { "$it ml/day avg" } ?: "—"
                    Text(
                        "Sleep: $sleepAvgText • quality $sleepQualText • ${snapshot.sleep.nightsLogged} night(s) • ${snapshot.sleep.restDays} rest day(s)",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Exercise: ${snapshot.exerciseMinutes} min total",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Hydration: $waterAvgText (${snapshot.hydration.loggedDaysCount} logged day(s))",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Journal entries in period: ${snapshot.journalCount}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Finance
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Finance (${prefs.currency})", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Income: ${snapshot.finance.income} • Expense: ${snapshot.finance.expense} • Net: ${snapshot.finance.net}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "${snapshot.finance.transactionCount} transaction(s) in period",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    snapshot.finance.expenseByCategory.entries.sortedByDescending { it.value }.forEach { (cat, amt) ->
                        Text("• $cat: $amt ${prefs.currency}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        // Unified Personal Timeline
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Unified Personal Timeline", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("All", "Task", "Study", "Sleep", "Exercise", "Finance", "Journal").forEach { domain ->
                        FilterChip(
                            selected = timelineDomain == domain,
                            onClick = { timelineDomain = domain },
                            label = { Text(domain) }
                        )
                    }
                }
            }
        }

        if (timeline.isEmpty()) {
            item {
                Text(
                    "No recorded activity in this period for the selected filter.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(timeline.take(50), key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(item.domain, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text(item.dateIso, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(item.title, style = MaterialTheme.typography.bodyMedium)
                        Text(item.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsCard(
    title: String,
    primary: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(primary, style = MaterialTheme.typography.headlineSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

package com.mylifeos.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.unit.dp
import com.mylifeos.app.R
import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.data.preferences.AppThemeMode
import com.mylifeos.app.ui.BackupUiState
import com.mylifeos.app.ui.MyLifeViewModel

@Composable
fun LifeScreen(viewModel: MyLifeViewModel) {
    val tabs = listOf("Health", "Tutoring", "Finance", "Goals & Habits", "Prayer & Journal")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.nav_life),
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
            0 -> HealthTab(viewModel)
            1 -> TutoringTab(viewModel)
            2 -> FinanceTab(viewModel)
            3 -> GoalsHabitsTab(viewModel)
            4 -> PrayerJournalTab(viewModel)
        }
    }
}

@Composable
private fun HealthTab(viewModel: MyLifeViewModel) {
    val meals by viewModel.meals.collectAsState()
    val waterToday by viewModel.waterToday.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val sleep by viewModel.sleepRecords.collectAsState()
    val wellbeing by viewModel.wellbeingCheckIns.collectAsState()

    var mealDesc by remember { mutableStateOf("") }
    var exType by remember { mutableStateOf("") }
    var exMin by remember { mutableStateOf("30") }
    var sleepHours by remember { mutableStateOf("7") }
    var wbNote by remember { mutableStateOf("") }
    var wbMood by remember { mutableIntStateOf(3) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Water today", style = MaterialTheme.typography.titleSmall)
                        Text("${waterToday.sumOf { it.amountMl }} ml", style = MaterialTheme.typography.headlineSmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { viewModel.addWater(250) }) { Text("+250 ml") }
                        OutlinedButton(onClick = { viewModel.addWater(500) }) { Text("+500 ml") }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Meals", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(mealDesc, { mealDesc = it }, label = { Text("What did you eat?") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            viewModel.addMeal("meal", mealDesc)
                            mealDesc = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Log meal") }
                }
            }
        }

        items(meals.take(5), key = { it.id }) { m ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.description, style = MaterialTheme.typography.bodyMedium)
                        Text("${m.dateIso} • ${m.time}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.deleteMeal(m.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Exercise & Sleep", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(exType, { exType = it }, label = { Text("Activity") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(
                            exMin,
                            { exMin = it },
                            label = { Text("Min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.5f),
                            singleLine = true
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.addExercise(exType, exMin.toIntOrNull() ?: 30)
                            exType = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Log exercise (${exercises.size} total)") }

                    OutlinedTextField(
                        sleepHours,
                        { sleepHours = it },
                        label = { Text("Sleep hours") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedButton(
                        onClick = {
                            val hrs = (sleepHours.toIntOrNull() ?: 7).coerceIn(1, 18)
                            viewModel.addSleep("23:00", "06:00", hrs * 60, 4)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Log sleep (${sleep.size} total)") }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Wellbeing check-in (personal log, non-medical)", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { score ->
                            FilterChip(
                                selected = wbMood == score,
                                onClick = { wbMood = score },
                                label = { Text("$score") }
                            )
                        }
                    }
                    OutlinedTextField(wbNote, { wbNote = it }, label = { Text("Short reflection (optional)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.addWellbeing(wbMood, 3, wbMood, "logged", wbNote)
                            wbNote = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save check-in (${wellbeing.size} total)") }
                }
            }
        }
    }
}

@Composable
private fun TutoringTab(viewModel: MyLifeViewModel) {
    val students by viewModel.students.collectAsState()
    val lessons by viewModel.lessons.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    var label by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var rate by remember { mutableStateOf("500") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Use anonymized student labels (e.g., Student A).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(label, { label = it }, label = { Text("Student label") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(subject, { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(
                        rate,
                        { rate = it },
                        label = { Text("Rate per lesson (${prefs.currency})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        onClick = {
                            viewModel.addStudent(label, subject, rate.toDoubleOrNull() ?: 0.0)
                            label = ""
                            subject = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add student") }
                }
            }
        }

        if (students.isEmpty()) {
            item { Text("No tutoring students added yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(students, key = { it.id }) { s ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${s.label} — ${s.subject}", style = MaterialTheme.typography.titleSmall)
                            Text("${s.ratePerLesson} ${prefs.currency} / lesson", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { viewModel.addLessonForStudent(s) }) {
                            Text("+ Lesson")
                        }
                    }
                }
            }
        }

        if (lessons.isNotEmpty()) {
            item { Text("Recent lessons", style = MaterialTheme.typography.titleSmall) }
            items(lessons, key = { it.id }) { l ->
                val studentLabel = students.firstOrNull { it.id == l.studentId }?.label ?: "Student"
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("$studentLabel • ${l.dateIso}", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${l.amount} ${prefs.currency} • ${if (l.paid) "Paid" else "Unpaid"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!l.paid) {
                            Button(onClick = { viewModel.markLessonPaidWithIncome(l, studentLabel) }) {
                                Text("Mark Paid")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceTab(viewModel: MyLifeViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val shopping by viewModel.shoppingItems.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    var kind by remember { mutableStateOf("expense") }
    var category by remember { mutableStateOf("General") }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var shoppingLabel by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val totalIncome = transactions.filter { it.kind == "income" }.sumOf { it.amount }
    val totalExpense = transactions.filter { it.kind == "expense" }.sumOf { it.amount }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete transaction?") },
            text = { Text("This removes the manual ledger entry from your device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteId?.let { viewModel.deleteTransaction(it) }
                        pendingDeleteId = null
                    }
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Manual Offline Ledger (${prefs.currency})", style = MaterialTheme.typography.titleSmall)
                    Text("Income: $totalIncome  •  Expense: $totalExpense  •  Balance: ${totalIncome - totalExpense}", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = kind == "expense", onClick = { kind = "expense" }, label = { Text("Expense") })
                        FilterChip(selected = kind == "income", onClick = { kind = "income" }, label = { Text("Income") })
                    }
                    OutlinedTextField(description, { description = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(category, { category = it }, label = { Text("Category") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(
                            amount,
                            { amount = it },
                            label = { Text("Amount") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.7f),
                            singleLine = true
                        )
                    }
                    Button(
                        onClick = {
                            viewModel.addTransaction(kind, category, description, amount.toDoubleOrNull() ?: 0.0)
                            description = ""
                            amount = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Record transaction") }
                }
            }
        }

        if (transactions.isEmpty()) {
            item { Text("No transactions recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(transactions, key = { it.id }) { tx ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.description, style = MaterialTheme.typography.bodyLarge)
                            Text("${tx.dateIso} • ${tx.category} • ${tx.kind}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${if (tx.kind == "income") "+" else "-"}${tx.amount}", style = MaterialTheme.typography.titleSmall)
                        IconButton(onClick = { pendingDeleteId = tx.id }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Shopping list", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(shoppingLabel, { shoppingLabel = it }, label = { Text("Item") }, modifier = Modifier.weight(1f), singleLine = true)
                        Button(onClick = {
                            viewModel.addShoppingItem(shoppingLabel)
                            shoppingLabel = ""
                        }) { Text("Add") }
                    }
                    shopping.forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = s.checked, onCheckedChange = { viewModel.toggleShoppingItem(s) })
                            Text(s.label, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoalsHabitsTab(viewModel: MyLifeViewModel) {
    val goals by viewModel.lifeGoals.collectAsState()
    val habits by viewModel.habits.collectAsState()
    var goalTitle by remember { mutableStateOf("") }
    var habitName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Life goals", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(goalTitle, { goalTitle = it }, label = { Text("Goal title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            viewModel.addLifeGoal(goalTitle, "medium", "Personal")
                            goalTitle = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add goal") }
                }
            }
        }
        items(goals, key = { it.id }) { g ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(g.title, style = MaterialTheme.typography.bodyLarge)
                        Text("${g.horizon} • ${g.progressPct}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { viewModel.bumpLifeGoalProgress(g, 10) }) { Text("+10%") }
                    IconButton(onClick = { viewModel.deleteLifeGoal(g.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gentle habits (no streak penalties)", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(habitName, { habitName = it }, label = { Text("Habit name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            viewModel.addHabit(habitName)
                            habitName = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add habit") }
                }
            }
        }
        items(habits, key = { it.id }) { h ->
            val doneToday = h.completedDatesCsv.split(",").any { it.trim() == viewModel.todayIso }
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = doneToday, onCheckedChange = { viewModel.toggleHabitToday(h) })
                    Text(h.name, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.deleteHabit(h.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrayerJournalTab(viewModel: MyLifeViewModel) {
    val prayerLogs by viewModel.prayerLogsToday.collectAsState()
    val journal by viewModel.journalEntries.collectAsState()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }

    val prayers = listOf(
        "fajr" to "05:00",
        "dhuhr" to "12:15",
        "asr" to "15:45",
        "maghrib" to "18:05",
        "isha" to "19:30"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.prayer_checkins_title), style = MaterialTheme.typography.titleSmall)
                    Text("Private check-ins only. No scores or automated rulings.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        prayers.forEach { (key, time) ->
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
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Private Journal", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(body, { body = it }, label = { Text("Write privately (stays on device)") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(
                        onClick = {
                            viewModel.addJournalEntry(title, body)
                            title = ""
                            body = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save entry") }
                }
            }
        }

        if (journal.isEmpty()) {
            item { Text("No journal entries saved yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(journal, key = { it.id }) { j ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(j.title, style = MaterialTheme.typography.titleSmall)
                            Text(j.body, style = MaterialTheme.typography.bodyMedium)
                            Text("${j.dateIso} • ${j.kind}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.deleteJournalEntry(j.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(viewModel: MyLifeViewModel) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsState()
    val backupState by viewModel.backupState.collectAsState()

    var showResetDialog by remember { mutableStateOf(false) }
    var resetConfirmText by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackup(context, uri)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectImportBackup(context, uri)
        }
    }

    when (val state = backupState) {
        is BackupUiState.PendingRestore -> {
            val archive = state.archive
            AlertDialog(
                onDismissRequest = { viewModel.dismissBackupDialog() },
                title = { Text("Confirm backup restore") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("This will replace your current local Room database with:")
                        Text("• Schema version: ${archive.schemaVersion}")
                        Text("• Total records: ${archive.totalRecords}")
                        if (archive.exportedAt.isNotBlank()) {
                            Text("• Exported at: ${archive.exportedAt}")
                        }
                        archive.groupCounts.filterValues { it > 0 }.entries.take(8).forEach { (k, v) ->
                            Text("  - $k: $v", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "Note: Backups are currently unencrypted JSON. Export a backup of your current data first if needed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(onClick = { viewModel.confirmPendingRestore() }) {
                        Text("Replace & Restore")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissBackupDialog() }) {
                        Text("Cancel")
                    }
                }
            )
        }
        is BackupUiState.Message -> {
            AlertDialog(
                onDismissRequest = { viewModel.dismissBackupDialog() },
                title = { Text(if (state.isError) "Action error" else "Status") },
                text = { Text(state.text) },
                confirmButton = {
                    TextButton(onClick = { viewModel.dismissBackupDialog() }) { Text("OK") }
                }
            )
        }
        BackupUiState.Idle -> Unit
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = {
                showResetDialog = false
                resetConfirmText = ""
            },
            title = { Text("Reset all local data?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This permanently clears all Room tables on this device. Type RESET to confirm.")
                    OutlinedTextField(
                        value = resetConfirmText,
                        onValueChange = { resetConfirmText = it },
                        label = { Text("Type RESET") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = resetConfirmText.trim() == "RESET",
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        viewModel.resetAllLocalData()
                        showResetDialog = false
                        resetConfirmText = ""
                    }
                ) { Text("Clear all data") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showResetDialog = false
                    resetConfirmText = ""
                }) { Text("Cancel") }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(text = stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall)
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = prefs.themeMode == mode,
                                onClick = { viewModel.setThemeMode(mode) },
                                label = { Text(mode.name) }
                            )
                        }
                    }
                    Text("Language (Arabic enables RTL)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = prefs.language == lang,
                                onClick = { viewModel.setLanguage(lang) },
                                label = {
                                    Text(
                                        when (lang) {
                                            AppLanguage.EN -> "English"
                                            AppLanguage.BN -> "বাংলা"
                                            AppLanguage.AR -> "العربية"
                                        }
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Regional Preferences", style = MaterialTheme.typography.titleMedium)
                    Text("Currency", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("BDT", "USD", "EUR", "SAR").forEach { cur ->
                            FilterChip(
                                selected = prefs.currency == cur,
                                onClick = { viewModel.setCurrency(cur) },
                                label = { Text(cur) }
                            )
                        }
                    }
                    Text("Week Start", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Saturday", "Sunday", "Monday").forEach { day ->
                            FilterChip(
                                selected = prefs.weekStart == day,
                                onClick = { viewModel.setWeekStart(day) },
                                label = { Text(day) }
                            )
                        }
                    }
                    Text("Time Format", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("12h", "24h").forEach { fmt ->
                            FilterChip(
                                selected = prefs.timeFormat == fmt,
                                onClick = { viewModel.setTimeFormat(fmt) },
                                label = { Text(fmt) }
                            )
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacy & Security", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Require approval for AI actions", style = MaterialTheme.typography.bodyMedium)
                            Text("No API keys are bundled in this APK.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.aiRequireApproval,
                            onCheckedChange = { viewModel.setAiRequireApproval(it) }
                        )
                    }
                    Text(
                        "App Lock (Biometric / Device Credential): pending androidx.biometric integration in Android Studio build before release. No fake lock screen is enabled.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup & Restore (Local SAF JSON)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Archives are validated (app ID, schema v5, size limit, allowlisted groups) and require explicit confirmation before restore. Note: backup files are currently plaintext JSON (not encrypted yet).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { exportLauncher.launch("mylife-os-backup-${viewModel.todayIso}.json") },
                            modifier = Modifier.weight(1f)
                        ) { Text("Export JSON") }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "text/*")) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Import JSON") }
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Danger Zone", style = MaterialTheme.typography.titleMedium)
                    Text("Clear all local Room database records on this device.", style = MaterialTheme.typography.bodySmall)
                    OutlinedButton(onClick = { showResetDialog = true }) {
                        Text("Reset local data")
                    }
                }
            }
        }
    }
}

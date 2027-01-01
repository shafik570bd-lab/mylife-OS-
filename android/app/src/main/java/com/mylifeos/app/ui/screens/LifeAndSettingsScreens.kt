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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.mylifeos.app.R
import com.mylifeos.app.data.backup.BackupCrypto
import com.mylifeos.app.data.local.JournalEntryEntity
import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.data.preferences.AppThemeMode
import com.mylifeos.app.security.AppLockController
import com.mylifeos.app.security.BiometricLockPolicy
import com.mylifeos.app.security.LockAvailability
import com.mylifeos.app.ui.BackupUiState
import com.mylifeos.app.ui.MyLifeViewModel
import java.time.LocalDate

@Composable
fun LifeScreen(viewModel: MyLifeViewModel) {
    val tabs = listOf("Health", "Tutoring", "Finance", "Goals & Habits", "Islamic & Prayer", "Journal")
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
            4 -> IslamicPrayerTab(viewModel)
            5 -> JournalTab(viewModel)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HealthTab(viewModel: MyLifeViewModel) {
    val meals by viewModel.meals.collectAsState()
    val waterToday by viewModel.waterToday.collectAsState()
    val exercises by viewModel.exercises.collectAsState()
    val sleep by viewModel.sleepRecords.collectAsState()
    val physicalHealth by viewModel.physicalHealth.collectAsState()
    val wellbeing by viewModel.wellbeingCheckIns.collectAsState()

    var mealSlot by remember { mutableStateOf("breakfast") }
    var mealDesc by remember { mutableStateOf("") }
    var mealPortion by remember { mutableStateOf("") }
    var mealKcal by remember { mutableStateOf("") }
    var mealProtein by remember { mutableStateOf("") }

    var exType by remember { mutableStateOf("") }
    var exMin by remember { mutableStateOf("30") }
    var exIntensity by remember { mutableStateOf("moderate") }
    var exNotes by remember { mutableStateOf("") }

    var bedtime by remember { mutableStateOf("23:00") }
    var wakeTime by remember { mutableStateOf("06:30") }
    var sleepHours by remember { mutableStateOf("7") }
    var sleepQuality by remember { mutableIntStateOf(4) }
    var sleepRestDay by remember { mutableStateOf(false) }
    var sleepNotes by remember { mutableStateOf("") }

    var phKind by remember { mutableStateOf("symptom") }
    var phTitle by remember { mutableStateOf("") }
    var phWeight by remember { mutableStateOf("") }
    var phNotes by remember { mutableStateOf("") }

    var wbMood by remember { mutableIntStateOf(3) }
    var wbStress by remember { mutableIntStateOf(2) }
    var wbEnergy by remember { mutableIntStateOf(3) }
    var wbNote by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Water
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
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
                    waterToday.take(4).forEach { w ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${w.time} • ${w.amountMl} ml", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.deleteWater(w.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete water log")
                            }
                        }
                    }
                }
            }
        }

        // Meals
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Meals & optional nutrition estimates", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("breakfast", "lunch", "dinner", "snack").forEach { s ->
                            FilterChip(selected = mealSlot == s, onClick = { mealSlot = s }, label = { Text(s.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    OutlinedTextField(mealDesc, { mealDesc = it }, label = { Text("What did you eat?") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(mealPortion, { mealPortion = it }, label = { Text("Portion") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(
                            mealKcal,
                            { mealKcal = it },
                            label = { Text("kcal (est)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.7f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            mealProtein,
                            { mealProtein = it },
                            label = { Text("Prot g") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.6f),
                            singleLine = true
                        )
                    }
                    Button(
                        enabled = mealDesc.isNotBlank(),
                        onClick = {
                            viewModel.addMeal(
                                slot = mealSlot,
                                description = mealDesc,
                                optionalCalories = mealKcal.toIntOrNull(),
                                portion = mealPortion,
                                optionalProteinG = mealProtein.toIntOrNull()
                            )
                            mealDesc = ""
                            mealPortion = ""
                            mealKcal = ""
                            mealProtein = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Log meal") }
                }
            }
        }
        items(meals.take(8), key = { it.id }) { m ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${m.slot.replaceFirstChar { it.uppercase() }}: ${m.description}", style = MaterialTheme.typography.bodyMedium)
                        val meta = buildString {
                            append("${m.dateIso} • ${m.time}")
                            m.portion?.let { append(" • $it") }
                            m.optionalCalories?.let { append(" • ~${it} kcal") }
                            m.optionalProteinG?.let { append(" • ~${it}g prot") }
                        }
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.deleteMeal(m.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                    }
                }
            }
        }

        // Exercise
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Exercise & workouts", style = MaterialTheme.typography.titleSmall)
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
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("light", "moderate", "vigorous").forEach { i ->
                            FilterChip(selected = exIntensity == i, onClick = { exIntensity = i }, label = { Text(i.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    OutlinedTextField(exNotes, { exNotes = it }, label = { Text("Sets / reps / notes (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        enabled = exType.isNotBlank() && (exMin.toIntOrNull() ?: 0) > 0,
                        onClick = {
                            viewModel.addExercise(exType, exMin.toIntOrNull() ?: 30, exIntensity, exNotes)
                            exType = ""
                            exNotes = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Log exercise") }
                }
            }
        }
        items(exercises.take(6), key = { it.id }) { ex ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${ex.type} (${ex.durationMinutes} min)", style = MaterialTheme.typography.bodyMedium)
                        Text("${ex.dateIso} • ${ex.intensity}${ex.notes?.let { " • $it" } ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.deleteExercise(ex.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete exercise")
                    }
                }
            }
        }

        // Sleep & Recovery
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sleep & recovery", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(bedtime, { bedtime = it }, label = { Text("Bedtime") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(wakeTime, { wakeTime = it }, label = { Text("Wake") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(
                            sleepHours,
                            { sleepHours = it },
                            label = { Text("Hrs") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.6f),
                            singleLine = true
                        )
                    }
                    Text("Sleep quality (1–5)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { q ->
                            FilterChip(selected = sleepQuality == q, onClick = { sleepQuality = q }, label = { Text("$q") })
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Rest / recovery day", style = MaterialTheme.typography.bodySmall)
                        Switch(checked = sleepRestDay, onCheckedChange = { sleepRestDay = it })
                    }
                    OutlinedTextField(sleepNotes, { sleepNotes = it }, label = { Text("Recovery observations (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedButton(
                        onClick = {
                            val hrs = (sleepHours.toIntOrNull() ?: 7).coerceIn(1, 18)
                            viewModel.addSleep(bedtime, wakeTime, hrs * 60, sleepQuality, isRestDay = sleepRestDay, notes = sleepNotes)
                            sleepNotes = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Log sleep") }
                }
            }
        }
        items(sleep.take(5), key = { it.id }) { sl ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${sl.durationMinutes / 60}h ${sl.durationMinutes % 60}m • quality ${sl.quality}/5${if (sl.isRestDay) " • rest day" else ""}", style = MaterialTheme.typography.bodyMedium)
                        Text("${sl.dateIso} • ${sl.bedtime}–${sl.wakeTime}${sl.notes?.let { " • $it" } ?: ""}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.deleteSleep(sl.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete sleep")
                    }
                }
            }
        }

        // Physical Health Journal (non-diagnostic)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Physical health journal (personal log, non-diagnostic)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("symptom", "condition", "medication", "appointment", "weight").forEach { k ->
                            FilterChip(selected = phKind == k, onClick = { phKind = k }, label = { Text(k.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    OutlinedTextField(phTitle, { phTitle = it }, label = { Text("Entry title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(
                        phWeight,
                        { phWeight = it },
                        label = { Text("Weight kg (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(phNotes, { phNotes = it }, label = { Text("Observations / recovery notes") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = phTitle.isNotBlank(),
                        onClick = {
                            viewModel.addPhysicalHealthRecord(phKind, phTitle, phWeight.toDoubleOrNull(), observations = phNotes)
                            phTitle = ""
                            phWeight = ""
                            phNotes = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save health journal record") }
                }
            }
        }
        items(physicalHealth.take(6), key = { it.id }) { ph ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${ph.kind.replaceFirstChar { it.uppercase() }}: ${ph.title}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${ph.startDateIso}${ph.weightKg?.let { " • ${it} kg" } ?: ""}${ph.observations?.let { " • $it" } ?: ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { viewModel.deletePhysicalHealth(ph.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete record")
                    }
                }
            }
        }

        // Mental wellbeing check-ins (descriptive & non-diagnostic)
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Wellbeing check-in (descriptive, non-medical)", style = MaterialTheme.typography.titleSmall)
                    Text("Mood (1–5)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { s -> FilterChip(selected = wbMood == s, onClick = { wbMood = s }, label = { Text("$s") }) }
                    }
                    Text("Stress (1–5)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { s -> FilterChip(selected = wbStress == s, onClick = { wbStress = s }, label = { Text("$s") }) }
                    }
                    Text("Energy (1–5)", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { s -> FilterChip(selected = wbEnergy == s, onClick = { wbEnergy = s }, label = { Text("$s") }) }
                    }
                    OutlinedTextField(wbNote, { wbNote = it }, label = { Text("Short reflection (optional)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        onClick = {
                            viewModel.addWellbeing(wbMood, wbStress, wbEnergy, "logged", wbNote)
                            wbNote = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save check-in") }
                }
            }
        }
        items(wellbeing.take(5), key = { it.id }) { wb ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${wb.dateIso} • Mood ${wb.mood}/5 • Stress ${wb.stress}/5 • Energy ${wb.energy}/5", style = MaterialTheme.typography.bodySmall)
                        wb.reflection?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                    IconButton(onClick = { viewModel.deleteWellbeing(wb.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete check-in")
                    }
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
    var pendingDeleteStudentId by remember { mutableStateOf<String?>(null) }

    if (pendingDeleteStudentId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteStudentId = null },
            title = { Text("Delete student?") },
            text = { Text("This deletes the student label and their linked tutoring lessons atomically.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteStudentId?.let { viewModel.deleteStudentAndLessons(it) }
                    pendingDeleteStudentId = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteStudentId = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Use privacy-conscious labels (e.g., Student A).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        enabled = label.isNotBlank() && subject.isNotBlank(),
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
                        OutlinedButton(onClick = { viewModel.addLessonForStudent(s) }) { Text("+ Lesson") }
                        IconButton(onClick = { pendingDeleteStudentId = s.id }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete student")
                        }
                    }
                }
            }
        }

        if (lessons.isNotEmpty()) {
            item { Text("Tutoring sessions & payments", style = MaterialTheme.typography.titleSmall) }
            items(lessons, key = { it.id }) { l ->
                val studentLabel = students.firstOrNull { it.id == l.studentId }?.label ?: "Student"
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$studentLabel • ${l.dateIso}", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${l.amount} ${prefs.currency} • ${if (l.attended) "Attended" else "Missed"} • ${if (l.paid) "Paid" else "Unpaid"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteLesson(l.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete lesson")
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.toggleLessonAttended(l.id, !l.attended) }) {
                                Text(if (l.attended) "Mark missed" else "Mark attended")
                            }
                            if (!l.paid) {
                                Button(onClick = { viewModel.markLessonPaidWithIncome(l, studentLabel) }) {
                                    Text("Mark Paid → Income")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FinanceTab(viewModel: MyLifeViewModel) {
    val transactions by viewModel.transactions.collectAsState()
    val savingsGoals by viewModel.savingsGoals.collectAsState()
    val shopping by viewModel.shoppingItems.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    var monthFilter by remember { mutableStateOf(viewModel.todayIso.take(7)) }
    var searchQuery by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("expense") }
    var category by remember { mutableStateOf("General") }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }

    var savTitle by remember { mutableStateOf("") }
    var savTarget by remember { mutableStateOf("") }
    var shoppingLabel by remember { mutableStateOf("") }
    var shoppingEst by remember { mutableStateOf("") }
    var pendingDeleteId by remember { mutableStateOf<String?>(null) }

    val filteredTx = remember(transactions, monthFilter, searchQuery) {
        val q = searchQuery.trim().lowercase()
        transactions.filter { tx ->
            val matchMonth = monthFilter.isBlank() || tx.dateIso.startsWith(monthFilter.trim())
            val matchQuery = q.isEmpty() || tx.description.lowercase().contains(q) || tx.category.lowercase().contains(q)
            matchMonth && matchQuery
        }
    }

    val totalIncome = filteredTx.filter { it.kind == "income" }.sumOf { it.amount }
    val totalExpense = filteredTx.filter { it.kind == "expense" }.sumOf { it.amount }
    val expenseByCategory = remember(filteredTx) {
        filteredTx.filter { it.kind == "expense" }.groupBy { it.category }.mapValues { (_, list) -> list.sumOf { it.amount } }
    }

    if (pendingDeleteId != null) {
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text("Delete transaction?") },
            text = { Text("This removes the manual ledger entry from your device.") },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteId?.let { viewModel.deleteTransaction(it) }
                    pendingDeleteId = null
                }) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { pendingDeleteId = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Manual Offline Ledger (${prefs.currency})", style = MaterialTheme.typography.titleSmall)
                    Text("Income: $totalIncome  •  Expense: $totalExpense  •  Net: ${totalIncome - totalExpense}", style = MaterialTheme.typography.bodyMedium)
                    if (expenseByCategory.isNotEmpty()) {
                        Text(
                            "Expenses: " + expenseByCategory.entries.sortedByDescending { it.value }.joinToString(" • ") { "${it.key} ${it.value}" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = monthFilter,
                            onValueChange = { monthFilter = it },
                            label = { Text("Month (YYYY-MM)") },
                            modifier = Modifier.weight(0.75f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            label = { Text("Search") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        enabled = description.isNotBlank() && (amount.toDoubleOrNull() ?: 0.0) > 0.0,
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

        if (filteredTx.isEmpty()) {
            item { Text("No matching transactions recorded.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(filteredTx, key = { it.id }) { tx ->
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
                    Text("Savings goals", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(savTitle, { savTitle = it }, label = { Text("Goal title") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(
                            savTarget,
                            { savTarget = it },
                            label = { Text("Target") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.6f),
                            singleLine = true
                        )
                    }
                    Button(
                        enabled = savTitle.isNotBlank() && (savTarget.toDoubleOrNull() ?: 0.0) > 0.0,
                        onClick = {
                            viewModel.addSavingsGoal(savTitle, savTarget.toDoubleOrNull() ?: 0.0)
                            savTitle = ""
                            savTarget = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add savings goal") }
                    savingsGoals.forEach { sg ->
                        val ratio = (sg.savedAmount / sg.targetAmount.coerceAtLeast(1.0)).toFloat().coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${sg.title}: ${sg.savedAmount}/${sg.targetAmount} ${prefs.currency}", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                                OutlinedButton(onClick = { viewModel.updateSavingsGoalSaved(sg, sg.savedAmount + 100.0) }) { Text("+100") }
                                IconButton(onClick = { viewModel.deleteSavingsGoal(sg.id) }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete savings goal")
                                }
                            }
                            LinearProgressIndicator(progress = { ratio }, modifier = Modifier.fillMaxWidth())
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
                        OutlinedTextField(
                            shoppingEst,
                            { shoppingEst = it },
                            label = { Text("Est.") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(0.45f),
                            singleLine = true
                        )
                        Button(
                            enabled = shoppingLabel.isNotBlank(),
                            onClick = {
                                viewModel.addShoppingItem(shoppingLabel, shoppingEst.toDoubleOrNull())
                                shoppingLabel = ""
                                shoppingEst = ""
                            }
                        ) { Text("Add") }
                    }
                    shopping.forEach { s ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = s.checked, onCheckedChange = { viewModel.toggleShoppingItem(s) })
                            Text(
                                "${s.label}${s.estimatedCost?.let { " (~$it)" } ?: ""}",
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { viewModel.deleteShoppingItem(s.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete item")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalsHabitsTab(viewModel: MyLifeViewModel) {
    val goals by viewModel.lifeGoals.collectAsState()
    val habits by viewModel.habits.collectAsState()
    var goalTitle by remember { mutableStateOf("") }
    var goalHorizon by remember { mutableStateOf("medium") }
    var goalCategory by remember { mutableStateOf("Personal") }
    var habitName by remember { mutableStateOf("") }
    var habitSchedule by remember { mutableStateOf("daily") }

    val last7Days = remember(viewModel.todayIso) {
        val today = LocalDate.parse(viewModel.todayIso)
        (6L downTo 0L).map { today.minusDays(it).toString() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Life goals", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(goalTitle, { goalTitle = it }, label = { Text("Goal title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("short", "medium", "long").forEach { h ->
                            FilterChip(selected = goalHorizon == h, onClick = { goalHorizon = h }, label = { Text(h.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Personal", "Study", "Health", "Finance", "Work").forEach { c ->
                            FilterChip(selected = goalCategory == c, onClick = { goalCategory = c }, label = { Text(c) })
                        }
                    }
                    Button(
                        enabled = goalTitle.isNotBlank(),
                        onClick = {
                            viewModel.addLifeGoal(goalTitle, goalHorizon, goalCategory)
                            goalTitle = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add goal") }
                }
            }
        }
        items(goals, key = { it.id }) { g ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.title, style = MaterialTheme.typography.bodyLarge)
                            Text("${g.horizon} • ${g.category} • ${g.progressPct}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.deleteLifeGoal(g.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                    LinearProgressIndicator(progress = { (g.progressPct / 100f).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { viewModel.bumpLifeGoalProgress(g, -10) }) { Text("-10%") }
                        OutlinedButton(onClick = { viewModel.bumpLifeGoalProgress(g, 10) }) { Text("+10%") }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Gentle habits (no streak penalties)", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(habitName, { habitName = it }, label = { Text("Habit name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("daily", "weekdays", "weekly").forEach { s ->
                            FilterChip(selected = habitSchedule == s, onClick = { habitSchedule = s }, label = { Text(s.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Button(
                        enabled = habitName.isNotBlank(),
                        onClick = {
                            viewModel.addHabit(habitName, habitSchedule)
                            habitName = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add habit") }
                }
            }
        }
        items(habits, key = { it.id }) { h ->
            val dates = h.completedDatesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            val doneToday = viewModel.todayIso in dates
            val last7Checked = last7Days.count { it in dates }
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = doneToday, onCheckedChange = { viewModel.toggleHabitToday(h) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(h.name, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "${h.schedule} • $last7Checked / 7 recent check-ins: " + last7Days.joinToString(" ") { if (it in dates) "●" else "○" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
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
private fun IslamicPrayerTab(viewModel: MyLifeViewModel) {
    val prayerLogsToday by viewModel.prayerLogsToday.collectAsState()
    val allPrayerLogs by viewModel.allPrayerLogs.collectAsState()
    val studyNotes by viewModel.studyNotes.collectAsState()
    val readingItems by viewModel.readingItems.collectAsState()

    val islamicNotes = remember(studyNotes) {
        studyNotes.filter { it.courseId == MyLifeViewModel.ISLAMIC_STUDIES_COURSE_ID }
    }
    val islamicMaterials = remember(readingItems) {
        readingItems.filter { it.notes == MyLifeViewModel.ISLAMIC_STUDIES_TAG }
    }
    val prayerHistoryByDate = remember(allPrayerLogs) {
        allPrayerLogs.groupBy { it.dateIso }.entries.sortedByDescending { it.key }.take(7)
    }

    var noteTitle by remember { mutableStateOf("") }
    var noteContent by remember { mutableStateOf("") }
    var matTitle by remember { mutableStateOf("") }
    var matAuthor by remember { mutableStateOf("") }
    var matPages by remember { mutableStateOf("100") }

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
                    Text(
                        "Private check-ins only. No faith scores, rankings, shame-based reminders, or automated religious rulings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        prayers.forEach { (key, time) ->
                            val checked = prayerLogsToday.any { it.prayerKey == key && it.checked }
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

        if (prayerHistoryByDate.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Recent prayer history", style = MaterialTheme.typography.titleSmall)
                        prayerHistoryByDate.forEach { (date, logs) ->
                            val checkedNames = logs.filter { it.checked }.joinToString(", ") {
                                it.prayerKey.replaceFirstChar { c -> c.uppercase() }
                            }.ifBlank { "None checked" }
                            Text("$date: $checkedNames", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Islamic studies notes (your own notes)", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(noteTitle, { noteTitle = it }, label = { Text("Topic / title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(noteContent, { noteContent = it }, label = { Text("Your notes or study schedule") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Button(
                        enabled = noteTitle.isNotBlank() || noteContent.isNotBlank(),
                        onClick = {
                            viewModel.addIslamicNote(noteTitle, noteContent)
                            noteTitle = ""
                            noteContent = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save Islamic study note") }
                }
            }
        }
        items(islamicNotes, key = { it.id }) { n ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                        Text(n.content, style = MaterialTheme.typography.bodyMedium)
                        Text("Updated ${n.updatedAtIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { viewModel.deleteStudyNote(n.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete note")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Learning materials", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(matTitle, { matTitle = it }, label = { Text("Book / course material title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(matAuthor, { matAuthor = it }, label = { Text("Teacher / author") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(
                            matPages,
                            { matPages = it },
                            label = { Text("Pages") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(0.55f),
                            singleLine = true
                        )
                    }
                    Button(
                        enabled = matTitle.isNotBlank(),
                        onClick = {
                            viewModel.addIslamicReading(matTitle, matAuthor, matPages.toIntOrNull() ?: 1)
                            matTitle = ""
                            matAuthor = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add learning material") }
                }
            }
        }
        items(islamicMaterials, key = { it.id }) { m ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(m.title, style = MaterialTheme.typography.titleSmall)
                        Text("${m.currentPage}/${m.totalPages} pages • ${m.status.replace("_", " ")}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    OutlinedButton(onClick = { viewModel.updateReadingProgress(m, m.currentPage + 10) }) { Text("+10p") }
                    IconButton(onClick = { viewModel.deleteReadingItem(m.id) }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete material")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun JournalTab(viewModel: MyLifeViewModel) {
    val journal by viewModel.journalEntries.collectAsState()
    var query by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("daily") }
    var editingEntry by remember { mutableStateOf<JournalEntryEntity?>(null) }

    val filtered = remember(journal, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) journal else journal.filter {
            it.title.lowercase().contains(q) || it.body.lowercase().contains(q) || it.kind.lowercase().contains(q)
        }
    }

    editingEntry?.let { target ->
        var editTitle by remember(target.id) { mutableStateOf(target.title) }
        var editBody by remember(target.id) { mutableStateOf(target.body) }
        var editKind by remember(target.id) { mutableStateOf(target.kind) }
        AlertDialog(
            onDismissRequest = { editingEntry = null },
            title = { Text("Edit journal entry") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(editTitle, { editTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(editBody, { editBody = it }, label = { Text("Reflection") }, minLines = 3)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("daily", "gratitude", "weekly", "monthly", "note").forEach { k ->
                            FilterChip(selected = editKind == k, onClick = { editKind = k }, label = { Text(k) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = editTitle.isNotBlank() || editBody.isNotBlank(),
                    onClick = {
                        viewModel.updateJournalEntry(target.copy(title = editTitle, body = editBody, kind = editKind))
                        editingEntry = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingEntry = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Private Journal (stays on device)", style = MaterialTheme.typography.titleSmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("daily", "gratitude", "weekly", "monthly", "note").forEach { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    OutlinedTextField(title, { title = it }, label = { Text("Title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(body, { body = it }, label = { Text("Write privately") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(
                        enabled = title.isNotBlank() || body.isNotBlank(),
                        onClick = {
                            viewModel.addJournalEntry(title, body, kind)
                            title = ""
                            body = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save entry") }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search journal entries") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        if (filtered.isEmpty()) {
            item { Text("No matching journal entries.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(filtered, key = { it.id }) { j ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(j.title, style = MaterialTheme.typography.titleSmall)
                            Text(j.body, style = MaterialTheme.typography.bodyMedium)
                            Text("${j.dateIso} • ${j.kind}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editingEntry = j }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit entry")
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
fun SettingsScreen(
    viewModel: MyLifeViewModel,
    appLockController: AppLockController? = null,
    onAllowTransientSystemUi: () -> Unit = {},
    onLockNow: () -> Unit = {},
    onMarkUnlocked: () -> Unit = {}
) {
    val context = LocalContext.current
    val prefs by viewModel.preferences.collectAsState()
    val backupState by viewModel.backupState.collectAsState()

    var showResetDialog by remember { mutableStateOf(false) }
    var resetConfirmText by remember { mutableStateOf("") }

    var showExportPassphraseDialog by remember { mutableStateOf(false) }
    var exportPassphrase by remember { mutableStateOf("") }
    var exportPassphraseConfirm by remember { mutableStateOf("") }
    var exportPassphraseVisible by remember { mutableStateOf(false) }
    var pendingExportPassphrase by remember { mutableStateOf<CharArray?>(null) }

    var decryptPassphrase by remember { mutableStateOf("") }
    var decryptPassphraseVisible by remember { mutableStateOf(false) }

    var lockStatusMessage by remember { mutableStateOf<String?>(null) }
    val lockAvailability = remember(appLockController, context) {
        appLockController?.checkAvailability(context) ?: LockAvailability.HARDWARE_UNAVAILABLE
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val pass = pendingExportPassphrase
        pendingExportPassphrase = null
        if (uri != null && pass != null) {
            viewModel.exportEncryptedBackup(context, uri, pass)
        } else {
            pass?.fill('\u0000')
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.inspectImportBackup(context, uri)
        }
    }

    if (showExportPassphraseDialog) {
        val minLen = BackupCrypto.MIN_PASSPHRASE_LENGTH
        val matches = exportPassphrase == exportPassphraseConfirm
        val valid = exportPassphrase.length >= minLen && matches
        AlertDialog(
            onDismissRequest = {
                showExportPassphraseDialog = false
                exportPassphrase = ""
                exportPassphraseConfirm = ""
            },
            title = { Text("Create backup passphrase") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Your backup will be encrypted with AES-256-GCM (PBKDF2-HMAC-SHA256). " +
                            "Keep this passphrase safe — it cannot be recovered if lost.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = exportPassphrase,
                        onValueChange = { exportPassphrase = it },
                        label = { Text("Passphrase (min $minLen chars)") },
                        singleLine = true,
                        visualTransformation = if (exportPassphraseVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        trailingIcon = {
                            IconButton(onClick = { exportPassphraseVisible = !exportPassphraseVisible }) {
                                Icon(
                                    imageVector = if (exportPassphraseVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (exportPassphraseVisible) "Hide passphrase" else "Show passphrase"
                                )
                            }
                        }
                    )
                    OutlinedTextField(
                        value = exportPassphraseConfirm,
                        onValueChange = { exportPassphraseConfirm = it },
                        label = { Text("Confirm passphrase") },
                        singleLine = true,
                        visualTransformation = if (exportPassphraseVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        isError = exportPassphraseConfirm.isNotEmpty() && !matches,
                        supportingText = {
                            if (exportPassphraseConfirm.isNotEmpty() && !matches) {
                                Text("Passphrases do not match.")
                            }
                        }
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = valid,
                    onClick = {
                        pendingExportPassphrase?.fill('\u0000')
                        pendingExportPassphrase = exportPassphrase.toCharArray()
                        exportPassphrase = ""
                        exportPassphraseConfirm = ""
                        exportPassphraseVisible = false
                        showExportPassphraseDialog = false
                        onAllowTransientSystemUi()
                        exportLauncher.launch("mylife-os-backup-${viewModel.todayIso}.enc.json")
                    }
                ) { Text("Choose Destination") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showExportPassphraseDialog = false
                        exportPassphrase = ""
                        exportPassphraseConfirm = ""
                        exportPassphraseVisible = false
                    }
                ) { Text("Cancel") }
            }
        )
    }

    when (val state = backupState) {
        is BackupUiState.NeedsPassphrase -> {
            AlertDialog(
                onDismissRequest = {
                    decryptPassphrase = ""
                    decryptPassphraseVisible = false
                    viewModel.dismissBackupDialog()
                },
                title = { Text("Decrypt encrypted backup") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Enter the passphrase used when this encrypted backup (${state.format}) was created.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        OutlinedTextField(
                            value = decryptPassphrase,
                            onValueChange = { decryptPassphrase = it },
                            label = { Text("Backup passphrase") },
                            singleLine = true,
                            visualTransformation = if (decryptPassphraseVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            isError = !state.errorMessage.isNullOrBlank(),
                            trailingIcon = {
                                IconButton(onClick = { decryptPassphraseVisible = !decryptPassphraseVisible }) {
                                    Icon(
                                        imageVector = if (decryptPassphraseVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                        contentDescription = if (decryptPassphraseVisible) "Hide passphrase" else "Show passphrase"
                                    )
                                }
                            }
                        )
                        if (!state.errorMessage.isNullOrBlank()) {
                            Text(
                                state.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = decryptPassphrase.isNotEmpty(),
                        onClick = {
                            val chars = decryptPassphrase.toCharArray()
                            decryptPassphrase = ""
                            decryptPassphraseVisible = false
                            viewModel.decryptPendingBackup(chars)
                        }
                    ) { Text("Decrypt & Verify") }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            decryptPassphrase = ""
                            decryptPassphraseVisible = false
                            viewModel.dismissBackupDialog()
                        }
                    ) { Text("Cancel") }
                }
            )
        }
        is BackupUiState.PendingRestore -> {
            val archive = state.archive
            AlertDialog(
                onDismissRequest = { viewModel.dismissBackupDialog() },
                title = { Text("Confirm backup restore") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("This will atomically replace your local Room database with:")
                        Text("• Format: ${if (state.isLegacyPlaintext) "Legacy unencrypted JSON" else "AES-256-GCM (${archive.encryptionFormat ?: "encrypted"})"}")
                        Text("• Schema version: ${archive.schemaVersion}")
                        Text("• Total records: ${archive.totalRecords}")
                        if (archive.exportedAt.isNotBlank()) {
                            Text("• Exported at: ${archive.exportedAt}")
                        }
                        archive.groupCounts.filterValues { it > 0 }.entries.take(8).forEach { (k, v) ->
                            Text("  - $k: $v", style = MaterialTheme.typography.bodySmall)
                        }
                        if (state.isLegacyPlaintext) {
                            Text(
                                "Warning: This is a legacy unencrypted backup file. Export an encrypted backup after restoring.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text(
                                "Decryption and schema checks passed. Export a backup of your current data first if needed.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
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
                    Text("Dashboard Preferences", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Show Prayer check-ins card", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefs.dashboardShowPrayerCard,
                            onCheckedChange = { viewModel.setDashboardShowPrayerCard(it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Show Quick Capture card", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefs.dashboardShowQuickCapture,
                            onCheckedChange = { viewModel.setDashboardShowQuickCapture(it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Compact dashboard mode", style = MaterialTheme.typography.bodyMedium)
                        Switch(
                            checked = prefs.dashboardCompactMode,
                            onCheckedChange = { viewModel.setDashboardCompactMode(it) }
                        )
                    }
                }
            }
        }

        item {
            var backendUrlDraft by remember(prefs.aiBackendBaseUrl) { mutableStateOf(prefs.aiBackendBaseUrl) }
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
                            Text("Finance, journal, prayer, and delete requests always require confirmation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.aiRequireApproval,
                            onCheckedChange = { viewModel.setAiRequireApproval(it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Share compact summary with Online AI", style = MaterialTheme.typography.bodyMedium)
                            Text("Counts only. Full journal bodies and student notes are never sent.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.aiShareContextSummary,
                            onCheckedChange = { viewModel.setAiShareContextSummary(it) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Include upcoming task titles", style = MaterialTheme.typography.bodyMedium)
                            Text("Optional; off by default for stricter privacy.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = prefs.aiIncludeTaskTitles,
                            enabled = prefs.aiShareContextSummary,
                            onCheckedChange = { viewModel.setAiIncludeTaskTitles(it) }
                        )
                    }
                    OutlinedTextField(
                        value = backendUrlDraft,
                        onValueChange = { backendUrlDraft = it },
                        label = { Text("Online AI HTTPS backend URL") },
                        placeholder = { Text("https://your-server.example.com (blank = offline only)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { viewModel.setAiBackendBaseUrl(backendUrlDraft) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save URL") }
                        OutlinedButton(
                            onClick = { viewModel.checkAiBackendHealth() },
                            modifier = Modifier.weight(1f)
                        ) { Text("Test backend") }
                    }
                    Text(
                        "No Gemini API keys are bundled in this APK. The backend stores GEMINI_API_KEY server-side.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("App Lock (Biometric / Device Credential)", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                BiometricLockPolicy.availabilityMessage(lockAvailability),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = prefs.appLockEnabled,
                            enabled = appLockController != null,
                            onCheckedChange = { wantEnabled ->
                                val controller = appLockController ?: return@Switch
                                if (wantEnabled) {
                                    if (lockAvailability != LockAvailability.READY) {
                                        lockStatusMessage = BiometricLockPolicy.availabilityMessage(lockAvailability)
                                        return@Switch
                                    }
                                    controller.requestUnlock(
                                        title = "Enable App Lock",
                                        subtitle = "Verify using Android biometrics or screen lock",
                                        onAuthenticated = {
                                            viewModel.setAppLockEnabled(true)
                                            onMarkUnlocked()
                                            lockStatusMessage = "App Lock enabled. Recent-apps preview is now protected."
                                        },
                                        onError = { err -> lockStatusMessage = err }
                                    )
                                } else {
                                    if (lockAvailability != LockAvailability.READY) {
                                        // Allow turning off if OS screen lock was removed externally.
                                        viewModel.setAppLockEnabled(false)
                                        onMarkUnlocked()
                                        lockStatusMessage = "App Lock disabled."
                                        return@Switch
                                    }
                                    controller.requestUnlock(
                                        title = "Disable App Lock",
                                        subtitle = "Confirm identity before disabling App Lock",
                                        onAuthenticated = {
                                            viewModel.setAppLockEnabled(false)
                                            onMarkUnlocked()
                                            lockStatusMessage = "App Lock disabled."
                                        },
                                        onError = { err -> lockStatusMessage = err }
                                    )
                                }
                            }
                        )
                    }
                    if (prefs.appLockEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Lock when moving to background", style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = prefs.appLockOnBackground,
                                onCheckedChange = { viewModel.setAppLockOnBackground(it) }
                            )
                        }
                        if (prefs.appLockOnBackground) {
                            Text("Relock delay", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0 to "Immediate", 30 to "30s", 300 to "5 min").forEach { (sec, label) ->
                                    FilterChip(
                                        selected = prefs.appLockTimeoutSeconds == sec,
                                        onClick = { viewModel.setAppLockTimeoutSeconds(sec) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                        OutlinedButton(onClick = onLockNow) {
                            Text("Lock now")
                        }
                    }
                    if (!lockStatusMessage.isNullOrBlank()) {
                        Text(
                            lockStatusMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Backup & Restore (AES-256-GCM Encrypted)", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Exports are encrypted with AES-256-GCM + PBKDF2-HMAC-SHA256 (210,000 iterations, random salt & IV, authenticated header). " +
                            "Imports validate size, integrity, and schema v5 before asking to restore. Legacy unencrypted backups display a warning.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { showExportPassphraseDialog = true },
                            modifier = Modifier.weight(1f)
                        ) { Text("Export Encrypted") }
                        OutlinedButton(
                            onClick = {
                                onAllowTransientSystemUi()
                                importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/*"))
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Import Backup") }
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

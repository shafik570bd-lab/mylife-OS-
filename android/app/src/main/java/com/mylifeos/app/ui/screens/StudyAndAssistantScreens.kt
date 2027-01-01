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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.mylifeos.app.R
import com.mylifeos.app.ai.AiApprovalPolicy
import com.mylifeos.app.ai.AiMode
import com.mylifeos.app.ai.ProposalState
import com.mylifeos.app.data.local.StudyCourseEntity
import com.mylifeos.app.data.local.StudyNoteEntity
import com.mylifeos.app.data.preferences.AppLanguage
import com.mylifeos.app.ui.MyLifeViewModel
import kotlinx.coroutines.delay

@Composable
fun StudyScreen(viewModel: MyLifeViewModel) {
    val sessions by viewModel.studySessions.collectAsState()
    val flashcards by viewModel.flashcards.collectAsState()
    val reading by viewModel.readingItems.collectAsState()

    val totalStudyMin = sessions.sumOf { it.durationMinutes }
    val dueCards = flashcards.count { it.nextReviewDateIso <= viewModel.todayIso }
    val finishedBooks = reading.count { it.status == "finished" }

    val tabs = listOf("Courses", "Timer", "Sessions", "Notes", "Tasks", "Flashcards", "Reading", "Research")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
                text = stringResource(R.string.nav_study),
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Logged: ${totalStudyMin} min • Due cards: $dueCards • Finished reading: $finishedBooks",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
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
            0 -> CoursesTab(viewModel)
            1 -> FocusTimerTab(viewModel)
            2 -> SessionsTab(viewModel)
            3 -> NotesTab(viewModel)
            4 -> AcademicItemsTab(viewModel)
            5 -> FlashcardsTab(viewModel)
            6 -> ReadingTab(viewModel)
            7 -> ResearchTab(viewModel)
        }
    }
}

@Composable
private fun CoursesTab(viewModel: MyLifeViewModel) {
    val courses by viewModel.courses.collectAsState()
    var query by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }
    var editingCourse by remember { mutableStateOf<StudyCourseEntity?>(null) }

    val filtered = remember(courses, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) courses else courses.filter {
            it.code.lowercase().contains(q) || it.title.lowercase().contains(q) || it.semester.lowercase().contains(q)
        }
    }

    editingCourse?.let { target ->
        var editCode by remember(target.id) { mutableStateOf(target.code) }
        var editTitle by remember(target.id) { mutableStateOf(target.title) }
        var editSemester by remember(target.id) { mutableStateOf(target.semester) }
        AlertDialog(
            onDismissRequest = { editingCourse = null },
            title = { Text("Edit course") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(editCode, { editCode = it }, label = { Text("Course code") }, singleLine = true)
                    OutlinedTextField(editTitle, { editTitle = it }, label = { Text("Course title") }, singleLine = true)
                    OutlinedTextField(editSemester, { editSemester = it }, label = { Text("Semester") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    enabled = editTitle.isNotBlank(),
                    onClick = {
                        viewModel.updateCourse(target.copy(code = editCode, title = editTitle, semester = editSemester))
                        editingCourse = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingCourse = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it }, label = { Text("Course code") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(title, { title = it }, label = { Text("Course title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(semester, { semester = it }, label = { Text("Semester") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            viewModel.addCourse(code, title, semester)
                            code = ""
                            title = ""
                            semester = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add course") }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search courses") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        if (filtered.isEmpty()) {
            item { Text("No matching courses found.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(filtered, key = { it.id }) { c ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.code} — ${c.title}", style = MaterialTheme.typography.bodyLarge)
                            Text(c.semester, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editingCourse = c }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit course")
                        }
                        IconButton(onClick = { viewModel.deleteCourse(c.id) }) {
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
private fun FocusTimerTab(viewModel: MyLifeViewModel) {
    var topic by remember { mutableStateOf("") }
    var presetMinutes by remember { mutableIntStateOf(25) }
    var customMinutes by remember { mutableStateOf("25") }
    var mode by remember { mutableStateOf("pomodoro") }
    var isBreakPhase by remember { mutableStateOf(false) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning, remainingSeconds) {
        if (isRunning && remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds -= 1
            if (remainingSeconds == 0) {
                isRunning = false
            }
        }
    }

    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val totalForBar = (presetMinutes * 60).coerceAtLeast(1)
    val progress = 1f - (remainingSeconds.toFloat() / totalForBar.toFloat()).coerceIn(0f, 1f)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isBreakPhase) "Break timer" else "Focus timer (${mode.replaceFirstChar { it.uppercase() }})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displayMedium
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (remainingSeconds == 0) {
                        Text(
                            text = if (isBreakPhase) "Break finished." else "Timer finished — log this session below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(25 to "25m Focus", 50 to "50m Deep", 5 to "5m Break", 10 to "10m Break").forEach { (m, label) ->
                            FilterChip(
                                selected = !isRunning && presetMinutes == m,
                                onClick = {
                                    isRunning = false
                                    presetMinutes = m
                                    customMinutes = m.toString()
                                    isBreakPhase = label.contains("Break")
                                    mode = if (m == 25) "pomodoro" else "focus"
                                    remainingSeconds = m * 60
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { customMinutes = it },
                            label = { Text("Custom min") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedButton(onClick = {
                            val parsed = (customMinutes.toIntOrNull() ?: 25).coerceIn(1, 240)
                            isRunning = false
                            presetMinutes = parsed
                            isBreakPhase = false
                            remainingSeconds = parsed * 60
                        }) { Text("Set") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { isRunning = !isRunning },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isRunning) "Pause" else "Start") }
                        OutlinedButton(
                            onClick = {
                                isRunning = false
                                remainingSeconds = presetMinutes * 60
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Reset") }
                    }
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Save session to local history", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = topic,
                        onValueChange = { topic = it },
                        label = { Text("Study topic") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Button(
                        enabled = !isBreakPhase,
                        onClick = {
                            val elapsedMin = ((presetMinutes * 60 - remainingSeconds) / 60).coerceAtLeast(1)
                            val minutesToLog = if (remainingSeconds == 0 || remainingSeconds == presetMinutes * 60) {
                                presetMinutes
                            } else {
                                elapsedMin
                            }
                            viewModel.addStudySession(
                                topic = topic.ifBlank { "Focused study" },
                                durationMinutes = minutesToLog,
                                mode = mode
                            )
                            topic = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Log session (${presetMinutes} min preset)") }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SessionsTab(viewModel: MyLifeViewModel) {
    val sessions by viewModel.studySessions.collectAsState()
    val courses by viewModel.courses.collectAsState()
    var topic by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("25") }
    var mode by remember { mutableStateOf("focus") }
    var selectedCourseId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(topic, { topic = it }, label = { Text("Topic") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(
                        minutes,
                        { minutes = it },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("focus", "pomodoro", "revision").forEach { m ->
                            FilterChip(selected = mode == m, onClick = { mode = m }, label = { Text(m.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    if (courses.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(selected = selectedCourseId == null, onClick = { selectedCourseId = null }, label = { Text("General") })
                            courses.take(6).forEach { c ->
                                FilterChip(selected = selectedCourseId == c.id, onClick = { selectedCourseId = c.id }, label = { Text(c.code) })
                            }
                        }
                    }
                    Button(
                        enabled = topic.isNotBlank() && (minutes.toIntOrNull() ?: 0) > 0,
                        onClick = {
                            viewModel.addStudySession(topic, minutes.toIntOrNull() ?: 25, mode, selectedCourseId)
                            topic = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Log study session") }
                }
            }
        }
        if (sessions.isEmpty()) {
            item { Text("No study sessions logged yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(sessions, key = { it.id }) { s ->
                val courseCode = courses.firstOrNull { it.id == s.courseId }?.code
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.topic, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${s.dateIso} • ${s.durationMinutes} min • ${s.mode}${courseCode?.let { " • $it" } ?: ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteStudySession(s.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NotesTab(viewModel: MyLifeViewModel) {
    val allNotes by viewModel.studyNotes.collectAsState()
    val notes = remember(allNotes) { allNotes.filter { it.courseId != MyLifeViewModel.ISLAMIC_STUDIES_COURSE_ID } }
    var query by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var editingNote by remember { mutableStateOf<StudyNoteEntity?>(null) }

    val filtered = remember(notes, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) notes else notes.filter {
            it.title.lowercase().contains(q) || it.content.lowercase().contains(q)
        }
    }

    editingNote?.let { target ->
        var editTitle by remember(target.id) { mutableStateOf(target.title) }
        var editContent by remember(target.id) { mutableStateOf(target.content) }
        AlertDialog(
            onDismissRequest = { editingNote = null },
            title = { Text("Edit study note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(editTitle, { editTitle = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(editContent, { editContent = it }, label = { Text("Content") }, minLines = 3)
                }
            },
            confirmButton = {
                Button(
                    enabled = editTitle.isNotBlank() || editContent.isNotBlank(),
                    onClick = {
                        viewModel.updateStudyNote(target.copy(title = editTitle, content = editContent))
                        editingNote = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingNote = null }) { Text("Cancel") } }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Note title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(content, { content = it }, label = { Text("Summary / key points") }, modifier = Modifier.fillMaxWidth(), minLines = 3)
                    Button(
                        enabled = title.isNotBlank() || content.isNotBlank(),
                        onClick = {
                            viewModel.addStudyNote(title, content)
                            title = ""
                            content = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Save note") }
                }
            }
        }
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search notes") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
        }
        if (filtered.isEmpty()) {
            item { Text("No study notes saved yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(filtered, key = { it.id }) { n ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.content, style = MaterialTheme.typography.bodyMedium)
                            Text("Updated ${n.updatedAtIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { editingNote = n }) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit note")
                        }
                        IconButton(onClick = { viewModel.deleteStudyNote(n.id) }) {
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
private fun AcademicItemsTab(viewModel: MyLifeViewModel) {
    val itemsList by viewModel.academicItems.collectAsState()
    var title by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("assignment") }
    var due by remember { mutableStateOf(viewModel.todayIso) }
    var filter by remember { mutableStateOf("all") }

    val filtered = when (filter) {
        "open" -> itemsList.filter { !it.completed }
        "done" -> itemsList.filter { it.completed }
        else -> itemsList
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Assignment, exam, or revision") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(due, { due = it }, label = { Text("Due date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("assignment", "exam", "revision").forEach { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            viewModel.addAcademicItem(title, kind, due)
                            title = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add academic item") }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "All", "open" to "Open", "done" to "Done").forEach { (k, lbl) ->
                    FilterChip(selected = filter == k, onClick = { filter = k }, label = { Text(lbl) })
                }
            }
        }
        if (filtered.isEmpty()) {
            item { Text("No academic deadlines saved yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(filtered, key = { it.id }) { a ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = a.completed, onCheckedChange = { viewModel.toggleAcademicItem(a.id, it) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                a.title,
                                textDecoration = if (a.completed) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text("${a.kind} • due ${a.dueDateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { viewModel.deleteAcademicItem(a.id) }) {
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
private fun FlashcardsTab(viewModel: MyLifeViewModel) {
    val cards by viewModel.flashcards.collectAsState()
    val dueCards = remember(cards, viewModel.todayIso) {
        cards.filter { it.nextReviewDateIso <= viewModel.todayIso }
    }
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }
    var showAnswer by remember { mutableStateOf(false) }

    val activeCard = dueCards.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (activeCard != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("SM-2 Review (${dueCards.size} due)", style = MaterialTheme.typography.titleSmall)
                        Text(activeCard.front, style = MaterialTheme.typography.titleMedium)
                        if (showAnswer) {
                            Text(activeCard.back, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "How well did you recall it?",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1 to "Again", 3 to "Hard", 4 to "Good", 5 to "Easy").forEach { (q, lbl) ->
                                    Button(onClick = {
                                        viewModel.reviewFlashcard(activeCard, q)
                                        showAnswer = false
                                    }) { Text(lbl) }
                                }
                            }
                        } else {
                            OutlinedButton(
                                onClick = { showAnswer = true },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Show answer") }
                        }
                    }
                }
            }
        } else if (cards.isNotEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "All flashcards reviewed for today.",
                        modifier = Modifier.padding(14.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(front, { front = it }, label = { Text("Front (prompt)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(back, { back = it }, label = { Text("Back (answer)") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = front.isNotBlank() && back.isNotBlank(),
                        onClick = {
                            viewModel.addFlashcard(front, back)
                            front = ""
                            back = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add flashcard") }
                }
            }
        }
        if (cards.isEmpty()) {
            item { Text("No flashcards created yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(cards, key = { it.id }) { card ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.front, style = MaterialTheme.typography.titleSmall)
                            Text(card.back, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "Next: ${card.nextReviewDateIso} • interval ${card.intervalDays}d • ease ${card.easeFactor} • reviews ${card.reviewCount}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { viewModel.deleteFlashcard(card.id) }) {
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
private fun ReadingTab(viewModel: MyLifeViewModel) {
    val allReading by viewModel.readingItems.collectAsState()
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("all") }
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("book") }
    var totalPages by remember { mutableStateOf("100") }

    val filtered = remember(allReading, query, statusFilter) {
        val q = query.trim().lowercase()
        allReading.filter { item ->
            val matchQuery = q.isEmpty() || item.title.lowercase().contains(q) || (item.author?.lowercase()?.contains(q) == true)
            val matchStatus = statusFilter == "all" || item.status == statusFilter
            matchQuery && matchStatus
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Book or paper title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(author, { author = it }, label = { Text("Author (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(
                        totalPages,
                        { totalPages = it },
                        label = { Text("Total pages") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("book", "paper", "article").forEach { k ->
                            FilterChip(selected = kind == k, onClick = { kind = k }, label = { Text(k.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            viewModel.addReadingItem(title, author, totalPages.toIntOrNull() ?: 1, kind)
                            title = ""
                            author = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add reading item") }
                }
            }
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Search reading list") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("all", "to_read", "reading", "finished").forEach { st ->
                        FilterChip(
                            selected = statusFilter == st,
                            onClick = { statusFilter = st },
                            label = { Text(st.replace("_", " ").replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item { Text("No reading items match this filter.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(filtered, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${item.kind}${item.author?.let { " • $it" } ?: ""} • ${item.currentPage}/${item.totalPages} pages • ${item.status.replace("_", " ")}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(onClick = { viewModel.deleteReadingItem(item.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                            }
                        }
                        LinearProgressIndicator(
                            progress = { (item.currentPage.toFloat() / item.totalPages.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.updateReadingProgress(item, item.currentPage + 10) }) {
                                Text("+10p")
                            }
                            if (item.status != "finished") {
                                OutlinedButton(onClick = { viewModel.updateReadingProgress(item, item.totalPages) }) {
                                    Text("Finish")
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
private fun ResearchTab(viewModel: MyLifeViewModel) {
    val stages by viewModel.researchStages.collectAsState()
    var title by remember { mutableStateOf("") }
    var level by remember { mutableStateOf("undergraduate") }
    var period by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Research stage title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("undergraduate", "masters", "phd").forEach { lvl ->
                            FilterChip(selected = level == lvl, onClick = { level = lvl }, label = { Text(lvl.replaceFirstChar { it.uppercase() }) })
                        }
                    }
                    OutlinedTextField(period, { period = it }, label = { Text("Target period") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(summary, { summary = it }, label = { Text("Milestone summary") }, modifier = Modifier.fillMaxWidth())
                    Button(
                        enabled = title.isNotBlank(),
                        onClick = {
                            viewModel.addResearchStage(level, title, period, summary)
                            title = ""
                            period = ""
                            summary = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add research stage") }
                }
            }
        }
        if (stages.isEmpty()) {
            item { Text("No research stages added yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(stages, key = { it.id }) { st ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(st.title, style = MaterialTheme.typography.titleSmall)
                            Text("${st.level} • ${st.targetPeriod} • ${st.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (st.milestoneSummary.isNotBlank()) {
                                Text(st.milestoneSummary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        OutlinedButton(onClick = { viewModel.cycleResearchStageStatus(st) }) {
                            Text("Next")
                        }
                        IconButton(onClick = { viewModel.deleteResearchStage(st.id) }) {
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
fun AssistantScreen(
    viewModel: MyLifeViewModel,
    onNavigate: (String) -> Unit = {}
) {
    val messages by viewModel.aiMessages.collectAsState()
    val aiMode by viewModel.aiMode.collectAsState()
    val statusDetail by viewModel.aiStatusDetail.collectAsState()
    val isLoading by viewModel.aiLoading.collectAsState()
    val lastError by viewModel.aiLastError.collectAsState()
    val pendingNavRoute by viewModel.pendingAiNavigateRoute.collectAsState()
    val logs by viewModel.aiActionLogs.collectAsState()
    val prefs by viewModel.preferences.collectAsState()

    var prompt by remember { mutableStateOf("") }
    var showAuditLog by remember { mutableStateOf(false) }

    LaunchedEffect(pendingNavRoute) {
        val route = pendingNavRoute
        if (route != null) {
            viewModel.clearPendingAiNavigateRoute()
            onNavigate(route)
        }
    }

    val quickPrompts = remember(prefs.language) {
        when (prefs.language) {
            AppLanguage.BN -> listOf(
                "আজকের কাজ দেখাও",
                "এই মাসের খরচ দেখাও",
                "২৫০ মিলি পানি লগ করো",
                "Planner খোলো"
            )
            AppLanguage.AR -> listOf(
                "أظهر مهامي اليوم",
                "ملخص الدراسة هذا الأسبوع",
                "سجل 250 مل ماء",
                "افتح المخطط"
            )
            AppLanguage.EN -> listOf(
                "Show my tasks for today.",
                "Find my unfinished assignments.",
                "Summarize my study sessions this week.",
                "Show my expenses this month.",
                "How much water did I record today?",
                "Open the Planner."
            )
        }
    }

    val modeLabel = when (aiMode) {
        AiMode.ONLINE -> "Online Gemini"
        AiMode.OFFLINE -> "Offline Local"
        AiMode.CHECKING -> "Checking..."
    }
    val privacySummary = when {
        !prefs.aiShareContextSummary -> "Context sharing: OFF"
        prefs.aiIncludeTaskTitles -> "Context: counts + upcoming task titles (never journals/notes)"
        else -> "Context: counts only (never journals/notes)"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = stringResource(R.string.assistant_title), style = MaterialTheme.typography.headlineSmall)
                if (messages.isNotEmpty()) {
                    TextButton(onClick = { viewModel.clearAiConversation() }) {
                        Text("Clear chat")
                    }
                }
            }
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = if (aiMode == AiMode.ONLINE) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                )
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Mode: $modeLabel", style = MaterialTheme.typography.titleSmall)
                        TextButton(onClick = { viewModel.checkAiBackendHealth() }) {
                            Text("Check")
                        }
                    }
                    Text(text = statusDetail, style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = privacySummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (isLoading) {
            item {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        if (lastError != null) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = lastError.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearAiError() }) { Text("Dismiss") }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Ask or give a command (EN / বাংলা / العربية)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Button(
                        enabled = prompt.isNotBlank() && !isLoading,
                        onClick = {
                            val toSend = prompt
                            prompt = ""
                            viewModel.sendAiPrompt(toSend)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text(if (isLoading) "Processing..." else "Send") }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        quickPrompts.forEach { sample ->
                            FilterChip(
                                selected = false,
                                onClick = { prompt = sample },
                                label = { Text(sample, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            }
        }

        if (messages.isEmpty()) {
            item {
                Text(
                    "Ask about today's tasks, unfinished assignments, study notes, weekly study summary, monthly expenses, water intake, goals, prayer history, or request a validated action.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.isUser
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = if (isUser) {
                        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    } else {
                        CardDefaults.cardColors()
                    }
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isUser) "You" else msg.source.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(text = msg.text, style = MaterialTheme.typography.bodyMedium)

                        msg.fallbackNote?.let { note ->
                            Text(
                                text = note,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        val proposal = msg.proposal
                        if (!isUser && proposal != null && msg.proposalState == ProposalState.PENDING_APPROVAL) {
                            var typedConfirm by remember(msg.id) { mutableStateOf("") }
                            val needsStrongDelete = proposal.approvalPolicy == AiApprovalPolicy.STRONG_CONFIRM

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (needsStrongDelete) {
                                        MaterialTheme.colorScheme.errorContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    }
                                )
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (needsStrongDelete) "Strong confirmation required" else "Confirm proposed action",
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(text = proposal.proposedAction, style = MaterialTheme.typography.bodySmall)
                                    if (needsStrongDelete) {
                                        OutlinedTextField(
                                            value = typedConfirm,
                                            onValueChange = { typedConfirm = it },
                                            label = { Text("Type DELETE to acknowledge") },
                                            singleLine = true,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            enabled = !needsStrongDelete || typedConfirm.trim() == "DELETE",
                                            onClick = { viewModel.confirmAiProposal(msg.id, typedConfirm) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Confirm") }
                                        OutlinedButton(
                                            onClick = { viewModel.cancelAiProposal(msg.id) },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Cancel") }
                                    }
                                }
                            }
                        }

                        msg.executionMessage?.let { execMsg ->
                            Text(
                                text = execMsg,
                                style = MaterialTheme.typography.labelMedium,
                                color = when (msg.proposalState) {
                                    ProposalState.EXECUTED -> MaterialTheme.colorScheme.primary
                                    ProposalState.FAILED, ProposalState.REJECTED -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showAuditLog = !showAuditLog }) {
                    Text(if (showAuditLog) "Hide action log (${logs.size})" else "Show action log (${logs.size})")
                }
                if (logs.isNotEmpty() && showAuditLog) {
                    TextButton(onClick = { viewModel.clearAiActionLogs() }) {
                        Text("Clear log")
                    }
                }
            }
        }

        if (showAuditLog) {
            items(logs.take(15), key = { it.id }) { log ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(log.userPrompt, style = MaterialTheme.typography.bodySmall)
                        Text(
                            "${log.approvalStatus} • ${log.proposedAction}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

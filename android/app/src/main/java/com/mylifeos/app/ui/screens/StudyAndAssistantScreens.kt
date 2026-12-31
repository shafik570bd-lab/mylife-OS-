package com.mylifeos.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.mylifeos.app.ui.MyLifeViewModel

@Composable
fun StudyScreen(viewModel: MyLifeViewModel) {
    val tabs = listOf("Courses", "Sessions", "Notes", "Tasks", "Cards", "Reading", "Research")
    var selectedTab by remember { mutableIntStateOf(0) }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.nav_study),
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
            0 -> CoursesTab(viewModel)
            1 -> SessionsTab(viewModel)
            2 -> NotesTab(viewModel)
            3 -> AcademicItemsTab(viewModel)
            4 -> FlashcardsTab(viewModel)
            5 -> ReadingTab(viewModel)
            6 -> ResearchTab(viewModel)
        }
    }
}

@Composable
private fun CoursesTab(viewModel: MyLifeViewModel) {
    val courses by viewModel.courses.collectAsState()
    var code by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var semester by remember { mutableStateOf("") }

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
        if (courses.isEmpty()) {
            item { Text("No courses added yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(courses, key = { it.id }) { c ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${c.code} — ${c.title}", style = MaterialTheme.typography.bodyLarge)
                            Text(c.semester, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun SessionsTab(viewModel: MyLifeViewModel) {
    val sessions by viewModel.studySessions.collectAsState()
    var topic by remember { mutableStateOf("") }
    var minutes by remember { mutableStateOf("25") }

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
                    Button(
                        onClick = {
                            viewModel.addStudySession(topic, minutes.toIntOrNull() ?: 25)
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
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.topic, style = MaterialTheme.typography.bodyLarge)
                            Text("${s.dateIso} • ${s.durationMinutes} min • ${s.mode}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    val notes by viewModel.studyNotes.collectAsState()
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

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
        if (notes.isEmpty()) {
            item { Text("No study notes saved yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(notes, key = { it.id }) { n ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(n.title, style = MaterialTheme.typography.titleSmall)
                            Text(n.content, style = MaterialTheme.typography.bodyMedium)
                            Text("Updated ${n.updatedAtIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun AcademicItemsTab(viewModel: MyLifeViewModel) {
    val itemsList by viewModel.academicItems.collectAsState()
    var title by remember { mutableStateOf("") }
    var due by remember { mutableStateOf(viewModel.todayIso) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(title, { title = it }, label = { Text("Assignment or exam") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(due, { due = it }, label = { Text("Due date (YYYY-MM-DD)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(
                        onClick = {
                            viewModel.addAcademicItem(title, "assignment", due)
                            title = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add academic item") }
                }
            }
        }
        if (itemsList.isEmpty()) {
            item { Text("No academic deadlines saved yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(itemsList, key = { it.id }) { a ->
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

@Composable
private fun FlashcardsTab(viewModel: MyLifeViewModel) {
    val cards by viewModel.flashcards.collectAsState()
    var front by remember { mutableStateOf("") }
    var back by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(front, { front = it }, label = { Text("Front (prompt)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(back, { back = it }, label = { Text("Back (answer)") }, modifier = Modifier.fillMaxWidth())
                    Button(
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
                            Text("Next review: ${card.nextReviewDateIso}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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

@Composable
private fun ReadingTab(viewModel: MyLifeViewModel) {
    val reading by viewModel.readingItems.collectAsState()
    var title by remember { mutableStateOf("") }
    var author by remember { mutableStateOf("") }
    var totalPages by remember { mutableStateOf("100") }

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
                    Button(
                        onClick = {
                            viewModel.addReadingItem(title, author, totalPages.toIntOrNull() ?: 1)
                            title = ""
                            author = ""
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Add reading item") }
                }
            }
        }
        if (reading.isEmpty()) {
            item { Text("No reading items tracked yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        } else {
            items(reading, key = { it.id }) { item ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall)
                            Text("${item.currentPage}/${item.totalPages} pages • ${item.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(onClick = { viewModel.updateReadingProgress(item, item.currentPage + 10) }) {
                            Text("+10p")
                        }
                        IconButton(onClick = { viewModel.deleteReadingItem(item.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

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
                    OutlinedTextField(level, { level = it }, label = { Text("Level (undergraduate / masters / phd)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(period, { period = it }, label = { Text("Target period") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(summary, { summary = it }, label = { Text("Milestone summary") }, modifier = Modifier.fillMaxWidth())
                    Button(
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

@Composable
fun AssistantScreen(viewModel: MyLifeViewModel) {
    val logs by viewModel.aiActionLogs.collectAsState()
    val tasks by viewModel.allTasks.collectAsState()
    val sessions by viewModel.studySessions.collectAsState()
    val waterToday by viewModel.waterToday.collectAsState()
    val prayerLogs by viewModel.prayerLogsToday.collectAsState()
    var prompt by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(text = stringResource(R.string.assistant_title), style = MaterialTheme.typography.headlineSmall)
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(R.string.assistant_offline_notice_title), style = MaterialTheme.typography.titleSmall)
                    Text(
                        stringResource(R.string.assistant_offline_notice_body),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Compact local summary (never includes journal text or student notes)", style = MaterialTheme.typography.labelLarge)
                    Text("Open tasks: ${tasks.count { !it.done }}", style = MaterialTheme.typography.bodySmall)
                    Text("Study minutes today: ${sessions.filter { it.dateIso == viewModel.todayIso }.sumOf { it.durationMinutes }}", style = MaterialTheme.typography.bodySmall)
                    Text("Water today: ${waterToday.sumOf { it.amountMl }} ml", style = MaterialTheme.typography.bodySmall)
                    Text("Prayer check-ins today: ${prayerLogs.count { it.checked }} / 5", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = prompt,
                        onValueChange = { prompt = it },
                        label = { Text("Draft an AI request (saved locally only)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                viewModel.logOfflineAiRequest(prompt)
                                prompt = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Save draft request") }
                        if (logs.isNotEmpty()) {
                            OutlinedButton(onClick = { viewModel.clearAiActionLogs() }) {
                                Text("Clear log")
                            }
                        }
                    }
                }
            }
        }
        if (logs.isEmpty()) {
            item {
                Text("No AI requests logged yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(logs, key = { it.id }) { log ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(log.userPrompt, style = MaterialTheme.typography.bodyMedium)
                        Text("${log.approvalStatus} • ${log.proposedAction}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

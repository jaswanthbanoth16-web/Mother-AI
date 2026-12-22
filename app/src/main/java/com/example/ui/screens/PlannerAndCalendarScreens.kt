package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicRecord
import com.example.data.model.AttendanceRecord
import com.example.data.model.DailyTask
import com.example.data.model.TaskCategory
import com.example.data.model.TaskPriority
import com.example.domain.DailyPlanningInsights
import com.example.ui.components.GlassCard
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun DailyPlannerScreen(
    tasks: List<DailyTask>,
    todayKey: String,
    planningInsights: DailyPlanningInsights,
    draftSchedule: List<DailyTask>,
    isGeneratingSchedule: Boolean,
    onGenerateAiRoutine: (String) -> Unit,
    onApproveDraftSchedule: () -> Unit,
    onDiscardDraftSchedule: () -> Unit,
    onSaveTask: (id: String, title: String, category: String, priority: String, dateKey: String, start: String, end: String, reminder: Boolean) -> Unit,
    onToggleCompleted: (DailyTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onOpenCalendar: () -> Unit,
    onBack: () -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var routinePrompt by remember { mutableStateOf("I have college from 9 AM to 4 PM. I need to practise Java, complete assignments and prepare for exams.") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("planner_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Daily Routine Planner", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
            }
            Row {
                IconButton(onClick = onOpenCalendar) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = "Calendar View", tint = MaterialTheme.colorScheme.secondary)
                }
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_task_button")) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Completion Progress
            item {
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Today's Completion ($todayKey)", style = MaterialTheme.typography.titleMedium)
                        Text("${planningInsights.todayCompleted}/${planningInsights.todayTotal}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { planningInsights.completionRate },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    val incomplete = tasks.filter { it.dateKey == todayKey && !it.completed }
                    if (incomplete.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Mother AI Note: You still have ${incomplete.size} incomplete item(s). Tap 'Generate AI Routine' below if you'd like me to reschedule realistically.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = StatusWarning
                        )
                    }
                }
            }

            // Mother AI Routine Generator
            item {
                GlassCard(highlightGold = true) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(8.dp))
                        Text("AI Routine Generator", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = routinePrompt,
                        onValueChange = { routinePrompt = it },
                        label = { Text("Tell Mother AI your college timings & tasks") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    GoldPrimaryButton(
                        text = if (isGeneratingSchedule) "Building Your Schedule..." else "Generate Realistic Daily Plan",
                        icon = Icons.Default.AutoAwesome,
                        enabled = !isGeneratingSchedule,
                        onClick = { onGenerateAiRoutine(routinePrompt) },
                        modifier = Modifier.fillMaxWidth().testTag("generate_routine_button")
                    )
                    if (isGeneratingSchedule) {
                        Spacer(Modifier.height(8.dp))
                        CircularProgressIndicator(modifier = Modifier.size(22.dp).align(Alignment.CenterHorizontally), strokeWidth = 2.dp)
                    }
                }
            }

            // Draft Schedule Preview for Approval
            if (draftSchedule.isNotEmpty()) {
                item {
                    GlassCard(highlightGold = true) {
                        Text("Review Mother AI Proposed Schedule", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(8.dp))
                        draftSchedule.forEach { item ->
                            Text("• ${item.startTime}–${item.endTime}: ${item.title} [${item.priority}]", style = MaterialTheme.typography.bodyMedium)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GoldPrimaryButton(
                                text = "Approve & Save",
                                onClick = onApproveDraftSchedule,
                                modifier = Modifier.weight(1f).testTag("approve_schedule_button")
                            )
                            OutlinedButton(
                                onClick = onDiscardDraftSchedule,
                                modifier = Modifier.weight(1f).height(52.dp)
                            ) {
                                Text("Discard")
                            }
                        }
                    }
                }
            }

            // Task List
            val todayList = tasks.filter { it.dateKey == todayKey }
            if (todayList.isEmpty()) {
                item {
                    GlassCard {
                        Text("No tasks scheduled for today yet. Tap + or generate an AI plan.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(todayList, key = { it.id }) { task ->
                    GlassCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = task.completed,
                                onCheckedChange = { onToggleCompleted(task) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = "${task.startTime} – ${task.endTime} • ${task.category}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            StatusPill(
                                label = task.priority,
                                color = when (task.priority) {
                                    "HIGH" -> StatusAlert
                                    "MEDIUM" -> StatusWarning
                                    else -> StatusPresent
                                }
                            )
                            IconButton(onClick = { onDeleteTask(task.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Task", tint = StatusAlert)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddTaskDialog(
            todayKey = todayKey,
            onDismiss = { showAddDialog = false },
            onSave = { title, cat, prio, start, end ->
                onSaveTask("", title, cat, prio, todayKey, start, end, true)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddTaskDialog(
    todayKey: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TaskCategory.STUDY.name) }
    var priority by remember { mutableStateOf(TaskPriority.HIGH.name) }
    var startTime by remember { mutableStateOf("17:00") }
    var endTime by remember { mutableStateOf("18:00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Task ($todayKey)") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task Name") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskPriority.entries) { p ->
                        val sel = p.name == priority
                        Surface(
                            onClick = { priority = p.name },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(p.label, color = if (sel) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TaskCategory.entries) { c ->
                        val sel = c.name == category
                        Surface(
                            onClick = { category = c.name },
                            shape = RoundedCornerShape(10.dp),
                            color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(c.label, color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(title, category, priority, startTime, endTime) }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun CalendarScreen(
    tasks: List<DailyTask>,
    academicRecords: List<AcademicRecord>,
    attendanceRecords: List<AttendanceRecord>,
    todayKey: String,
    onBack: () -> Unit
) {
    val weekDates = remember {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelSdf = SimpleDateFormat("EEE\ndd", Locale.US)
        (-3..10).map { offset ->
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            sdf.format(cal.time) to labelSdf.format(cal.time)
        }
    }
    var selectedDate by remember { mutableStateOf(todayKey) }

    val dayTasks = tasks.filter { it.dateKey == selectedDate }
    val dayExams = academicRecords.filter { it.examDate == selectedDate }
    val dayAttendance = attendanceRecords.filter { it.dateKey == selectedDate }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text("Calendar & Schedule", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(weekDates) { (key, label) ->
                val selected = key == selectedDate
                Surface(
                    onClick = { selectedDate = key },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.height(64.dp)
                ) {
                    Box(Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text("Events for $selectedDate", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onBackground)
            }
            if (dayTasks.isEmpty() && dayExams.isEmpty() && dayAttendance.isEmpty()) {
                item {
                    GlassCard {
                        Text("No tasks, exams, or attendance events logged for $selectedDate.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            } else {
                items(dayExams) { exam ->
                    GlassCard(highlightGold = true) {
                        Text("Exam: ${exam.subject} (${exam.examType})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                        Text("Score: ${exam.marks}/${exam.maximumMarks}", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                items(dayTasks) { task ->
                    GlassCard {
                        Text("${task.startTime}–${task.endTime}: ${task.title}", style = MaterialTheme.typography.titleMedium)
                        Text("Status: ${if (task.completed) "Completed" else "Pending"} • ${task.priority}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(dayAttendance) { att ->
                    GlassCard {
                        Text("Attendance: ${att.status} (${att.eventType})", style = MaterialTheme.typography.titleMedium, color = StatusPresent)
                        Text(att.note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

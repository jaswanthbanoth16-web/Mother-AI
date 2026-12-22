package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.AcademicRecord
import com.example.data.model.ExamType
import com.example.domain.AcademicInsights
import com.example.ui.components.ChartBarItem
import com.example.ui.components.GlassBarChart
import com.example.ui.components.GlassCard
import com.example.ui.components.GlassLineTrendChart
import com.example.ui.components.GoldPrimaryButton
import com.example.ui.components.StatusPill
import com.example.ui.theme.StatusAlert
import com.example.ui.theme.StatusPresent
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToInt

@Composable
fun AcademicDashboardScreen(
    records: List<AcademicRecord>,
    insights: AcademicInsights,
    onAddRecord: () -> Unit,
    onEditRecord: (AcademicRecord) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onAskMotherForStudyPlan: (String) -> Unit,
    onBack: () -> Unit
) {
    var selectedSemester by remember { mutableStateOf("All") }
    val semesters = listOf("All") + records.map { it.semester }.distinct().sorted()
    val filtered = if (selectedSemester == "All") records else records.filter { it.semester == selectedSemester }

    Scaffold(
        containerColor = Color.Transparent,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddRecord,
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
                modifier = Modifier.testTag("add_marks_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Exam Marks")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("academics_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
                Text("Academic Performance", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary)
            }

            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary Card
                item {
                    GlassCard(highlightGold = true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Overall Average", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${"%.1f".format(insights.overallPercentage)}%",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = if (insights.overallPercentage >= 75.0) StatusPresent else if (insights.overallPercentage >= 60.0) MaterialTheme.colorScheme.secondary else StatusAlert
                                )
                                Text(
                                    text = "${insights.totalMarks.roundToInt()} / ${insights.totalMaxMarks.roundToInt()} Total Marks",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Default.School, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        }

                        if (insights.decliningSubjects.isNotEmpty() || insights.weakSubjects.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            val focusList = (insights.decliningSubjects + insights.weakSubjects).distinct()
                            Text(
                                text = "Mother AI Alert: Performance needs extra care in ${focusList.joinToString(", ")}. Let's add 30-60 mins of daily problem solving.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = StatusWarning
                            )
                            Spacer(Modifier.height(10.dp))
                            GoldPrimaryButton(
                                text = "Ask Mother AI for Study Plan",
                                onClick = {
                                    onAskMotherForStudyPlan(
                                        "Mom, my weak or declining subjects are ${focusList.joinToString(", ")}. Help me build a focused study plan based on my marks."
                                    )
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Semester Filter
                if (semesters.size > 1) {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(semesters) { sem ->
                                val selected = sem == selectedSemester
                                Surface(
                                    onClick = { selectedSemester = sem },
                                    shape = RoundedCornerShape(50),
                                    color = if (selected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    BoxContentText(sem, selected)
                                }
                            }
                        }
                    }
                }

                // Charts (Subject Bars + Exam Trend)
                if (insights.subjectAverages.isNotEmpty()) {
                    item {
                        GlassCard {
                            Text("Subject-Wise Comparison", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(10.dp))
                            GlassBarChart(
                                items = insights.subjectAverages.entries.take(6).map { (sub, pct) ->
                                    ChartBarItem(
                                        label = sub.take(6),
                                        value = pct.toFloat(),
                                        maxValue = 100f,
                                        color = if (pct < 60.0) StatusAlert else if (pct >= 75.0) StatusPresent else StatusWarning
                                    )
                                }
                            )
                        }
                    }
                }

                if (filtered.size >= 2) {
                    item {
                        val chronological = filtered.sortedBy { it.examDate }
                        GlassCard {
                            Text("Exam Trend Over Time", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(10.dp))
                            GlassLineTrendChart(
                                points = chronological.map { it.percentage.toFloat() },
                                labels = chronological.map { it.subject.take(5) },
                                lineColor = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Strong & Weak Badges
                if (insights.strongSubjects.isNotEmpty() || insights.weakSubjects.isNotEmpty()) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            if (insights.strongSubjects.isNotEmpty()) {
                                GlassCard(modifier = Modifier.weight(1f)) {
                                    StatusPill("STRONG", StatusPresent)
                                    Spacer(Modifier.height(6.dp))
                                    Text(insights.strongSubjects.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                            if (insights.weakSubjects.isNotEmpty()) {
                                GlassCard(modifier = Modifier.weight(1f)) {
                                    StatusPill("NEEDS FOCUS", StatusAlert)
                                    Spacer(Modifier.height(6.dp))
                                    Text(insights.weakSubjects.joinToString(", "), style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        GlassCard {
                            Text(
                                "No examination marks saved yet. Tap + to add your Internal, Mid, Assignment, Practical, or Semester marks.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { rec ->
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rec.subject, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
                                    Text(
                                        "${rec.semester} • ${rec.examType} • ${rec.examDate}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    label = "${rec.marks.toInt()}/${rec.maximumMarks.toInt()} (${rec.percentage.roundToInt()}%)",
                                    color = if (rec.percentage >= 75.0) StatusPresent else if (rec.percentage >= 60.0) StatusWarning else StatusAlert
                                )
                            }
                            if (rec.notes.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(rec.notes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                IconButton(onClick = { onEditRecord(rec) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit marks", tint = MaterialTheme.colorScheme.secondary)
                                }
                                IconButton(onClick = { onDeleteRecord(rec.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete marks", tint = StatusAlert)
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
private fun BoxContentText(label: String, selected: Boolean) {
    androidx.compose.foundation.layout.Box(
        modifier = Modifier.padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun ExamMarksEntryScreen(
    existing: AcademicRecord?,
    defaultCollege: String,
    defaultBranch: String,
    defaultSemester: String,
    defaultDate: String,
    onSave: (
        id: String,
        college: String,
        branch: String,
        semester: String,
        subject: String,
        examType: String,
        marks: Double,
        maxMarks: Double,
        examDate: String,
        notes: String
    ) -> Unit,
    onBack: () -> Unit
) {
    var college by remember(existing) { mutableStateOf(existing?.collegeName?.ifBlank { defaultCollege } ?: defaultCollege) }
    var branch by remember(existing) { mutableStateOf(existing?.courseBranch?.ifBlank { defaultBranch } ?: defaultBranch) }
    var semester by remember(existing) { mutableStateOf(existing?.semester?.ifBlank { defaultSemester } ?: defaultSemester.ifBlank { "Sem 1" }) }
    var subject by remember(existing) { mutableStateOf(existing?.subject.orEmpty()) }
    var examType by remember(existing) { mutableStateOf(existing?.examType ?: ExamType.MID.name) }
    var marksText by remember(existing) { mutableStateOf(existing?.marks?.toString().orEmpty()) }
    var maxMarksText by remember(existing) { mutableStateOf(existing?.maximumMarks?.toString() ?: "100") }
    var examDate by remember(existing) { mutableStateOf(existing?.examDate?.ifBlank { defaultDate } ?: defaultDate) }
    var notes by remember(existing) { mutableStateOf(existing?.notes.orEmpty()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = if (existing == null) "Add Exam Marks" else "Edit Exam Marks",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
        Spacer(Modifier.height(12.dp))

        GlassCard {
            OutlinedTextField(value = college, onValueChange = { college = it }, label = { Text("College Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = branch, onValueChange = { branch = it }, label = { Text("Branch") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = semester, onValueChange = { semester = it }, label = { Text("Semester") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("Subject Name (e.g. Java, Mathematics)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("marks_subject_input")
            )
            Spacer(Modifier.height(10.dp))
            Text("Examination Type", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ExamType.entries) { type ->
                    val selected = examType == type.name
                    Surface(
                        onClick = { examType = type.name },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.height(48.dp)
                    ) {
                        BoxContentText(type.label, selected)
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = marksText,
                    onValueChange = { marksText = it },
                    label = { Text("Marks Scored") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f).testTag("marks_scored_input")
                )
                OutlinedTextField(
                    value = maxMarksText,
                    onValueChange = { maxMarksText = it },
                    label = { Text("Max Marks") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = examDate, onValueChange = { examDate = it }, label = { Text("Exam Date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Weak Topics / Notes (Optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(18.dp))
            GoldPrimaryButton(
                text = "Save Academic Record",
                onClick = {
                    val m = marksText.toDoubleOrNull() ?: -1.0
                    val mx = maxMarksText.toDoubleOrNull() ?: 100.0
                    onSave(existing?.id.orEmpty(), college, branch, semester, subject, examType, m, mx, examDate, notes)
                },
                modifier = Modifier.fillMaxWidth().testTag("save_marks_button")
            )
        }
    }
}

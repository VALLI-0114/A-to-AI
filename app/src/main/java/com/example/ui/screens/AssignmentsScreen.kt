package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.model.Assignment
import com.example.model.AssignmentSubmission
import com.example.model.Course
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ResponsiveContentBox
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftSectionHeader
import com.example.ui.components.SoftStatusPill
import com.example.ui.components.formatDate
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBlueContainer
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.WhisperLavender

@Composable
fun AssignmentsScreen(
    profile: UserProfile,
    courses: List<Course>,
    assignments: List<Assignment>,
    submissions: List<AssignmentSubmission>,
    isBusy: Boolean,
    onCreateAssignment: (
        course: Course,
        title: String,
        description: String,
        instructions: String,
        dueDateMillis: Long,
        maxMarks: Long,
        allowedFileTypes: String
    ) -> Unit,
    onSubmitAssignment: (
        assignment: Assignment,
        answerText: String,
        attachmentName: String,
        attachmentUri: String
    ) -> Unit,
    onGradeSubmission: (submission: AssignmentSubmission, marks: Long, feedback: String) -> Unit
) {
    val isFaculty = profile.parsedRole == UserRole.FACULTY
    var showCreateDialog by remember { mutableStateOf(false) }
    var activeAssignmentForSubmit by remember { mutableStateOf<Assignment?>(null) }
    var activeSubmissionForGrade by remember { mutableStateOf<AssignmentSubmission?>(null) }

    Scaffold(
        containerColor = WhisperLavender,
        floatingActionButton = {
            if (isFaculty && courses.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = BrandIndigo,
                    contentColor = PureWhite
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create Assignment")
                }
            }
        }
    ) { innerPadding ->
        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text("Assignments", style = MaterialTheme.typography.headlineSmall)
                }

                if (isFaculty) {
                    if (assignments.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Assignments Created",
                                description = if (courses.isEmpty()) "Create a course first before creating assignments."
                                else "Tap + to create an assignment for your students.",
                                icon = Icons.AutoMirrored.Rounded.Assignment
                            )
                        }
                    } else {
                        items(assignments, key = { it.id }) { asg ->
                            val asgSubs = submissions.filter { it.assignmentId == asg.id }
                            SoftCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SoftStatusPill(asg.courseTitle, SoftBlueContainer, SoftBlue)
                                    SoftStatusPill("${asg.maxMarks} pts")
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(asg.title, style = MaterialTheme.typography.titleMedium)
                                Text(asg.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Due: ${formatDate(asg.dueDateMillis)} • Submissions: ${asgSubs.size}", style = MaterialTheme.typography.labelMedium, color = BrandIndigo)
                            }
                        }

                        if (submissions.isNotEmpty()) {
                            item { SoftSectionHeader("Student Submissions") }
                            items(submissions, key = { it.id }) { sub ->
                                SoftCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(sub.studentName, style = MaterialTheme.typography.titleSmall)
                                            Text(sub.assignmentTitle, style = MaterialTheme.typography.bodySmall, color = BrandIndigo)
                                        }
                                        SoftStatusPill(
                                            if (sub.status == "GRADED") "${sub.marks}/${sub.maxMarks}" else "Pending Review",
                                            if (sub.status == "GRADED") MintSuccessContainer else SoftBlueContainer,
                                            if (sub.status == "GRADED") MintSuccess else SoftBlue
                                        )
                                    }
                                    if (sub.answerText.isNotBlank()) {
                                        Spacer(Modifier.height(6.dp))
                                        Text(sub.answerText, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                                    }
                                    if (sub.attachmentName.isNotBlank()) {
                                        Text("Attachment: ${sub.attachmentName}", style = MaterialTheme.typography.labelSmall, color = BrandIndigo)
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    FilledTonalButton(onClick = { activeSubmissionForGrade = sub }) {
                                        Text(if (sub.status == "GRADED") "Update Grade" else "Review & Grade")
                                    }
                                }
                            }
                        }
                    }
                } else {
                    if (assignments.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Assignments Yet",
                                description = "Assignments published by your instructors will appear here.",
                                icon = Icons.AutoMirrored.Rounded.Assignment
                            )
                        }
                    } else {
                        items(assignments, key = { it.id }) { asg ->
                            val mySub = submissions.firstOrNull { it.assignmentId == asg.id }
                            SoftCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SoftStatusPill(asg.courseTitle, SoftBlueContainer, SoftBlue)
                                    SoftStatusPill(
                                        text = when {
                                            mySub?.status == "GRADED" -> "Graded: ${mySub.marks}/${asg.maxMarks}"
                                            mySub != null -> "Submitted"
                                            else -> "Due ${formatDate(asg.dueDateMillis)}"
                                        },
                                        containerColor = if (mySub?.status == "GRADED") MintSuccessContainer else SoftBlueContainer,
                                        contentColor = if (mySub?.status == "GRADED") MintSuccess else BrandIndigo
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(asg.title, style = MaterialTheme.typography.titleMedium)
                                Text(asg.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                if (asg.instructions.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text("Instructions: ${asg.instructions}", style = MaterialTheme.typography.bodySmall)
                                }
                                if (mySub?.feedback?.isNotBlank() == true) {
                                    Spacer(Modifier.height(6.dp))
                                    Text("Faculty Feedback: ${mySub.feedback}", style = MaterialTheme.typography.bodySmall, color = MintSuccess)
                                }
                                Spacer(Modifier.height(10.dp))
                                if (mySub?.status != "GRADED") {
                                    Button(onClick = { activeAssignmentForSubmit = asg }) {
                                        Text(if (mySub == null) "Submit Assignment" else "Edit Submission")
                                    }
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreateDialog && courses.isNotEmpty()) {
        var selectedCourse by remember { mutableStateOf(courses.first()) }
        var title by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var instructions by remember { mutableStateOf("") }
        var maxMarks by remember { mutableStateOf("100") }
        var daysUntilDue by remember { mutableStateOf("7") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Assignment") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Course", style = MaterialTheme.typography.labelLarge)
                    courses.forEach { c ->
                        FilterChip(selected = selectedCourse.id == c.id, onClick = { selectedCourse = c }, label = { Text(c.title) })
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = maxMarks, onValueChange = { maxMarks = it.filter { c -> c.isDigit() } }, label = { Text("Max Marks") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = daysUntilDue, onValueChange = { daysUntilDue = it.filter { c -> c.isDigit() } }, label = { Text("Due in Days") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val due = System.currentTimeMillis() + ((daysUntilDue.toLongOrNull() ?: 7L) * 86_400_000L)
                        onCreateAssignment(selectedCourse, title, desc, instructions, due, maxMarks.toLongOrNull() ?: 100L, "PDF, TXT, DOCX")
                        showCreateDialog = false
                    },
                    enabled = !isBusy && title.trim().length >= 3
                ) { Text("Publish") }
            },
            dismissButton = { TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") } }
        )
    }

    activeAssignmentForSubmit?.let { asg ->
        val context = LocalContext.current
        var answerText by remember { mutableStateOf("") }
        var attachmentName by remember { mutableStateOf("") }
        var attachmentUri by remember { mutableStateOf("") }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                attachmentUri = uri.toString()
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && cursor.moveToFirst()) attachmentName = cursor.getString(idx) ?: "attachment"
                }
            }
        }
        AlertDialog(
            onDismissRequest = { activeAssignmentForSubmit = null },
            title = { Text("Submit: ${asg.title}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = answerText,
                        onValueChange = { answerText = it },
                        label = { Text("Written Answer / Solution") },
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (attachmentName.isBlank()) "Attach File (Optional)" else attachmentName)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitAssignment(asg, answerText, attachmentName, attachmentUri)
                        activeAssignmentForSubmit = null
                    },
                    enabled = !isBusy && (answerText.isNotBlank() || attachmentName.isNotBlank())
                ) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { activeAssignmentForSubmit = null }) { Text("Cancel") } }
        )
    }

    activeSubmissionForGrade?.let { sub ->
        var marksInput by remember { mutableStateOf(sub.marks.toString()) }
        var feedbackInput by remember { mutableStateOf(sub.feedback) }
        AlertDialog(
            onDismissRequest = { activeSubmissionForGrade = null },
            title = { Text("Grade ${sub.studentName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(sub.answerText, style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = marksInput,
                        onValueChange = { marksInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Marks (out of ${sub.maxMarks})") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = feedbackInput,
                        onValueChange = { feedbackInput = it },
                        label = { Text("Faculty Feedback") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onGradeSubmission(sub, marksInput.toLongOrNull() ?: 0L, feedbackInput)
                        activeSubmissionForGrade = null
                    },
                    enabled = !isBusy
                ) { Text("Save Grade") }
            },
            dismissButton = { TextButton(onClick = { activeSubmissionForGrade = null }) { Text("Cancel") } }
        )
    }
}

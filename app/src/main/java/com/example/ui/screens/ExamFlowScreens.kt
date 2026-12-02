package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.QrUtils
import com.example.data.ExamDraftQuestion
import com.example.model.Course
import com.example.model.Exam
import com.example.model.ExamAttempt
import com.example.model.ExamQuestion
import com.example.model.ExamQuestionAnswerKey
import com.example.model.ExamStatus
import com.example.model.QuestionType
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.QrCodeDisplay
import com.example.ui.components.ResponsiveContentBox
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftSectionHeader
import com.example.ui.components.SoftStatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.SoftBlueContainer
import com.example.ui.theme.SoftPurpleContainer
import com.example.ui.theme.WhisperLavender
import java.util.UUID
import java.util.concurrent.Executors

@Composable
fun ExamsScreen(
    profile: UserProfile,
    exams: List<Exam>,
    attempts: List<ExamAttempt>,
    isBusy: Boolean,
    onOpenCreateExam: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenExamQr: (String) -> Unit,
    onOpenTakeExam: (String) -> Unit,
    onOpenExamResults: (String) -> Unit,
    onUpdateExamStatus: (String, ExamStatus) -> Unit
) {
    val isFaculty = profile.parsedRole == UserRole.FACULTY
    var filterStatus by remember { mutableStateOf("ALL") }

    val filteredExams = remember(exams, filterStatus) {
        if (filterStatus == "ALL") exams
        else exams.filter { it.status == filterStatus }
    }

    Scaffold(
        containerColor = WhisperLavender,
        floatingActionButton = {
            if (isFaculty) {
                FloatingActionButton(
                    onClick = onOpenCreateExam,
                    containerColor = BrandIndigo,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("create_exam_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create ExamFlow Exam")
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
                    SoftCard(containerColor = SoftPurpleContainer.copy(alpha = 0.7f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("A to AI ExamFlow", style = MaterialTheme.typography.headlineSmall)
                                Text(
                                    if (isFaculty) "Create timed exams, publish QR codes, and auto-grade responses."
                                    else "Scan an ExamFlow QR code or start a live assessment below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (!isFaculty) {
                                Button(
                                    onClick = onOpenQrScanner,
                                    modifier = Modifier.testTag("exam_scan_qr_button")
                                ) {
                                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Scan QR")
                                }
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val chips = if (isFaculty) {
                            listOf("ALL" to "All", "DRAFT" to "Draft", "SCHEDULED" to "Scheduled", "LIVE" to "Live", "COMPLETED" to "Completed")
                        } else {
                            listOf("ALL" to "All", "LIVE" to "Live", "SCHEDULED" to "Scheduled", "COMPLETED" to "Completed")
                        }
                        chips.forEach { (key, label) ->
                            FilterChip(
                                selected = filterStatus == key,
                                onClick = { filterStatus = key },
                                label = { Text(label) }
                            )
                        }
                    }
                }

                if (filteredExams.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No ExamFlow Assessments",
                            description = if (isFaculty) "Tap + to create a timed examination with optional AI draft questions." else "No exams match this filter yet. You can also scan a faculty QR code.",
                            action = if (isFaculty) {
                                { Button(onClick = onOpenCreateExam) { Text("Create Exam") } }
                            } else {
                                { FilledTonalButton(onClick = onOpenQrScanner) { Text("Scan Exam QR") } }
                            }
                        )
                    }
                } else {
                    items(filteredExams, key = { it.id }) { exam ->
                        val examAttempts = attempts.filter { it.examId == exam.id }
                        val inProgress = examAttempts.firstOrNull { it.status == "IN_PROGRESS" }
                        val statusColors = when (exam.parsedStatus) {
                            ExamStatus.LIVE -> MintSuccessContainer to MintSuccess
                            ExamStatus.SCHEDULED -> SoftBlueContainer to SoftBlue
                            ExamStatus.COMPLETED -> SoftPurpleContainer to BrandIndigo
                            else -> AmberWarningContainer to AmberWarning
                        }

                        SoftCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftStatusPill(exam.courseTitle.ifBlank { "Course Exam" }, SoftBlueContainer, SoftBlue)
                                SoftStatusPill(exam.parsedStatus.label, statusColors.first, statusColors.second)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(exam.title, style = MaterialTheme.typography.titleMedium)
                            if (exam.description.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(exam.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${exam.durationMinutes} min • ${exam.parsedQuestions.size} Qs • ${exam.totalMarks} marks • Pass: ${exam.passingMarks}",
                                style = MaterialTheme.typography.labelMedium,
                                color = BrandIndigo
                            )

                            Spacer(Modifier.height(12.dp))
                            if (isFaculty) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    FilledTonalButton(
                                        onClick = { onOpenExamQr(exam.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("QR Code")
                                    }
                                    Button(
                                        onClick = { onOpenExamResults(exam.id) },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("Results")
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(ExamStatus.DRAFT, ExamStatus.SCHEDULED, ExamStatus.LIVE, ExamStatus.COMPLETED).forEach { st ->
                                        FilterChip(
                                            selected = exam.parsedStatus == st,
                                            onClick = { if (!isBusy && exam.parsedStatus != st) onUpdateExamStatus(exam.id, st) },
                                            label = { Text(st.label) }
                                        )
                                    }
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    if (inProgress != null || (exam.parsedStatus == ExamStatus.LIVE && examAttempts.size < exam.maxAttempts)) {
                                        Button(
                                            onClick = { onOpenTakeExam(exam.id) },
                                            enabled = !isBusy,
                                            modifier = Modifier.weight(1f).testTag("start_exam_${exam.id}")
                                        ) {
                                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.size(4.dp))
                                            Text(if (inProgress != null) "Resume" else "Start Exam")
                                        }
                                    }
                                    if (examAttempts.any { it.status != "IN_PROGRESS" }) {
                                        FilledTonalButton(
                                            onClick = { onOpenExamResults(exam.id) },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text("My Result")
                                        }
                                    }
                                }
                                if (examAttempts.isNotEmpty()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        "Attempts used: ${examAttempts.size}/${exam.maxAttempts}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateExamScreen(
    courses: List<Course>,
    isBusy: Boolean,
    isAiGenerating: Boolean,
    aiError: String?,
    onBack: () -> Unit,
    onGenerateAiQuestions: (topic: String, level: String, count: Int, onResult: (List<ExamDraftQuestion>) -> Unit) -> Unit,
    onCreateExam: (
        course: Course,
        title: String,
        description: String,
        instructions: String,
        status: ExamStatus,
        durationMinutes: Long,
        passingMarks: Long,
        maxAttempts: Long,
        negativeMarking: Boolean,
        negativePenalty: Double,
        randomizeQuestions: Boolean,
        randomizeOptions: Boolean,
        resultsPublished: Boolean,
        questions: List<ExamDraftQuestion>
    ) -> Unit
) {
    BackHandler { onBack() }

    var selectedCourse by remember(courses) { mutableStateOf(courses.firstOrNull()) }
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("Read each question carefully. The timer runs continuously once started.") }
    var durationStr by remember { mutableStateOf("30") }
    var passingStr by remember { mutableStateOf("5") }
    var maxAttemptsStr by remember { mutableStateOf("1") }
    var negativeMarking by remember { mutableStateOf(false) }
    var penaltyStr by remember { mutableStateOf("1.0") }
    var randomizeQuestions by remember { mutableStateOf(false) }
    var randomizeOptions by remember { mutableStateOf(false) }
    var resultsPublished by remember { mutableStateOf(true) }
    var initialStatus by remember { mutableStateOf(ExamStatus.LIVE) }

    var aiTopic by remember { mutableStateOf("") }
    var aiCount by remember { mutableIntStateOf(5) }
    var draftQuestions by remember { mutableStateOf<List<ExamDraftQuestion>>(emptyList()) }
    var showAddQuestionDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text("Create ExamFlow Assessment") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (courses.isEmpty()) {
                    EmptyStateCard(
                        title = "Create a Course First",
                        description = "ExamFlow assessments belong to a course. Create a course in the Courses tab before building an exam."
                    )
                    return@Column
                }

                SoftCard {
                    Text("1. Exam Configuration", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Target Course", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        courses.forEach { c ->
                            FilterChip(
                                selected = selectedCourse?.id == c.id,
                                onClick = { selectedCourse = c },
                                label = { Text(c.title) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Exam Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("exam_title_input")
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("Description") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = instructions,
                        onValueChange = { instructions = it },
                        label = { Text("Candidate Instructions") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = durationStr,
                            onValueChange = { durationStr = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Duration (min)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = passingStr,
                            onValueChange = { passingStr = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Pass Marks") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = maxAttemptsStr,
                            onValueChange = { maxAttemptsStr = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Attempts") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Launch Status", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(ExamStatus.LIVE, ExamStatus.SCHEDULED, ExamStatus.DRAFT).forEach { st ->
                            FilterChip(
                                selected = initialStatus == st,
                                onClick = { initialStatus = st },
                                label = { Text(st.label) }
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Negative Marking", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = negativeMarking, onCheckedChange = { negativeMarking = it })
                    }
                    if (negativeMarking) {
                        OutlinedTextField(
                            value = penaltyStr,
                            onValueChange = { penaltyStr = it },
                            label = { Text("Penalty per wrong objective answer") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Randomize Question Order", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = randomizeQuestions, onCheckedChange = { randomizeQuestions = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Randomize Option Order", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = randomizeOptions, onCheckedChange = { randomizeOptions = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Publish Results Immediately", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = resultsPublished, onCheckedChange = { resultsPublished = it })
                    }
                }

                // AI Question Generator Card
                SoftCard(containerColor = PastelLavender.copy(alpha = 0.7f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandIndigo)
                        Text("2. Generate Draft Questions with AI", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Draft MCQ, True/False, and Short Answer questions using Gemini, then edit or remove any item before publishing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = aiTopic,
                        onValueChange = { aiTopic = it },
                        label = { Text("Exam Topic (e.g., Binary Trees, Cell Division)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(3, 5, 8).forEach { count ->
                            FilterChip(
                                selected = aiCount == count,
                                onClick = { aiCount = count },
                                label = { Text("$count Qs") }
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Button(
                            onClick = {
                                val course = selectedCourse ?: return@Button
                                onGenerateAiQuestions(aiTopic.ifBlank { title.ifBlank { course.subject } }, course.academicLevel, aiCount) { generated ->
                                    draftQuestions = draftQuestions + generated
                                    val total = (draftQuestions).sumOf { it.question.marks }
                                    passingStr = ((total * 50) / 100).coerceAtLeast(1L).toString()
                                }
                            },
                            enabled = !isAiGenerating
                        ) {
                            if (isAiGenerating) {
                                CircularProgressIndicator(Modifier.size(16.dp), color = PureWhite, strokeWidth = 2.dp)
                            } else {
                                Text("Generate Draft")
                            }
                        }
                    }
                    aiError?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                // Questions List
                SoftSectionHeader(
                    title = "3. Exam Questions (${draftQuestions.size} • ${draftQuestions.sumOf { it.question.marks }} marks)",
                    actionLabel = "+ Manual",
                    onActionClick = { showAddQuestionDialog = true }
                )

                if (draftQuestions.isEmpty()) {
                    EmptyStateCard(
                        title = "No Questions Yet",
                        description = "Generate questions with AI above or add questions manually.",
                        action = {
                            OutlinedButton(onClick = { showAddQuestionDialog = true }) { Text("Add Question Manually") }
                        }
                    )
                } else {
                    draftQuestions.forEachIndexed { idx, draft ->
                        SoftCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SoftStatusPill("Q${idx + 1} • ${draft.question.type.label} • ${draft.question.marks}m")
                                IconButton(onClick = {
                                    draftQuestions = draftQuestions.filterIndexed { i, _ -> i != idx }
                                }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove question")
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(draft.question.prompt, style = MaterialTheme.typography.titleSmall)
                            if (draft.question.options.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                draft.question.options.forEachIndexed { oIdx, opt ->
                                    val isCorrect = draft.answerKey.correctIndices.contains(oIdx.toLong())
                                    Text(
                                        "${if (isCorrect) "✓" else "•"} $opt",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isCorrect) MintSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else if (draft.answerKey.expectedText.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text("Key/Rubric: ${draft.answerKey.expectedText}", style = MaterialTheme.typography.bodySmall, color = MintSuccess)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val course = selectedCourse ?: return@Button
                        onCreateExam(
                            course,
                            title,
                            description,
                            instructions,
                            initialStatus,
                            durationStr.toLongOrNull() ?: 30L,
                            passingStr.toLongOrNull() ?: 5L,
                            maxAttemptsStr.toLongOrNull() ?: 1L,
                            negativeMarking,
                            penaltyStr.toDoubleOrNull() ?: 0.0,
                            randomizeQuestions,
                            randomizeOptions,
                            resultsPublished,
                            draftQuestions
                        )
                    },
                    enabled = !isBusy && selectedCourse != null && title.trim().length >= 3 && draftQuestions.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("publish_exam_button")
                ) {
                    if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                    else Text("Create ExamFlow & Generate QR")
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showAddQuestionDialog) {
        AddManualQuestionDialog(
            onDismiss = { showAddQuestionDialog = false },
            onAdd = { draft ->
                draftQuestions = draftQuestions + draft
                showAddQuestionDialog = false
            }
        )
    }
}

@Composable
private fun AddManualQuestionDialog(
    onDismiss: () -> Unit,
    onAdd: (ExamDraftQuestion) -> Unit
) {
    var qType by remember { mutableStateOf(QuestionType.MCQ) }
    var prompt by remember { mutableStateOf("") }
    var marksStr by remember { mutableStateOf("5") }
    var opt0 by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var msqSelected by remember { mutableStateOf(setOf(0L)) }
    var expectedText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Question") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QuestionType.entries.forEach { t ->
                        FilterChip(selected = qType == t, onClick = { qType = t }, label = { Text(t.label) })
                    }
                }
                OutlinedTextField(value = prompt, onValueChange = { prompt = it }, label = { Text("Question Prompt") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = marksStr, onValueChange = { marksStr = it.filter { c -> c.isDigit() } }, label = { Text("Marks") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                when (qType) {
                    QuestionType.MCQ, QuestionType.MSQ -> {
                        val opts = listOf(opt0, opt1, opt2, opt3)
                        OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("Option 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 3") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 4") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Correct Option(s):", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            opts.forEachIndexed { idx, _ ->
                                FilterChip(
                                    selected = if (qType == QuestionType.MCQ) correctIdx == idx else msqSelected.contains(idx.toLong()),
                                    onClick = {
                                        if (qType == QuestionType.MCQ) correctIdx = idx
                                        else msqSelected = if (msqSelected.contains(idx.toLong())) msqSelected - idx.toLong() else msqSelected + idx.toLong()
                                    },
                                    label = { Text("#${idx + 1}") }
                                )
                            }
                        }
                    }
                    QuestionType.TRUE_FALSE -> {
                        Text("Correct Answer:", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = correctIdx == 0, onClick = { correctIdx = 0 })
                                Text("True")
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(selected = correctIdx == 1, onClick = { correctIdx = 1 })
                                Text("False")
                            }
                        }
                    }
                    QuestionType.SHORT_ANSWER, QuestionType.DESCRIPTIVE -> {
                        OutlinedTextField(
                            value = expectedText,
                            onValueChange = { expectedText = it },
                            label = { Text(if (qType == QuestionType.SHORT_ANSWER) "Exact Expected Answer" else "Grading Rubric Notes") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val options = when (qType) {
                        QuestionType.TRUE_FALSE -> listOf("True", "False")
                        QuestionType.MCQ, QuestionType.MSQ -> listOf(opt0, opt1, opt2, opt3).filter { it.isNotBlank() }
                        else -> emptyList()
                    }
                    val indices = when (qType) {
                        QuestionType.MCQ, QuestionType.TRUE_FALSE -> listOf(correctIdx.toLong().coerceIn(0L, (options.size - 1).coerceAtLeast(0).toLong()))
                        QuestionType.MSQ -> msqSelected.toList()
                        else -> emptyList()
                    }
                    onAdd(
                        ExamDraftQuestion(
                            question = ExamQuestion(
                                questionId = "q_${UUID.randomUUID().toString().take(6)}",
                                prompt = prompt.trim(),
                                type = qType,
                                options = options,
                                marks = marksStr.toLongOrNull()?.coerceIn(1L, 100L) ?: 5L
                            ),
                            answerKey = ExamQuestionAnswerKey(
                                correctIndices = indices,
                                expectedText = expectedText.trim()
                            )
                        )
                    )
                },
                enabled = prompt.trim().length >= 3
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamQrScreen(
    exam: Exam?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text("ExamFlow QR Access") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (exam == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandIndigo)
            }
            return@Scaffold
        }
        val qrPayload = remember(exam.id, exam.accessToken) {
            QrUtils.buildExamQrPayload(exam.id, exam.accessToken)
        }

        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(8.dp))
                SoftCard {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SoftStatusPill(exam.parsedStatus.label, SoftPurpleContainer, BrandIndigo)
                        Spacer(Modifier.height(8.dp))
                        Text(exam.title, style = MaterialTheme.typography.headlineSmall)
                        Text("${exam.courseTitle} • ${exam.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(16.dp))
                        QrCodeDisplay(payload = qrPayload, sizeDp = 220)
                        Spacer(Modifier.height(14.dp))
                        Text("Access Token", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            text = exam.accessToken,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                            color = BrandIndigo
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(exam.accessToken))
                                    copied = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(if (copied) "Copied" else "Copy Token")
                            }
                            Button(
                                onClick = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, "A to AI ExamFlow: ${exam.title}")
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Join the A to AI ExamFlow assessment '${exam.title}'.\nAccess Token: ${exam.accessToken}\nLink: $qrPayload"
                                        )
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share ExamFlow Access"))
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Share Link")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrScannerScreen(
    onBack: () -> Unit,
    onQrPayloadDetected: (String) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var manualInput by remember { mutableStateOf("") }
    var scanHandled by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text("QR Exam & Certificate Scanner") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                SoftCard {
                    Text("Point Camera at QR Code", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    if (hasCameraPermission) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(PastelLavender)
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    val previewView = PreviewView(ctx)
                                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                                    cameraProviderFuture.addListener({
                                        runCatching {
                                            val cameraProvider = cameraProviderFuture.get()
                                            val preview = Preview.Builder().build().also {
                                                it.setSurfaceProvider(previewView.surfaceProvider)
                                            }
                                            val imageAnalysis = ImageAnalysis.Builder()
                                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                .build()
                                                .also { analysis ->
                                                    analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                                                        val decoded = QrUtils.decodeQrFromImageProxy(imageProxy)
                                                        if (!decoded.isNullOrBlank() && !scanHandled) {
                                                            scanHandled = true
                                                            previewView.post {
                                                                onQrPayloadDetected(decoded)
                                                            }
                                                        }
                                                    }
                                                }
                                            cameraProvider.unbindAll()
                                            cameraProvider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                imageAnalysis
                                            )
                                        }
                                    }, ContextCompat.getMainExecutor(ctx))
                                    previewView
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(PastelLavender)
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = BrandIndigo, modifier = Modifier.size(40.dp))
                            Text(
                                "Camera access lets you scan ExamFlow and Certificate QR codes directly.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                                Text("Enable Camera Scanner")
                            }
                        }
                    }
                }

                SoftCard {
                    Text("Or Enter Exam / Verification Token", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Paste an ExamFlow access token (EXAM_...), certificate verification token (CERT_... / VER_...), or atoai:// link.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = manualInput,
                        onValueChange = { manualInput = it },
                        label = { Text("Token or QR Link") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("manual_qr_token_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { onQrPayloadDetected(manualInput.trim()) },
                        enabled = manualInput.trim().isNotBlank(),
                        modifier = Modifier.fillMaxWidth().testTag("submit_manual_qr_button")
                    ) {
                        Text("Open Exam or Verify Certificate")
                    }
                }
            }
        }
    }
}

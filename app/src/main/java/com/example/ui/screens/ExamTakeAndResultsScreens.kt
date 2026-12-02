package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.CertificatePdfGenerator
import com.example.model.Exam
import com.example.model.ExamAttempt
import com.example.model.ExamQuestion
import com.example.model.QuestionType
import com.example.model.StudentQuestionAnswer
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ResponsiveContentBox
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftSectionHeader
import com.example.ui.components.SoftStatusPill
import com.example.ui.components.StatTile
import com.example.ui.components.formatDateTime
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoseErrorContainer
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.SoftBlueContainer
import com.example.ui.theme.SoftPurpleContainer
import com.example.ui.theme.WhisperLavender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TakeExamScreen(
    exam: Exam?,
    student: UserProfile,
    existingAttempts: List<ExamAttempt>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onStartOrResumeAttempt: (Exam, (ExamAttempt) -> Unit) -> Unit,
    onAutosaveAnswers: (String, Map<String, StudentQuestionAnswer>) -> Unit,
    onSubmitAttempt: (String, Map<String, StudentQuestionAnswer>) -> Unit
) {
    BackHandler { onBack() }
    var activeAttempt by remember(exam?.id, existingAttempts) {
        mutableStateOf(existingAttempts.firstOrNull { it.examId == exam?.id && it.status == "IN_PROGRESS" })
    }
    var currentQuestionIdx by remember { mutableIntStateOf(0) }
    var showSubmitConfirm by remember { mutableStateOf(false) }
    var autoSubmitted by remember(activeAttempt?.id) { mutableStateOf(false) }

    val answersMap = remember(activeAttempt?.id) {
        mutableStateMapOf<String, StudentQuestionAnswer>().apply {
            activeAttempt?.answers?.forEach { (qId, raw) ->
                put(qId, StudentQuestionAnswer.fromMap(raw))
            }
        }
    }

    var remainingSeconds by remember(activeAttempt?.id) {
        mutableLongStateOf(
            activeAttempt?.let { ((it.expiresAtMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L) } ?: 0L
        )
    }

    LaunchedEffect(activeAttempt?.id, activeAttempt?.expiresAtMillis) {
        val attempt = activeAttempt ?: return@LaunchedEffect
        while (true) {
            val rem = ((attempt.expiresAtMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingSeconds = rem
            if (rem <= 0L && !autoSubmitted) {
                autoSubmitted = true
                onSubmitAttempt(attempt.id, answersMap.toMap())
                break
            }
            delay(1000L)
        }
    }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text(exam?.title ?: "ExamFlow", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (activeAttempt != null) {
                        val mins = remainingSeconds / 60L
                        val secs = remainingSeconds % 60L
                        val formatted = "%02d:%02d".format(mins, secs)
                        SoftStatusPill(
                            text = formatted,
                            containerColor = if (remainingSeconds < 120L) RoseErrorContainer else SoftPurpleContainer,
                            contentColor = if (remainingSeconds < 120L) RoseError else BrandIndigo,
                            modifier = Modifier.padding(end = 12.dp)
                        )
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

        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            val attempt = activeAttempt
            if (attempt == null) {
                // Instructions & Start Gate
                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Spacer(Modifier.height(6.dp))
                    SoftCard {
                        SoftStatusPill(exam.courseTitle, SoftBlueContainer, SoftBlue)
                        Spacer(Modifier.height(8.dp))
                        Text(exam.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(6.dp))
                        Text(exam.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(12.dp))
                        Text("Exam Rules & Instructions", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(exam.instructions.ifBlank { "Complete all questions before the timer expires." }, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Duration: ${exam.durationMinutes} minutes  •  Questions: ${exam.parsedQuestions.size}  •  Total Marks: ${exam.totalMarks}",
                            style = MaterialTheme.typography.labelLarge,
                            color = BrandIndigo
                        )
                        if (exam.negativeMarking) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Negative marking active: -${exam.negativeMarksPerWrong} per wrong objective answer.",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberWarning
                            )
                        }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                onStartOrResumeAttempt(exam) { started ->
                                    activeAttempt = started
                                }
                            },
                            enabled = !isBusy,
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("begin_exam_button")
                        ) {
                            if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                            else Text("Start Timed Exam (${student.fullName})")
                        }
                    }
                }
            } else {
                // Active Exam Interface
                val orderedQuestions: List<ExamQuestion> = remember(exam.id, attempt.id) {
                    val base = exam.parsedQuestions
                    if (exam.randomizeQuestions) base.shuffled(Random(attempt.id.hashCode())) else base
                }
                if (orderedQuestions.isEmpty()) {
                    EmptyStateCard("No Questions", "This exam contains no questions.")
                    return@ResponsiveContentBox
                }
                val safeIdx = currentQuestionIdx.coerceIn(0, orderedQuestions.lastIndex)
                val q = orderedQuestions[safeIdx]
                val currentAns = answersMap[q.questionId] ?: StudentQuestionAnswer()

                Column(
                    modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(Modifier.height(4.dp))
                    // Question Number Navigator
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        orderedQuestions.forEachIndexed { idx, item ->
                            val ans = answersMap[item.questionId]
                            val answered = ans != null && (ans.selectedIndices.isNotEmpty() || ans.textAnswer.isNotBlank())
                            FilterChip(
                                selected = idx == safeIdx,
                                onClick = { currentQuestionIdx = idx },
                                label = { Text("${idx + 1}${if (answered) " ✓" else ""}") }
                            )
                        }
                    }

                    SoftCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SoftStatusPill("Question ${safeIdx + 1} of ${orderedQuestions.size}")
                            SoftStatusPill("${q.marks} Marks", SoftBlueContainer, SoftBlue)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(q.prompt, style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(12.dp))

                        when (q.type) {
                            QuestionType.MCQ, QuestionType.TRUE_FALSE -> {
                                val optionOrder = remember(q.questionId, attempt.id) {
                                    val indexed = q.options.mapIndexed { idx, text -> idx.toLong() to text }
                                    if (exam.randomizeOptions && q.type == QuestionType.MCQ) indexed.shuffled(Random((attempt.id + q.questionId).hashCode())) else indexed
                                }
                                optionOrder.forEach { (origIdx, text) ->
                                    val selected = currentAns.selectedIndices.contains(origIdx)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) SoftPurpleContainer else WhisperLavender)
                                            .clickable {
                                                val updated = currentAns.copy(selectedIndices = listOf(origIdx))
                                                answersMap[q.questionId] = updated
                                                onAutosaveAnswers(attempt.id, answersMap.toMap())
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(selected = selected, onClick = null)
                                        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 6.dp))
                                    }
                                }
                            }
                            QuestionType.MSQ -> {
                                q.options.forEachIndexed { idx, text ->
                                    val origIdx = idx.toLong()
                                    val checked = currentAns.selectedIndices.contains(origIdx)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 3.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (checked) SoftPurpleContainer else WhisperLavender)
                                            .clickable {
                                                val next = if (checked) currentAns.selectedIndices - origIdx else currentAns.selectedIndices + origIdx
                                                answersMap[q.questionId] = currentAns.copy(selectedIndices = next)
                                                onAutosaveAnswers(attempt.id, answersMap.toMap())
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(checked = checked, onCheckedChange = null)
                                        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(start = 6.dp))
                                    }
                                }
                            }
                            QuestionType.SHORT_ANSWER, QuestionType.DESCRIPTIVE -> {
                                OutlinedTextField(
                                    value = currentAns.textAnswer,
                                    onValueChange = { txt ->
                                        answersMap[q.questionId] = currentAns.copy(textAnswer = txt)
                                    },
                                    label = { Text(if (q.type == QuestionType.SHORT_ANSWER) "Short Answer" else "Detailed Response") },
                                    minLines = if (q.type == QuestionType.DESCRIPTIVE) 5 else 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                TextButton(onClick = { onAutosaveAnswers(attempt.id, answersMap.toMap()) }) {
                                    Text("Save Answer Draft")
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { if (safeIdx > 0) currentQuestionIdx = safeIdx - 1 },
                            enabled = safeIdx > 0,
                            modifier = Modifier.weight(1f)
                        ) { Text("Previous") }
                        if (safeIdx < orderedQuestions.lastIndex) {
                            Button(
                                onClick = {
                                    onAutosaveAnswers(attempt.id, answersMap.toMap())
                                    currentQuestionIdx = safeIdx + 1
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Next") }
                        } else {
                            Button(
                                onClick = { showSubmitConfirm = true },
                                enabled = !isBusy,
                                modifier = Modifier.weight(1f).testTag("submit_exam_button")
                            ) { Text("Review & Submit") }
                        }
                    }

                    FilledTonalButton(
                        onClick = { showSubmitConfirm = true },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Submit Exam Now")
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }

    if (showSubmitConfirm && activeAttempt != null) {
        val answeredCount = answersMap.values.count { it.selectedIndices.isNotEmpty() || it.textAnswer.isNotBlank() }
        val totalQ = exam?.parsedQuestions?.size ?: 0
        AlertDialog(
            onDismissRequest = { showSubmitConfirm = false },
            title = { Text("Submit Examination?") },
            text = {
                Text("You have answered $answeredCount of $totalQ questions. Once submitted, answers cannot be edited.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSubmitConfirm = false
                        onSubmitAttempt(activeAttempt!!.id, answersMap.toMap())
                    }
                ) { Text("Confirm Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showSubmitConfirm = false }) { Text("Keep Working") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExamResultsScreen(
    profile: UserProfile,
    exam: Exam?,
    attempts: List<ExamAttempt>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAutoEvaluate: (Exam, List<ExamAttempt>) -> Unit,
    onSaveDescriptiveMarks: (Exam, ExamAttempt, Map<String, Long>) -> Unit,
    onBuildCsv: (Exam, List<ExamAttempt>) -> String
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isFaculty = profile.parsedRole == UserRole.FACULTY
    var editingAttempt by remember { mutableStateOf<ExamAttempt?>(null) }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text(exam?.title ?: "Exam Results", maxLines = 1) },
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

        val examAttempts = attempts.filter { it.examId == exam.id }
        val evaluated = examAttempts.filter { it.status == "EVALUATED" }

        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isFaculty) {
                    item {
                        val avg = if (evaluated.isEmpty()) 0 else evaluated.map { it.score }.average().toInt()
                        val high = evaluated.maxOfOrNull { it.score } ?: 0L
                        val low = evaluated.minOfOrNull { it.score } ?: 0L

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatTile("Submissions", "${examAttempts.size}", Icons.Rounded.Timer, BrandIndigo, SoftPurpleContainer, Modifier.weight(1f))
                            StatTile("Evaluated", "${evaluated.size}", Icons.Rounded.AutoAwesome, MintSuccess, MintSuccessContainer, Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(10.dp))
                        SoftCard {
                            Text("Score Summary (Out of ${exam.totalMarks})", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(4.dp))
                            Text("Average: $avg  •  Highest: $high  •  Lowest: $low", style = MaterialTheme.typography.bodyMedium, color = BrandIndigo)
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onAutoEvaluate(exam, examAttempts) },
                                    enabled = !isBusy && examAttempts.isNotEmpty(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Auto-Grade Objective")
                                }
                                OutlinedButton(
                                    onClick = {
                                        scope.launch {
                                            val csv = onBuildCsv(exam, examAttempts)
                                            val uriRes = withContext(Dispatchers.IO) {
                                                CertificatePdfGenerator.exportCsvFile(context, "exam_${exam.id}_results.csv", csv)
                                            }
                                            uriRes.onSuccess { uri ->
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/csv"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Export Exam Results CSV"))
                                            }
                                        }
                                    },
                                    enabled = examAttempts.isNotEmpty(),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(4.dp))
                                    Text("Export CSV")
                                }
                            }
                        }
                    }
                }

                item { SoftSectionHeader(if (isFaculty) "Student Attempts" else "Your Exam Attempts") }

                if (examAttempts.isEmpty()) {
                    item {
                        EmptyStateCard("No Attempts Recorded", "Submissions will appear here once completed.")
                    }
                } else {
                    items(examAttempts, key = { it.id }) { attempt ->
                        SoftCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(attempt.studentName, style = MaterialTheme.typography.titleMedium)
                                    Text("Attempt #${attempt.attemptNumber} • ${formatDateTime(attempt.submittedAtMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                SoftStatusPill(
                                    text = attempt.status,
                                    containerColor = if (attempt.status == "EVALUATED") MintSuccessContainer else AmberWarningContainer,
                                    contentColor = if (attempt.status == "EVALUATED") MintSuccess else AmberWarning
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            if (attempt.status == "EVALUATED" && (isFaculty || exam.resultsPublished)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Score: ${attempt.score} / ${attempt.totalMarks}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily),
                                        color = BrandIndigo
                                    )
                                    SoftStatusPill(
                                        text = if (attempt.passed) "PASSED" else "NEEDS REVIEW",
                                        containerColor = if (attempt.passed) MintSuccessContainer else RoseErrorContainer,
                                        contentColor = if (attempt.passed) MintSuccess else RoseError
                                    )
                                }
                            } else if (attempt.status == "SUBMITTED") {
                                Text("Submitted — awaiting faculty evaluation.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            if (isFaculty && attempt.status != "IN_PROGRESS") {
                                Spacer(Modifier.height(10.dp))
                                FilledTonalButton(onClick = { editingAttempt = attempt }) {
                                    Text("Grade Descriptive / Review Marks")
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    editingAttempt?.let { att ->
        val questions = exam?.parsedQuestions.orEmpty()
        val scoreInputs = remember(att.id) {
            mutableStateMapOf<String, String>().apply {
                questions.forEach { q ->
                    put(q.questionId, (att.questionScores[q.questionId] ?: 0L).toString())
                }
            }
        }
        AlertDialog(
            onDismissRequest = { editingAttempt = null },
            title = { Text("Grade: ${att.studentName}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    questions.forEachIndexed { idx, q ->
                        val studentAns = att.answers[q.questionId]?.let { com.example.model.StudentQuestionAnswer.fromMap(it) }
                        SoftCard(containerColor = PastelLavender.copy(alpha = 0.5f)) {
                            Text("Q${idx + 1}: ${q.prompt}", style = MaterialTheme.typography.labelLarge)
                            val displayAns = if (q.type == QuestionType.SHORT_ANSWER || q.type == QuestionType.DESCRIPTIVE) {
                                studentAns?.textAnswer?.ifBlank { "(No text answer)" } ?: "(No answer)"
                            } else {
                                studentAns?.selectedIndices?.joinToString { "#${it + 1}" }?.ifBlank { "(Unanswered)" } ?: "(Unanswered)"
                            }
                            Text("Student: $displayAns", style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.height(6.dp))
                            OutlinedTextField(
                                value = scoreInputs[q.questionId] ?: "0",
                                onValueChange = { v -> scoreInputs[q.questionId] = v.filter { it.isDigit() } },
                                label = { Text("Marks (max ${q.marks})") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = questions.associate { q ->
                            val raw = scoreInputs[q.questionId]?.toLongOrNull() ?: 0L
                            q.questionId to raw.coerceIn(0L, q.marks)
                        }
                        if (exam != null) {
                            onSaveDescriptiveMarks(exam, att, updated)
                        }
                        editingAttempt = null
                    }
                ) { Text("Save Grades") }
            },
            dismissButton = {
                TextButton(onClick = { editingAttempt = null }) { Text("Cancel") }
            }
        )
    }
}

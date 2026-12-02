package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ExamDraftQuestion
import com.example.data.ExamFlowRepository
import com.example.model.Course
import com.example.model.Exam
import com.example.model.ExamAttempt
import com.example.model.ExamStatus
import com.example.model.StudentQuestionAnswer
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ExamFlowViewModel(
    private val currentUserId: String,
    private val examRepo: ExamFlowRepository,
    private val profileState: StateFlow<UiState<UserProfile?>>
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(defaultError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).message ?: defaultError))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val visibleExamsState: StateFlow<UiState<List<Exam>>> =
        examRepo.observeVisibleExams().toUiState("Failed to load exams")

    val facultyExamsState: StateFlow<UiState<List<Exam>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.parsedRole == UserRole.FACULTY) {
                examRepo.observeFacultyExams(currentUserId)
            } else {
                flowOf(emptyList())
            }
        }.toUiState("Failed to load faculty exams")

    val studentAttemptsState: StateFlow<UiState<List<ExamAttempt>>> =
        examRepo.observeStudentAttempts(currentUserId).toUiState("Failed to load exam attempts")

    val facultyAttemptsState: StateFlow<UiState<List<ExamAttempt>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.parsedRole == UserRole.FACULTY) {
                examRepo.observeFacultyAttempts(currentUserId)
            } else {
                flowOf(emptyList())
            }
        }.toUiState("Failed to load exam results")

    private val _examMessage = MutableStateFlow<String?>(null)
    val examMessage: StateFlow<String?> = _examMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun clearMessage() {
        _examMessage.value = null
    }

    fun createExam(
        course: Course,
        faculty: UserProfile,
        title: String,
        description: String,
        instructions: String,
        status: ExamStatus,
        startTimeMillis: Long,
        endTimeMillis: Long,
        durationMinutes: Long,
        passingMarks: Long,
        maxAttempts: Long,
        negativeMarking: Boolean,
        negativeMarksPerWrong: Double,
        randomizeQuestions: Boolean,
        randomizeOptions: Boolean,
        resultsPublished: Boolean,
        draftQuestions: List<ExamDraftQuestion>,
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = examRepo.createExamWithKey(
                course, faculty, title, description, instructions, status,
                startTimeMillis, endTimeMillis, durationMinutes, passingMarks,
                maxAttempts, negativeMarking, negativeMarksPerWrong,
                randomizeQuestions, randomizeOptions, resultsPublished, draftQuestions
            )
            _isBusy.value = false
            res.onSuccess { examId ->
                _examMessage.value = "ExamFlow exam created with secure QR token."
                onCreated(examId)
            }
            res.onFailure { _examMessage.value = it.localizedMessage ?: "Failed to create exam." }
        }
    }

    fun updateExamStatus(examId: String, status: ExamStatus) {
        viewModelScope.launch {
            val res = examRepo.updateExamStatus(examId, status)
            res.onSuccess { _examMessage.value = "Exam status updated to ${status.label}." }
            res.onFailure { _examMessage.value = it.localizedMessage ?: "Status update failed." }
        }
    }

    fun resolveExamFromQr(examId: String?, token: String, onFound: (Exam) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = examRepo.findExamByQr(examId, token)
            _isBusy.value = false
            res.onSuccess(onFound)
            res.onFailure { _examMessage.value = it.localizedMessage ?: "Exam QR invalid or expired." }
        }
    }

    fun startOrResumeAttempt(
        exam: Exam,
        student: UserProfile,
        existingAttempts: List<ExamAttempt>,
        onReady: (ExamAttempt) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = examRepo.startOrResumeAttempt(exam, student, existingAttempts)
            _isBusy.value = false
            res.onSuccess(onReady)
            res.onFailure { _examMessage.value = it.localizedMessage ?: "Cannot start exam." }
        }
    }

    fun autosaveAnswers(attemptId: String, answers: Map<String, StudentQuestionAnswer>) {
        viewModelScope.launch {
            examRepo.autosaveAttemptAnswers(attemptId, answers)
        }
    }

    fun submitAttempt(
        attemptId: String,
        answers: Map<String, StudentQuestionAnswer>,
        onSubmitted: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = examRepo.submitExamAttempt(attemptId, answers)
            _isBusy.value = false
            res.onSuccess {
                _examMessage.value = "Exam submitted successfully!"
                onSubmitted()
            }
            res.onFailure { _examMessage.value = it.localizedMessage ?: "Submission failed. Answers saved locally — retry." }
        }
    }

    fun autoEvaluateExam(exam: Exam, attempts: List<ExamAttempt>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = examRepo.autoEvaluateExamAttempts(exam, attempts.filter { it.examId == exam.id })
            _isBusy.value = false
            res.onSuccess { count ->
                _examMessage.value = "Evaluated $count submission(s) against protected answer key."
            }
            res.onFailure { _examMessage.value = it.localizedMessage ?: "Auto-grading failed." }
        }
    }

    fun saveDescriptiveMarks(exam: Exam, attempt: ExamAttempt, questionScores: Map<String, Long>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = examRepo.saveDescriptiveQuestionMarks(exam, attempt, questionScores)
            _isBusy.value = false
            res.onSuccess { _examMessage.value = "Attempt marks updated." }
            res.onFailure { _examMessage.value = it.localizedMessage ?: "Failed to update marks." }
        }
    }

    fun buildResultsCsv(exam: Exam, attempts: List<ExamAttempt>): String =
        examRepo.buildResultsCsv(exam, attempts)
}

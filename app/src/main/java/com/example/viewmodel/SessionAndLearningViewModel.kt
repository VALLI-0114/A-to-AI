package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AssignmentRepository
import com.example.data.AuthProfileRepository
import com.example.data.CertificateRepository
import com.example.data.CourseRepository
import com.example.model.Announcement
import com.example.model.AppNotification
import com.example.model.Assignment
import com.example.model.AssignmentSubmission
import com.example.model.CertificateVerification
import com.example.model.Course
import com.example.model.CourseCertificate
import com.example.model.CourseUnit
import com.example.model.Enrollment
import com.example.model.ExamAttempt
import com.example.model.Lesson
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
class SessionAndLearningViewModel(
    private val currentUserId: String,
    private val profileRepo: AuthProfileRepository,
    private val courseRepo: CourseRepository,
    private val assignmentRepo: AssignmentRepository,
    private val certificateRepo: CertificateRepository
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(defaultError: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                emit(UiState.Error(root.message ?: defaultError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        profileRepo.observeProfile(currentUserId).toUiState("Failed to load profile")

    val notificationsState: StateFlow<UiState<List<AppNotification>>> =
        profileRepo.observeNotifications(currentUserId).toUiState("Failed to load notifications")

    val publishedCoursesState: StateFlow<UiState<List<Course>>> =
        courseRepo.observePublishedCourses().toUiState("Failed to load courses")

    val facultyCoursesState: StateFlow<UiState<List<Course>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.parsedRole == UserRole.FACULTY) {
                courseRepo.observeFacultyCourses(currentUserId)
            } else {
                flowOf(emptyList())
            }
        }.toUiState("Failed to load faculty courses")

    val studentEnrollmentsState: StateFlow<UiState<List<Enrollment>>> =
        courseRepo.observeStudentEnrollments(currentUserId).toUiState("Failed to load enrollments")

    val facultyEnrollmentsState: StateFlow<UiState<List<Enrollment>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.parsedRole == UserRole.FACULTY) {
                courseRepo.observeFacultyEnrollments(currentUserId)
            } else {
                flowOf(emptyList())
            }
        }.toUiState("Failed to load student progress")

    val publishedAssignmentsState: StateFlow<UiState<List<Assignment>>> =
        assignmentRepo.observePublishedAssignments().toUiState("Failed to load assignments")

    val facultyAssignmentsState: StateFlow<UiState<List<Assignment>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.parsedRole == UserRole.FACULTY) {
                assignmentRepo.observeFacultyAssignments(currentUserId)
            } else {
                flowOf(emptyList())
            }
        }.toUiState("Failed to load faculty assignments")

    val studentSubmissionsState: StateFlow<UiState<List<AssignmentSubmission>>> =
        assignmentRepo.observeStudentSubmissions(currentUserId).toUiState("Failed to load submissions")

    val facultySubmissionsState: StateFlow<UiState<List<AssignmentSubmission>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.parsedRole == UserRole.FACULTY) {
                assignmentRepo.observeFacultySubmissions(currentUserId)
            } else {
                flowOf(emptyList())
            }
        }.toUiState("Failed to load student submissions")

    val studentCertificatesState: StateFlow<UiState<List<CourseCertificate>>> =
        certificateRepo.observeStudentCertificates(currentUserId).toUiState("Failed to load certificates")

    val facultyCertificatesState: StateFlow<UiState<List<CourseCertificate>>> =
        profileState.flatMapLatest { state ->
            val profile = (state as? UiState.Success)?.data
            if (profile?.parsedRole == UserRole.FACULTY) {
                certificateRepo.observeFacultyCertificates(currentUserId)
            } else {
                flowOf(emptyList())
            }
        }.toUiState("Failed to load issued certificates")

    private val _selectedCourseId = MutableStateFlow<String?>(null)
    val selectedCourseUnits: StateFlow<UiState<List<CourseUnit>>> =
        _selectedCourseId.flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else {
                val profile = (profileState.value as? UiState.Success)?.data
                val facultyFilter = if (profile?.parsedRole == UserRole.FACULTY) currentUserId else null
                courseRepo.observeCourseUnits(cid, facultyFilter)
            }
        }.toUiState("Failed to load units")

    val selectedCourseLessons: StateFlow<UiState<List<Lesson>>> =
        _selectedCourseId.flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else {
                val profile = (profileState.value as? UiState.Success)?.data
                val facultyFilter = if (profile?.parsedRole == UserRole.FACULTY) currentUserId else null
                courseRepo.observeCourseLessons(cid, facultyFilter)
            }
        }.toUiState("Failed to load lessons")

    val selectedCourseAnnouncements: StateFlow<UiState<List<Announcement>>> =
        _selectedCourseId.flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else {
                val profile = (profileState.value as? UiState.Success)?.data
                val facultyFilter = if (profile?.parsedRole == UserRole.FACULTY) currentUserId else null
                courseRepo.observeCourseAnnouncements(cid, facultyFilter)
            }
        }.toUiState("Failed to load announcements")

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _verificationResult = MutableStateFlow<UiState<CertificateVerification>?>(null)
    val verificationResult: StateFlow<UiState<CertificateVerification>?> = _verificationResult.asStateFlow()

    fun selectCourse(courseId: String) {
        _selectedCourseId.value = courseId
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun clearVerification() {
        _verificationResult.value = null
    }

    fun createProfile(
        fullName: String,
        email: String,
        role: UserRole,
        institution: String,
        academicLevel: String,
        department: String,
        bio: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = profileRepo.createProfile(fullName, email, role, institution, academicLevel, department, bio)
            _isBusy.value = false
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create profile." }
        }
    }

    fun verifyFaculty(code: String, institution: String, department: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = profileRepo.verifyFacultyAccount(code, institution, department)
            _isBusy.value = false
            res.onSuccess { _statusBanner.value = "Faculty account verified! Full teaching tools unlocked." }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Faculty verification failed." }
        }
    }

    fun updateProfile(
        fullName: String,
        institution: String,
        academicLevel: String,
        department: String,
        bio: String
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = profileRepo.updateProfile(fullName, institution, academicLevel, department, bio)
            _isBusy.value = false
            res.onSuccess { _statusBanner.value = "Profile updated." }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Profile update failed." }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            profileRepo.markNotificationRead(id)
        }
    }

    fun createCourse(
        faculty: UserProfile,
        title: String,
        description: String,
        subject: String,
        academicLevel: String,
        requireAllLessons: Boolean,
        requireAssignments: Boolean,
        minQuizScore: Long,
        requireFinalExam: Boolean,
        onCreated: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = courseRepo.createCourse(
                faculty, title, description, subject, academicLevel,
                requireAllLessons, requireAssignments, minQuizScore, requireFinalExam
            )
            _isBusy.value = false
            res.onSuccess { cid ->
                _statusBanner.value = "Course created successfully."
                onCreated(cid)
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create course." }
        }
    }

    fun addUnit(course: Course, title: String, description: String, orderIndex: Long, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = courseRepo.addUnit(course, title, description, orderIndex)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Unit added."
                onDone()
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add unit." }
        }
    }

    fun addLesson(
        course: Course,
        unitId: String,
        title: String,
        summary: String,
        content: String,
        simpleAnalogies: String,
        codeSnippet: String,
        resourceUrl: String,
        activityPrompt: String,
        quizQuestion: String,
        quizOptions: List<String>,
        quizCorrectIndex: Long,
        orderIndex: Long,
        durationMinutes: Long,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = courseRepo.addLesson(
                course, unitId, title, summary, content, simpleAnalogies, codeSnippet,
                resourceUrl, activityPrompt, quizQuestion, quizOptions, quizCorrectIndex,
                orderIndex, durationMinutes
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Lesson published."
                onDone()
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create lesson." }
        }
    }

    fun postAnnouncement(course: Course, facultyName: String, title: String, body: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = courseRepo.postAnnouncement(course, facultyName, title, body)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Announcement posted."
                onDone()
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to post announcement." }
        }
    }

    fun enrollInCourse(course: Course, student: UserProfile) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = courseRepo.enrollInCourse(course, student)
            _isBusy.value = false
            res.onSuccess { _statusBanner.value = "Enrolled in ${course.title}." }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Enrollment failed." }
        }
    }

    fun enrollByClassCode(code: String, student: UserProfile, onSuccess: (Course) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = courseRepo.enrollByClassCode(code, student)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Joined ${it.title}!"
                onSuccess(it)
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Could not join class." }
        }
    }

    fun recordLessonProgress(
        course: Course,
        enrollment: Enrollment,
        lessonsInCourse: List<Lesson>,
        lessonId: String,
        markLessonComplete: Boolean,
        markActivityComplete: Boolean,
        quizScorePercent: Long?,
        student: UserProfile,
        assignments: List<Assignment>,
        submissions: List<AssignmentSubmission>,
        attempts: List<ExamAttempt>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val courseAssignments = assignments.filter { it.courseId == course.id }
            val assignmentsDone = if (courseAssignments.isEmpty()) true else {
                courseAssignments.all { asg -> submissions.any { it.assignmentId == asg.id } }
            }
            val finalExamPassed = attempts.any { it.courseId == course.id && it.passed }

            val res = courseRepo.recordLessonProgress(
                course = course,
                enrollment = enrollment,
                lessonsInCourse = lessonsInCourse,
                lessonId = lessonId,
                markLessonComplete = markLessonComplete,
                markActivityComplete = markActivityComplete,
                quizScorePercent = quizScorePercent,
                student = student,
                assignmentsCompleted = assignmentsDone,
                finalExamPassed = finalExamPassed
            )
            _isBusy.value = false
            res.onSuccess { certIssued ->
                _statusBanner.value = if (certIssued) {
                    "Congratulations! You have successfully completed your course. Your certificate is ready to download."
                } else if (quizScorePercent != null) {
                    "Quiz submitted! Score: $quizScorePercent%."
                } else {
                    "Progress saved!"
                }
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save progress." }
        }
    }

    fun createAssignment(
        course: Course,
        title: String,
        description: String,
        instructions: String,
        dueDateMillis: Long,
        maxMarks: Long,
        allowedFileTypes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = assignmentRepo.createAssignment(
                course, title, description, instructions, dueDateMillis, maxMarks, allowedFileTypes
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Assignment created."
                onDone()
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create assignment." }
        }
    }

    fun submitAssignment(
        assignment: Assignment,
        student: UserProfile,
        answerText: String,
        attachmentName: String,
        attachmentUri: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = assignmentRepo.submitAssignment(assignment, student, answerText, attachmentName, attachmentUri)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Assignment submitted."
                onDone()
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Submission failed." }
        }
    }

    fun gradeSubmission(submission: AssignmentSubmission, marks: Long, feedback: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = assignmentRepo.gradeSubmission(submission.id, marks, submission.maxMarks, feedback)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Submission graded."
                onDone()
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Grading failed." }
        }
    }

    fun verifyCertificateToken(token: String) {
        viewModelScope.launch {
            _verificationResult.value = UiState.Loading
            val res = certificateRepo.verifyByToken(token)
            _verificationResult.value = res.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "Verification failed.") }
            )
        }
    }

    fun revokeCertificate(certificate: CourseCertificate, reason: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = certificateRepo.revokeCertificate(certificate, reason)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "Certificate ${certificate.certificateNumber} revoked."
                onDone()
            }
            res.onFailure { _statusBanner.value = it.localizedMessage ?: "Revocation failed." }
        }
    }
}

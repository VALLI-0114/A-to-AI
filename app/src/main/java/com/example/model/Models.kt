package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val label: String, val description: String) {
    SCHOOL_STUDENT("School Student", "Simple analogies, visual lessons, practice quizzes & certificates"),
    UNIVERSITY_STUDENT("University Student", "Technical notes, formulas, DSA & code tutor, ExamFlow & certificates"),
    FACULTY("Faculty Member", "Manage courses, assignments, ExamFlow QR exams & certificates");

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name == raw } ?: SCHOOL_STUDENT
    }
}

enum class AcademicLevel(val label: String) {
    SCHOOL("School"),
    UNIVERSITY("University"),
    ALL("All Levels");

    companion object {
        fun fromRaw(raw: String?): AcademicLevel =
            entries.firstOrNull { it.name == raw } ?: ALL
    }
}

enum class ExamStatus(val label: String) {
    DRAFT("Draft"),
    SCHEDULED("Scheduled"),
    LIVE("Live"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): ExamStatus =
            entries.firstOrNull { it.name == raw } ?: DRAFT
    }
}

enum class QuestionType(val label: String) {
    MCQ("Multiple Choice"),
    MSQ("Multiple Select"),
    TRUE_FALSE("True / False"),
    SHORT_ANSWER("Short Answer"),
    DESCRIPTIVE("Descriptive");

    companion object {
        fun fromRaw(raw: String?): QuestionType =
            entries.firstOrNull { it.name == raw } ?: MCQ
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val role: String = UserRole.SCHOOL_STUDENT.name,
    val institution: String = "",
    val academicLevel: String = "",
    val department: String = "",
    val facultyVerified: Boolean = false,
    val bio: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
}

@Keep
@IgnoreExtraProperties
data class UserDocument(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val fileName: String = "",
    val mimeType: String = "",
    val textPreview: String = "",
    val chunkCount: Long = 0L,
    val chunks: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiConversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val roleContext: String = "",
    val documentId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "GENERAL",
    val read: Boolean = false,
    val referenceId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Course(
    @DocumentId val id: String = "",
    val facultyId: String = "",
    val facultyName: String = "",
    val title: String = "",
    val description: String = "",
    val subject: String = "",
    val academicLevel: String = AcademicLevel.ALL.name,
    val classCode: String = "",
    val published: Boolean = true,
    val requireAllLessons: Boolean = true,
    val requireAssignments: Boolean = false,
    val minQuizScore: Long = 60L,
    val requireFinalExam: Boolean = false,
    val unitCount: Long = 0L,
    val lessonCount: Long = 0L,
    val enrolledCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseUnit(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val facultyId: String = "",
    val published: Boolean = true,
    val title: String = "",
    val description: String = "",
    val orderIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Lesson(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val unitId: String = "",
    val facultyId: String = "",
    val published: Boolean = true,
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    val simpleAnalogies: String = "",
    val codeSnippet: String = "",
    val resourceUrl: String = "",
    val activityPrompt: String = "",
    val quizQuestion: String = "",
    val quizOptions: List<String> = emptyList(),
    val quizCorrectIndex: Long = 0L,
    val orderIndex: Long = 0L,
    val durationMinutes: Long = 10L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Announcement(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val facultyId: String = "",
    val facultyName: String = "",
    val published: Boolean = true,
    val title: String = "",
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Enrollment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val courseSubject: String = "",
    val academicLevel: String = "",
    val facultyId: String = "",
    val facultyName: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val completedLessonIds: List<String> = emptyList(),
    val completedActivityIds: List<String> = emptyList(),
    val quizScores: Map<String, Long> = emptyMap(),
    val averageQuizScore: Long = 0L,
    val progressPercent: Long = 0L,
    val courseCompleted: Boolean = false,
    @ServerTimestamp val completedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Assignment(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val facultyId: String = "",
    val published: Boolean = true,
    val title: String = "",
    val description: String = "",
    val instructions: String = "",
    val dueDateMillis: Long = 0L,
    val maxMarks: Long = 100L,
    val allowedFileTypes: String = "PDF, TXT, DOCX",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AssignmentSubmission(
    @DocumentId val id: String = "",
    val assignmentId: String = "",
    val assignmentTitle: String = "",
    val courseId: String = "",
    val facultyId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val answerText: String = "",
    val attachmentName: String = "",
    val attachmentUri: String = "",
    val status: String = "SUBMITTED",
    val marks: Long = 0L,
    val maxMarks: Long = 100L,
    val feedback: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class ExamQuestion(
    val questionId: String = "",
    val prompt: String = "",
    val type: QuestionType = QuestionType.MCQ,
    val options: List<String> = emptyList(),
    val marks: Long = 5L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "questionId" to questionId,
        "prompt" to prompt,
        "type" to type.name,
        "options" to options,
        "marks" to marks
    )

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun fromMap(map: Map<String, Any?>): ExamQuestion {
            val opts = (map["options"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            return ExamQuestion(
                questionId = map["questionId"]?.toString() ?: "",
                prompt = map["prompt"]?.toString() ?: "",
                type = QuestionType.fromRaw(map["type"]?.toString()),
                options = opts,
                marks = (map["marks"] as? Number)?.toLong() ?: 5L
            )
        }
    }
}

data class ExamQuestionAnswerKey(
    val correctIndices: List<Long> = emptyList(),
    val expectedText: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "correctIndices" to correctIndices,
        "expectedText" to expectedText
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): ExamQuestionAnswerKey {
            val indices = (map["correctIndices"] as? List<*>)?.mapNotNull { (it as? Number)?.toLong() } ?: emptyList()
            return ExamQuestionAnswerKey(
                correctIndices = indices,
                expectedText = map["expectedText"]?.toString() ?: ""
            )
        }
    }
}

data class StudentQuestionAnswer(
    val selectedIndices: List<Long> = emptyList(),
    val textAnswer: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "selectedIndices" to selectedIndices,
        "textAnswer" to textAnswer
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): StudentQuestionAnswer {
            val indices = (map["selectedIndices"] as? List<*>)?.mapNotNull { (it as? Number)?.toLong() } ?: emptyList()
            return StudentQuestionAnswer(
                selectedIndices = indices,
                textAnswer = map["textAnswer"]?.toString() ?: ""
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Exam(
    @DocumentId val id: String = "",
    val courseId: String = "",
    val courseTitle: String = "",
    val facultyId: String = "",
    val facultyName: String = "",
    val title: String = "",
    val description: String = "",
    val instructions: String = "",
    val accessToken: String = "",
    val status: String = ExamStatus.DRAFT.name,
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val durationMinutes: Long = 30L,
    val totalMarks: Long = 10L,
    val passingMarks: Long = 5L,
    val maxAttempts: Long = 1L,
    val negativeMarking: Boolean = false,
    val negativeMarksPerWrong: Double = 0.0,
    val randomizeQuestions: Boolean = false,
    val randomizeOptions: Boolean = false,
    val resultsPublished: Boolean = true,
    val questions: List<Map<String, Any?>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedQuestions: List<ExamQuestion> get() = questions.map { ExamQuestion.fromMap(it) }
    val parsedStatus: ExamStatus get() = ExamStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class ExamAnswerKey(
    @DocumentId val id: String = "",
    val examId: String = "",
    val facultyId: String = "",
    val answers: Map<String, Map<String, Any?>> = emptyMap(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ExamAttempt(
    @DocumentId val id: String = "",
    val examId: String = "",
    val examTitle: String = "",
    val courseId: String = "",
    val facultyId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val attemptNumber: Long = 1L,
    val status: String = "IN_PROGRESS",
    val startedAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val submittedAtMillis: Long = 0L,
    val answers: Map<String, Map<String, Any?>> = emptyMap(),
    val questionScores: Map<String, Long> = emptyMap(),
    val score: Long = 0L,
    val totalMarks: Long = 10L,
    val passed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseCertificate(
    @DocumentId val id: String = "",
    val certificateNumber: String = "",
    val verificationToken: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseName: String = "",
    val courseSubject: String = "",
    val facultyId: String = "",
    val facultyName: String = "",
    val completionDateMillis: Long = 0L,
    val status: String = "VALID",
    val revocationReason: String = "",
    val revokedBy: String = "",
    val revokedAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CertificateVerification(
    @DocumentId val id: String = "",
    val certificateNumber: String = "",
    val verificationToken: String = "",
    val studentName: String = "",
    val courseId: String = "",
    val courseName: String = "",
    val facultyId: String = "",
    val issuingPlatform: String = "A to AI",
    val completionDateMillis: Long = 0L,
    val status: String = "VALID",
    val revocationReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

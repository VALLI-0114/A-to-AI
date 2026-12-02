package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.Course
import com.example.model.Exam
import com.example.model.ExamAnswerKey
import com.example.model.ExamAttempt
import com.example.model.ExamQuestion
import com.example.model.ExamQuestionAnswerKey
import com.example.model.ExamStatus
import com.example.model.QuestionType
import com.example.model.StudentQuestionAnswer
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID
import kotlin.math.roundToLong

data class ExamDraftQuestion(
    val question: ExamQuestion,
    val answerKey: ExamQuestionAnswerKey
)

class ExamFlowRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeVisibleExams(): Flow<List<Exam>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("exams")
                .whereIn("status", listOf("SCHEDULED", "LIVE", "COMPLETED"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(Exam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startTimeMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, "exams")
                    }
                    throw error
                }
        )
    }

    fun observeFacultyExams(facultyId: String): Flow<List<Exam>> = flow {
        emitAll(
            db.collection("exams")
                .whereEqualTo("facultyId", facultyId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Exam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == facultyId) {
                        handleFirestoreError(toLog, OperationType.LIST, "exams")
                    }
                    throw error
                }
        )
    }

    fun observeStudentAttempts(studentId: String): Flow<List<ExamAttempt>> = flow {
        emitAll(
            db.collection("exam_attempts")
                .whereEqualTo("studentId", studentId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startedAtMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == studentId) {
                        handleFirestoreError(toLog, OperationType.LIST, "exam_attempts")
                    }
                    throw error
                }
        )
    }

    fun observeFacultyAttempts(facultyId: String): Flow<List<ExamAttempt>> = flow {
        emitAll(
            db.collection("exam_attempts")
                .whereEqualTo("facultyId", facultyId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ExamAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.startedAtMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == facultyId) {
                        handleFirestoreError(toLog, OperationType.LIST, "exam_attempts")
                    }
                    throw error
                }
        )
    }

    suspend fun createExamWithKey(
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
        draftQuestions: List<ExamDraftQuestion>
    ): Result<String> {
        val uid = requireUserId()
        val examId = "exm_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "exams/$examId"
        return try {
            require(title.trim().length in 3..140) { "Exam title must be 3-140 characters." }
            require(draftQuestions.isNotEmpty()) { "Add at least one question to create an exam." }

            val accessToken = "EXAM_${UUID.randomUUID().toString().replace("-", "").take(10).uppercase()}"
            val totalMarks = draftQuestions.sumOf { it.question.marks }.coerceAtLeast(1L)
            val safePassing = passingMarks.coerceIn(0L, totalMarks)

            val questionMaps = draftQuestions.map { it.question.toMap() }
            val answerKeyMap = draftQuestions.associate { it.question.questionId to it.answerKey.toMap() }

            val batch = db.batch()
            batch.set(
                db.document(path),
                mapOf(
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "facultyId" to uid,
                    "facultyName" to faculty.fullName.ifBlank { "Faculty" }.take(100),
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(1500),
                    "instructions" to instructions.trim().take(2000),
                    "accessToken" to accessToken,
                    "status" to status.name,
                    "startTimeMillis" to startTimeMillis,
                    "endTimeMillis" to endTimeMillis.coerceAtLeast(startTimeMillis),
                    "durationMinutes" to durationMinutes.coerceIn(1L, 360L),
                    "totalMarks" to totalMarks,
                    "passingMarks" to safePassing,
                    "maxAttempts" to maxAttempts.coerceIn(1L, 10L),
                    "negativeMarking" to negativeMarking,
                    "negativeMarksPerWrong" to negativeMarksPerWrong.coerceIn(0.0, 100.0),
                    "randomizeQuestions" to randomizeQuestions,
                    "randomizeOptions" to randomizeOptions,
                    "resultsPublished" to resultsPublished,
                    "questions" to questionMaps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // Store answer keys separately — strictly unreadable by students
            batch.set(
                db.collection("exam_answer_keys").document(examId),
                mapOf(
                    "examId" to examId,
                    "facultyId" to uid,
                    "answers" to answerKeyMap,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(examId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateExamStatus(examId: String, newStatus: ExamStatus): Result<Unit> {
        requireUserId()
        val path = "exams/$examId"
        return try {
            db.document(path).update(
                mapOf(
                    "status" to newStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun findExamByQr(examId: String?, token: String): Result<Exam> {
        requireUserId()
        return try {
            val exam = if (!examId.isNullOrBlank()) {
                db.collection("exams").document(examId).get().await()
                    .toObject(Exam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                db.collection("exams")
                    .whereIn("status", listOf("SCHEDULED", "LIVE", "COMPLETED"))
                    .whereEqualTo("accessToken", token)
                    .get().await()
                    .toObjects(Exam::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull()
            }
            if (exam == null) {
                Result.failure(IllegalArgumentException("Exam not found or not published yet."))
            } else if (token.isNotBlank() && exam.accessToken != token) {
                Result.failure(SecurityException("Invalid ExamFlow QR security token."))
            } else {
                Result.success(exam)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "exams/${examId ?: token}")
            Result.failure(e)
        }
    }

    suspend fun startOrResumeAttempt(
        exam: Exam,
        student: UserProfile,
        existingAttempts: List<ExamAttempt>
    ): Result<ExamAttempt> {
        val uid = requireUserId()
        return try {
            val inProgress = existingAttempts.firstOrNull { it.examId == exam.id && it.status == "IN_PROGRESS" }
            if (inProgress != null) {
                return Result.success(inProgress)
            }

            val completedCount = existingAttempts.count { it.examId == exam.id }
            require(completedCount < exam.maxAttempts) {
                "Maximum attempts (${exam.maxAttempts}) reached for this exam."
            }
            require(exam.status == ExamStatus.LIVE.name) {
                "Exam is currently ${exam.parsedStatus.label}. You can only start when Live."
            }
            val nowMillis = System.currentTimeMillis()
            require(nowMillis <= exam.endTimeMillis || exam.endTimeMillis == 0L) {
                "Exam submission window has closed."
            }

            val attemptNumber = (completedCount + 1).toLong()
            val attemptId = "att_${exam.id.take(10)}_${uid.take(8)}_$attemptNumber"
            val expiresAt = nowMillis + (exam.durationMinutes * 60_000L)
            val path = "exam_attempts/$attemptId"

            val payload = mapOf(
                "examId" to exam.id,
                "examTitle" to exam.title.take(140),
                "courseId" to exam.courseId,
                "facultyId" to exam.facultyId,
                "studentId" to uid,
                "studentName" to student.fullName.ifBlank { "Student" }.take(100),
                "attemptNumber" to attemptNumber,
                "status" to "IN_PROGRESS",
                "startedAtMillis" to nowMillis,
                "expiresAtMillis" to expiresAt,
                "submittedAtMillis" to 0L,
                "answers" to emptyMap<String, Any>(),
                "questionScores" to emptyMap<String, Any>(),
                "score" to 0L,
                "totalMarks" to exam.totalMarks,
                "passed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            val created = db.document(path).get().await()
                .toObject(ExamAttempt::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalStateException("Failed to initialize exam attempt.")
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "exam_attempts")
            Result.failure(e)
        }
    }

    suspend fun autosaveAttemptAnswers(
        attemptId: String,
        answers: Map<String, StudentQuestionAnswer>
    ): Result<Unit> {
        requireUserId()
        val path = "exam_attempts/$attemptId"
        return try {
            val serialized = answers.mapValues { (_, v) -> v.toMap() }
            db.document(path).update(
                mapOf(
                    "answers" to serialized,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitExamAttempt(
        attemptId: String,
        answers: Map<String, StudentQuestionAnswer>
    ): Result<Unit> {
        requireUserId()
        val path = "exam_attempts/$attemptId"
        return try {
            val serialized = answers.mapValues { (_, v) -> v.toMap() }
            db.document(path).update(
                mapOf(
                    "answers" to serialized,
                    "status" to "SUBMITTED",
                    "submittedAtMillis" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Faculty-only: evaluates objective questions against /exam_answer_keys/{examId} and supports manual override for descriptive questions.
     */
    suspend fun autoEvaluateExamAttempts(exam: Exam, attempts: List<ExamAttempt>): Result<Int> {
        val uid = requireUserId()
        if (exam.facultyId != uid) return Result.failure(SecurityException("Only course faculty can grade exams."))
        return try {
            val keyDoc = db.collection("exam_answer_keys").document(exam.id).get().await()
                .toObject(ExamAnswerKey::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Answer key not found for exam."))

            val questions = exam.parsedQuestions
            var gradedCount = 0

            for (attempt in attempts) {
                if (attempt.status == "IN_PROGRESS") continue
                val scores = attempt.questionScores.toMutableMap()
                var totalScore = 0.0

                for (q in questions) {
                    val studentAns = attempt.answers[q.questionId]?.let { StudentQuestionAnswer.fromMap(it) }
                    val key = keyDoc.answers[q.questionId]?.let { ExamQuestionAnswerKey.fromMap(it) }

                    when (q.type) {
                        QuestionType.MCQ, QuestionType.TRUE_FALSE, QuestionType.MSQ -> {
                            val selected = studentAns?.selectedIndices?.toSet() ?: emptySet()
                            val expected = key?.correctIndices?.toSet() ?: emptySet()
                            val earned = when {
                                selected.isEmpty() -> 0.0
                                selected == expected -> q.marks.toDouble()
                                exam.negativeMarking -> -exam.negativeMarksPerWrong
                                else -> 0.0
                            }
                            scores[q.questionId] = earned.roundToLong().coerceAtLeast(0L)
                            totalScore += earned
                        }
                        QuestionType.SHORT_ANSWER -> {
                            val ansText = studentAns?.textAnswer?.trim()?.lowercase().orEmpty()
                            val expectedText = key?.expectedText?.trim()?.lowercase().orEmpty()
                            val earned = if (expectedText.isNotBlank() && ansText == expectedText) {
                                q.marks.toDouble()
                            } else {
                                (scores[q.questionId] ?: 0L).toDouble()
                            }
                            scores[q.questionId] = earned.roundToLong().coerceAtLeast(0L)
                            totalScore += earned
                        }
                        QuestionType.DESCRIPTIVE -> {
                            totalScore += (scores[q.questionId] ?: 0L).toDouble()
                        }
                    }
                }

                val finalScore = totalScore.roundToLong().coerceIn(0L, exam.totalMarks)
                val passed = finalScore >= exam.passingMarks
                val hasDescriptive = questions.any { it.type == QuestionType.DESCRIPTIVE }
                val nextStatus = if (!hasDescriptive || attempt.status == "EVALUATED") "EVALUATED" else "EVALUATED"

                db.collection("exam_attempts").document(attempt.id).update(
                    mapOf(
                        "questionScores" to scores,
                        "score" to finalScore,
                        "passed" to passed,
                        "status" to nextStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                gradedCount++
            }
            Result.success(gradedCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "exam_attempts")
            Result.failure(e)
        }
    }

    suspend fun saveDescriptiveQuestionMarks(
        exam: Exam,
        attempt: ExamAttempt,
        updatedQuestionScores: Map<String, Long>
    ): Result<Unit> {
        requireUserId()
        val path = "exam_attempts/${attempt.id}"
        return try {
            val finalScore = updatedQuestionScores.values.sum().coerceIn(0L, exam.totalMarks)
            val passed = finalScore >= exam.passingMarks
            db.document(path).update(
                mapOf(
                    "questionScores" to updatedQuestionScores,
                    "score" to finalScore,
                    "passed" to passed,
                    "status" to "EVALUATED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun buildResultsCsv(exam: Exam, attempts: List<ExamAttempt>): String {
        val sb = StringBuilder()
        sb.appendLine("Student Name,Attempt #,Status,Score,Total Marks,Passed")
        for (a in attempts.filter { it.examId == exam.id }) {
            val safeName = "\"${a.studentName.replace("\"", "\"\"")}\""
            sb.appendLine("$safeName,${a.attemptNumber},${a.status},${a.score},${a.totalMarks},${a.passed}")
        }
        return sb.toString()
    }
}

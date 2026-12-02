package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.Assignment
import com.example.model.AssignmentSubmission
import com.example.model.Course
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

class AssignmentRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observePublishedAssignments(): Flow<List<Assignment>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("assignments")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Assignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.dueDateMillis }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, "assignments")
                    }
                    throw error
                }
        )
    }

    fun observeFacultyAssignments(facultyId: String): Flow<List<Assignment>> = flow {
        emitAll(
            db.collection("assignments")
                .whereEqualTo("facultyId", facultyId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Assignment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == facultyId) {
                        handleFirestoreError(toLog, OperationType.LIST, "assignments")
                    }
                    throw error
                }
        )
    }

    fun observeStudentSubmissions(studentId: String): Flow<List<AssignmentSubmission>> = flow {
        emitAll(
            db.collection("assignment_submissions")
                .whereEqualTo("studentId", studentId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AssignmentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == studentId) {
                        handleFirestoreError(toLog, OperationType.LIST, "assignment_submissions")
                    }
                    throw error
                }
        )
    }

    fun observeFacultySubmissions(facultyId: String): Flow<List<AssignmentSubmission>> = flow {
        emitAll(
            db.collection("assignment_submissions")
                .whereEqualTo("facultyId", facultyId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AssignmentSubmission::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == facultyId) {
                        handleFirestoreError(toLog, OperationType.LIST, "assignment_submissions")
                    }
                    throw error
                }
        )
    }

    suspend fun createAssignment(
        course: Course,
        title: String,
        description: String,
        instructions: String,
        dueDateMillis: Long,
        maxMarks: Long,
        allowedFileTypes: String
    ): Result<String> {
        val uid = requireUserId()
        val id = "asg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "assignments/$id"
        return try {
            require(title.trim().length in 3..140) { "Assignment title must be 3-140 characters." }
            db.document(path).set(
                mapOf(
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "facultyId" to uid,
                    "published" to true,
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(1500),
                    "instructions" to instructions.trim().take(2000),
                    "dueDateMillis" to dueDateMillis,
                    "maxMarks" to maxMarks.coerceIn(1L, 1000L),
                    "allowedFileTypes" to allowedFileTypes.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAssignment(
        assignment: Assignment,
        student: UserProfile,
        answerText: String,
        attachmentName: String,
        attachmentUri: String
    ): Result<Unit> {
        val uid = requireUserId()
        val submissionId = "${assignment.id}_$uid"
        val path = "assignment_submissions/$submissionId"
        return try {
            require(answerText.isNotBlank() || attachmentName.isNotBlank()) {
                "Provide a written answer or attach a file before submitting."
            }
            val existing = db.document(path).get().await()
            if (existing.exists()) {
                db.document(path).update(
                    mapOf(
                        "answerText" to answerText.trim().take(8000),
                        "attachmentName" to attachmentName.trim().take(200),
                        "attachmentUri" to attachmentUri.trim().take(600),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                db.document(path).set(
                    mapOf(
                        "assignmentId" to assignment.id,
                        "assignmentTitle" to assignment.title.take(140),
                        "courseId" to assignment.courseId,
                        "facultyId" to assignment.facultyId,
                        "studentId" to uid,
                        "studentName" to student.fullName.ifBlank { "Student" }.take(100),
                        "answerText" to answerText.trim().take(8000),
                        "attachmentName" to attachmentName.trim().take(200),
                        "attachmentUri" to attachmentUri.trim().take(600),
                        "status" to "SUBMITTED",
                        "marks" to 0L,
                        "maxMarks" to assignment.maxMarks,
                        "feedback" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun gradeSubmission(
        submissionId: String,
        marks: Long,
        maxMarks: Long,
        feedback: String
    ): Result<Unit> {
        requireUserId()
        val path = "assignment_submissions/$submissionId"
        return try {
            db.document(path).update(
                mapOf(
                    "status" to "GRADED",
                    "marks" to marks.coerceIn(0L, maxMarks),
                    "feedback" to feedback.trim().take(2000),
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
}

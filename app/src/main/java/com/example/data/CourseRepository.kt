package com.example.data

import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.Announcement
import com.example.model.Course
import com.example.model.CourseUnit
import com.example.model.Enrollment
import com.example.model.Lesson
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class CourseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observePublishedCourses(): Flow<List<Course>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("courses")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, "courses")
                    }
                    throw error
                }
        )
    }

    fun observeFacultyCourses(facultyId: String): Flow<List<Course>> = flow {
        emitAll(
            db.collection("courses")
                .whereEqualTo("facultyId", facultyId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == facultyId) {
                        handleFirestoreError(toLog, OperationType.LIST, "courses")
                    }
                    throw error
                }
        )
    }

    fun observeCourse(courseId: String): Flow<Course?> = flow {
        val uid = requireUserId()
        val path = "courses/$courseId"
        emitAll(
            db.collection("courses").document(courseId)
                .snapshots()
                .map { snap -> snap.toObject(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCourseUnits(courseId: String, facultyOwnerId: String? = null): Flow<List<CourseUnit>> = flow {
        val uid = requireUserId()
        val path = "courses/$courseId/units"
        val query = if (!facultyOwnerId.isNullOrBlank()) {
            db.collection("courses").document(courseId).collection("units")
                .whereEqualTo("facultyId", facultyOwnerId)
        } else {
            db.collection("courses").document(courseId).collection("units")
                .whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(CourseUnit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCourseLessons(courseId: String, facultyOwnerId: String? = null): Flow<List<Lesson>> = flow {
        val uid = requireUserId()
        val path = "courses/$courseId/lessons"
        val query = if (!facultyOwnerId.isNullOrBlank()) {
            db.collection("courses").document(courseId).collection("lessons")
                .whereEqualTo("facultyId", facultyOwnerId)
        } else {
            db.collection("courses").document(courseId).collection("lessons")
                .whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Lesson::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.orderIndex }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeCourseAnnouncements(courseId: String, facultyOwnerId: String? = null): Flow<List<Announcement>> = flow {
        val uid = requireUserId()
        val path = "courses/$courseId/announcements"
        val query = if (!facultyOwnerId.isNullOrBlank()) {
            db.collection("courses").document(courseId).collection("announcements")
                .whereEqualTo("facultyId", facultyOwnerId)
        } else {
            db.collection("courses").document(courseId).collection("announcements")
                .whereEqualTo("published", true)
        }
        emitAll(
            query.snapshots()
                .map { snap ->
                    snap.toObjects(Announcement::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeStudentEnrollments(studentId: String): Flow<List<Enrollment>> = flow {
        emitAll(
            db.collection("enrollments")
                .whereEqualTo("studentId", studentId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Enrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == studentId) {
                        handleFirestoreError(toLog, OperationType.LIST, "enrollments")
                    }
                    throw error
                }
        )
    }

    fun observeFacultyEnrollments(facultyId: String): Flow<List<Enrollment>> = flow {
        emitAll(
            db.collection("enrollments")
                .whereEqualTo("facultyId", facultyId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Enrollment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    val toLog = fsErr ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == facultyId) {
                        handleFirestoreError(toLog, OperationType.LIST, "enrollments")
                    }
                    throw error
                }
        )
    }

    suspend fun createCourse(
        faculty: UserProfile,
        title: String,
        description: String,
        subject: String,
        academicLevel: String,
        requireAllLessons: Boolean,
        requireAssignments: Boolean,
        minQuizScore: Long,
        requireFinalExam: Boolean,
        published: Boolean = true
    ): Result<String> {
        val uid = requireUserId()
        val courseId = "crs_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "courses/$courseId"
        return try {
            require(title.trim().length in 3..140) { "Course title must be 3-140 characters." }
            require(description.trim().length >= 5) { "Description must be at least 5 characters." }
            require(subject.trim().length >= 2) { "Subject is required." }
            val classCode = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
            val payload = mapOf(
                "facultyId" to uid,
                "facultyName" to faculty.fullName.ifBlank { "Faculty Instructor" }.take(100),
                "title" to title.trim().take(140),
                "description" to description.trim().take(1500),
                "subject" to subject.trim().take(80),
                "academicLevel" to academicLevel,
                "classCode" to classCode,
                "published" to published,
                "requireAllLessons" to requireAllLessons,
                "requireAssignments" to requireAssignments,
                "minQuizScore" to minQuizScore.coerceIn(0L, 100L),
                "requireFinalExam" to requireFinalExam,
                "unitCount" to 0L,
                "lessonCount" to 0L,
                "enrolledCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            Result.success(courseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addUnit(
        course: Course,
        title: String,
        description: String,
        orderIndex: Long
    ): Result<String> {
        val uid = requireUserId()
        val unitId = "unit_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "courses/${course.id}/units/$unitId"
        return try {
            require(title.trim().length >= 2) { "Unit title must be at least 2 characters." }
            val batch = db.batch()
            batch.set(
                db.document(path),
                mapOf(
                    "courseId" to course.id,
                    "facultyId" to uid,
                    "published" to course.published,
                    "title" to title.trim().take(140),
                    "description" to description.trim().take(800),
                    "orderIndex" to orderIndex,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("courses").document(course.id),
                mapOf(
                    "unitCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(unitId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addLesson(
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
        durationMinutes: Long
    ): Result<String> {
        val uid = requireUserId()
        val lessonId = "les_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "courses/${course.id}/lessons/$lessonId"
        return try {
            require(title.trim().length >= 2) { "Lesson title is required." }
            require(content.trim().length >= 5) { "Lesson content must be at least 5 characters." }
            val safeOptions = quizOptions.map { it.trim() }.filter { it.isNotBlank() }.take(6)
            val safeCorrectIdx = if (safeOptions.isEmpty()) 0L else quizCorrectIndex.coerceIn(0L, (safeOptions.size - 1).toLong())

            val batch = db.batch()
            batch.set(
                db.document(path),
                mapOf(
                    "courseId" to course.id,
                    "unitId" to unitId,
                    "facultyId" to uid,
                    "published" to course.published,
                    "title" to title.trim().take(140),
                    "summary" to summary.trim().take(500),
                    "content" to content.trim().take(12000),
                    "simpleAnalogies" to simpleAnalogies.trim().take(4000),
                    "codeSnippet" to codeSnippet.trim().take(4000),
                    "resourceUrl" to resourceUrl.trim().take(500),
                    "activityPrompt" to activityPrompt.trim().take(1500),
                    "quizQuestion" to quizQuestion.trim().take(600),
                    "quizOptions" to safeOptions,
                    "quizCorrectIndex" to safeCorrectIdx,
                    "orderIndex" to orderIndex,
                    "durationMinutes" to durationMinutes.coerceIn(1L, 600L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("courses").document(course.id),
                mapOf(
                    "lessonCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(lessonId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun postAnnouncement(
        course: Course,
        facultyName: String,
        title: String,
        body: String
    ): Result<Unit> {
        val uid = requireUserId()
        val id = "ann_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "courses/${course.id}/announcements/$id"
        return try {
            require(title.trim().length >= 2) { "Announcement title required." }
            require(body.trim().length >= 2) { "Announcement message required." }
            db.document(path).set(
                mapOf(
                    "courseId" to course.id,
                    "facultyId" to uid,
                    "facultyName" to facultyName.take(100),
                    "published" to course.published,
                    "title" to title.trim().take(140),
                    "body" to body.trim().take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun enrollInCourse(course: Course, student: UserProfile): Result<Unit> {
        val uid = requireUserId()
        val enrollmentId = "${course.id}_$uid"
        val path = "enrollments/$enrollmentId"
        return try {
            val existing = db.document(path).get().await()
            if (existing.exists()) return Result.success(Unit)

            val batch = db.batch()
            batch.set(
                db.document(path),
                mapOf(
                    "courseId" to course.id,
                    "courseTitle" to course.title.take(140),
                    "courseSubject" to course.subject.take(80),
                    "academicLevel" to course.academicLevel,
                    "facultyId" to course.facultyId,
                    "facultyName" to course.facultyName.take(100),
                    "studentId" to uid,
                    "studentName" to student.fullName.ifBlank { "Student" }.take(100),
                    "completedLessonIds" to emptyList<String>(),
                    "completedActivityIds" to emptyList<String>(),
                    "quizScores" to emptyMap<String, Long>(),
                    "averageQuizScore" to 0L,
                    "progressPercent" to 0L,
                    "courseCompleted" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("courses").document(course.id),
                mapOf(
                    "enrolledCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            batch.set(
                db.collection("users").document(uid).collection("notifications").document(notifId),
                mapOf(
                    "userId" to uid,
                    "title" to "Enrolled in ${course.title}",
                    "body" to "You joined ${course.title} (${course.classCode}). Start Unit 1 whenever you're ready.",
                    "category" to "ENROLLMENT",
                    "read" to false,
                    "referenceId" to course.id,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun enrollByClassCode(classCode: String, student: UserProfile): Result<Course> {
        val uid = requireUserId()
        return try {
            val normalized = classCode.trim().uppercase()
            require(normalized.length >= 4) { "Enter a valid class code." }
            val querySnap = db.collection("courses")
                .whereEqualTo("published", true)
                .whereEqualTo("classCode", normalized)
                .get()
                .await()
            val course = querySnap.toObjects(Course::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull() ?: return Result.failure(IllegalArgumentException("No published course found for code $normalized."))
            enrollInCourse(course, student).getOrThrow()
            Result.success(course)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "courses")
            Result.failure(e)
        }
    }

    /**
     * Records lesson / activity / quiz completion and automatically checks all course completion requirements.
     * If all requirements are satisfied, atomically marks the course completed and issues a verified certificate!
     */
    suspend fun recordLessonProgress(
        course: Course,
        enrollment: Enrollment,
        lessonsInCourse: List<Lesson>,
        lessonId: String,
        markLessonComplete: Boolean,
        markActivityComplete: Boolean,
        quizScorePercent: Long?,
        student: UserProfile,
        assignmentsCompleted: Boolean,
        finalExamPassed: Boolean
    ): Result<Boolean> {
        val uid = requireUserId()
        val enrollmentId = "${course.id}_$uid"
        val path = "enrollments/$enrollmentId"
        return try {
            val newLessons = enrollment.completedLessonIds.toMutableSet().apply {
                if (markLessonComplete) add(lessonId)
            }.toList()
            val newActivities = enrollment.completedActivityIds.toMutableSet().apply {
                if (markActivityComplete) add(lessonId)
            }.toList()
            val newQuizScores = enrollment.quizScores.toMutableMap().apply {
                if (quizScorePercent != null) put(lessonId, quizScorePercent.coerceIn(0L, 100L))
            }

            val avgQuiz = if (newQuizScores.isEmpty()) 0L else (newQuizScores.values.sum() / newQuizScores.size)
            val totalLessonCount = lessonsInCourse.size.coerceAtLeast(1)
            val progressPct = ((newLessons.size.toDouble() / totalLessonCount.toDouble()) * 100.0)
                .toLong().coerceIn(0L, 100L)

            // Verify all configured completion requirements
            val lessonsSatisfied = if (course.requireAllLessons) {
                lessonsInCourse.isNotEmpty() && lessonsInCourse.all { newLessons.contains(it.id) }
            } else {
                newLessons.isNotEmpty()
            }
            val quizSatisfied = if (course.minQuizScore > 0L) avgQuiz >= course.minQuizScore else true
            val assignmentsSatisfied = if (course.requireAssignments) assignmentsCompleted else true
            val examSatisfied = if (course.requireFinalExam) finalExamPassed else true

            val nowCompleted = lessonsSatisfied && quizSatisfied && assignmentsSatisfied && examSatisfied
            val justCompleted = nowCompleted && !enrollment.courseCompleted

            val batch = db.batch()
            val updatePayload = mutableMapOf<String, Any>(
                "completedLessonIds" to newLessons,
                "completedActivityIds" to newActivities,
                "quizScores" to newQuizScores,
                "averageQuizScore" to avgQuiz,
                "progressPercent" to progressPct,
                "courseCompleted" to (enrollment.courseCompleted || nowCompleted),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (justCompleted) {
                updatePayload["completedAt"] = FieldValue.serverTimestamp()
            }
            batch.update(db.document(path), updatePayload)

            var certificateNewlyIssued = false
            if (justCompleted) {
                val certRef = db.collection("certificates").document(enrollmentId)
                val existingCert = certRef.get().await()
                if (!existingCert.exists()) {
                    val certNumber = "A2AI-${java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)}-${UUID.randomUUID().toString().replace("-", "").take(6).uppercase()}"
                    val token = "VER_${UUID.randomUUID().toString().replace("-", "").take(20).uppercase()}"
                    val nowMillis = System.currentTimeMillis()
                    batch.set(
                        certRef,
                        mapOf(
                            "certificateNumber" to certNumber,
                            "verificationToken" to token,
                            "studentId" to uid,
                            "studentName" to student.fullName.ifBlank { enrollment.studentName }.take(100),
                            "courseId" to course.id,
                            "courseName" to course.title.take(140),
                            "courseSubject" to course.subject.take(80),
                            "facultyId" to course.facultyId,
                            "facultyName" to course.facultyName.take(100),
                            "completionDateMillis" to nowMillis,
                            "status" to "VALID",
                            "revocationReason" to "",
                            "revokedBy" to "",
                            "revokedAtMillis" to 0L,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    batch.set(
                        db.collection("certificate_verifications").document(token),
                        mapOf(
                            "certificateNumber" to certNumber,
                            "verificationToken" to token,
                            "studentName" to student.fullName.ifBlank { enrollment.studentName }.take(100),
                            "courseId" to course.id,
                            "courseName" to course.title.take(140),
                            "facultyId" to course.facultyId,
                            "issuingPlatform" to "A to AI",
                            "completionDateMillis" to nowMillis,
                            "status" to "VALID",
                            "revocationReason" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val notifId = "notif_cert_${course.id.take(10)}_${uid.take(6)}"
                    batch.set(
                        db.collection("users").document(uid).collection("notifications").document(notifId),
                        mapOf(
                            "userId" to uid,
                            "title" to "Course Completed — Certificate Ready!",
                            "body" to "Congratulations! You have successfully completed your course. Your certificate is ready to download.",
                            "category" to "CERTIFICATE",
                            "read" to false,
                            "referenceId" to enrollmentId,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    certificateNewlyIssued = true
                }
            }

            batch.commit().await()
            Result.success(certificateNewlyIssued)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}

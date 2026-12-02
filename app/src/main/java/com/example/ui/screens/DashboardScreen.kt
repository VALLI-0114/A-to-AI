package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AppNotification
import com.example.model.Assignment
import com.example.model.AssignmentSubmission
import com.example.model.Course
import com.example.model.CourseCertificate
import com.example.model.Enrollment
import com.example.model.Exam
import com.example.model.ExamAttempt
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProgressBarWithLabel
import com.example.ui.components.ResponsiveContentBox
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftSectionHeader
import com.example.ui.components.SoftStatusPill
import com.example.ui.components.StatTile
import com.example.ui.components.formatDate
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.SoftBlueContainer
import com.example.ui.theme.SoftPurpleContainer

@Composable
fun DashboardScreen(
    profile: UserProfile,
    enrollments: List<Enrollment>,
    courses: List<Course>,
    assignments: List<Assignment>,
    submissions: List<AssignmentSubmission>,
    exams: List<Exam>,
    attempts: List<ExamAttempt>,
    certificates: List<CourseCertificate>,
    notifications: List<AppNotification>,
    onOpenCourses: () -> Unit,
    onOpenCourseDetail: (String) -> Unit,
    onOpenAiTutor: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenQrScanner: () -> Unit,
    onOpenAssignments: () -> Unit,
    onOpenCertificates: () -> Unit,
    onOpenProgress: () -> Unit,
    onOpenNotifications: () -> Unit
) {
    val unreadCount = notifications.count { !it.read }

    ResponsiveContentBox {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Welcome Banner
            item {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(SoftPurpleContainer, SoftBlueContainer)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SoftStatusPill(
                                text = profile.parsedRole.label,
                                containerColor = PureWhite,
                                contentColor = BrandIndigo
                            )
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadCount > 0) {
                                            Badge { Text("$unreadCount") }
                                        }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", tint = BrandIndigo)
                                }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Welcome back, ${profile.fullName.ifBlank { "Learner" }}",
                            style = MaterialTheme.typography.headlineSmall
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = when (profile.parsedRole) {
                                UserRole.SCHOOL_STUDENT -> "Explore simple lessons, practice activities, and earn your next certificate."
                                UserRole.UNIVERSITY_STUDENT -> "Continue coursework, analyze notes with Ask A to AI, and track ExamFlow readiness."
                                UserRole.FACULTY -> "Manage your courses, create QR exams, review submissions, and monitor student outcomes."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onOpenAiTutor,
                                modifier = Modifier.weight(1f).testTag("dashboard_ask_ai_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(6.dp))
                                Text("Ask A to AI")
                            }
                            if (profile.parsedRole == UserRole.FACULTY) {
                                FilledTonalButton(
                                    onClick = onOpenCourses,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Manage Courses")
                                }
                            } else {
                                FilledTonalButton(
                                    onClick = onOpenQrScanner,
                                    modifier = Modifier.weight(1f).testTag("dashboard_scan_qr_button")
                                ) {
                                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Scan Exam QR")
                                }
                            }
                        }
                    }
                }
            }

            if (profile.parsedRole == UserRole.FACULTY) {
                // FACULTY DASHBOARD
                item {
                    val pendingSubs = submissions.count { it.status == "SUBMITTED" }
                    val pendingExamGrades = attempts.count { it.status == "SUBMITTED" }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "My Courses",
                            value = "${courses.size}",
                            icon = Icons.Rounded.Book,
                            accentColor = BrandIndigo,
                            containerColor = SoftPurpleContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Enrollments",
                            value = "${enrollments.size}",
                            icon = Icons.Rounded.School,
                            accentColor = SoftBlue,
                            containerColor = SoftBlueContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "Pending Grading",
                            value = "${pendingSubs + pendingExamGrades}",
                            icon = Icons.AutoMirrored.Rounded.Assignment,
                            accentColor = AmberWarning,
                            containerColor = AmberWarningContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Certificates Issued",
                            value = "${certificates.size}",
                            icon = Icons.Rounded.WorkspacePremium,
                            accentColor = MintSuccess,
                            containerColor = MintSuccessContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    SoftSectionHeader("Quick Faculty Tools")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onOpenExams, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.QrCode2, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("ExamFlow", maxLines = 1)
                        }
                        OutlinedButton(onClick = onOpenAssignments, modifier = Modifier.weight(1f)) {
                            Text("Assignments", maxLines = 1)
                        }
                        OutlinedButton(onClick = onOpenProgress, modifier = Modifier.weight(1f)) {
                            Text("Progress", maxLines = 1)
                        }
                    }
                }

                item {
                    SoftSectionHeader("My Courses", actionLabel = "View All", onActionClick = onOpenCourses)
                }
                if (courses.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "Create Your First Course",
                            description = "Set up units, lessons, AI quizzes, and automatic completion certificates.",
                            action = {
                                Button(onClick = onOpenCourses) { Text("Create Course") }
                            }
                        )
                    }
                } else {
                    items(courses.take(4), key = { it.id }) { course ->
                        SoftCard(modifier = Modifier.clickable { onOpenCourseDetail(course.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(course.title, style = MaterialTheme.typography.titleMedium)
                                    Text("${course.subject} • Code: ${course.classCode}", style = MaterialTheme.typography.bodySmall, color = BrandIndigo)
                                }
                                SoftStatusPill("${course.enrolledCount} students")
                            }
                        }
                    }
                }
            } else {
                // SCHOOL & UNIVERSITY STUDENT DASHBOARDS
                val avgProgress = if (enrollments.isEmpty()) 0 else (enrollments.map { it.progressPercent }.average().toInt())
                val completedLessonsCount = enrollments.sumOf { it.completedLessonIds.size }
                val completedCoursesCount = enrollments.count { it.courseCompleted }

                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = if (profile.parsedRole == UserRole.SCHOOL_STUDENT) "Subjects" else "Enrolled Courses",
                            value = "${enrollments.size}",
                            icon = Icons.Rounded.Book,
                            accentColor = BrandIndigo,
                            containerColor = SoftPurpleContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Lessons Done",
                            value = "$completedLessonsCount",
                            icon = Icons.Rounded.TrendingUp,
                            accentColor = SoftBlue,
                            containerColor = SoftBlueContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "Completed",
                            value = "$completedCoursesCount",
                            icon = Icons.Rounded.EmojiEvents,
                            accentColor = AmberWarning,
                            containerColor = AmberWarningContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Certificates",
                            value = "${certificates.count { it.status == "VALID" }}",
                            icon = Icons.Rounded.WorkspacePremium,
                            accentColor = MintSuccess,
                            containerColor = MintSuccessContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    SoftCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Overall Learning Progress", style = MaterialTheme.typography.titleMedium)
                            FilledTonalButton(onClick = onOpenProgress) { Text("Analytics") }
                        }
                        Spacer(Modifier.height(8.dp))
                        ProgressBarWithLabel("Average Course Completion", avgProgress)
                    }
                }

                item {
                    SoftSectionHeader("Continue Learning", actionLabel = "Browse All", onActionClick = onOpenCourses)
                }
                if (enrollments.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Enrolled Courses Yet",
                            description = "Explore the course catalog or join with a faculty class code to begin.",
                            action = {
                                Button(onClick = onOpenCourses) { Text("Explore Courses") }
                            }
                        )
                    }
                } else {
                    items(enrollments.take(4), key = { it.id }) { enrollment ->
                        SoftCard(modifier = Modifier.clickable { onOpenCourseDetail(enrollment.courseId) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(enrollment.courseTitle, style = MaterialTheme.typography.titleMedium)
                                    Text("${enrollment.courseSubject} • ${enrollment.facultyName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (enrollment.courseCompleted) {
                                    SoftStatusPill("Completed", MintSuccessContainer, MintSuccess)
                                } else {
                                    SoftStatusPill("${enrollment.progressPercent}%")
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            ProgressBarWithLabel("Course Progress", enrollment.progressPercent.toInt())
                        }
                    }
                }

                // Upcoming Exams & Assignments
                val liveExams = exams.filter { it.status == "LIVE" || it.status == "SCHEDULED" }
                if (liveExams.isNotEmpty() || assignments.isNotEmpty()) {
                    item {
                        SoftSectionHeader("Upcoming Tests & Assignments", actionLabel = "ExamFlow", onActionClick = onOpenExams)
                    }
                    items(liveExams.take(2), key = { it.id }) { exam ->
                        SoftCard(containerColor = PastelLavender.copy(alpha = 0.55f), modifier = Modifier.clickable { onOpenExams() }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(exam.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${exam.courseTitle} • ${exam.durationMinutes} min", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                SoftStatusPill(exam.parsedStatus.label, SoftBlueContainer, SoftBlue)
                            }
                        }
                    }
                    items(assignments.take(2), key = { it.id }) { asg ->
                        SoftCard(modifier = Modifier.clickable { onOpenAssignments() }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(asg.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${asg.courseTitle} • Due ${formatDate(asg.dueDateMillis)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                SoftStatusPill("${asg.maxMarks} pts")
                            }
                        }
                    }
                }

                // Earned Certificates Preview
                if (certificates.isNotEmpty()) {
                    item {
                        SoftSectionHeader("Earned Certificates", actionLabel = "My Certificates", onActionClick = onOpenCertificates)
                    }
                    items(certificates.take(2), key = { it.id }) { cert ->
                        SoftCard(modifier = Modifier.clickable { onOpenCertificates() }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cert.courseName, style = MaterialTheme.typography.titleSmall)
                                    Text("ID: ${cert.certificateNumber}", style = MaterialTheme.typography.bodySmall, color = BrandIndigo)
                                }
                                SoftStatusPill(cert.status, MintSuccessContainer, MintSuccess)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(20.dp)) }
        }
    }
}

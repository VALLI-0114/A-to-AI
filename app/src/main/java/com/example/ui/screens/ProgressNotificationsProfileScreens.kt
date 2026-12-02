package com.example.ui.screens

import android.content.Context
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppNotification
import com.example.model.CourseCertificate
import com.example.model.Enrollment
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
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.SoftBlueContainer
import com.example.ui.theme.SoftPurpleContainer
import com.example.ui.theme.WhisperLavender
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.atoAiPrefs by preferencesDataStore(name = "atoai_user_prefs")
private val KEY_AI_STYLE = stringPreferencesKey("ai_explanation_style")
private val KEY_STUDY_REMINDERS = booleanPreferencesKey("study_reminders_enabled")

@Composable
fun ProgressScreen(
    profile: UserProfile,
    enrollments: List<Enrollment>,
    attempts: List<ExamAttempt>,
    certificates: List<CourseCertificate>,
    onOpenCourseDetail: (String) -> Unit
) {
    val isFaculty = profile.parsedRole == UserRole.FACULTY

    Scaffold(containerColor = WhisperLavender) { innerPadding ->
        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        if (isFaculty) "Student Progress Monitor" else "My Learning Progress",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        if (isFaculty) "Track course completion, quiz averages, and certificate readiness across your students."
                        else "Detailed progress across enrolled courses, quizzes, and ExamFlow results.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                item {
                    val avgProgress = if (enrollments.isEmpty()) 0 else enrollments.map { it.progressPercent }.average().toInt()
                    val avgQuiz = if (enrollments.isEmpty()) 0 else enrollments.map { it.averageQuizScore }.average().toInt()
                    val completedCount = enrollments.count { it.courseCompleted }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = if (isFaculty) "Active Enrollments" else "Avg Completion",
                            value = if (isFaculty) "${enrollments.size}" else "$avgProgress%",
                            icon = Icons.Rounded.TrendingUp,
                            accentColor = BrandIndigo,
                            containerColor = SoftPurpleContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Avg Quiz Score",
                            value = "$avgQuiz%",
                            icon = Icons.Rounded.School,
                            accentColor = SoftBlue,
                            containerColor = SoftBlueContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "Courses Completed",
                            value = "$completedCount",
                            icon = Icons.Rounded.CheckCircle,
                            accentColor = MintSuccess,
                            containerColor = MintSuccessContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Valid Certificates",
                            value = "${certificates.count { it.status == "VALID" }}",
                            icon = Icons.Rounded.WorkspacePremium,
                            accentColor = BrandIndigo,
                            containerColor = SoftPurpleContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    SoftSectionHeader(if (isFaculty) "Student Enrollment Breakdown" else "Course-by-Course Breakdown")
                }

                if (enrollments.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (isFaculty) "No Student Enrollments Yet" else "No Course Progress Yet",
                            description = if (isFaculty) "Share your course class code with students so they can enroll." else "Enroll in a course to start tracking your progress."
                        )
                    }
                } else {
                    items(enrollments, key = { it.id }) { enr ->
                        SoftCard(modifier = Modifier.clickable { onOpenCourseDetail(enr.courseId) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (isFaculty) "${enr.studentName} • ${enr.courseTitle}" else enr.courseTitle,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "${enr.completedLessonIds.size} lessons done • Quiz Avg: ${enr.averageQuizScore}%",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                SoftStatusPill(
                                    text = if (enr.courseCompleted) "Completed" else "${enr.progressPercent}%",
                                    containerColor = if (enr.courseCompleted) MintSuccessContainer else SoftPurpleContainer,
                                    contentColor = if (enr.courseCompleted) MintSuccess else BrandIndigo
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            ProgressBarWithLabel("Curriculum Progress", enr.progressPercent.toInt())
                        }
                    }
                }

                if (!isFaculty && attempts.isNotEmpty()) {
                    item { SoftSectionHeader("Recent ExamFlow Results") }
                    items(attempts.take(5), key = { it.id }) { att ->
                        SoftCard(containerColor = PastelLavender.copy(alpha = 0.55f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(att.examTitle, style = MaterialTheme.typography.titleSmall)
                                    Text("Attempt #${att.attemptNumber} • ${att.status}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (att.status == "EVALUATED") {
                                    SoftStatusPill(
                                        text = "${att.score}/${att.totalMarks}",
                                        containerColor = if (att.passed) MintSuccessContainer else SoftPurpleContainer,
                                        contentColor = if (att.passed) MintSuccess else BrandIndigo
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
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onBack: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    BackHandler { onBack() }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Spacer(Modifier.height(4.dp)) }
                if (notifications.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "All Caught Up",
                            description = "Course announcements, certificate notifications, and reminders appear here.",
                            icon = Icons.Rounded.Notifications
                        )
                    }
                } else {
                    items(notifications, key = { it.id }) { notif ->
                        SoftCard(
                            containerColor = if (!notif.read) SoftPurpleContainer.copy(alpha = 0.55f) else PureWhite,
                            modifier = Modifier.clickable {
                                if (!notif.read) onMarkRead(notif.id)
                            }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(notif.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                if (!notif.read) {
                                    SoftStatusPill("NEW", SoftBlueContainer, SoftBlue)
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(notif.body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
fun ProfileAndSettingsScreen(
    profile: UserProfile,
    isBusy: Boolean,
    onUpdateProfile: (fullName: String, institution: String, academicLevel: String, department: String, bio: String) -> Unit,
    onOpenVerifyCertificate: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val aiStyle by context.atoAiPrefs.data
        .map { it[KEY_AI_STYLE] ?: "Balanced" }
        .collectAsStateWithLifecycle(initialValue = "Balanced")
    val remindersEnabled by context.atoAiPrefs.data
        .map { it[KEY_STUDY_REMINDERS] ?: true }
        .collectAsStateWithLifecycle(initialValue = true)

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var institution by remember(profile.institution) { mutableStateOf(profile.institution) }
    var academicLevel by remember(profile.academicLevel) { mutableStateOf(profile.academicLevel) }
    var department by remember(profile.department) { mutableStateOf(profile.department) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }

    Scaffold(containerColor = WhisperLavender) { innerPadding ->
        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(6.dp))
                // Identity Card
                SoftCard(containerColor = SoftPurpleContainer.copy(alpha = 0.6f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        val initials = profile.fullName.split(" ").filter { it.isNotBlank() }.take(2)
                            .joinToString("") { it.first().uppercaseChar().toString() }.ifBlank { "A" }
                        Box(
                            modifier = Modifier.size(54.dp).clip(CircleShape).background(BrandIndigo),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(initials, style = MaterialTheme.typography.titleLarge, color = PureWhite)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.fullName, style = MaterialTheme.typography.titleLarge)
                            Text(profile.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SoftStatusPill(profile.parsedRole.label)
                                if (profile.parsedRole == UserRole.FACULTY && profile.facultyVerified) {
                                    SoftStatusPill("Verified Faculty", MintSuccessContainer, MintSuccess)
                                }
                            }
                        }
                    }
                }

                // Edit Profile Card
                SoftCard {
                    Text("Academic Profile", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = institution, onValueChange = { institution = it }, label = { Text("Institution") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = academicLevel, onValueChange = { academicLevel = it }, label = { Text("Grade / Level") }, singleLine = true, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = department, onValueChange = { department = it }, label = { Text("Department") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio / Academic Focus") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onUpdateProfile(fullName, institution, academicLevel, department, bio) },
                        enabled = !isBusy && fullName.trim().length >= 2,
                        modifier = Modifier.fillMaxWidth().testTag("save_profile_button")
                    ) {
                        Text("Save Profile Changes")
                    }
                }

                // App Preferences (DataStore)
                SoftCard {
                    Text("Learning Preferences", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Text("Ask A to AI Explanation Depth", style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Simple", "Balanced", "Technical").forEach { style ->
                            FilterChip(
                                selected = aiStyle == style,
                                onClick = {
                                    scope.launch {
                                        context.atoAiPrefs.edit { it[KEY_AI_STYLE] = style }
                                    }
                                },
                                label = { Text(style) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Study & Exam Reminders", style = MaterialTheme.typography.bodyMedium)
                            Text("Show upcoming tests and assignment alerts on your dashboard.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = remindersEnabled,
                            onCheckedChange = { enabled ->
                                scope.launch {
                                    context.atoAiPrefs.edit { it[KEY_STUDY_REMINDERS] = enabled }
                                }
                            }
                        )
                    }
                }

                // Tools & Session
                SoftCard {
                    Text("Credentials & Session", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onOpenVerifyCertificate,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Verify Any Certificate")
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text("Sign Out")
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

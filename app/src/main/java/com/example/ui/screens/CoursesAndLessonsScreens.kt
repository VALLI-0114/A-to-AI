package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Quiz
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GeneratedLessonDraft
import com.example.model.AcademicLevel
import com.example.model.Announcement
import com.example.model.Course
import com.example.model.CourseUnit
import com.example.model.Enrollment
import com.example.model.Lesson
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ProgressBarWithLabel
import com.example.ui.components.ResponsiveContentBox
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftSectionHeader
import com.example.ui.components.SoftStatusPill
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

@Composable
fun CoursesScreen(
    profile: UserProfile,
    publishedCourses: List<Course>,
    facultyCourses: List<Course>,
    enrollments: List<Enrollment>,
    isBusy: Boolean,
    onOpenCourseDetail: (String) -> Unit,
    onEnrollCourse: (Course) -> Unit,
    onJoinByCode: (String) -> Unit,
    onCreateCourse: (
        title: String,
        description: String,
        subject: String,
        academicLevel: String,
        requireAllLessons: Boolean,
        requireAssignments: Boolean,
        minQuizScore: Long,
        requireFinalExam: Boolean
    ) -> Unit
) {
    val isFaculty = profile.parsedRole == UserRole.FACULTY
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var classCodeInput by remember { mutableStateOf("") }
    var showCreateCourseDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = WhisperLavender,
        floatingActionButton = {
            if (isFaculty) {
                FloatingActionButton(
                    onClick = { showCreateCourseDialog = true },
                    containerColor = BrandIndigo,
                    contentColor = PureWhite,
                    modifier = Modifier.testTag("create_course_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Create Course")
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
                    Text(
                        text = if (isFaculty) "My Courses & Classes" else "Courses & Subjects",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search courses or subjects") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (!isFaculty) {
                    item {
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = PastelLavender,
                            modifier = Modifier.clip(RoundedCornerShape(12.dp))
                        ) {
                            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("My Enrolled") })
                            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Explore Catalog") })
                        }
                    }

                    item {
                        SoftCard {
                            Text("Join Class with Faculty Code", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = classCodeInput,
                                    onValueChange = { classCodeInput = it.uppercase() },
                                    label = { Text("e.g. AI2026") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("join_class_code_input")
                                )
                                Button(
                                    onClick = {
                                        onJoinByCode(classCodeInput)
                                        classCodeInput = ""
                                    },
                                    enabled = !isBusy && classCodeInput.trim().length >= 4,
                                    modifier = Modifier.testTag("join_class_button")
                                ) {
                                    Text("Join")
                                }
                            }
                        }
                    }
                }

                val filteredPublished = publishedCourses.filter {
                    val q = searchQuery.trim().lowercase()
                    q.isBlank() || it.title.lowercase().contains(q) || it.subject.lowercase().contains(q)
                }

                if (isFaculty) {
                    val list = facultyCourses.filter {
                        val q = searchQuery.trim().lowercase()
                        q.isBlank() || it.title.lowercase().contains(q) || it.subject.lowercase().contains(q)
                    }
                    if (list.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Courses Created Yet",
                                description = "Tap the + button to create your first course with units, lessons, and certificate rules."
                            )
                        }
                    } else {
                        items(list, key = { it.id }) { course ->
                            CourseCardItem(
                                course = course,
                                enrollment = null,
                                isFacultyOwner = true,
                                onClick = { onOpenCourseDetail(course.id) },
                                onEnroll = {}
                            )
                        }
                    }
                } else if (selectedTab == 0) {
                    val enrolledCourses = filteredPublished.filter { c -> enrollments.any { it.courseId == c.id } }
                    if (enrolledCourses.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Enrolled Courses",
                                description = "Switch to Explore Catalog or enter a faculty class code to enroll.",
                                action = {
                                    Button(onClick = { selectedTab = 1 }) { Text("Browse Catalog") }
                                }
                            )
                        }
                    } else {
                        items(enrolledCourses, key = { it.id }) { course ->
                            val enr = enrollments.firstOrNull { it.courseId == course.id }
                            CourseCardItem(
                                course = course,
                                enrollment = enr,
                                isFacultyOwner = false,
                                onClick = { onOpenCourseDetail(course.id) },
                                onEnroll = {}
                            )
                        }
                    }
                } else {
                    if (filteredPublished.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "No Courses Match",
                                description = "Published courses from faculty members will appear here."
                            )
                        }
                    } else {
                        items(filteredPublished, key = { it.id }) { course ->
                            val enr = enrollments.firstOrNull { it.courseId == course.id }
                            CourseCardItem(
                                course = course,
                                enrollment = enr,
                                isFacultyOwner = false,
                                onClick = { onOpenCourseDetail(course.id) },
                                onEnroll = { onEnrollCourse(course) }
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showCreateCourseDialog) {
        CreateCourseDialog(
            isBusy = isBusy,
            onDismiss = { showCreateCourseDialog = false },
            onSubmit = { title, desc, subject, level, reqLessons, reqAsg, minQuiz, reqExam ->
                onCreateCourse(title, desc, subject, level, reqLessons, reqAsg, minQuiz, reqExam)
                showCreateCourseDialog = false
            }
        )
    }
}

@Composable
private fun CourseCardItem(
    course: Course,
    enrollment: Enrollment?,
    isFacultyOwner: Boolean,
    onClick: () -> Unit,
    onEnroll: () -> Unit
) {
    SoftCard(modifier = Modifier.clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SoftStatusPill(course.subject, SoftBlueContainer, SoftBlue)
            SoftStatusPill(AcademicLevel.fromRaw(course.academicLevel).label)
        }
        Spacer(Modifier.height(10.dp))
        Text(course.title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            course.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isFacultyOwner) "Class Code: ${course.classCode} • ${course.enrolledCount} students"
                else "Instructor: ${course.facultyName} • ${course.lessonCount} lessons",
                style = MaterialTheme.typography.labelMedium,
                color = BrandIndigo
            )
            if (!isFacultyOwner) {
                if (enrollment != null) {
                    SoftStatusPill(
                        if (enrollment.courseCompleted) "Completed" else "${enrollment.progressPercent}%",
                        if (enrollment.courseCompleted) MintSuccessContainer else SoftPurpleContainer,
                        if (enrollment.courseCompleted) MintSuccess else BrandIndigo
                    )
                } else {
                    FilledTonalButton(onClick = onEnroll) { Text("Enroll") }
                }
            }
        }
    }
}

@Composable
private fun CreateCourseDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        title: String,
        description: String,
        subject: String,
        academicLevel: String,
        requireAllLessons: Boolean,
        requireAssignments: Boolean,
        minQuizScore: Long,
        requireFinalExam: Boolean
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var academicLevel by remember { mutableStateOf(AcademicLevel.ALL.name) }
    var reqLessons by remember { mutableStateOf(true) }
    var reqAssignments by remember { mutableStateOf(false) }
    var minQuizScore by remember { mutableStateOf("60") }
    var reqExam by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Course") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Course Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Text("Academic Level", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AcademicLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = academicLevel == lvl.name,
                            onClick = { academicLevel = lvl.name },
                            label = { Text(lvl.label) }
                        )
                    }
                }
                Text("Certificate Completion Requirements", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reqLessons, onCheckedChange = { reqLessons = it })
                    Text("Complete all lessons", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reqAssignments, onCheckedChange = { reqAssignments = it })
                    Text("Submit course assignments", style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reqExam, onCheckedChange = { reqExam = it })
                    Text("Pass course final exam", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = minQuizScore,
                    onValueChange = { minQuizScore = it.filter { c -> c.isDigit() } },
                    label = { Text("Minimum Average Quiz Score (%)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        title, description, subject, academicLevel,
                        reqLessons, reqAssignments, minQuizScore.toLongOrNull() ?: 60L, reqExam
                    )
                },
                enabled = !isBusy && title.trim().length >= 3 && subject.trim().length >= 2 && description.trim().length >= 5
            ) {
                Text("Publish Course")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDetailsScreen(
    profile: UserProfile,
    course: Course?,
    units: List<CourseUnit>,
    lessons: List<Lesson>,
    announcements: List<Announcement>,
    enrollment: Enrollment?,
    courseEnrollmentsForFaculty: List<Enrollment>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onEnroll: (Course) -> Unit,
    onOpenLesson: (String) -> Unit,
    onAddUnit: (Course, title: String, description: String, orderIndex: Long) -> Unit,
    onAddLesson: (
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
    ) -> Unit,
    onGenerateAiLessonDraft: (courseTitle: String, topic: String, level: String, onResult: (GeneratedLessonDraft) -> Unit) -> Unit,
    onPostAnnouncement: (Course, title: String, body: String) -> Unit
) {
    val isOwner = course != null && course.facultyId == profile.userId
    var showAddUnitDialog by remember { mutableStateOf(false) }
    var addLessonForUnitId by remember { mutableStateOf<String?>(null) }
    var showAnnouncementDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text(course?.title ?: "Course Details", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (course == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandIndigo)
            }
            return@Scaffold
        }

        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SoftCard {
                        Image(
                            painter = painterResource(id = R.drawable.img_course_banner),
                            contentDescription = "Course header artwork",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SoftStatusPill(course.subject, SoftBlueContainer, SoftBlue)
                            SoftStatusPill("Code: ${course.classCode}")
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(course.title, style = MaterialTheme.typography.headlineSmall)
                        Spacer(Modifier.height(4.dp))
                        Text("Instructor: ${course.facultyName}", style = MaterialTheme.typography.labelMedium, color = BrandIndigo)
                        Spacer(Modifier.height(6.dp))
                        Text(course.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                        Spacer(Modifier.height(12.dp))
                        if (enrollment != null) {
                            ProgressBarWithLabel("Your Course Progress", enrollment.progressPercent.toInt())
                            if (enrollment.courseCompleted) {
                                Spacer(Modifier.height(8.dp))
                                SoftStatusPill("Completed • Certificate Issued", MintSuccessContainer, MintSuccess)
                            }
                        } else if (!isOwner) {
                            Button(
                                onClick = { onEnroll(course) },
                                enabled = !isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Enroll in Course")
                            }
                        }
                    }
                }

                // Completion Requirements Card
                item {
                    SoftCard(containerColor = PastelLavender.copy(alpha = 0.65f)) {
                        Text("Certificate Completion Requirements", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(6.dp))
                        val reqs = buildList {
                            if (course.requireAllLessons) add("Complete all ${lessons.size.coerceAtLeast(course.lessonCount.toInt())} lessons")
                            else add("Complete at least 1 lesson")
                            if (course.minQuizScore > 0) add("Achieve >= ${course.minQuizScore}% average quiz score")
                            if (course.requireAssignments) add("Submit all course assignments")
                            if (course.requireFinalExam) add("Pass the course ExamFlow assessment")
                        }
                        reqs.forEach { req ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintSuccess, modifier = Modifier.size(16.dp))
                                Text(req, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Faculty Controls
                if (isOwner) {
                    item {
                        SoftCard {
                            Text("Faculty Course Builder", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { showAddUnitDialog = true }, modifier = Modifier.weight(1f)) {
                                    Text("Add Unit")
                                }
                                FilledTonalButton(onClick = { showAnnouncementDialog = true }, modifier = Modifier.weight(1f)) {
                                    Text("Announce")
                                }
                            }
                            if (courseEnrollmentsForFaculty.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                Text("Enrolled Students (${courseEnrollmentsForFaculty.size})", style = MaterialTheme.typography.labelLarge)
                                courseEnrollmentsForFaculty.take(5).forEach { enr ->
                                    Text("• ${enr.studentName} — ${enr.progressPercent}%", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }

                // Announcements
                if (announcements.isNotEmpty()) {
                    item { SoftSectionHeader("Course Announcements") }
                    items(announcements, key = { it.id }) { ann ->
                        SoftCard(containerColor = SoftBlueContainer.copy(alpha = 0.45f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Campaign, contentDescription = null, tint = SoftBlue)
                                Text(ann.title, style = MaterialTheme.typography.titleSmall)
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(ann.body, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }

                // Units and Lessons Hierarchy
                item { SoftSectionHeader("Curriculum (Units & Lessons)") }
                if (units.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = "No Units Added Yet",
                            description = if (isOwner) "Add Unit 1 to organize your lessons." else "Your instructor hasn't published units yet."
                        )
                    }
                } else {
                    items(units, key = { it.id }) { unit ->
                        val unitLessons = lessons.filter { it.unitId == unit.id }
                        SoftCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(unit.title, style = MaterialTheme.typography.titleMedium)
                                    if (unit.description.isNotBlank()) {
                                        Text(unit.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                if (isOwner) {
                                    FilledTonalButton(onClick = { addLessonForUnitId = unit.id }) {
                                        Text("+ Lesson")
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            if (unitLessons.isEmpty()) {
                                Text("No lessons in this unit yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    unitLessons.forEach { lesson ->
                                        val isDone = enrollment?.completedLessonIds?.contains(lesson.id) == true
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(if (isDone) MintSuccessContainer.copy(alpha = 0.5f) else WhisperLavender)
                                                .clickable { onOpenLesson(lesson.id) }
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(
                                                    if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.MenuBook,
                                                    contentDescription = null,
                                                    tint = if (isDone) MintSuccess else BrandIndigo
                                                )
                                                Column {
                                                    Text(lesson.title, style = MaterialTheme.typography.titleSmall)
                                                    Text("${lesson.durationMinutes} min • Lesson + Activity + Quiz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Text("Open", style = MaterialTheme.typography.labelMedium, color = BrandIndigo)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }

    if (course != null) {
        if (showAddUnitDialog) {
            var uTitle by remember { mutableStateOf("") }
            var uDesc by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAddUnitDialog = false },
                title = { Text("Add Course Unit") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = uTitle, onValueChange = { uTitle = it }, label = { Text("Unit Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = uDesc, onValueChange = { uDesc = it }, label = { Text("Unit Overview") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onAddUnit(course, uTitle, uDesc, units.size.toLong())
                            showAddUnitDialog = false
                        },
                        enabled = uTitle.trim().length >= 2
                    ) { Text("Add Unit") }
                },
                dismissButton = { TextButton(onClick = { showAddUnitDialog = false }) { Text("Cancel") } }
            )
        }

        addLessonForUnitId?.let { unitId ->
            CreateLessonDialog(
                course = course,
                isBusy = isBusy,
                onDismiss = { addLessonForUnitId = null },
                onGenerateAiDraft = { topic, onRes ->
                    onGenerateAiLessonDraft(course.title, topic, course.academicLevel, onRes)
                },
                onSave = { title, summary, content, analogies, code, url, activity, qPrompt, qOpts, qCorrect, mins ->
                    onAddLesson(
                        course, unitId, title, summary, content, analogies, code, url,
                        activity, qPrompt, qOpts, qCorrect, lessons.size.toLong(), mins
                    )
                    addLessonForUnitId = null
                }
            )
        }

        if (showAnnouncementDialog) {
            var aTitle by remember { mutableStateOf("") }
            var aBody by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showAnnouncementDialog = false },
                title = { Text("Post Announcement") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = aTitle, onValueChange = { aTitle = it }, label = { Text("Headline") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = aBody, onValueChange = { aBody = it }, label = { Text("Message") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onPostAnnouncement(course, aTitle, aBody)
                            showAnnouncementDialog = false
                        },
                        enabled = aTitle.trim().length >= 2 && aBody.trim().length >= 2
                    ) { Text("Post") }
                },
                dismissButton = { TextButton(onClick = { showAnnouncementDialog = false }) { Text("Cancel") } }
            )
        }
    }
}

@Composable
private fun CreateLessonDialog(
    course: Course,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onGenerateAiDraft: (topic: String, onResult: (GeneratedLessonDraft) -> Unit) -> Unit,
    onSave: (
        title: String,
        summary: String,
        content: String,
        analogies: String,
        code: String,
        url: String,
        activity: String,
        quizQ: String,
        quizOpts: List<String>,
        quizCorrect: Long,
        minutes: Long
    ) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var analogies by remember { mutableStateOf("") }
    var code by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var activity by remember { mutableStateOf("") }
    var quizQ by remember { mutableStateOf("") }
    var opt0 by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var correctIdx by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableStateOf("15") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Lesson") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Lesson Title / Topic") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                FilledTonalButton(
                    onClick = {
                        onGenerateAiDraft(title.ifBlank { course.subject }) { draft ->
                            summary = draft.summary
                            content = draft.content
                            analogies = draft.simpleAnalogies
                            code = draft.codeSnippet
                            activity = draft.activityPrompt
                            quizQ = draft.quizQuestion
                            opt0 = draft.quizOptions.getOrElse(0) { "" }
                            opt1 = draft.quizOptions.getOrElse(1) { "" }
                            opt2 = draft.quizOptions.getOrElse(2) { "" }
                            opt3 = draft.quizOptions.getOrElse(3) { "" }
                            correctIdx = draft.quizCorrectIndex
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Draft Lesson & Quiz with A to AI")
                }
                OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("Summary") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Lesson Notes") }, maxLines = 5, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = analogies, onValueChange = { analogies = it }, label = { Text("Simple Real-World Analogy (School)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Formula / Code Snippet (University)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("External Resource URL (Optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = activity, onValueChange = { activity = it }, label = { Text("Practice Activity Prompt") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = quizQ, onValueChange = { quizQ = it }, label = { Text("Lesson Quiz Question") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt0, onValueChange = { opt0 = it }, label = { Text("Option 1") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt1, onValueChange = { opt1 = it }, label = { Text("Option 2") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt2, onValueChange = { opt2 = it }, label = { Text("Option 3") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = opt3, onValueChange = { opt3 = it }, label = { Text("Option 4") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Correct Option:", style = MaterialTheme.typography.labelSmall)
                    listOf(0, 1, 2, 3).forEach { idx ->
                        FilterChip(selected = correctIdx == idx, onClick = { correctIdx = idx }, label = { Text("${idx + 1}") })
                    }
                }
                OutlinedTextField(value = minutes, onValueChange = { minutes = it.filter { c -> c.isDigit() } }, label = { Text("Duration (minutes)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = listOf(opt0, opt1, opt2, opt3).filter { it.isNotBlank() }
                    onSave(
                        title, summary, content, analogies, code, url, activity,
                        quizQ, opts, correctIdx.toLong(), minutes.toLongOrNull() ?: 15L
                    )
                },
                enabled = !isBusy && title.trim().length >= 2 && content.trim().length >= 5
            ) { Text("Save Lesson") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitLessonScreen(
    profile: UserProfile,
    course: Course?,
    lesson: Lesson?,
    enrollment: Enrollment?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onAskAiAboutLesson: (Lesson) -> Unit,
    onMarkCompleted: (markActivity: Boolean, quizScore: Long?) -> Unit
) {
    val context = LocalContext.current
    var selectedQuizOption by remember { mutableIntStateOf(-1) }
    var quizFeedback by remember { mutableStateOf<String?>(null) }
    var activityResponse by remember { mutableStateOf("") }
    var activityDone by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text(lesson?.title ?: "Lesson", maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (lesson == null || course == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandIndigo)
            }
            return@Scaffold
        }

        val isLessonDone = enrollment?.completedLessonIds?.contains(lesson.id) == true

        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                SoftCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SoftStatusPill("${lesson.durationMinutes} min")
                        if (isLessonDone) SoftStatusPill("Completed", MintSuccessContainer, MintSuccess)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(lesson.title, style = MaterialTheme.typography.headlineSmall)
                    if (lesson.summary.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(lesson.summary, style = MaterialTheme.typography.bodyMedium, color = BrandIndigo)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(lesson.content, style = MaterialTheme.typography.bodyLarge)

                    if (lesson.resourceUrl.isNotBlank()) {
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(lesson.resourceUrl)))
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text("Open External Learning Resource")
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = { onAskAiAboutLesson(lesson) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Ask A to AI About This Lesson")
                    }
                }

                // Simple Analogies (especially helpful for School Students)
                if (lesson.simpleAnalogies.isNotBlank()) {
                    SoftCard(containerColor = SoftBlueContainer.copy(alpha = 0.4f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = SoftBlue)
                            Text("Real-World Analogy & Simple View", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(lesson.simpleAnalogies, style = MaterialTheme.typography.bodyMedium)
                    }
                }

                // Formula / Code Snippet (especially helpful for University Students)
                if (lesson.codeSnippet.isNotBlank()) {
                    SoftCard(containerColor = PastelLavender) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Code, contentDescription = null, tint = BrandIndigo)
                            Text("Formula & Code Example", style = MaterialTheme.typography.titleSmall)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = lesson.codeSnippet,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily)
                        )
                    }
                }

                // Interactive Practice Activity
                if (lesson.activityPrompt.isNotBlank()) {
                    SoftCard {
                        Text("Practice Activity", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(6.dp))
                        Text(lesson.activityPrompt, style = MaterialTheme.typography.bodyMedium)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = activityResponse,
                            onValueChange = { activityResponse = it },
                            label = { Text("Your Practice Notes / Solution") },
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        FilledTonalButton(
                            onClick = { activityDone = true },
                            enabled = activityResponse.isNotBlank()
                        ) {
                            Text(if (activityDone) "Activity Completed ✓" else "Complete Practice Activity")
                        }
                    }
                }

                // Lesson Quick Quiz
                if (lesson.quizQuestion.isNotBlank() && lesson.quizOptions.isNotEmpty()) {
                    SoftCard {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = BrandIndigo)
                            Text("Lesson Quick Quiz", style = MaterialTheme.typography.titleMedium)
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(lesson.quizQuestion, style = MaterialTheme.typography.bodyLarge)
                        Spacer(Modifier.height(8.dp))
                        lesson.quizOptions.forEachIndexed { idx, opt ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { selectedQuizOption = idx }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = selectedQuizOption == idx, onClick = { selectedQuizOption = idx })
                                Text(opt, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        quizFeedback?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                it,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selectedQuizOption.toLong() == lesson.quizCorrectIndex) MintSuccess else MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = {
                                val isCorrect = selectedQuizOption.toLong() == lesson.quizCorrectIndex
                                quizFeedback = if (isCorrect) "Correct! Score: 100%" else "Not quite — correct option is #${lesson.quizCorrectIndex + 1}."
                            },
                            enabled = selectedQuizOption >= 0
                        ) {
                            Text("Check Answer")
                        }
                    }
                }

                if (enrollment != null && profile.parsedRole != UserRole.FACULTY) {
                    Button(
                        onClick = {
                            val quizScore = if (lesson.quizQuestion.isNotBlank() && selectedQuizOption >= 0) {
                                if (selectedQuizOption.toLong() == lesson.quizCorrectIndex) 100L else 0L
                            } else null
                            onMarkCompleted(activityDone || lesson.activityPrompt.isBlank(), quizScore)
                        },
                        enabled = !isBusy,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("mark_lesson_complete_button")
                    ) {
                        if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                        else Text(if (isLessonDone) "Save Quiz / Re-verify Completion" else "Mark Lesson Completed")
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

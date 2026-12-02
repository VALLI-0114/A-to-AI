package com.example.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.core.QrUtils
import com.example.core.authStateFlow
import com.example.core.performSignOut
import com.example.data.AiRepository
import com.example.data.AssignmentRepository
import com.example.data.AuthProfileRepository
import com.example.data.CertificateRepository
import com.example.data.CourseRepository
import com.example.data.ExamFlowRepository
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.AtoAiBrandLogo
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.screens.AiTutorScreen
import com.example.ui.screens.AssignmentsScreen
import com.example.ui.screens.CertificateDetailScreen
import com.example.ui.screens.CertificatesScreen
import com.example.ui.screens.CourseDetailsScreen
import com.example.ui.screens.CoursesScreen
import com.example.ui.screens.CreateExamScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamQrScreen
import com.example.ui.screens.ExamResultsScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.FacultyVerificationScreen
import com.example.ui.screens.LandingAuthScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileAndSettingsScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.RoleOnboardingScreen
import com.example.ui.screens.TakeExamScreen
import com.example.ui.screens.UnitLessonScreen
import com.example.ui.screens.VerifyCertificateScreen
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftPurpleContainer
import com.example.ui.theme.WhisperLavender
import com.example.viewmodel.AiTutorViewModel
import com.example.viewmodel.ExamFlowViewModel
import com.example.viewmodel.SessionAndLearningViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
    const val DASHBOARD = "dashboard"
    const val COURSES = "courses"
    const val COURSE_DETAIL = "course_detail/{courseId}"
    const val LESSON = "lesson/{courseId}/{lessonId}"
    const val AI_TUTOR = "ai_tutor"
    const val ASSIGNMENTS = "assignments"
    const val EXAMS = "exams"
    const val CREATE_EXAM = "create_exam"
    const val EXAM_QR = "exam_qr/{examId}"
    const val QR_SCANNER = "qr_scanner"
    const val TAKE_EXAM = "take_exam/{examId}"
    const val EXAM_RESULTS = "exam_results/{examId}"
    const val CERTIFICATES = "certificates"
    const val CERTIFICATE_DETAIL = "certificate_detail/{certId}"
    const val VERIFY_CERTIFICATE = "verify_certificate?token={token}"
    const val PROGRESS = "progress"
    const val NOTIFICATIONS = "notifications"
    const val PROFILE = "profile"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

private val PrimaryTabs = listOf(
    NavTabItem(Routes.DASHBOARD, "Home", Icons.Rounded.Dashboard, "nav_home"),
    NavTabItem(Routes.COURSES, "Courses", Icons.Rounded.MenuBook, "nav_courses"),
    NavTabItem(Routes.AI_TUTOR, "Ask AI", Icons.Rounded.AutoAwesome, "nav_ai_tutor"),
    NavTabItem(Routes.EXAMS, "ExamFlow", Icons.Rounded.QrCode2, "nav_exams"),
    NavTabItem(Routes.PROFILE, "Profile", Icons.Rounded.Person, "nav_profile")
)

private val TabletRailExtras = listOf(
    NavTabItem(Routes.ASSIGNMENTS, "Assignments", Icons.AutoMirrored.Rounded.Assignment, "nav_assignments"),
    NavTabItem(Routes.CERTIFICATES, "Certificates", Icons.Rounded.WorkspacePremium, "nav_certificates"),
    NavTabItem(Routes.PROGRESS, "Progress", Icons.Rounded.TrendingUp, "nav_progress")
)

@Composable
fun AtoAiApp() {
    val authUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = authUser
    if (user == null) {
        LandingAuthScreen(onAuthSuccess = {})
    } else {
        key(user.uid) {
            AuthenticatedRoot(user = user)
        }
    }
}

@Composable
private fun AuthenticatedRoot(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val db = remember(context) {
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    }

    val sessionVm: SessionAndLearningViewModel = viewModel(
        key = "session_${user.uid}",
        factory = viewModelFactory {
            initializer {
                SessionAndLearningViewModel(
                    currentUserId = user.uid,
                    profileRepo = AuthProfileRepository(db),
                    courseRepo = CourseRepository(db),
                    assignmentRepo = AssignmentRepository(db),
                    certificateRepo = CertificateRepository(db)
                )
            }
        }
    )

    val aiVm: AiTutorViewModel = viewModel(
        key = "ai_${user.uid}",
        factory = viewModelFactory {
            initializer {
                AiTutorViewModel(
                    currentUserId = user.uid,
                    aiRepo = AiRepository(db)
                )
            }
        }
    )

    val examVm: ExamFlowViewModel = viewModel(
        key = "exam_${user.uid}",
        factory = viewModelFactory {
            initializer {
                ExamFlowViewModel(
                    currentUserId = user.uid,
                    examRepo = ExamFlowRepository(db),
                    profileState = sessionVm.profileState
                )
            }
        }
    )

    val profileState by sessionVm.profileState.collectAsStateWithLifecycle()
    val isBusy by sessionVm.isBusy.collectAsStateWithLifecycle()
    val statusBanner by sessionVm.statusBanner.collectAsStateWithLifecycle()

    val onSignOut: () -> Unit = {
        performSignOut(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = {}
        )
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            Scaffold(containerColor = WhisperLavender) { inner ->
                Box(Modifier.fillMaxSize().padding(inner), contentAlignment = Alignment.Center) {
                    LoadingStateBox("Preparing your A to AI workspace...")
                }
            }
        }
        is UiState.Error -> {
            Scaffold(containerColor = WhisperLavender) { inner ->
                Column(
                    modifier = Modifier.fillMaxSize().padding(inner).padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ErrorStateCard(pState.message)
                    Spacer(Modifier.size(16.dp))
                    OutlinedButton(onClick = onSignOut) { Text("Sign Out") }
                }
            }
        }
        is UiState.Success -> {
            val profile = pState.data
            if (profile == null) {
                RoleOnboardingScreen(
                    defaultName = user.displayName.orEmpty(),
                    defaultEmail = user.email.orEmpty(),
                    isBusy = isBusy,
                    errorMessage = statusBanner,
                    onCreateProfile = { name, email, role, inst, level, dept, bio ->
                        sessionVm.clearBanner()
                        sessionVm.createProfile(name, email, role, inst, level, dept, bio)
                    },
                    onSignOut = onSignOut
                )
            } else if (profile.parsedRole == UserRole.FACULTY && !profile.facultyVerified) {
                FacultyVerificationScreen(
                    profile = profile,
                    isBusy = isBusy,
                    errorMessage = statusBanner,
                    onVerify = { code, inst, dept ->
                        sessionVm.clearBanner()
                        sessionVm.verifyFaculty(code, inst, dept)
                    },
                    onSignOut = onSignOut
                )
            } else {
                MainAuthenticatedScaffold(
                    profile = profile,
                    sessionVm = sessionVm,
                    aiVm = aiVm,
                    examVm = examVm,
                    onSignOut = onSignOut
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainAuthenticatedScaffold(
    profile: UserProfile,
    sessionVm: SessionAndLearningViewModel,
    aiVm: AiTutorViewModel,
    examVm: ExamFlowViewModel,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val isFaculty = profile.parsedRole == UserRole.FACULTY

    val notificationsState by sessionVm.notificationsState.collectAsStateWithLifecycle()
    val publishedCoursesState by sessionVm.publishedCoursesState.collectAsStateWithLifecycle()
    val facultyCoursesState by sessionVm.facultyCoursesState.collectAsStateWithLifecycle()
    val studentEnrollmentsState by sessionVm.studentEnrollmentsState.collectAsStateWithLifecycle()
    val facultyEnrollmentsState by sessionVm.facultyEnrollmentsState.collectAsStateWithLifecycle()
    val publishedAssignmentsState by sessionVm.publishedAssignmentsState.collectAsStateWithLifecycle()
    val facultyAssignmentsState by sessionVm.facultyAssignmentsState.collectAsStateWithLifecycle()
    val studentSubmissionsState by sessionVm.studentSubmissionsState.collectAsStateWithLifecycle()
    val facultySubmissionsState by sessionVm.facultySubmissionsState.collectAsStateWithLifecycle()
    val studentCertificatesState by sessionVm.studentCertificatesState.collectAsStateWithLifecycle()
    val facultyCertificatesState by sessionVm.facultyCertificatesState.collectAsStateWithLifecycle()
    val selectedCourseUnitsState by sessionVm.selectedCourseUnits.collectAsStateWithLifecycle()
    val selectedCourseLessonsState by sessionVm.selectedCourseLessons.collectAsStateWithLifecycle()
    val selectedCourseAnnouncementsState by sessionVm.selectedCourseAnnouncements.collectAsStateWithLifecycle()
    val verificationResult by sessionVm.verificationResult.collectAsStateWithLifecycle()
    val sessionBusy by sessionVm.isBusy.collectAsStateWithLifecycle()
    val sessionBanner by sessionVm.statusBanner.collectAsStateWithLifecycle()

    val visibleExamsState by examVm.visibleExamsState.collectAsStateWithLifecycle()
    val facultyExamsState by examVm.facultyExamsState.collectAsStateWithLifecycle()
    val studentAttemptsState by examVm.studentAttemptsState.collectAsStateWithLifecycle()
    val facultyAttemptsState by examVm.facultyAttemptsState.collectAsStateWithLifecycle()
    val examBusy by examVm.isBusy.collectAsStateWithLifecycle()
    val examMessage by examVm.examMessage.collectAsStateWithLifecycle()

    val docsState by aiVm.documentsState.collectAsStateWithLifecycle()
    val convsState by aiVm.conversationsState.collectAsStateWithLifecycle()
    val activeConvId by aiVm.activeConversationId.collectAsStateWithLifecycle()
    val messagesState by aiVm.messagesState.collectAsStateWithLifecycle()
    val selectedDoc by aiVm.selectedDocument.collectAsStateWithLifecycle()
    val streamingReply by aiVm.streamingReply.collectAsStateWithLifecycle()
    val courseContext by aiVm.courseContext.collectAsStateWithLifecycle()
    val isAiGenerating by aiVm.isGenerating.collectAsStateWithLifecycle()
    val aiError by aiVm.aiError.collectAsStateWithLifecycle()

    LaunchedEffect(sessionBanner) {
        val msg = sessionBanner ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        sessionVm.clearBanner()
    }
    LaunchedEffect(examMessage) {
        val msg = examMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        examVm.clearMessage()
    }

    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val publishedCourses = (publishedCoursesState as? UiState.Success)?.data.orEmpty()
    val facultyCourses = (facultyCoursesState as? UiState.Success)?.data.orEmpty()
    val activeCourses = if (isFaculty) facultyCourses else publishedCourses
    val enrollments = (if (isFaculty) facultyEnrollmentsState else studentEnrollmentsState).let {
        (it as? UiState.Success)?.data.orEmpty()
    }
    val assignments = (if (isFaculty) facultyAssignmentsState else publishedAssignmentsState).let {
        (it as? UiState.Success)?.data.orEmpty()
    }
    val submissions = (if (isFaculty) facultySubmissionsState else studentSubmissionsState).let {
        (it as? UiState.Success)?.data.orEmpty()
    }
    val certificates = (if (isFaculty) facultyCertificatesState else studentCertificatesState).let {
        (it as? UiState.Success)?.data.orEmpty()
    }
    val exams = (if (isFaculty) facultyExamsState else visibleExamsState).let {
        (it as? UiState.Success)?.data.orEmpty()
    }
    val attempts = (if (isFaculty) facultyAttemptsState else studentAttemptsState).let {
        (it as? UiState.Success)?.data.orEmpty()
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: Routes.DASHBOARD

    val topLevelRoutes = remember {
        setOf(
            Routes.DASHBOARD, Routes.COURSES, Routes.AI_TUTOR, Routes.EXAMS,
            Routes.ASSIGNMENTS, Routes.CERTIFICATES, Routes.PROGRESS, Routes.PROFILE
        )
    }
    val showTopLevelChrome = currentRoute in topLevelRoutes

    val navigateTab: (String) -> Unit = { target ->
        navController.navigate(target) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = WhisperLavender,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (showTopLevelChrome) {
                    TopAppBar(
                        windowInsets = WindowInsets.statusBars,
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = PureWhite),
                        title = { AtoAiBrandLogo() },
                        actions = {
                            if (!useRail) {
                                IconButton(
                                    onClick = { navigateTab(Routes.ASSIGNMENTS) },
                                    modifier = Modifier.testTag("topbar_assignments")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Assignment,
                                        contentDescription = "Assignments",
                                        tint = if (currentRoute == Routes.ASSIGNMENTS) BrandIndigo else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { navigateTab(Routes.CERTIFICATES) },
                                    modifier = Modifier.testTag("topbar_certificates")
                                ) {
                                    Icon(
                                        Icons.Rounded.WorkspacePremium,
                                        contentDescription = "Certificates",
                                        tint = if (currentRoute == Routes.CERTIFICATES) BrandIndigo else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { navigateTab(Routes.PROGRESS) },
                                    modifier = Modifier.testTag("topbar_progress")
                                ) {
                                    Icon(
                                        Icons.Rounded.TrendingUp,
                                        contentDescription = "Progress",
                                        tint = if (currentRoute == Routes.PROGRESS) BrandIndigo else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            val unread = notifications.count { !it.read }
                            IconButton(
                                onClick = { navController.navigate(Routes.NOTIFICATIONS) },
                                modifier = Modifier.testTag("topbar_notifications")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unread > 0) Badge { Text("$unread") }
                                    }
                                ) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                                }
                            }
                        }
                    )
                }
            },
            bottomBar = {
                if (showTopLevelChrome && !useRail) {
                    NavigationBar(containerColor = PureWhite) {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BrandIndigo,
                                    selectedTextColor = BrandIndigo,
                                    indicatorColor = SoftPurpleContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (showTopLevelChrome && useRail) {
                    NavigationRail(
                        containerColor = PureWhite,
                        modifier = Modifier.width(84.dp)
                    ) {
                        Spacer(Modifier.size(8.dp))
                        (PrimaryTabs + TabletRailExtras).forEach { tab ->
                            NavigationRailItem(
                                selected = currentRoute == tab.route,
                                onClick = { navigateTab(tab.route) },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.DASHBOARD,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    composable(Routes.DASHBOARD) {
                        DashboardScreen(
                            profile = profile,
                            enrollments = enrollments,
                            courses = activeCourses,
                            assignments = assignments,
                            submissions = submissions,
                            exams = exams,
                            attempts = attempts,
                            certificates = certificates,
                            notifications = notifications,
                            onOpenCourses = { navigateTab(Routes.COURSES) },
                            onOpenCourseDetail = { cid ->
                                sessionVm.selectCourse(cid)
                                navController.navigate("course_detail/$cid")
                            },
                            onOpenAiTutor = { navigateTab(Routes.AI_TUTOR) },
                            onOpenExams = { navigateTab(Routes.EXAMS) },
                            onOpenQrScanner = { navController.navigate(Routes.QR_SCANNER) },
                            onOpenAssignments = { navigateTab(Routes.ASSIGNMENTS) },
                            onOpenCertificates = { navigateTab(Routes.CERTIFICATES) },
                            onOpenProgress = { navigateTab(Routes.PROGRESS) },
                            onOpenNotifications = { navController.navigate(Routes.NOTIFICATIONS) }
                        )
                    }

                    composable(Routes.COURSES) {
                        CoursesScreen(
                            profile = profile,
                            publishedCourses = publishedCourses,
                            facultyCourses = facultyCourses,
                            enrollments = enrollments,
                            isBusy = sessionBusy,
                            onOpenCourseDetail = { cid ->
                                sessionVm.selectCourse(cid)
                                navController.navigate("course_detail/$cid")
                            },
                            onEnrollCourse = { c -> sessionVm.enrollInCourse(c, profile) },
                            onJoinByCode = { code ->
                                sessionVm.enrollByClassCode(code, profile) { joined ->
                                    sessionVm.selectCourse(joined.id)
                                    navController.navigate("course_detail/${joined.id}")
                                }
                            },
                            onCreateCourse = { title, desc, subj, level, reqL, reqA, minQ, reqE ->
                                sessionVm.createCourse(profile, title, desc, subj, level, reqL, reqA, minQ, reqE) { cid ->
                                    sessionVm.selectCourse(cid)
                                    navController.navigate("course_detail/$cid")
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.COURSE_DETAIL,
                        arguments = listOf(navArgument("courseId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val cid = backStackEntry.arguments?.getString("courseId").orEmpty()
                        LaunchedEffect(cid) { sessionVm.selectCourse(cid) }

                        val course = (publishedCourses + facultyCourses).firstOrNull { it.id == cid }
                        val units = (selectedCourseUnitsState as? UiState.Success)?.data.orEmpty()
                        val lessons = (selectedCourseLessonsState as? UiState.Success)?.data.orEmpty()
                        val announcements = (selectedCourseAnnouncementsState as? UiState.Success)?.data.orEmpty()
                        val enrollment = enrollments.firstOrNull { it.courseId == cid }
                        val facultyCourseEnrollments = enrollments.filter { it.courseId == cid }

                        CourseDetailsScreen(
                            profile = profile,
                            course = course,
                            units = units,
                            lessons = lessons,
                            announcements = announcements,
                            enrollment = enrollment,
                            courseEnrollmentsForFaculty = facultyCourseEnrollments,
                            isBusy = sessionBusy || isAiGenerating,
                            onBack = { navController.popBackStack() },
                            onEnroll = { c -> sessionVm.enrollInCourse(c, profile) },
                            onOpenLesson = { lessonId ->
                                navController.navigate("lesson/$cid/$lessonId")
                            },
                            onAddUnit = { c, title, desc, order ->
                                sessionVm.addUnit(c, title, desc, order)
                            },
                            onAddLesson = { c, uid, title, sum, content, anal, code, url, act, qQ, qOpts, qIdx, order, mins ->
                                sessionVm.addLesson(c, uid, title, sum, content, anal, code, url, act, qQ, qOpts, qIdx, order, mins)
                            },
                            onGenerateAiLessonDraft = { cTitle, topic, level, onRes ->
                                aiVm.generateLessonDraft(cTitle, topic, level, onRes)
                            },
                            onPostAnnouncement = { c, title, body ->
                                sessionVm.postAnnouncement(c, profile.fullName, title, body)
                            }
                        )
                    }

                    composable(
                        route = Routes.LESSON,
                        arguments = listOf(
                            navArgument("courseId") { type = NavType.StringType },
                            navArgument("lessonId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val cid = backStackEntry.arguments?.getString("courseId").orEmpty()
                        val lid = backStackEntry.arguments?.getString("lessonId").orEmpty()
                        LaunchedEffect(cid) { sessionVm.selectCourse(cid) }

                        val course = (publishedCourses + facultyCourses).firstOrNull { it.id == cid }
                        val lessons = (selectedCourseLessonsState as? UiState.Success)?.data.orEmpty()
                        val lesson = lessons.firstOrNull { it.id == lid }
                        val enrollment = enrollments.firstOrNull { it.courseId == cid }

                        UnitLessonScreen(
                            profile = profile,
                            course = course,
                            lesson = lesson,
                            enrollment = enrollment,
                            isBusy = sessionBusy,
                            onBack = { navController.popBackStack() },
                            onAskAiAboutLesson = { l ->
                                aiVm.setCourseContext("Course: ${course?.title.orEmpty()} (${course?.subject.orEmpty()})\nLesson: ${l.title}\nSummary: ${l.summary}\nNotes: ${l.content.take(1500)}")
                                navigateTab(Routes.AI_TUTOR)
                            },
                            onMarkCompleted = { markAct, quizScore ->
                                if (course != null && enrollment != null && lesson != null) {
                                    sessionVm.recordLessonProgress(
                                        course = course,
                                        enrollment = enrollment,
                                        lessonsInCourse = lessons,
                                        lessonId = lesson.id,
                                        markLessonComplete = true,
                                        markActivityComplete = markAct,
                                        quizScorePercent = quizScore,
                                        student = profile,
                                        assignments = assignments,
                                        submissions = submissions,
                                        attempts = attempts
                                    )
                                }
                            }
                        )
                    }

                    composable(Routes.AI_TUTOR) {
                        AiTutorScreen(
                            profile = profile,
                            documents = (docsState as? UiState.Success)?.data.orEmpty(),
                            conversations = (convsState as? UiState.Success)?.data.orEmpty(),
                            activeConversationId = activeConvId,
                            messages = (messagesState as? UiState.Success)?.data.orEmpty(),
                            selectedDocument = selectedDoc,
                            streamingReply = streamingReply,
                            courseContext = courseContext,
                            isGenerating = isAiGenerating,
                            errorMessage = aiError,
                            onSelectConversation = { aiVm.selectConversation(it) },
                            onSelectDocument = { aiVm.selectDocument(it) },
                            onUploadDocument = { uri, title -> aiVm.uploadDocument(context, uri, title) },
                            onDeleteDocument = { aiVm.deleteDocument(it) },
                            onClearCourseContext = { aiVm.setCourseContext("") },
                            onSendMessage = { prompt ->
                                aiVm.clearError()
                                aiVm.sendMessage(prompt, profile.parsedRole)
                            }
                        )
                    }

                    composable(Routes.ASSIGNMENTS) {
                        AssignmentsScreen(
                            profile = profile,
                            courses = activeCourses,
                            assignments = assignments,
                            submissions = submissions,
                            isBusy = sessionBusy,
                            onCreateAssignment = { c, title, desc, instr, due, maxM, types ->
                                sessionVm.createAssignment(c, title, desc, instr, due, maxM, types)
                            },
                            onSubmitAssignment = { asg, ans, name, uri ->
                                sessionVm.submitAssignment(asg, profile, ans, name, uri)
                            },
                            onGradeSubmission = { sub, marks, feedback ->
                                sessionVm.gradeSubmission(sub, marks, feedback)
                            }
                        )
                    }

                    composable(Routes.EXAMS) {
                        ExamsScreen(
                            profile = profile,
                            exams = exams,
                            attempts = attempts,
                            isBusy = examBusy,
                            onOpenCreateExam = { navController.navigate(Routes.CREATE_EXAM) },
                            onOpenQrScanner = { navController.navigate(Routes.QR_SCANNER) },
                            onOpenExamQr = { eid -> navController.navigate("exam_qr/$eid") },
                            onOpenTakeExam = { eid -> navController.navigate("take_exam/$eid") },
                            onOpenExamResults = { eid -> navController.navigate("exam_results/$eid") },
                            onUpdateExamStatus = { eid, st -> examVm.updateExamStatus(eid, st) }
                        )
                    }

                    composable(Routes.CREATE_EXAM) {
                        CreateExamScreen(
                            courses = facultyCourses,
                            isBusy = examBusy,
                            isAiGenerating = isAiGenerating,
                            aiError = aiError,
                            onBack = { navController.popBackStack() },
                            onGenerateAiQuestions = { topic, level, count, onRes ->
                                aiVm.generateExamQuestionsDraft(topic, level, count, onRes)
                            },
                            onCreateExam = { course, title, desc, instr, st, dur, pass, maxAtt, neg, pen, randQ, randO, pubRes, qs ->
                                val now = System.currentTimeMillis()
                                examVm.createExam(
                                    course = course,
                                    faculty = profile,
                                    title = title,
                                    description = desc,
                                    instructions = instr,
                                    status = st,
                                    startTimeMillis = now,
                                    endTimeMillis = now + 7L * 24L * 3600_000L,
                                    durationMinutes = dur,
                                    passingMarks = pass,
                                    maxAttempts = maxAtt,
                                    negativeMarking = neg,
                                    negativeMarksPerWrong = pen,
                                    randomizeQuestions = randQ,
                                    randomizeOptions = randO,
                                    resultsPublished = pubRes,
                                    draftQuestions = qs
                                ) { createdExamId ->
                                    navController.navigate("exam_qr/$createdExamId") {
                                        popUpTo(Routes.CREATE_EXAM) { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.EXAM_QR,
                        arguments = listOf(navArgument("examId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val eid = backStackEntry.arguments?.getString("examId").orEmpty()
                        val exam = exams.firstOrNull { it.id == eid }
                        ExamQrScreen(exam = exam, onBack = { navController.popBackStack() })
                    }

                    composable(Routes.QR_SCANNER) {
                        QrScannerScreen(
                            onBack = { navController.popBackStack() },
                            onQrPayloadDetected = { raw ->
                                val parsed = QrUtils.parseQrPayload(raw)
                                when (parsed?.type) {
                                    "EXAM" -> {
                                        examVm.resolveExamFromQr(parsed.primaryId, parsed.token) { found ->
                                            navController.navigate("take_exam/${found.id}") {
                                                popUpTo(Routes.QR_SCANNER) { inclusive = true }
                                            }
                                        }
                                    }
                                    "EXAM_TOKEN" -> {
                                        examVm.resolveExamFromQr(null, parsed.token) { found ->
                                            navController.navigate("take_exam/${found.id}") {
                                                popUpTo(Routes.QR_SCANNER) { inclusive = true }
                                            }
                                        }
                                    }
                                    "CERTIFICATE" -> {
                                        navController.navigate("verify_certificate?token=${Uri.encode(parsed.token)}") {
                                            popUpTo(Routes.QR_SCANNER) { inclusive = true }
                                        }
                                    }
                                    else -> {
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Unrecognized QR code or token format.")
                                        }
                                    }
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.TAKE_EXAM,
                        arguments = listOf(navArgument("examId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val eid = backStackEntry.arguments?.getString("examId").orEmpty()
                        val exam = exams.firstOrNull { it.id == eid }
                        TakeExamScreen(
                            exam = exam,
                            student = profile,
                            existingAttempts = attempts,
                            isBusy = examBusy,
                            onBack = { navController.popBackStack() },
                            onStartOrResumeAttempt = { ex, onReady ->
                                examVm.startOrResumeAttempt(ex, profile, attempts, onReady)
                            },
                            onAutosaveAnswers = { attId, ans ->
                                examVm.autosaveAnswers(attId, ans)
                            },
                            onSubmitAttempt = { attId, ans ->
                                examVm.submitAttempt(attId, ans) {
                                    navController.navigate("exam_results/$eid") {
                                        popUpTo("take_exam/$eid") { inclusive = true }
                                    }
                                }
                            }
                        )
                    }

                    composable(
                        route = Routes.EXAM_RESULTS,
                        arguments = listOf(navArgument("examId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val eid = backStackEntry.arguments?.getString("examId").orEmpty()
                        val exam = exams.firstOrNull { it.id == eid }
                        ExamResultsScreen(
                            profile = profile,
                            exam = exam,
                            attempts = attempts,
                            isBusy = examBusy,
                            onBack = { navController.popBackStack() },
                            onAutoEvaluate = { ex, list -> examVm.autoEvaluateExam(ex, list) },
                            onSaveDescriptiveMarks = { ex, att, scores ->
                                examVm.saveDescriptiveMarks(ex, att, scores)
                            },
                            onBuildCsv = { ex, list -> examVm.buildResultsCsv(ex, list) }
                        )
                    }

                    composable(Routes.CERTIFICATES) {
                        CertificatesScreen(
                            profile = profile,
                            certificates = certificates,
                            isBusy = sessionBusy,
                            onOpenCertificateDetail = { cid ->
                                navController.navigate("certificate_detail/$cid")
                            },
                            onOpenVerifyCertificate = {
                                sessionVm.clearVerification()
                                navController.navigate("verify_certificate?token=")
                            },
                            onRevokeCertificate = { cert, reason ->
                                sessionVm.revokeCertificate(cert, reason)
                            }
                        )
                    }

                    composable(
                        route = Routes.CERTIFICATE_DETAIL,
                        arguments = listOf(navArgument("certId") { type = NavType.StringType })
                    ) { backStackEntry ->
                        val certId = backStackEntry.arguments?.getString("certId").orEmpty()
                        val cert = certificates.firstOrNull { it.id == certId }
                        CertificateDetailScreen(
                            certificate = cert,
                            onBack = { navController.popBackStack() }
                        )
                    }

                    composable(
                        route = Routes.VERIFY_CERTIFICATE,
                        arguments = listOf(
                            navArgument("token") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = ""
                            }
                        )
                    ) { backStackEntry ->
                        val token = backStackEntry.arguments?.getString("token")?.takeIf { it.isNotBlank() }
                        VerifyCertificateScreen(
                            initialToken = token,
                            verificationResult = verificationResult,
                            onBack = { navController.popBackStack() },
                            onOpenScanner = { navController.navigate(Routes.QR_SCANNER) },
                            onVerifyToken = { t -> sessionVm.verifyCertificateToken(t) }
                        )
                    }

                    composable(Routes.PROGRESS) {
                        ProgressScreen(
                            profile = profile,
                            enrollments = enrollments,
                            attempts = attempts,
                            certificates = certificates,
                            onOpenCourseDetail = { cid ->
                                sessionVm.selectCourse(cid)
                                navController.navigate("course_detail/$cid")
                            }
                        )
                    }

                    composable(Routes.NOTIFICATIONS) {
                        NotificationsScreen(
                            notifications = notifications,
                            onBack = { navController.popBackStack() },
                            onMarkRead = { id -> sessionVm.markNotificationRead(id) }
                        )
                    }

                    composable(Routes.PROFILE) {
                        ProfileAndSettingsScreen(
                            profile = profile,
                            isBusy = sessionBusy,
                            onUpdateProfile = { name, inst, level, dept, bio ->
                                sessionVm.updateProfile(name, inst, level, dept, bio)
                            },
                            onOpenVerifyCertificate = {
                                sessionVm.clearVerification()
                                navController.navigate("verify_certificate?token=")
                            },
                            onSignOut = onSignOut
                        )
                    }
                }
            }
        }
    }
}

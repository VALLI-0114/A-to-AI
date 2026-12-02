package com.example.ui.screens

import android.app.Activity
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.lifecycleScope
import com.example.R
import com.example.core.attemptAutoSignIn
import com.example.core.onGoogleSignInClicked
import com.example.data.AuthProfileRepository
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.AtoAiBrandLogo
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftStatusPill
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.OutlineLavender
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.SoftBlueContainer
import com.example.ui.theme.SoftPurpleContainer
import com.example.ui.theme.WhisperLavender
import kotlinx.coroutines.delay

@Composable
fun LandingAuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val composeScope = rememberCoroutineScope()
    val authScope = (context as? ComponentActivity)?.lifecycleScope ?: composeScope
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var selectedAudienceTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        delay(350)
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {},
            scope = authScope
        )
    }

    Scaffold(
        containerColor = WhisperLavender
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AtoAiBrandLogo()
                    SoftStatusPill(
                        text = "AI Learning Platform",
                        containerColor = SoftBlueContainer,
                        contentColor = SoftBlue
                    )
                }

                // Hero Card
                SoftCard(
                    containerColor = PureWhite
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_learning),
                        contentDescription = "A to AI educational illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = "One Intelligent Platform from School Basics to AI Mastery",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "A to AI brings structured courses, role-adapted Gemini tutoring, QR-verified ExamFlow assessments, and automatic completion certificates together.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(16.dp))

                    authError?.let { msg ->
                        ErrorStateCard(msg)
                        Spacer(Modifier.height(12.dp))
                    }

                    Button(
                        onClick = {
                            isLoading = true
                            authError = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    authError = msg
                                },
                                scope = authScope,
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("google_sign_in_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = PureWhite,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.size(8.dp))
                            Text("Get Started • Sign in with Google", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Role Overview Tabs
                val roles = listOf("School Students", "University Students", "Faculty")
                SoftCard {
                    Text("Built for Every Academic Role", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    TabRow(
                        selectedTabIndex = selectedAudienceTab,
                        containerColor = PastelLavender,
                        modifier = Modifier.clip(RoundedCornerShape(12.dp))
                    ) {
                        roles.forEachIndexed { index, label ->
                            Tab(
                                selected = selectedAudienceTab == index,
                                onClick = { selectedAudienceTab = index },
                                text = { Text(label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    when (selectedAudienceTab) {
                        0 -> RoleFeatureSummary(
                            title = "Simple, Friendly Learning",
                            bullets = listOf(
                                "Everyday analogies and visual step-by-step explanations",
                                "Interactive lesson activities and quick practice quizzes",
                                "Earned badges and verified completion certificates"
                            )
                        )
                        1 -> RoleFeatureSummary(
                            title = "Rigorous Academic & Technical Depth",
                            bullets = listOf(
                                "Technical notes, formulas, DSA & code debugging with Ask A to AI",
                                "Grounded Q&A over your uploaded study PDFs and lecture notes",
                                "Server-timed ExamFlow assessments and resume-ready certificates"
                            )
                        )
                        else -> RoleFeatureSummary(
                            title = "Complete Course & Exam Administration",
                            bullets = listOf(
                                "Build courses, units, lessons, and completion rules",
                                "Generate AI-assisted ExamFlow questions & QR access codes",
                                "Grade assignments, export exam CSVs, and verify/revoke certificates"
                            )
                        )
                    }
                }

                // Core Platform Capabilities
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FeatureMiniCard(
                        icon = Icons.Rounded.AutoAwesome,
                        title = "Ask A to AI",
                        subtitle = "Role-adapted tutor & PDF Q&A",
                        modifier = Modifier.weight(1f)
                    )
                    FeatureMiniCard(
                        icon = Icons.Rounded.QrCodeScanner,
                        title = "ExamFlow QR",
                        subtitle = "Timed QR exams & analytics",
                        modifier = Modifier.weight(1f)
                    )
                    FeatureMiniCard(
                        icon = Icons.Rounded.WorkspacePremium,
                        title = "Certificates",
                        subtitle = "Auto PDF & QR verification",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun RoleFeatureSummary(title: String, bullets: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = BrandIndigo)
        bullets.forEach { line ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintSuccess, modifier = Modifier.size(16.dp))
                Text(line, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun FeatureMiniCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    SoftCard(modifier = modifier, containerColor = PureWhite) {
        Icon(icon, contentDescription = title, tint = BrandIndigo, modifier = Modifier.size(24.dp))
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun RoleOnboardingScreen(
    defaultName: String,
    defaultEmail: String,
    isBusy: Boolean,
    errorMessage: String?,
    onCreateProfile: (
        fullName: String,
        email: String,
        role: UserRole,
        institution: String,
        academicLevel: String,
        department: String,
        bio: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var fullName by remember { mutableStateOf(defaultName) }
    var selectedRole by remember { mutableStateOf(UserRole.SCHOOL_STUDENT) }
    var institution by remember { mutableStateOf("") }
    var academicLevel by remember { mutableStateOf("Grade 10") }
    var department by remember { mutableStateOf("General Studies") }
    var bio by remember { mutableStateOf("") }

    Scaffold(
        containerColor = WhisperLavender,
        bottomBar = {
            Surface(
                color = PureWhite,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = {
                            onCreateProfile(
                                fullName,
                                defaultEmail,
                                selectedRole,
                                institution.ifBlank { "A to AI Academy" },
                                academicLevel,
                                department,
                                bio
                            )
                        },
                        enabled = !isBusy && fullName.trim().length >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 640.dp)
                            .height(52.dp)
                            .testTag("complete_registration_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                        } else {
                            Text(
                                if (selectedRole == UserRole.FACULTY) "Continue to Faculty Verification"
                                else "Go to Dashboard • ${selectedRole.label}",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AtoAiBrandLogo()
                    TextButton(onClick = onSignOut) {
                        Text("Sign Out")
                    }
                }
                Text("Complete Your A to AI Profile", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Select your academic role and tap \"Go to Dashboard\" below. Your role locks after registration to protect course and exam integrity.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                errorMessage?.let { ErrorStateCard(it) }

                SoftCard {
                    Text("1. Choose Your Role", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    UserRole.entries.forEach { role ->
                        val selected = selectedRole == role
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) SoftPurpleContainer else WhisperLavender)
                                .border(
                                    1.dp,
                                    if (selected) BrandIndigo else OutlineLavender,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    selectedRole = role
                                    academicLevel = when (role) {
                                        UserRole.SCHOOL_STUDENT -> "Grade 10"
                                        UserRole.UNIVERSITY_STUDENT -> "Undergraduate"
                                        UserRole.FACULTY -> "Faculty"
                                    }
                                }
                                .padding(12.dp)
                                .testTag("role_option_${role.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Column(modifier = Modifier.padding(start = 8.dp)) {
                                Text(role.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    role.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                SoftCard {
                    Text("2. Academic Details", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = institution,
                        onValueChange = { institution = it },
                        label = { Text("School / University / Institution") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = academicLevel,
                            onValueChange = { academicLevel = it },
                            label = { Text("Grade / Year") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = department,
                            onValueChange = { department = it },
                            label = { Text("Stream / Dept") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Learning Goals (Optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
fun FacultyVerificationScreen(
    profile: UserProfile,
    isBusy: Boolean,
    errorMessage: String?,
    onVerify: (code: String, institution: String, department: String) -> Unit,
    onSignOut: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var institution by remember { mutableStateOf(profile.institution) }
    var department by remember { mutableStateOf(profile.department) }

    Scaffold(
        containerColor = WhisperLavender,
        bottomBar = {
            Surface(
                color = PureWhite,
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Button(
                        onClick = { onVerify(code, institution, department) },
                        enabled = !isBusy && code.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .height(52.dp)
                            .testTag("verify_faculty_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo)
                    ) {
                        if (isBusy) CircularProgressIndicator(Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                        else Text("Verify & Go to Faculty Dashboard")
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AtoAiBrandLogo()
                    TextButton(onClick = onSignOut) {
                        Text("Sign Out")
                    }
                }
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = BrandIndigo, modifier = Modifier.size(28.dp))
                        Column {
                            Text("Faculty Verification Required", style = MaterialTheme.typography.titleLarge)
                            Text("Verify your teaching credentials to unlock course & ExamFlow administration.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    SoftStatusPill(
                        text = "Institutional Verification Code: ${AuthProfileRepository.FACULTY_VERIFICATION_CODE}",
                        containerColor = MintSuccessContainer,
                        contentColor = MintSuccess
                    )
                    Spacer(Modifier.height(14.dp))

                    errorMessage?.let {
                        ErrorStateCard(it)
                        Spacer(Modifier.height(10.dp))
                    }

                    OutlinedTextField(
                        value = institution,
                        onValueChange = { institution = it },
                        label = { Text("Institution / University") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = department,
                        onValueChange = { department = it },
                        label = { Text("Academic Department") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it },
                        label = { Text("Faculty Verification Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("faculty_code_input")
                    )
                }
            }
        }
    }
}

package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.CertificatePdfGenerator
import com.example.core.QrUtils
import com.example.model.CertificateVerification
import com.example.model.CourseCertificate
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingStateBox
import com.example.ui.components.QrCodeDisplay
import com.example.ui.components.ResponsiveContentBox
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftSectionHeader
import com.example.ui.components.SoftStatusPill
import com.example.ui.components.formatDate
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.BrandIndigoDark
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.MintSuccessContainer
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineLavender
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RoseError
import com.example.ui.theme.RoseErrorContainer
import com.example.ui.theme.SoftPurpleContainer
import com.example.ui.theme.WhisperLavender
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun CertificatesScreen(
    profile: UserProfile,
    certificates: List<CourseCertificate>,
    isBusy: Boolean,
    onOpenCertificateDetail: (String) -> Unit,
    onOpenVerifyCertificate: () -> Unit,
    onRevokeCertificate: (CourseCertificate, String) -> Unit
) {
    val isFaculty = profile.parsedRole == UserRole.FACULTY
    var revokeTarget by remember { mutableStateOf<CourseCertificate?>(null) }

    Scaffold(containerColor = WhisperLavender) { innerPadding ->
        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Spacer(Modifier.height(6.dp))
                    SoftCard(containerColor = SoftPurpleContainer.copy(alpha = 0.7f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isFaculty) "Issued Course Certificates" else "My Certificates",
                                    style = MaterialTheme.typography.headlineSmall
                                )
                                Text(
                                    if (isFaculty) "View automatically issued credentials or revoke invalid certificates."
                                    else "Download Landscape A4 PDFs or share your QR verification link.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = onOpenVerifyCertificate,
                                modifier = Modifier.testTag("verify_certificate_button")
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Verify")
                            }
                        }
                    }
                }

                item {
                    SoftSectionHeader(if (isFaculty) "Certificates Across Your Courses" else "Earned Credentials")
                }

                if (certificates.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (isFaculty) "No Certificates Issued Yet" else "No Certificates Earned Yet",
                            description = if (isFaculty) "Certificates are issued automatically when students complete all required course criteria."
                            else "Complete all course lessons, quizzes, and required assessments to unlock your certificate.",
                            icon = Icons.Rounded.WorkspacePremium
                        )
                    }
                } else {
                    items(certificates, key = { it.id }) { cert ->
                        val isValid = cert.status == "VALID"
                        SoftCard(modifier = Modifier.clickable { onOpenCertificateDetail(cert.id) }) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_certificate_seal),
                                        contentDescription = "Certificate Seal",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(44.dp).clip(CircleShape)
                                    )
                                    Column {
                                        Text(cert.courseName, style = MaterialTheme.typography.titleMedium)
                                        if (isFaculty) {
                                            Text("Student: ${cert.studentName}", style = MaterialTheme.typography.bodySmall, color = BrandIndigo)
                                        }
                                        Text(
                                            "ID: ${cert.certificateNumber} • ${formatDate(cert.completionDateMillis)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                SoftStatusPill(
                                    text = cert.status,
                                    containerColor = if (isValid) MintSuccessContainer else RoseErrorContainer,
                                    contentColor = if (isValid) MintSuccess else RoseError
                                )
                            }
                            if (!isValid && cert.revocationReason.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text("Revocation Reason: ${cert.revocationReason}", style = MaterialTheme.typography.bodySmall, color = RoseError)
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onOpenCertificateDetail(cert.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("View & PDF")
                                }
                                if (isFaculty && isValid) {
                                    OutlinedButton(
                                        onClick = { revokeTarget = cert },
                                        enabled = !isBusy
                                    ) {
                                        Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoseError)
                                        Spacer(Modifier.size(4.dp))
                                        Text("Revoke", color = RoseError)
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

    revokeTarget?.let { target ->
        var reason by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { revokeTarget = null },
            title = { Text("Revoke Certificate?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Revoking ${target.certificateNumber} for ${target.studentName} updates verification status to REVOKED.")
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text("Revocation Reason") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRevokeCertificate(target, reason)
                        revokeTarget = null
                    },
                    enabled = reason.trim().length >= 4
                ) { Text("Confirm Revoke") }
            },
            dismissButton = {
                TextButton(onClick = { revokeTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CertificateDetailScreen(
    certificate: CourseCertificate?,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    var pdfMessage by remember { mutableStateOf<String?>(null) }
    var isExporting by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text("Certificate of Completion") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (certificate == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = BrandIndigo)
            }
            return@Scaffold
        }

        val isValid = certificate.status == "VALID"
        val verifyPayload = remember(certificate.verificationToken) {
            QrUtils.buildCertificateQrPayload(certificate.verificationToken)
        }

        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                // Academic Certificate Preview Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = PureWhite),
                    border = BorderStroke(2.dp, if (isValid) GoldAccent else RoseError),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("A to AI", style = MaterialTheme.typography.titleLarge, color = BrandIndigo)
                                Text("OFFICIAL ACADEMIC CREDENTIAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Image(
                                painter = painterResource(id = R.drawable.img_certificate_seal),
                                contentDescription = "Academic Crest Seal",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(56.dp).clip(CircleShape)
                            )
                        }

                        Spacer(Modifier.height(14.dp))
                        SoftStatusPill(
                            text = if (isValid) "VERIFIED • VALID" else "REVOKED",
                            containerColor = if (isValid) MintSuccessContainer else RoseErrorContainer,
                            contentColor = if (isValid) MintSuccess else RoseError
                        )

                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Certificate of Completion",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "THIS IS PROUDLY PRESENTED TO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            certificate.studentName,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontStyle = FontStyle.Italic,
                                fontWeight = FontWeight.Bold
                            ),
                            color = BrandIndigoDark,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        HorizontalDivider(color = OutlineLavender)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "for successfully completing all curriculum, assessment, and mastery requirements of",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            certificate.courseName,
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            "Subject: ${certificate.courseSubject}",
                            style = MaterialTheme.typography.bodySmall,
                            color = BrandIndigo
                        )

                        if (!isValid && certificate.revocationReason.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Revoked: ${certificate.revocationReason}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoseError,
                                textAlign = TextAlign.Center
                            )
                        }

                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(certificate.facultyName, style = MaterialTheme.typography.titleSmall)
                                Text("Authorized Faculty", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatDate(certificate.completionDateMillis), style = MaterialTheme.typography.titleSmall)
                                Text("Completion Date", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        QrCodeDisplay(payload = verifyPayload, sizeDp = 150)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "ID: ${certificate.certificateNumber}",
                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                            color = BrandIndigo
                        )
                        Text(
                            "Token: ${certificate.verificationToken}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                pdfMessage?.let { msg ->
                    SoftCard(containerColor = PastelLavender) {
                        Text(msg, style = MaterialTheme.typography.bodySmall, color = BrandIndigo)
                    }
                }

                Button(
                    onClick = {
                        isExporting = true
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                CertificatePdfGenerator.generateCertificatePdf(context, certificate)
                            }
                            isExporting = false
                            res.onSuccess { uri ->
                                pdfMessage = "Landscape A4 Certificate PDF saved!"
                                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "application/pdf")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching {
                                    context.startActivity(Intent.createChooser(viewIntent, "Open Certificate PDF"))
                                }.onFailure {
                                    val shareFallback = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareFallback, "Share Certificate PDF"))
                                }
                            }
                            res.onFailure {
                                pdfMessage = it.localizedMessage ?: "PDF export failed."
                            }
                        }
                    },
                    enabled = !isExporting,
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("download_certificate_pdf_button")
                ) {
                    Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(if (isExporting) "Generating A4 PDF..." else "Download / Open Landscape A4 PDF")
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilledTonalButton(
                        onClick = {
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    CertificatePdfGenerator.generateCertificatePdf(context, certificate)
                                }
                                res.onSuccess { uri ->
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_SUBJECT, "A to AI Certificate: ${certificate.courseName}")
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Certificate PDF"))
                                }
                            }
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Share PDF")
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(certificate.verificationToken))
                            pdfMessage = "Verification token copied: ${certificate.verificationToken}"
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Copy Token")
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VerifyCertificateScreen(
    initialToken: String?,
    verificationResult: UiState<CertificateVerification>?,
    onBack: () -> Unit,
    onOpenScanner: () -> Unit,
    onVerifyToken: (String) -> Unit
) {
    BackHandler { onBack() }
    var tokenInput by remember(initialToken) { mutableStateOf(initialToken.orEmpty()) }

    LaunchedEffect(initialToken) {
        if (!initialToken.isNullOrBlank()) {
            onVerifyToken(initialToken)
        }
    }

    Scaffold(
        containerColor = WhisperLavender,
        topBar = {
            TopAppBar(
                title = { Text("Certificate Verification") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        ResponsiveContentBox(modifier = Modifier.padding(innerPadding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Spacer(Modifier.height(4.dp))
                SoftCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = BrandIndigo, modifier = Modifier.size(26.dp))
                        Column {
                            Text("Verify Academic Credential", style = MaterialTheme.typography.titleMedium)
                            Text("Enter a verification token or scan a certificate QR code.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tokenInput,
                        onValueChange = { tokenInput = it },
                        label = { Text("Verification Token or QR Link") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("verify_token_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onVerifyToken(tokenInput) },
                            enabled = tokenInput.trim().isNotBlank(),
                            modifier = Modifier.weight(1f).testTag("verify_lookup_button")
                        ) {
                            Text("Verify Credential")
                        }
                        FilledTonalButton(
                            onClick = onOpenScanner,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text("Scan QR")
                        }
                    }
                }

                when (verificationResult) {
                    null -> Unit
                    is UiState.Loading -> LoadingStateBox("Checking credential registry...")
                    is UiState.Error -> ErrorStateCard(verificationResult.message)
                    is UiState.Success -> {
                        val v = verificationResult.data
                        val isValid = v.status == "VALID"
                        SoftCard(
                            containerColor = if (isValid) MintSuccessContainer.copy(alpha = 0.4f) else RoseErrorContainer.copy(alpha = 0.45f)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        if (isValid) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                                        contentDescription = v.status,
                                        tint = if (isValid) MintSuccess else RoseError
                                    )
                                    Text(
                                        if (isValid) "Authentic A to AI Certificate" else "Certificate Revoked",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isValid) MintSuccess else RoseError
                                    )
                                }
                                SoftStatusPill(
                                    text = v.status,
                                    containerColor = if (isValid) MintSuccessContainer else RoseErrorContainer,
                                    contentColor = if (isValid) MintSuccess else RoseError
                                )
                            }
                            Spacer(Modifier.height(12.dp))
                            VerificationField("Certificate ID", v.certificateNumber)
                            VerificationField("Student Name", v.studentName)
                            VerificationField("Course Name", v.courseName)
                            VerificationField("Issuing Platform", v.issuingPlatform)
                            VerificationField("Completion Date", formatDate(v.completionDateMillis))
                            VerificationField("Status", v.status)
                            if (!isValid && v.revocationReason.isNotBlank()) {
                                VerificationField("Revocation Reason", v.revocationReason)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VerificationField(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
    }
}

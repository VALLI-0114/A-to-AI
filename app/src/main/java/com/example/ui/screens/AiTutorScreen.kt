package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.AiConversation
import com.example.model.AiMessage
import com.example.model.UserDocument
import com.example.model.UserProfile
import com.example.model.UserRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.ResponsiveContentBox
import com.example.ui.components.SoftCard
import com.example.ui.components.SoftStatusPill
import com.example.ui.theme.BrandIndigo
import com.example.ui.theme.OutlineLavender
import com.example.ui.theme.PastelLavender
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftBlue
import com.example.ui.theme.SoftBlueContainer
import com.example.ui.theme.SoftPurpleContainer

@Composable
fun AiTutorScreen(
    profile: UserProfile,
    documents: List<UserDocument>,
    conversations: List<AiConversation>,
    activeConversationId: String?,
    messages: List<AiMessage>,
    selectedDocument: UserDocument?,
    streamingReply: String?,
    courseContext: String,
    isGenerating: Boolean,
    errorMessage: String?,
    onSelectConversation: (String?) -> Unit,
    onSelectDocument: (UserDocument?) -> Unit,
    onUploadDocument: (Uri, String) -> Unit,
    onDeleteDocument: (String) -> Unit,
    onClearCourseContext: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var promptInput by remember { mutableStateOf("") }
    var showDocPanel by remember { mutableStateOf(false) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onUploadDocument(uri, "")
        }
    }

    val quickPrompts = when (profile.parsedRole) {
        UserRole.SCHOOL_STUDENT -> listOf(
            "Explain this in simple words with an everyday story",
            "Give me 3 easy practice questions",
            "Summarize this topic step-by-step"
        )
        UserRole.UNIVERSITY_STUDENT -> listOf(
            "Explain with technical depth, formulas & complexity",
            "Show a clean DSA / code example",
            "Debug my approach and suggest improvements",
            "Generate 5 university-level practice questions"
        )
        UserRole.FACULTY -> listOf(
            "Draft a structured 30-minute lesson outline",
            "Create 5 MCQ & short-answer quiz questions",
            "Suggest a real-world classroom activity"
        )
    }

    ResponsiveContentBox {
        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandIndigo)
                    Column {
                        Text("Ask A to AI", style = MaterialTheme.typography.titleLarge)
                        Text("${profile.parsedRole.label} Mode • Grounded Tutor", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Row {
                    IconButton(onClick = { showDocPanel = !showDocPanel }) {
                        Icon(Icons.Rounded.UploadFile, contentDescription = "My Documents", tint = BrandIndigo)
                    }
                    IconButton(onClick = { onSelectConversation(null) }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New Chat", tint = BrandIndigo)
                    }
                }
            }

            if (courseContext.isNotBlank()) {
                Surface(
                    color = SoftBlueContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Lesson Context Active", style = MaterialTheme.typography.labelMedium, color = SoftBlue)
                        IconButton(onClick = onClearCourseContext, modifier = Modifier.size(20.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear context", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Document Grounding Panel
            if (showDocPanel || selectedDocument != null) {
                SoftCard(containerColor = PastelLavender.copy(alpha = 0.65f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Private Study Documents (${documents.size})", style = MaterialTheme.typography.titleSmall)
                        AssistChip(
                            onClick = {
                                docPickerLauncher.launch(arrayOf("text/plain", "text/markdown", "application/pdf", "text/*"))
                            },
                            label = { Text("Upload File") },
                            leadingIcon = { Icon(Icons.Rounded.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    if (documents.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            documents.forEach { doc ->
                                val isSelected = selectedDocument?.id == doc.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onSelectDocument(if (isSelected) null else doc) },
                                    label = { Text("${doc.title} (${doc.chunkCount} chunks)", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete document",
                                            modifier = Modifier.size(16.dp).clickable { onDeleteDocument(doc.id) }
                                        )
                                    }
                                )
                            }
                        }
                    } else {
                        Text(
                            "Upload a .txt, .md, or .pdf file to ask grounded questions directly from your study notes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            // Past Conversation Switcher
            if (conversations.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = activeConversationId == null,
                        onClick = { onSelectConversation(null) },
                        label = { Text("New Session") }
                    )
                    conversations.take(6).forEach { conv ->
                        FilterChip(
                            selected = activeConversationId == conv.id,
                            onClick = { onSelectConversation(conv.id) },
                            label = { Text(conv.title.take(22), maxLines = 1) }
                        )
                    }
                }
            }

            errorMessage?.let {
                ErrorStateCard(it)
                Spacer(Modifier.height(6.dp))
            }

            // Chat Messages List
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty() && streamingReply == null) {
                    item {
                        Spacer(Modifier.height(12.dp))
                        EmptyStateCard(
                            title = "Ask Anything to A to AI",
                            description = "Get explanations tailored for ${profile.parsedRole.label}s, debug code, generate practice quizzes, or query your uploaded documents.",
                            icon = Icons.Rounded.AutoAwesome
                        )
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        ChatBubble(text = msg.text, isUser = msg.sender == "USER")
                    }
                    if (streamingReply != null) {
                        item {
                            ChatBubble(
                                text = streamingReply.ifBlank { "Thinking..." },
                                isUser = false
                            )
                        }
                    }
                }
            }

            // Quick Prompt Chips
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickPrompts.forEach { suggestion ->
                    AssistChip(
                        onClick = { promptInput = suggestion },
                        label = { Text(suggestion, maxLines = 1) }
                    )
                }
            }

            // Input Composer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptInput,
                    onValueChange = { promptInput = it },
                    placeholder = {
                        Text(
                            if (selectedDocument != null) "Ask about ${selectedDocument.title}..."
                            else "Ask A to AI a question..."
                        )
                    },
                    maxLines = 3,
                    modifier = Modifier.weight(1f).testTag("ai_prompt_input")
                )
                IconButton(
                    onClick = {
                        val toSend = promptInput
                        promptInput = ""
                        onSendMessage(toSend)
                    },
                    enabled = !isGenerating && promptInput.isNotBlank(),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (!isGenerating && promptInput.isNotBlank()) BrandIndigo else OutlineLavender)
                        .testTag("ai_send_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = PureWhite, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send to Ask A to AI", tint = PureWhite)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(text: String, isUser: Boolean) {
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            color = if (isUser) BrandIndigo else PureWhite,
            tonalElevation = if (isUser) 0.dp else 1.dp,
            border = if (isUser) null else androidx.compose.foundation.BorderStroke(1.dp, OutlineLavender),
            modifier = Modifier.widthIn(max = 580.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                if (!isUser) {
                    SoftStatusPill("Ask A to AI", SoftPurpleContainer, BrandIndigo)
                    Spacer(Modifier.height(6.dp))
                }
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUser) PureWhite else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

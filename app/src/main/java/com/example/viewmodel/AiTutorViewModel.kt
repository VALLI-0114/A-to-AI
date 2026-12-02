package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.DocumentTextExtractor
import com.example.data.AiRepository
import com.example.data.ExamDraftQuestion
import com.example.data.GeneratedLessonDraft
import com.example.model.AiConversation
import com.example.model.AiMessage
import com.example.model.UiState
import com.example.model.UserDocument
import com.example.model.UserRole
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class AiTutorViewModel(
    private val currentUserId: String,
    private val aiRepo: AiRepository
) : ViewModel() {

    val documentsState: StateFlow<UiState<List<UserDocument>>> =
        aiRepo.observeDocuments(currentUserId)
            .map<List<UserDocument>, UiState<List<UserDocument>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).message ?: "Failed to load documents"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val conversationsState: StateFlow<UiState<List<AiConversation>>> =
        aiRepo.observeConversations(currentUserId)
            .map<List<AiConversation>, UiState<List<AiConversation>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).message ?: "Failed to load conversations"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val messagesState: StateFlow<UiState<List<AiMessage>>> =
        _activeConversationId.flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else aiRepo.observeMessages(currentUserId, cid)
        }.map<List<AiMessage>, UiState<List<AiMessage>>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                emit(UiState.Error((fsErr ?: error).message ?: "Failed to load messages"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _selectedDocument = MutableStateFlow<UserDocument?>(null)
    val selectedDocument: StateFlow<UserDocument?> = _selectedDocument.asStateFlow()

    private val _streamingReply = MutableStateFlow<String?>(null)
    val streamingReply: StateFlow<String?> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _courseContext = MutableStateFlow("")
    val courseContext: StateFlow<String> = _courseContext.asStateFlow()

    fun setCourseContext(contextText: String) {
        _courseContext.value = contextText
    }

    fun selectConversation(conversationId: String?) {
        _activeConversationId.value = conversationId
    }

    fun selectDocument(document: UserDocument?) {
        _selectedDocument.value = document
    }

    fun clearError() {
        _aiError.value = null
    }

    fun uploadDocument(context: Context, uri: Uri, customTitle: String) {
        viewModelScope.launch {
            _isGenerating.value = true
            _aiError.value = null
            val extractedRes = withContext(Dispatchers.IO) {
                DocumentTextExtractor.extractFromUri(context, uri)
            }
            extractedRes.onFailure {
                _isGenerating.value = false
                _aiError.value = it.localizedMessage ?: "Failed to read document."
                return@launch
            }
            val extracted = extractedRes.getOrThrow()
            val saveRes = aiRepo.saveUploadedDocument(customTitle, extracted)
            _isGenerating.value = false
            saveRes.onSuccess { doc ->
                _selectedDocument.value = doc
            }
            saveRes.onFailure {
                _aiError.value = it.localizedMessage ?: "Failed to save document."
            }
        }
    }

    fun deleteDocument(docId: String) {
        viewModelScope.launch {
            if (_selectedDocument.value?.id == docId) {
                _selectedDocument.value = null
            }
            aiRepo.deleteDocument(docId)
        }
    }

    fun sendMessage(prompt: String, role: UserRole) {
        val trimmed = prompt.trim()
        if (trimmed.isBlank() || _isGenerating.value) return

        viewModelScope.launch {
            _isGenerating.value = true
            _aiError.value = null
            _streamingReply.value = ""

            var convId = _activeConversationId.value
            if (convId.isNullOrBlank()) {
                val created = aiRepo.createConversation(
                    title = trimmed.take(60),
                    roleContext = role.name,
                    documentId = _selectedDocument.value?.id
                )
                if (created.isFailure) {
                    _isGenerating.value = false
                    _streamingReply.value = null
                    _aiError.value = created.exceptionOrNull()?.localizedMessage ?: "Could not start AI session."
                    return@launch
                }
                convId = created.getOrThrow()
                _activeConversationId.value = convId
            }

            val currentMessages = (messagesState.value as? UiState.Success)?.data ?: emptyList()
            aiRepo.saveMessage(convId, "USER", trimmed)

            try {
                var finalText = ""
                aiRepo.streamAskAToAi(
                    userPrompt = trimmed,
                    role = role,
                    courseOrLessonContext = _courseContext.value,
                    selectedDocument = _selectedDocument.value,
                    history = currentMessages
                ).collect { partial ->
                    finalText = partial
                    _streamingReply.value = partial
                }
                if (finalText.isNotBlank()) {
                    aiRepo.saveMessage(convId, "AI", finalText)
                }
                _streamingReply.value = null
                _isGenerating.value = false
            } catch (e: CancellationException) {
                _streamingReply.value = null
                _isGenerating.value = false
                throw e
            } catch (e: Exception) {
                _streamingReply.value = null
                _isGenerating.value = false
                _aiError.value = e.localizedMessage ?: "Ask A to AI failed to respond. Please try again."
            }
        }
    }

    fun generateExamQuestionsDraft(
        topic: String,
        level: String,
        count: Int,
        onResult: (List<ExamDraftQuestion>) -> Unit
    ) {
        viewModelScope.launch {
            _isGenerating.value = true
            _aiError.value = null
            val res = aiRepo.generateDraftExamQuestions(topic, level, count)
            _isGenerating.value = false
            res.onSuccess(onResult)
            res.onFailure { _aiError.value = it.localizedMessage ?: "Failed to generate exam questions." }
        }
    }

    fun generateLessonDraft(
        courseTitle: String,
        topic: String,
        level: String,
        onResult: (GeneratedLessonDraft) -> Unit
    ) {
        viewModelScope.launch {
            _isGenerating.value = true
            _aiError.value = null
            val res = aiRepo.generateLessonDraft(courseTitle, topic, level)
            _isGenerating.value = false
            res.onSuccess(onResult)
            res.onFailure { _aiError.value = it.localizedMessage ?: "Failed to generate lesson draft." }
        }
    }
}

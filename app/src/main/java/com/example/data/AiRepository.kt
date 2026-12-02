package com.example.data

import android.util.Log
import com.example.core.DocumentTextExtractor
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.model.AiConversation
import com.example.model.AiMessage
import com.example.model.ExamQuestion
import com.example.model.ExamQuestionAnswerKey
import com.example.model.QuestionType
import com.example.model.UserDocument
import com.example.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

data class GeneratedLessonDraft(
    val summary: String,
    val content: String,
    val simpleAnalogies: String,
    val codeSnippet: String,
    val activityPrompt: String,
    val quizQuestion: String,
    val quizOptions: List<String>,
    val quizCorrectIndex: Int
)

class AiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    companion object {
        private const val TAG = "AiRepository"
        private const val DEFAULT_MODEL = "gemini-3.8-flash"
    }

    private val chatModel by lazy {
        Firebase.ai.generativeModel(DEFAULT_MODEL)
    }

    private val examQuestionsModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "prompt" to Schema.string("Clear academic question prompt"),
                            "type" to Schema.enumeration(
                                values = listOf("MCQ", "TRUE_FALSE", "SHORT_ANSWER", "DESCRIPTIVE"),
                                description = "Question type"
                            ),
                            "options" to Schema.array(
                                items = Schema.string(),
                                description = "Answer choices for MCQ or TRUE_FALSE; empty list for SHORT_ANSWER/DESCRIPTIVE"
                            ),
                            "correctIndex" to Schema.integer("Zero-based index of the correct option for MCQ or TRUE_FALSE"),
                            "expectedText" to Schema.string("Expected short answer keyword or grading rubric"),
                            "marks" to Schema.integer("Marks for this question")
                        )
                    ),
                    description = "Generated examination questions"
                )
            )
        )
        Firebase.ai.generativeModel(
            modelName = DEFAULT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private val lessonDraftModel by lazy {
        val schema = Schema.obj(
            properties = mapOf(
                "summary" to Schema.string("Concise 1-2 sentence lesson summary"),
                "content" to Schema.string("Well-structured lesson explanation"),
                "simpleAnalogies" to Schema.string("Relatable everyday analogy for school learners"),
                "codeSnippet" to Schema.string("Optional concise code or formula example"),
                "activityPrompt" to Schema.string("Hands-on practice activity prompt"),
                "quizQuestion" to Schema.string("Check-for-understanding question"),
                "quizOptions" to Schema.array(items = Schema.string(), description = "4 answer options"),
                "quizCorrectIndex" to Schema.integer("Zero-based index of the correct option")
            )
        )
        Firebase.ai.generativeModel(
            modelName = DEFAULT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
            }
        )
    }

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in with Google.")

    fun observeDocuments(uid: String): Flow<List<UserDocument>> = flow {
        val path = "users/$uid/documents"
        emitAll(
            db.collection("users").document(uid).collection("documents")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    fun observeConversations(uid: String): Flow<List<AiConversation>> = flow {
        val path = "users/$uid/ai_conversations"
        emitAll(
            db.collection("users").document(uid).collection("ai_conversations")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiConversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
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

    fun observeMessages(uid: String, conversationId: String): Flow<List<AiMessage>> = flow {
        val path = "users/$uid/ai_conversations/$conversationId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("ai_conversations").document(conversationId)
                .collection("messages")
                .snapshots()
                .map { snap ->
                    snap.toObjects(AiMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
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

    suspend fun saveUploadedDocument(
        title: String,
        extracted: DocumentTextExtractor.ExtractedDocument
    ): Result<UserDocument> {
        val uid = requireUserId()
        val docId = "doc_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$uid/documents/$docId"
        return try {
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { extracted.fileName }.take(140),
                "fileName" to extracted.fileName,
                "mimeType" to extracted.mimeType,
                "textPreview" to extracted.textPreview.take(1000),
                "chunkCount" to extracted.chunks.size.toLong(),
                "chunks" to extracted.chunks.take(35),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.document(path).set(payload).await()
            val saved = db.document(path).get().await()
                .toObject(UserDocument::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: throw IllegalStateException("Failed to save document.")
            Result.success(saved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDocument(docId: String): Result<Unit> {
        val uid = requireUserId()
        val path = "users/$uid/documents/$docId"
        return try {
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun createConversation(
        title: String,
        roleContext: String,
        documentId: String? = null
    ): Result<String> {
        val uid = requireUserId()
        val convId = "conv_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val path = "users/$uid/ai_conversations/$convId"
        return try {
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "title" to title.trim().ifBlank { "Ask A to AI Session" }.take(160),
                "roleContext" to roleContext.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!documentId.isNullOrBlank()) {
                payload["documentId"] = documentId.take(128)
            }
            db.document(path).set(payload).await()
            Result.success(convId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveMessage(conversationId: String, sender: String, text: String): Result<Unit> {
        val uid = requireUserId()
        val msgId = "msg_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
        val path = "users/$uid/ai_conversations/$conversationId/messages/$msgId"
        return try {
            val batch = db.batch()
            batch.set(
                db.document(path),
                mapOf(
                    "userId" to uid,
                    "sender" to sender,
                    "text" to text.take(24000),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(uid).collection("ai_conversations").document(conversationId),
                mapOf("updatedAt" to FieldValue.serverTimestamp())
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

    fun streamAskAToAi(
        userPrompt: String,
        role: UserRole,
        courseOrLessonContext: String,
        selectedDocument: UserDocument?,
        history: List<AiMessage>
    ): Flow<String> = flow {
        val roleDirective = when (role) {
            UserRole.SCHOOL_STUDENT ->
                "You are 'Ask A to AI', a friendly tutor for a School Student. Use simple, clear language, relatable everyday analogies, step-by-step explanations, and encouraging feedback. Avoid heavy jargon."
            UserRole.UNIVERSITY_STUDENT ->
                "You are 'Ask A to AI', an academic tutor for a University Student. Provide rigorous technical explanations, relevant mathematical formulas, algorithm complexity analysis, DSA insights, and clean code snippets where appropriate."
            UserRole.FACULTY ->
                "You are 'Ask A to AI', a pedagogical assistant for a Faculty Member. Help draft structured lessons, engaging activities, quizzes, examination questions, and clear student performance summaries."
        }

        val docContextBlock = if (selectedDocument != null) {
            val relevantChunks = DocumentTextExtractor.retrieveRelevantChunks(
                chunks = selectedDocument.chunks,
                query = userPrompt,
                topK = 5
            )
            val excerptText = if (relevantChunks.isNotEmpty()) {
                relevantChunks.joinToString("\n---\n")
            } else {
                selectedDocument.textPreview
            }
            """
            |GROUNDED DOCUMENT MODE:
            |Document Title: ${selectedDocument.title} (${selectedDocument.fileName})
            |Excerpts:
            |$excerptText
            |
            |STRICT GROUNDING RULE: Answer using the document excerpts above whenever applicable. If the answer is not present in the provided document excerpts, clearly state: "This information is not available in your uploaded document."
            """.trimMargin()
        } else {
            ""
        }

        val historyText = history.takeLast(6).joinToString("\n") { msg ->
            "${if (msg.sender == "USER") "User" else "Ask A to AI"}: ${msg.text.take(600)}"
        }

        val fullPrompt = buildString {
            appendLine(roleDirective)
            if (courseOrLessonContext.isNotBlank()) {
                appendLine("\nLearning Context:\n$courseOrLessonContext")
            }
            if (docContextBlock.isNotBlank()) {
                appendLine("\n$docContextBlock")
            }
            if (historyText.isNotBlank()) {
                appendLine("\nRecent Conversation:\n$historyText")
            }
            appendLine("\nUser Request: $userPrompt")
        }

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chatModel.generateContentStream(content { text(fullPrompt) }).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    accumulated.append(part)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Ask A to AI returned an empty response.")
        }
    }

    suspend fun generateDraftExamQuestions(
        topic: String,
        courseLevel: String,
        questionCount: Int = 5
    ): Result<List<ExamDraftQuestion>> {
        return try {
            val prompt = """
                Generate $questionCount high-quality examination questions on the topic "$topic" for academic level "$courseLevel".
                Include a mix of MCQ (4 options), TRUE_FALSE (2 options: ["True", "False"]), and SHORT_ANSWER (empty options list).
                Provide accurate correctIndex (0-based) for MCQ/TRUE_FALSE and concise expectedText for SHORT_ANSWER.
                Set marks to 5 for MCQ/SHORT_ANSWER and 2 for TRUE_FALSE.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                examQuestionsModel.generateContent(prompt)
            }
            val jsonText = response.text ?: throw IllegalStateException("AI returned empty response.")
            val root = JSONObject(jsonText)
            val arr = root.getJSONArray("questions")
            val list = mutableListOf<ExamDraftQuestion>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val type = QuestionType.fromRaw(obj.optString("type", "MCQ"))
                val optsArr = obj.optJSONArray("options")
                val opts = mutableListOf<String>()
                if (optsArr != null) {
                    for (j in 0 until optsArr.length()) {
                        opts.add(optsArr.getString(j))
                    }
                }
                val qId = "q_${i + 1}_${UUID.randomUUID().toString().take(4)}"
                val correctIdx = obj.optLong("correctIndex", 0L)
                val expectedText = obj.optString("expectedText", "")
                val marks = obj.optLong("marks", 5L).coerceIn(1L, 50L)

                val finalOpts = when (type) {
                    QuestionType.TRUE_FALSE -> listOf("True", "False")
                    QuestionType.MCQ, QuestionType.MSQ -> if (opts.size >= 2) opts else listOf("Option A", "Option B", "Option C", "Option D")
                    else -> emptyList()
                }
                val finalIndices = when (type) {
                    QuestionType.MCQ, QuestionType.TRUE_FALSE, QuestionType.MSQ ->
                        listOf(correctIdx.coerceIn(0L, (finalOpts.size - 1).coerceAtLeast(0).toLong()))
                    else -> emptyList()
                }

                list.add(
                    ExamDraftQuestion(
                        question = ExamQuestion(
                            questionId = qId,
                            prompt = obj.getString("prompt"),
                            type = type,
                            options = finalOpts,
                            marks = marks
                        ),
                        answerKey = ExamQuestionAnswerKey(
                            correctIndices = finalIndices,
                            expectedText = expectedText
                        )
                    )
                )
            }
            Result.success(list)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI exam generation timed out", e)
            Result.failure(IllegalStateException("AI generation timed out after 60 seconds. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI exam generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateLessonDraft(
        courseTitle: String,
        lessonTopic: String,
        academicLevel: String
    ): Result<GeneratedLessonDraft> {
        return try {
            val prompt = """
                Create a complete lesson draft for the course "$courseTitle" ($academicLevel level) on the topic "$lessonTopic".
                Include:
                - summary: concise 1-2 sentence overview
                - content: clear, structured educational notes
                - simpleAnalogies: an intuitive real-world analogy
                - codeSnippet: a short relevant formula or code snippet (or step-by-step worked example)
                - activityPrompt: a practical student exercise
                - quizQuestion: 1 multiple choice check question with 4 quizOptions and 0-based quizCorrectIndex.
            """.trimIndent()

            val response = withTimeout(60_000L) {
                lessonDraftModel.generateContent(prompt)
            }
            val jsonText = response.text ?: throw IllegalStateException("AI returned empty lesson draft.")
            val obj = JSONObject(jsonText)
            val optsArr = obj.optJSONArray("quizOptions")
            val opts = mutableListOf<String>()
            if (optsArr != null) {
                for (i in 0 until optsArr.length()) opts.add(optsArr.getString(i))
            }
            val safeOpts = if (opts.size >= 2) opts.take(4) else listOf("Choice A", "Choice B", "Choice C", "Choice D")
            Result.success(
                GeneratedLessonDraft(
                    summary = obj.optString("summary", ""),
                    content = obj.optString("content", ""),
                    simpleAnalogies = obj.optString("simpleAnalogies", ""),
                    codeSnippet = obj.optString("codeSnippet", ""),
                    activityPrompt = obj.optString("activityPrompt", ""),
                    quizQuestion = obj.optString("quizQuestion", ""),
                    quizOptions = safeOpts,
                    quizCorrectIndex = obj.optInt("quizCorrectIndex", 0).coerceIn(0, safeOpts.size - 1)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI lesson draft timed out", e)
            Result.failure(IllegalStateException("Lesson generation timed out after 60 seconds."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI lesson draft failed", e)
            Result.failure(e)
        }
    }
}

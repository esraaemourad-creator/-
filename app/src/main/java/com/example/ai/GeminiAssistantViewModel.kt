package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "GeminiAssistantVM"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
  "unavailable",
  "overloaded",
  "high demand",
  "resource exhausted",
  "resource_exhausted",
  "quota",
  "rate limit",
  "too many requests",
  "deadline exceeded",
)

data class ChatBubble(
  val id: String,
  val fromUser: Boolean,
  val text: String,
)

data class GeneratedQuizDraft(
  val prompt: String,
  val subject: String,
  val options: List<String>,
  val correctIndex: Int,
  val points: Int,
  val saved: Boolean = false,
)

data class GeneratedFlashcardDraft(
  val front: String,
  val back: String,
  val subject: String,
  val saved: Boolean = false,
)

sealed interface AiChatUiState {
  data object Idle : AiChatUiState
  data object Loading : AiChatUiState
  data class Streaming(val partialText: String) : AiChatUiState
  data class Error(val message: String) : AiChatUiState
}

sealed interface AiGeneratorUiState<out T> {
  data object Idle : AiGeneratorUiState<Nothing>
  data object Loading : AiGeneratorUiState<Nothing>
  data class Success<T>(val items: List<T>) : AiGeneratorUiState<T>
  data class Error(val message: String) : AiGeneratorUiState<Nothing>
}

class GeminiAssistantViewModel(
  private val role: AccountRole,
) : ViewModel() {

  private val systemPrompt: Content by lazy {
    val roleGuidance = if (role == AccountRole.TEACHER) {
      "أنت مساعد تعليمي ذكي للمعلم في منصة «التميز». ساعد المعلم باللغة العربية الفصحى المبسّطة في تحضير الدروس، ابتكار أنشطة صفية تفاعلية، صياغة أسئلة تقويم ومراجعة، واقتراح أساليب تحفيز للطلاب. اجعل إجاباتك منظمة ومختصرة وقابلة للتطبيق فوراً."
    } else {
      "أنت معلم ومساعد مذاكرة ذكي للطالب في منصة «التميز». ساعد الطالب باللغة العربية الواضحة والودودة في فهم الدروس خطوة بخطوة، تلخيص المفاهيم، تنظيم وقت المذاكرة، والتدريب على الأسئلة دون إعطاء إجابات غش مباشرة عند الطلب التعليمي. اجعل شرحك مشجّعاً وبسيطاً."
    }
    content { text(roleGuidance) }
  }

  private val quizSchema: Schema by lazy {
    Schema.obj(
      properties = mapOf(
        "questions" to Schema.array(
          items = Schema.obj(
            properties = mapOf(
              "prompt" to Schema.string(description = "Arabic multiple-choice question prompt"),
              "options" to Schema.array(
                items = Schema.string(),
                description = "Exactly 4 concise Arabic answer options",
              ),
              "correctIndex" to Schema.integer(description = "0-based index of the correct option (0..3)"),
              "points" to Schema.integer(description = "Suggested points between 1 and 10"),
            ),
          ),
          description = "List of generated multiple-choice questions",
        )
      )
    )
  }

  private val flashcardSchema: Schema by lazy {
    Schema.obj(
      properties = mapOf(
        "cards" to Schema.array(
          items = Schema.obj(
            properties = mapOf(
              "front" to Schema.string(description = "Concise Arabic question or term"),
              "back" to Schema.string(description = "Clear concise Arabic answer or explanation"),
            ),
          ),
          description = "List of generated study flashcards",
        )
      )
    )
  }

  private fun createChatModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = systemPrompt,
    )

  private fun createStructuredModel(
    modelName: String,
    level: ThinkingLevel,
    schema: Schema,
  ): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
          thinkingLevel = level
        }
      },
      systemInstruction = systemPrompt,
    )

  private val primaryChatModel by lazy {
    createChatModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackChatModel by lazy {
    createChatModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  private val primaryQuizModel by lazy {
    createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, quizSchema)
  }

  private val fallbackQuizModel by lazy {
    createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, quizSchema)
  }

  private val primaryFlashcardModel by lazy {
    createStructuredModel(PRIMARY_MODEL, ThinkingLevel.LOW, flashcardSchema)
  }

  private val fallbackFlashcardModel by lazy {
    createStructuredModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, flashcardSchema)
  }

  private val chatHistory = mutableListOf<Content>()
  private var messageCounter = 0

  private val _messages = MutableStateFlow<List<ChatBubble>>(emptyList())
  val messages: StateFlow<List<ChatBubble>> = _messages.asStateFlow()

  private val _chatState = MutableStateFlow<AiChatUiState>(AiChatUiState.Idle)
  val chatState: StateFlow<AiChatUiState> = _chatState.asStateFlow()

  private val _quizState = MutableStateFlow<AiGeneratorUiState<GeneratedQuizDraft>>(AiGeneratorUiState.Idle)
  val quizState: StateFlow<AiGeneratorUiState<GeneratedQuizDraft>> = _quizState.asStateFlow()

  private val _flashcardState = MutableStateFlow<AiGeneratorUiState<GeneratedFlashcardDraft>>(AiGeneratorUiState.Idle)
  val flashcardState: StateFlow<AiGeneratorUiState<GeneratedFlashcardDraft>> = _flashcardState.asStateFlow()

  private fun nextId(): String {
    messageCounter += 1
    return "msg_$messageCounter"
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) {
      return true
    }
    if (e is ServerException) {
      val message = e.message.orEmpty().lowercase()
      if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
    }
    return false
  }

  private suspend fun <T> runWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    block: suspend (GenerativeModel) -> T,
  ): T {
    try {
      return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      if (!isTransientAiFailure(e)) {
        throw e
      }
      Log.w(TAG, "Primary model hit transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  fun sendMessage(rawPrompt: String) {
    val prompt = rawPrompt.trim()
    if (prompt.isEmpty() || _chatState.value is AiChatUiState.Loading || _chatState.value is AiChatUiState.Streaming) {
      return
    }

    _messages.value = _messages.value + ChatBubble(id = nextId(), fromUser = true, text = prompt)
    _chatState.value = AiChatUiState.Loading

    viewModelScope.launch {
      try {
        val historySnapshot = chatHistory.toList()
        val replyText = runWithFallback(primaryChatModel, fallbackChatModel) { model ->
          _chatState.value = AiChatUiState.Loading
          val chat = model.startChat(history = historySnapshot)
          val accumulated = StringBuilder()
          chat.sendMessageStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
              accumulated.append(delta)
              _chatState.value = AiChatUiState.Streaming(accumulated.toString())
            }
          }
          accumulated.toString()
        }

        if (replyText.isNotBlank()) {
          chatHistory.add(content("user") { text(prompt) })
          chatHistory.add(content("model") { text(replyText) })
          _messages.value = _messages.value + ChatBubble(id = nextId(), fromUser = false, text = replyText)
          _chatState.value = AiChatUiState.Idle
        } else {
          _chatState.value = AiChatUiState.Error("لم يرجع النموذج أي نص. حاول إعادة صياغة سؤالك.")
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Chat timed out after fallback attempt", e)
        _chatState.value = AiChatUiState.Error("انتهت مهلة الاستجابة. يرجى المحاولة مرة أخرى.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Firebase AI chat failed", e)
        _chatState.value = AiChatUiState.Error(formatAiError(e))
      }
    }
  }

  fun clearChat() {
    chatHistory.clear()
    _messages.value = emptyList()
    _chatState.value = AiChatUiState.Idle
  }

  fun generateQuizQuestions(subject: String, topic: String, count: Int) {
    val cleanSubject = subject.trim().take(60)
    val cleanTopic = topic.trim().take(160)
    val safeCount = count.coerceIn(2, 5)
    if (cleanSubject.isBlank() || cleanTopic.isBlank()) {
      _quizState.value = AiGeneratorUiState.Error("أدخل المادة الدراسية وموضوع الدرس أولاً.")
      return
    }

    _quizState.value = AiGeneratorUiState.Loading
    viewModelScope.launch {
      try {
        val requestPrompt =
          "أنشئ $safeCount أسئلة اختيار من متعدد دقيقة باللغة العربية لمادة «$cleanSubject» حول موضوع «$cleanTopic». " +
            "لكل سؤال 4 خيارات واضحة ومختصرة، وحدد correctIndex من 0 إلى 3، واقترح points بين 1 و 10."

        val rawJson = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
          val buffer = StringBuilder()
          model.generateContentStream(requestPrompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
          }
          buffer.toString()
        }

        if (rawJson.isBlank()) {
          _quizState.value = AiGeneratorUiState.Error("لم يُرجع النموذج بيانات أسئلة.")
          return@launch
        }

        val root = JSONObject(rawJson)
        val array = root.getJSONArray("questions")
        val drafts = buildList {
          for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val promptText = item.optString("prompt").trim().take(300)
            val optsArr = item.optJSONArray("options") ?: continue
            val options = (0 until optsArr.length())
              .map { optsArr.optString(it).trim().take(120) }
              .filter { it.isNotBlank() }
              .take(4)
            if (promptText.isBlank() || options.size < 2) continue
            val correctIdx = item.optInt("correctIndex", 0).coerceIn(0, options.lastIndex)
            val pts = item.optInt("points", 5).coerceIn(1, 20)
            add(
              GeneratedQuizDraft(
                prompt = promptText,
                subject = cleanSubject,
                options = options,
                correctIndex = correctIdx,
                points = pts,
              )
            )
          }
        }

        if (drafts.isEmpty()) {
          _quizState.value = AiGeneratorUiState.Error("تعذر استخراج أسئلة صالحة، حاول تحديد الموضوع أكثر.")
        } else {
          _quizState.value = AiGeneratorUiState.Success(drafts)
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Quiz generation timed out after fallback", e)
        _quizState.value = AiGeneratorUiState.Error("انتهت مهلة توليد الأسئلة. يرجى المحاولة مرة أخرى.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Quiz generation failed", e)
        _quizState.value = AiGeneratorUiState.Error(formatAiError(e))
      }
    }
  }

  fun markQuizSaved(index: Int) {
    val current = _quizState.value as? AiGeneratorUiState.Success ?: return
    _quizState.value = AiGeneratorUiState.Success(
      current.items.mapIndexed { idx, item ->
        if (idx == index) item.copy(saved = true) else item
      }
    )
  }

  fun generateFlashcards(subject: String, topic: String, count: Int) {
    val cleanSubject = subject.trim().take(60)
    val cleanTopic = topic.trim().take(160)
    val safeCount = count.coerceIn(2, 5)
    if (cleanSubject.isBlank() || cleanTopic.isBlank()) {
      _flashcardState.value = AiGeneratorUiState.Error("أدخل المادة الدراسية وموضوع المراجعة أولاً.")
      return
    }

    _flashcardState.value = AiGeneratorUiState.Loading
    viewModelScope.launch {
      try {
        val requestPrompt =
          "أنشئ $safeCount بطاقات مراجعة تعليمية باللغة العربية لمادة «$cleanSubject» حول موضوع «$cleanTopic». " +
            "كل بطاقة تحتوي على front (سؤال أو مصطلح قصير واضح) و back (إجابة أو شرح مختصر ودقيق)."

        val rawJson = runWithFallback(primaryFlashcardModel, fallbackFlashcardModel) { model ->
          val buffer = StringBuilder()
          model.generateContentStream(requestPrompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
          }
          buffer.toString()
        }

        if (rawJson.isBlank()) {
          _flashcardState.value = AiGeneratorUiState.Error("لم يُرجع النموذج بطاقات مراجعة.")
          return@launch
        }

        val root = JSONObject(rawJson)
        val array = root.getJSONArray("cards")
        val drafts = buildList {
          for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val front = item.optString("front").trim().take(200)
            val back = item.optString("back").trim().take(300)
            if (front.isNotBlank() && back.isNotBlank()) {
              add(GeneratedFlashcardDraft(front = front, back = back, subject = cleanSubject))
            }
          }
        }

        if (drafts.isEmpty()) {
          _flashcardState.value = AiGeneratorUiState.Error("تعذر استخراج بطاقات صالحة، جرّب موضوعاً أوضح.")
        } else {
          _flashcardState.value = AiGeneratorUiState.Success(drafts)
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Flashcard generation timed out after fallback", e)
        _flashcardState.value = AiGeneratorUiState.Error("انتهت مهلة توليد البطاقات. يرجى المحاولة مرة أخرى.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Flashcard generation failed", e)
        _flashcardState.value = AiGeneratorUiState.Error(formatAiError(e))
      }
    }
  }

  fun markFlashcardSaved(index: Int) {
    val current = _flashcardState.value as? AiGeneratorUiState.Success ?: return
    _flashcardState.value = AiGeneratorUiState.Success(
      current.items.mapIndexed { idx, item ->
        if (idx == index) item.copy(saved = true) else item
      }
    )
  }

  private fun formatAiError(error: Exception): String {
    val raw = error.localizedMessage.orEmpty()
    val lower = raw.lowercase()
    return when {
      "app check" in lower || "403" in lower ->
        "تعذر التحقق من أمان التطبيق (App Check / HTTP 403): ${raw.ifBlank { "تحقق من إعداد Firebase AI Logic." }}"
      "429" in lower || "quota" in lower ->
        "تم بلوغ حد الاستخدام المؤقت. يرجى الانتظار قليلاً ثم المحاولة مرة أخرى."
      raw.isNotBlank() -> raw
      else -> "تعذر الاتصال بمساعد Gemini. يرجى المحاولة مرة أخرى."
    }
  }
}

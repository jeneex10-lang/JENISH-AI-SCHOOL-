package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GoogleAuthManager
import com.example.data.JenishAiService
import com.example.data.JenishAiTaskState
import com.example.data.JenishCallEntry
import com.example.data.JenishCallLanguage
import com.example.data.JenishCallRepository
import com.example.data.JenishCallStatus
import com.example.data.JenishChatTurn
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "JenishAiViewModel"

@OptIn(ExperimentalCoroutinesApi::class)
class JenishAiViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = JenishCallRepository(application)
  private val aiService = JenishAiService()

  val allCalls: StateFlow<List<JenishCallEntry>> =
    GoogleAuthManager.authStateFlow
      .flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else repository.allCalls.catch { emit(emptyList()) }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  private val _taskState = MutableStateFlow<JenishAiTaskState>(JenishAiTaskState.Idle)
  val taskState: StateFlow<JenishAiTaskState> = _taskState.asStateFlow()

  private val _statusMessage = MutableStateFlow<String?>(null)
  val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

  private val _chatTurns = MutableStateFlow<List<JenishChatTurn>>(emptyList())
  val chatTurns: StateFlow<List<JenishChatTurn>> = _chatTurns.asStateFlow()

  private val _activeCallDocId = MutableStateFlow<String?>(null)
  val activeCallDocId: StateFlow<String?> = _activeCallDocId.asStateFlow()

  private val _autoQueueActive = MutableStateFlow(false)
  val autoQueueActive: StateFlow<Boolean> = _autoQueueActive.asStateFlow()

  private val _lastSpokenText = MutableStateFlow<String?>(null)
  val lastSpokenText: StateFlow<String?> = _lastSpokenText.asStateFlow()

  fun clearMessages() {
    _statusMessage.value = null
    if (_taskState.value is JenishAiTaskState.Error) {
      _taskState.value = JenishAiTaskState.Idle
    }
  }

  fun consumeSpokenText() {
    _lastSpokenText.value = null
  }

  fun setActiveCall(call: JenishCallEntry?) {
    _activeCallDocId.value = call?.docId
    _chatTurns.value =
      if (call == null) {
        emptyList()
      } else {
        parseTranscript(call.transcript).ifEmpty {
          if (call.aiScript.isNotBlank()) listOf(JenishChatTurn(isFromJenish = true, text = call.aiScript))
          else emptyList()
        }
      }
  }

  fun stopAutoQueue() {
    _autoQueueActive.value = false
  }

  fun startAutoQueue() {
    val next = allCalls.value.firstOrNull { it.status == JenishCallStatus.QUEUED.wireValue }
    if (next == null) {
      _statusMessage.value = "All contacts in the queue have already been processed."
      return
    }
    _autoQueueActive.value = true
    setActiveCall(next)
  }

  fun addContactAndGenerateScript(
    contactName: String,
    phoneNumber: String,
    topic: String,
    language: JenishCallLanguage,
    onAdded: () -> Unit = {},
  ) {
    val cleanName = contactName.trim()
    val cleanPhone = phoneNumber.trim()
    val cleanTopic = topic.trim()

    if (cleanName.isEmpty()) {
      _taskState.value = JenishAiTaskState.Error("Please enter the person's name.")
      return
    }
    if (cleanPhone.length < 5) {
      _taskState.value = JenishAiTaskState.Error("Please enter a valid phone number.")
      return
    }
    if (cleanTopic.isEmpty()) {
      _taskState.value = JenishAiTaskState.Error("Please enter what JENISH AI should talk about.")
      return
    }

    viewModelScope.launch {
      _taskState.value = JenishAiTaskState.Working("JENISH AI is preparing script for $cleanName...")
      try {
        val generatedScript =
          aiService.generateCallScriptStream(
            contactName = cleanName,
            topic = cleanTopic,
            language = language,
            onStreamingText = { partial ->
              _taskState.value = JenishAiTaskState.Streaming(partial)
            },
          )
        if (generatedScript.isBlank()) {
          _taskState.value = JenishAiTaskState.Error("JENISH AI returned an empty script. Please retry.")
          return@launch
        }

        val saved =
          repository.createCall(
            contactName = cleanName,
            phoneNumber = cleanPhone,
            topic = cleanTopic,
            language = language,
            aiScript = generatedScript,
          )
        saved.onSuccess { entry ->
          _taskState.value = JenishAiTaskState.Idle
          _statusMessage.value = "Added $cleanName to TALK TO JENISH queue."
          setActiveCall(entry)
          onAdded()
        }.onFailure { err ->
          _taskState.value = JenishAiTaskState.Error(err.localizedMessage ?: "Failed to save contact.")
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Script generation timed out", e)
        _taskState.value = JenishAiTaskState.Error("JENISH AI timed out. Please check internet and retry.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Failed to generate JENISH AI script", e)
        _taskState.value =
          JenishAiTaskState.Error(e.localizedMessage ?: "JENISH AI could not generate script.")
      }
    }
  }

  fun regenerateScriptForCall(call: JenishCallEntry) {
    val language = JenishCallLanguage.fromWireValue(call.language)
    viewModelScope.launch {
      _taskState.value = JenishAiTaskState.Working("Refreshing script for ${call.contactName}...")
      try {
        val script =
          aiService.generateCallScriptStream(
            contactName = call.contactName,
            topic = call.topic,
            language = language,
            onStreamingText = { partial -> _taskState.value = JenishAiTaskState.Streaming(partial) },
          )
        if (script.isNotBlank()) {
          repository.updateCallFields(call.docId, mapOf("aiScript" to script.take(3000)))
          _lastSpokenText.value = script
          _statusMessage.value = "Script updated for ${call.contactName}."
        }
        _taskState.value = JenishAiTaskState.Idle
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Script refresh timed out", e)
        _taskState.value = JenishAiTaskState.Error("Request timed out. Please try again.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Failed to refresh script", e)
        _taskState.value = JenishAiTaskState.Error(e.localizedMessage ?: "Failed to refresh script.")
      }
    }
  }

  fun markDialing(call: JenishCallEntry) {
    setActiveCall(call)
    viewModelScope.launch {
      repository.updateCallFields(call.docId, mapOf("status" to JenishCallStatus.DIALING.wireValue))
    }
  }

  fun markNoAnswerAndAdvance(call: JenishCallEntry) {
    viewModelScope.launch {
      repository.updateCallFields(
        call.docId,
        mapOf(
          "status" to JenishCallStatus.NO_ANSWER.wireValue,
          "aiSummary" to "Did not answer the call.",
          "sentiment" to "Neutral",
        ),
      )
      _statusMessage.value = "${call.contactName} marked as No Answer."
      advanceQueueIfNeeded(excludingDocId = call.docId)
    }
  }

  fun saveReplyWithAiSummary(call: JenishCallEntry, rawReply: String) {
    val cleanReply = rawReply.trim()
    if (cleanReply.isEmpty()) {
      _taskState.value = JenishAiTaskState.Error("Please enter or speak what ${call.contactName} answered.")
      return
    }
    val language = JenishCallLanguage.fromWireValue(call.language)
    viewModelScope.launch {
      _taskState.value = JenishAiTaskState.Working("JENISH AI is summarizing ${call.contactName}'s reply...")
      try {
        val summaryResult =
          aiService.summarizeReply(
            contactName = call.contactName,
            topic = call.topic,
            replyText = cleanReply,
            language = language,
          )
        val updatedTranscript =
          (_chatTurns.value + JenishChatTurn(isFromJenish = false, text = cleanReply))
            .let(::serializeTranscript)
            .take(6000)

        val updateRes =
          repository.updateCallFields(
            call.docId,
            mapOf(
              "status" to JenishCallStatus.COMPLETED.wireValue,
              "replyText" to cleanReply.take(2000),
              "aiSummary" to summaryResult.summary.take(1000),
              "sentiment" to summaryResult.sentiment,
              "transcript" to updatedTranscript,
            ),
          )
        updateRes.onSuccess {
          _taskState.value = JenishAiTaskState.Idle
          _statusMessage.value = "Saved ${call.contactName}'s answer!"
          advanceQueueIfNeeded(excludingDocId = call.docId)
        }.onFailure { err ->
          _taskState.value = JenishAiTaskState.Error(err.localizedMessage ?: "Failed to save answer.")
        }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Reply summary timed out", e)
        _taskState.value = JenishAiTaskState.Error("Summary timed out. Please retry.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Failed to summarize reply", e)
        _taskState.value = JenishAiTaskState.Error(e.localizedMessage ?: "AI summary failed.")
      }
    }
  }

  fun sendVoiceChatReply(call: JenishCallEntry, userMessage: String) {
    val clean = userMessage.trim()
    if (clean.isEmpty()) return
    val language = JenishCallLanguage.fromWireValue(call.language)
    val updatedHistory = _chatTurns.value + JenishChatTurn(isFromJenish = false, text = clean)
    _chatTurns.value = updatedHistory

    viewModelScope.launch {
      _taskState.value = JenishAiTaskState.Working("JENISH AI is replying...")
      try {
        val aiReply =
          aiService.converseStream(
            contactName = call.contactName,
            topic = call.topic,
            language = language,
            history = updatedHistory.dropLast(1),
            userMessage = clean,
            onStreamingText = { partial -> _taskState.value = JenishAiTaskState.Streaming(partial) },
          )
        if (aiReply.isNotBlank()) {
          val finalTurns = updatedHistory + JenishChatTurn(isFromJenish = true, text = aiReply)
          _chatTurns.value = finalTurns
          _lastSpokenText.value = aiReply
          repository.updateCallFields(
            call.docId,
            mapOf(
              "transcript" to serializeTranscript(finalTurns).take(6000),
              "replyText" to clean.take(2000),
            ),
          )
        }
        _taskState.value = JenishAiTaskState.Idle
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "Voice chat timed out", e)
        _taskState.value = JenishAiTaskState.Error("JENISH AI timed out. Please retry.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "Voice chat failed", e)
        _taskState.value = JenishAiTaskState.Error(e.localizedMessage ?: "JENISH AI failed to respond.")
      }
    }
  }

  fun deleteCall(call: JenishCallEntry) {
    viewModelScope.launch {
      repository.deleteCall(call.docId).onSuccess {
        if (_activeCallDocId.value == call.docId) {
          setActiveCall(null)
        }
        _statusMessage.value = "Removed ${call.contactName}."
      }.onFailure { err ->
        _taskState.value = JenishAiTaskState.Error(err.localizedMessage ?: "Could not delete entry.")
      }
    }
  }

  private fun advanceQueueIfNeeded(excludingDocId: String) {
    if (!_autoQueueActive.value) return
    val next =
      allCalls.value.firstOrNull {
        it.docId != excludingDocId && it.status == JenishCallStatus.QUEUED.wireValue
      }
    if (next != null) {
      setActiveCall(next)
      _statusMessage.value = "Next up: ${next.contactName} (${next.phoneNumber})"
    } else {
      _autoQueueActive.value = false
      _statusMessage.value = "All contacts in queue completed!"
    }
  }

  private fun serializeTranscript(turns: List<JenishChatTurn>): String =
    turns.joinToString("\n") { turn ->
      val speaker = if (turn.isFromJenish) "JENISH AI" else "REPLY"
      "$speaker: ${turn.text.replace('\n', ' ').trim()}"
    }

  private fun parseTranscript(raw: String): List<JenishChatTurn> {
    if (raw.isBlank()) return emptyList()
    return raw.lines().mapNotNull { line ->
      val trimmed = line.trim()
      when {
        trimmed.startsWith("JENISH AI:") ->
          JenishChatTurn(isFromJenish = true, text = trimmed.removePrefix("JENISH AI:").trim())
        trimmed.startsWith("REPLY:") ->
          JenishChatTurn(isFromJenish = false, text = trimmed.removePrefix("REPLY:").trim())
        else -> null
      }
    }
  }
}

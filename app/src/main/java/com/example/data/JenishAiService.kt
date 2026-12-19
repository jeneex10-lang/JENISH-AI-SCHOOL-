package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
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
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "JenishAiService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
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

class JenishAiService {

  private fun systemPrompt() = content {
    text(
      "You are JENISH AI, the polite, clear, and helpful voice calling assistant for " +
        "BARAVALA AI SCHOOL (BARAVALA BAVAL PRI SCHOOL). Always speak naturally, respectfully, " +
        "and concisely as if talking on a real phone call. Never mention internal AI model names."
    )
  }

  private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = systemPrompt(),
      generationConfig =
        generationConfig {
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primaryTextModel by lazy {
    createTextModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackTextModel by lazy {
    createTextModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  private val summarySchema =
    Schema.obj(
      properties =
        mapOf(
          "summary" to
            Schema.string(
              description =
                "Short 1-2 sentence summary of what the person answered, ready to show beside their name."
            ),
          "sentiment" to
            Schema.enumeration(
              values = listOf("Positive", "Neutral", "Action Needed"),
              description = "Tone or follow-up category of the person's answer.",
            ),
        )
    )

  private fun createSummaryModel(modelName: String, level: ThinkingLevel): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      systemInstruction = systemPrompt(),
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = summarySchema
          maxOutputTokens = 4096
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

  private val primarySummaryModel by lazy {
    createSummaryModel(PRIMARY_MODEL, ThinkingLevel.LOW)
  }

  private val fallbackSummaryModel by lazy {
    createSummaryModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
  }

  private fun isTransientAiFailure(e: Exception): Boolean {
    if (e is RequestTimeoutException || e is QuotaExceededException) return true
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
      if (!isTransientAiFailure(e)) throw e
      Log.w(TAG, "Primary model hit transient failure; falling back", e)
    }
    return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
  }

  suspend fun generateCallScriptStream(
    contactName: String,
    topic: String,
    language: JenishCallLanguage,
    onStreamingText: (String) -> Unit,
  ): String {
    val prompt =
      """
      Write a natural, polite phone call script in ${language.wireValue} for JENISH AI calling "$contactName".
      Topic / Message to communicate: "$topic"

      Requirements:
      - Start with a respectful greeting addressing $contactName by name.
      - Introduce yourself as "JENISH AI" calling from Baravala Baval Primary School.
      - Clearly convey the exact message/topic in 2 to 4 short spoken sentences.
      - End with a polite question asking for their confirmation or reply.
      - Output ONLY the spoken script text without markdown bullets, quotes, or stage directions.
      """.trimIndent()

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
          onStreamingText(buffer.toString())
        }
      }
      buffer.toString().trim()
    }
  }

  suspend fun summarizeReply(
    contactName: String,
    topic: String,
    replyText: String,
    language: JenishCallLanguage,
  ): JenishAiSummaryResult {
    val prompt =
      """
      A call was made to "$contactName" about: "$topic".
      "$contactName" replied: "$replyText"

      Summarize what "$contactName" answered in ${language.wireValue} (1 short clear sentence) and classify sentiment as exactly one of: Positive, Neutral, or Action Needed.
      """.trimIndent()

    val jsonString =
      runWithFallback(primarySummaryModel, fallbackSummaryModel) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
          val delta = chunk.text
          if (!delta.isNullOrEmpty()) buffer.append(delta)
        }
        buffer.toString().trim()
      }

    if (jsonString.isBlank()) {
      throw IllegalStateException("AI returned an empty summary.")
    }

    val obj = JSONObject(jsonString)
    val summary = obj.optString("summary").trim().ifEmpty { replyText.take(180) }
    val rawSentiment = obj.optString("sentiment").trim()
    val sentiment =
      when (rawSentiment) {
        "Positive", "Neutral", "Action Needed" -> rawSentiment
        else -> "Neutral"
      }
    return JenishAiSummaryResult(summary = summary, sentiment = sentiment)
  }

  suspend fun converseStream(
    contactName: String,
    topic: String,
    language: JenishCallLanguage,
    history: List<JenishChatTurn>,
    userMessage: String,
    onStreamingText: (String) -> Unit,
  ): String {
    val seedContext =
      listOf(
        content("user") {
          text(
            "Call context: You are JENISH AI speaking with $contactName in ${language.wireValue} " +
              "about: $topic. Reply in 1 to 3 short spoken sentences, politely and clearly."
          )
        },
        content("model") {
          text("Understood. I will speak politely with $contactName in ${language.wireValue}.")
        },
      )
    val mappedHistory =
      seedContext +
        history.takeLast(10).map { turn ->
          content(if (turn.isFromJenish) "model" else "user") { text(turn.text) }
        }

    return runWithFallback(primaryTextModel, fallbackTextModel) { model ->
      val chat = model.startChat(history = mappedHistory)
      val buffer = StringBuilder()
      chat.sendMessageStream(userMessage).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
          onStreamingText(buffer.toString())
        }
      }
      buffer.toString().trim()
    }
  }
}

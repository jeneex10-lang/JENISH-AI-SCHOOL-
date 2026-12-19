package com.example.data

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

enum class JenishCallLanguage(val wireValue: String, val displayLabel: String, val bcp47Tag: String) {
  GUJARATI("Gujarati", "ગુજરાતી", "gu-IN"),
  HINDI("Hindi", "हिन्दी", "hi-IN"),
  ENGLISH("English", "English", "en-IN");

  companion object {
    fun fromWireValue(value: String): JenishCallLanguage =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: GUJARATI
  }
}

enum class JenishCallStatus(val wireValue: String, val label: String) {
  QUEUED("QUEUED", "Queued"),
  DIALING("DIALING", "Calling"),
  COMPLETED("COMPLETED", "Answered"),
  NO_ANSWER("NO_ANSWER", "No Answer");

  companion object {
    fun fromWireValue(value: String): JenishCallStatus =
      entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: QUEUED
  }
}

@Keep
@IgnoreExtraProperties
data class JenishCallEntry(
  val docId: String = "",
  val contactName: String = "",
  val phoneNumber: String = "",
  val topic: String = "",
  val language: String = JenishCallLanguage.GUJARATI.wireValue,
  val aiScript: String = "",
  val status: String = JenishCallStatus.QUEUED.wireValue,
  val replyText: String = "",
  val aiSummary: String = "",
  val sentiment: String = "Pending",
  val transcript: String = "",
  val createdAtMillis: Long = 0L,
  val createdByUid: String = "",
)

data class JenishAiSummaryResult(
  val summary: String,
  val sentiment: String,
)

data class JenishChatTurn(
  val isFromJenish: Boolean,
  val text: String,
)

sealed interface JenishAiTaskState {
  data object Idle : JenishAiTaskState
  data class Working(val label: String) : JenishAiTaskState
  data class Streaming(val text: String) : JenishAiTaskState
  data class Error(val message: String) : JenishAiTaskState
}

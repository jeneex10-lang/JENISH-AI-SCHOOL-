package com.example.data

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class JenishCallRepository(context: Context) {
  private val db = FirestoreClientProvider.getFirestore(context)
  private val callsRef get() = db?.collection("jenish_ai_calls")

  val allCalls: Flow<List<JenishCallEntry>> =
    callsRef?.let { ref ->
      observeSchoolQuery(
          query = ref.whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID),
          path = "jenish_ai_calls",
          mapper = ::docToCall,
        )
        .map { list -> list.sortedByDescending { it.createdAtMillis } }
    } ?: flowOf(emptyList())

  private fun currentUid(): String? = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()

  private fun docToCall(doc: DocumentSnapshot): JenishCallEntry =
    JenishCallEntry(
      docId = doc.id,
      contactName = doc.estimateString("contactName"),
      phoneNumber = doc.estimateString("phoneNumber"),
      topic = doc.estimateString("topic"),
      language = doc.estimateString("language", JenishCallLanguage.GUJARATI.wireValue),
      aiScript = doc.estimateString("aiScript"),
      status = doc.estimateString("status", JenishCallStatus.QUEUED.wireValue),
      replyText = doc.estimateString("replyText"),
      aiSummary = doc.estimateString("aiSummary"),
      sentiment = doc.estimateString("sentiment", "Pending"),
      transcript = doc.estimateString("transcript"),
      createdAtMillis = doc.estimateLong("createdAtMillis"),
      createdByUid = doc.estimateString("createdByUid"),
    )

  suspend fun createCall(
    contactName: String,
    phoneNumber: String,
    topic: String,
    language: JenishCallLanguage,
    aiScript: String,
  ): Result<JenishCallEntry> {
    val ref = callsRef ?: return Result.failure(IllegalStateException("Cloud database is not configured."))
    val uid = currentUid() ?: return Result.failure(IllegalStateException("Sign in with Google first."))
    val now = System.currentTimeMillis()
    val safeName = contactName.trim().take(100)
    val safePhone = phoneNumber.trim().take(30)
    val safeTopic = topic.trim().take(1000)
    val safeScript = aiScript.trim().take(3000)
    val docRef = ref.document()

    val payload =
      mapOf(
        "schoolId" to SchoolConstants.SCHOOL_ID,
        "contactName" to safeName,
        "phoneNumber" to safePhone,
        "topic" to safeTopic,
        "language" to language.wireValue,
        "aiScript" to safeScript,
        "status" to JenishCallStatus.QUEUED.wireValue,
        "replyText" to "",
        "aiSummary" to "",
        "sentiment" to "Pending",
        "transcript" to "",
        "createdAtMillis" to now,
        "createdByUid" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )

    return try {
      docRef.set(payload).await()
      Result.success(
        JenishCallEntry(
          docId = docRef.id,
          contactName = safeName,
          phoneNumber = safePhone,
          topic = safeTopic,
          language = language.wireValue,
          aiScript = safeScript,
          status = JenishCallStatus.QUEUED.wireValue,
          sentiment = "Pending",
          createdAtMillis = now,
          createdByUid = uid,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "jenish_ai_calls/${docRef.id}")
      Result.failure(e)
    }
  }

  suspend fun updateCallFields(
    docId: String,
    updates: Map<String, Any>,
  ): Result<Unit> {
    val ref = callsRef ?: return Result.failure(IllegalStateException("Cloud database is not configured."))
    if (currentUid() == null) return Result.failure(IllegalStateException("Sign in with Google first."))
    val safeUpdates = updates.toMutableMap().apply { put("updatedAt", FieldValue.serverTimestamp()) }
    return try {
      ref.document(docId).update(safeUpdates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "jenish_ai_calls/$docId")
      Result.failure(e)
    }
  }

  suspend fun deleteCall(docId: String): Result<Unit> {
    val ref = callsRef ?: return Result.failure(IllegalStateException("Cloud database is not configured."))
    if (currentUid() == null) return Result.failure(IllegalStateException("Sign in with Google first."))
    return try {
      ref.document(docId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "jenish_ai_calls/$docId")
      Result.failure(e)
    }
  }
}

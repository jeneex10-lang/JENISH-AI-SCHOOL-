package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import org.json.JSONObject

enum class OperationType {
  CREATE,
  UPDATE,
  DELETE,
  GET,
  LIST,
  WRITE,
}

object FirestoreClientProvider {
  @Volatile private var instance: FirebaseFirestore? = null

  fun getFirestore(context: Context): FirebaseFirestore? {
    if (FirebaseApp.getApps(context).isEmpty()) return null
    return instance
      ?: synchronized(this) {
        instance
          ?: runCatching {
              FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            }
            .getOrNull()
            ?.also { instance = it }
      }
  }
}

fun handleFirestoreError(
  error: Exception,
  operationType: OperationType,
  path: String?,
): FirebaseFirestoreException? {
  if (error is CancellationException) throw error
  val currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
  val payload =
    JSONObject().apply {
      put("error", error.message ?: error.toString())
      put("operationType", operationType.name.lowercase())
      put("path", path ?: "")
      put(
        "authInfo",
        JSONObject().apply {
          put("userId", currentUser?.uid ?: JSONObject.NULL)
          put("email", currentUser?.email ?: JSONObject.NULL)
          put("emailVerified", currentUser?.isEmailVerified ?: false)
          put("providerCount", currentUser?.providerData?.size ?: 0)
        },
      )
    }
  Log.e("FirestoreError", payload.toString(), error)
  return error as? FirebaseFirestoreException
}

fun <T> observeSchoolQuery(
  query: Query,
  path: String,
  mapper: (DocumentSnapshot) -> T?,
): Flow<List<T>> = callbackFlow {
  val registration =
    query.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
      if (error != null) {
        handleFirestoreError(error, OperationType.LIST, path)
        close(error)
        return@addSnapshotListener
      }
      if (snapshot != null) {
        val mapped =
          snapshot.documents.mapNotNull { doc ->
            runCatching { mapper(doc) }.getOrNull()
          }
        trySend(mapped)
      }
    }
  awaitClose { registration.remove() }
}

internal fun DocumentSnapshot.estimateInt(key: String, default: Int = 0): Int =
  (get(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) as? Number)?.toInt() ?: default

internal fun DocumentSnapshot.estimateNullableInt(key: String): Int? =
  (get(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) as? Number)?.toInt()

internal fun DocumentSnapshot.estimateLong(key: String, default: Long = 0L): Long =
  (get(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) as? Number)?.toLong() ?: default

internal fun DocumentSnapshot.estimateString(key: String, default: String = ""): String =
  (get(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) as? String) ?: default

internal fun DocumentSnapshot.estimateNullableString(key: String): String? =
  get(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) as? String

internal fun DocumentSnapshot.estimateBool(key: String, default: Boolean = false): Boolean =
  (get(key, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) as? Boolean) ?: default

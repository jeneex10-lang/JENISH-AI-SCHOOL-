package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.NoCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

sealed interface GoogleAuthResult {
  data class Success(val user: FirebaseUser) : GoogleAuthResult
  data object Cancelled : GoogleAuthResult
  data class Error(val message: String) : GoogleAuthResult
}

tailrec fun Context?.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

object GoogleAuthManager {
  private val authScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  fun isFirebaseConfigured(context: Context): Boolean =
    FirebaseApp.getApps(context).isNotEmpty() && resolveWebClientId(context) != null

  private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
  }

  private fun authOrNull(): FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()

  val authStateFlow: StateFlow<FirebaseUser?> =
    callbackFlow {
        val firebaseAuth = authOrNull()
        if (firebaseAuth == null) {
          trySend(null)
          awaitClose {}
          return@callbackFlow
        }
        val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
        firebaseAuth.addAuthStateListener(listener)
        trySend(firebaseAuth.currentUser)
        awaitClose { firebaseAuth.removeAuthStateListener(listener) }
      }
      .stateIn(
        scope = authScope,
        started = SharingStarted.Eagerly,
        initialValue = authOrNull()?.currentUser,
      )

  suspend fun attemptAutoSignIn(context: Context): GoogleAuthResult {
    val firebaseAuth = authOrNull() ?: return GoogleAuthResult.Cancelled
    firebaseAuth.currentUser?.let { return GoogleAuthResult.Success(it) }
    val activity = context.findActivity() ?: return GoogleAuthResult.Cancelled
    val clientId = resolveWebClientId(context) ?: return GoogleAuthResult.Cancelled
    val credentialManager = CredentialManager.create(context)
    val googleIdOption =
      GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()

    return try {
      val result = credentialManager.getCredential(request = request, context = activity)
      signInWithGoogleCredential(result.credential)
    } catch (e: CancellationException) {
      throw e
    } catch (_: NoCredentialException) {
      GoogleAuthResult.Cancelled
    } catch (_: GetCredentialCancellationException) {
      GoogleAuthResult.Cancelled
    } catch (_: GetCredentialException) {
      GoogleAuthResult.Cancelled
    } catch (_: Exception) {
      GoogleAuthResult.Cancelled
    }
  }

  suspend fun signInWithGoogle(context: Context): GoogleAuthResult {
    if (authOrNull() == null) {
      return GoogleAuthResult.Error(
        "Firebase configuration (google-services.json) is missing in this build. Export APK from AI Studio or add GOOGLE_SERVICES_JSON secret in GitHub."
      )
    }
    val clientId =
      resolveWebClientId(context)
        ?: return GoogleAuthResult.Error(
          "Google Sign-In client ID (google-services.json) is missing in this build."
        )
    val activity =
      context.findActivity()
        ?: return GoogleAuthResult.Error("Unable to access activity window for Google Sign-In.")
    val credentialManager = CredentialManager.create(context)
    val signInOption = GetSignInWithGoogleOption.Builder(clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()

    return try {
      val result = credentialManager.getCredential(request = request, context = activity)
      signInWithGoogleCredential(result.credential)
    } catch (e: CancellationException) {
      throw e
    } catch (_: GetCredentialCancellationException) {
      GoogleAuthResult.Cancelled
    } catch (e: NoCredentialException) {
      GoogleAuthResult.Error("No Google account available on this device. Please add a Google account and try again.")
    } catch (e: GetCredentialException) {
      GoogleAuthResult.Error(e.errorMessage?.toString() ?: "Google Sign-In could not be completed.")
    } catch (e: Exception) {
      GoogleAuthResult.Error(e.localizedMessage ?: "Google Sign-In failed.")
    }
  }

  private suspend fun signInWithGoogleCredential(credential: androidx.credentials.Credential): GoogleAuthResult {
    if (credential !is CustomCredential || credential.type != GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
      return GoogleAuthResult.Error("Unsupported credential type returned.")
    }
    val firebaseAuth =
      authOrNull() ?: return GoogleAuthResult.Error("Firebase Auth is not initialized in this build.")
    return try {
      val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCredential = GoogleAuthProvider.getCredential(googleToken.idToken, null)
      val authResult = firebaseAuth.signInWithCredential(firebaseCredential).await()
      val user = authResult.user
      if (user != null) {
        GoogleAuthResult.Success(user)
      } else {
        GoogleAuthResult.Error("Firebase sign-in returned no user.")
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      GoogleAuthResult.Error(e.localizedMessage ?: "Failed to authenticate with Firebase.")
    }
  }

  suspend fun signOut(context: Context) {
    withContext(NonCancellable) {
      authOrNull()?.signOut()
      runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      }
    }
  }
}

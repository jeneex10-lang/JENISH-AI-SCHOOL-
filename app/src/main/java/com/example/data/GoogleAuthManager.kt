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
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.Firebase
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

  val authStateFlow: StateFlow<FirebaseUser?> =
    callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth -> trySend(firebaseAuth.currentUser) }
        Firebase.auth.addAuthStateListener(listener)
        trySend(Firebase.auth.currentUser)
        awaitClose { Firebase.auth.removeAuthStateListener(listener) }
      }
      .stateIn(
        scope = authScope,
        started = SharingStarted.Eagerly,
        initialValue = Firebase.auth.currentUser,
      )

  suspend fun attemptAutoSignIn(context: Context): GoogleAuthResult {
    Firebase.auth.currentUser?.let { return GoogleAuthResult.Success(it) }
    val activity = context.findActivity() ?: return GoogleAuthResult.Cancelled
    val clientId = context.getString(R.string.default_web_client_id)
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
    val activity =
      context.findActivity()
        ?: return GoogleAuthResult.Error("Unable to access activity window for Google Sign-In.")
    val clientId = context.getString(R.string.default_web_client_id)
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
    return try {
      val googleToken = GoogleIdTokenCredential.createFrom(credential.data)
      val firebaseCredential = GoogleAuthProvider.getCredential(googleToken.idToken, null)
      val authResult = Firebase.auth.signInWithCredential(firebaseCredential).await()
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
      Firebase.auth.signOut()
      runCatching {
        CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
      }
    }
  }
}

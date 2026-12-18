package com.example.data

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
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
import java.security.MessageDigest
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
  private const val TAG = "Auth"
  private const val EXPECTED_DEBUG_SHA1 = "DB:BC:AA:D9:B9:C5:9E:4B:4B:A1:3A:C8:9A:55:7D:EC:89:32:42:E9"
  private val authScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  fun isFirebaseConfigured(context: Context): Boolean =
    FirebaseApp.getApps(context).isNotEmpty() && resolveWebClientId(context) != null

  private fun resolveWebClientId(context: Context): String? {
    val resId = context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    return if (resId != 0) context.getString(resId).takeIf { it.isNotBlank() } else null
  }

  private fun authOrNull(): FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()

  @Suppress("DEPRECATION")
  fun getAppSigningSha1(context: Context): String? = runCatching {
    val pm = context.packageManager
    val certBytes =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        info.signingInfo?.apkContentsSigners?.firstOrNull()?.toByteArray()
      } else {
        val info = pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNATURES)
        info.signatures?.firstOrNull()?.toByteArray()
      } ?: return null
    val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
    digest.joinToString(":") { byte -> "%02X".format(byte) }
  }.getOrNull()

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
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In cancelled or dismissed: ${e.errorMessage}", e)
      val actualSha1 = getAppSigningSha1(context)
      if (actualSha1 != null && !actualSha1.equals(EXPECTED_DEBUG_SHA1, ignoreCase = true)) {
        GoogleAuthResult.Error(
          "APK signing SHA-1 mismatch!\n" +
            "This APK SHA-1: $actualSha1\n" +
            "Expected SHA-1: $EXPECTED_DEBUG_SHA1\n" +
            "Add DEBUG_KEYSTORE_BASE64 secret in GitHub or register this SHA-1 in Firebase Console."
        )
      } else {
        GoogleAuthResult.Error(
          "Google Sign-In did not complete (${e.errorMessage ?: "cancelled"}). " +
            "Try selecting your main Google account or check Google Play Services & internet. (SHA-1: ${actualSha1 ?: "unknown"})"
        )
      }
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No Google credential available", e)
      GoogleAuthResult.Error("No Google account available on this device. Please add a Google account and try again.")
    } catch (e: GetCredentialException) {
      Log.e(TAG, "Google Sign-In failed: type=${e.type}, message=${e.errorMessage}", e)
      val actualSha1 = getAppSigningSha1(context)
      GoogleAuthResult.Error(
        "${e.errorMessage ?: "Google Sign-In could not be completed."} (SHA-1: ${actualSha1 ?: "unknown"})"
      )
    } catch (e: Exception) {
      Log.e(TAG, "Google Sign-In unexpected error", e)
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
      Log.e(TAG, "Firebase signInWithCredential failed", e)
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

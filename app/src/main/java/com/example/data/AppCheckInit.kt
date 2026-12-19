package com.example.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory

private const val TAG = "AppCheckInit"

private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val META_PREFS = "appcheck_meta_prefs"
private const val HAS_HARNESS_DEBUG_TOKEN_KEY = "has_harness_debug_token"

fun configureAppCheck(context: Context, intent: Intent?) {
  try {
    if (FirebaseApp.getApps(context).isEmpty()) {
      FirebaseApp.initializeApp(context)
    }
    if (FirebaseApp.getApps(context).isEmpty()) {
      Log.w(TAG, "FirebaseApp not configured in this build (google-services.json missing); skipping App Check.")
      return
    }

    val metaPrefs = context.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
    val debugToken = if (BuildConfig.DEBUG) intent?.getStringExtra(DEBUG_TOKEN_EXTRA) else null

    if (BuildConfig.DEBUG && !debugToken.isNullOrEmpty()) {
      val persistenceKey = FirebaseApp.getInstance().persistenceKey
      val debugPrefs =
        context.getSharedPreferences(
          "$DEBUG_STORE_PREFIX$persistenceKey",
          Context.MODE_PRIVATE,
        )
      // Synchronous commit ensures secret is saved before DebugAppCheckProviderFactory initializes.
      debugPrefs.edit().putString(DEBUG_SECRET_KEY, debugToken).commit()
      metaPrefs.edit().putBoolean(HAS_HARNESS_DEBUG_TOKEN_KEY, true).commit()
      Log.d(TAG, "App Check debug secret configured successfully.")
    }

    val useDebugProvider =
      BuildConfig.DEBUG &&
        (!debugToken.isNullOrEmpty() || metaPrefs.getBoolean(HAS_HARNESS_DEBUG_TOKEN_KEY, false))

    if (useDebugProvider) {
      FirebaseAppCheck.getInstance()
        .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
      Log.d(TAG, "DebugAppCheckProviderFactory installed.")
    } else {
      // Real devices running GitHub-built debug APKs (no harness debug token) and release builds
      // must use reCAPTCHA Enterprise so Firebase App Check accepts their tokens.
      val resId =
        context.resources.getIdentifier(RECAPTCHA_SITE_KEY_RES, "string", context.packageName)
      val siteKey = if (resId != 0) context.getString(resId) else ""
      if (siteKey.isNotBlank()) {
        FirebaseAppCheck.getInstance()
          .installAppCheckProviderFactory(RecaptchaAppCheckProviderFactory.getInstance(siteKey))
        Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
      } else {
        Log.e(TAG, "recaptcha_site_key missing or blank; falling back to DebugAppCheckProviderFactory.")
        FirebaseAppCheck.getInstance()
          .installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
      }
    }
  } catch (e: Exception) {
    Log.e(TAG, "Failed to initialize Firebase App Check", e)
  }
}

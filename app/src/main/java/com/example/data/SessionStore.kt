package com.example.data

import android.content.Context

object SessionStore {
  private const val PREFS_NAME = "baravala_session_prefs"
  private const val KEY_LOGGED_IN = "is_logged_in"
  private const val KEY_USERNAME = "username"
  private const val KEY_ROLE = "role"
  private const val KEY_CLASS = "selected_class"
  private const val KEY_VERIFIED_CHILD_ID = "verified_child_id"

  fun saveSession(context: Context, session: UserSession) {
    context
      .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_LOGGED_IN, true)
      .putString(KEY_USERNAME, session.username)
      .putString(KEY_ROLE, session.role.name)
      .putInt(KEY_CLASS, session.selectedClass)
      .apply()
  }

  fun loadSession(context: Context): UserSession? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (!prefs.getBoolean(KEY_LOGGED_IN, false)) return null
    val username = prefs.getString(KEY_USERNAME, null)?.trim().orEmpty()
    val roleName = prefs.getString(KEY_ROLE, null) ?: return null
    val role = runCatching { UserRole.valueOf(roleName) }.getOrNull() ?: return null
    val selectedClass = prefs.getInt(KEY_CLASS, 1).coerceIn(0, 8)
    if (username.isEmpty()) return null
    return UserSession(username = username, role = role, selectedClass = selectedClass)
  }

  fun saveVerifiedChildId(context: Context, childId: Int?) {
    val editor = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
    if (childId == null) {
      editor.remove(KEY_VERIFIED_CHILD_ID)
    } else {
      editor.putInt(KEY_VERIFIED_CHILD_ID, childId)
    }
    editor.apply()
  }

  fun loadVerifiedChildId(context: Context): Int? {
    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val id = prefs.getInt(KEY_VERIFIED_CHILD_ID, -1)
    return if (id > 0) id else null
  }

  fun clearSession(context: Context) {
    context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().clear().apply()
  }

  private const val APP_FLAGS_PREFS = "baravala_app_flags_v5"
  private const val KEY_INITIAL_TEACHER_SEEDED = "initial_teacher_seeded_v5"
  private const val KEY_LAST_NOTICE_MILLIS = "last_notified_notice_millis"
  private const val KEY_LAST_PHOTO_MILLIS = "last_notified_photo_millis"

  fun isInitialTeacherSeeded(context: Context): Boolean =
    context
      .getSharedPreferences(APP_FLAGS_PREFS, Context.MODE_PRIVATE)
      .getBoolean(KEY_INITIAL_TEACHER_SEEDED, false)

  fun markInitialTeacherSeeded(context: Context) {
    context
      .getSharedPreferences(APP_FLAGS_PREFS, Context.MODE_PRIVATE)
      .edit()
      .putBoolean(KEY_INITIAL_TEACHER_SEEDED, true)
      .apply()
  }

  fun loadLastNotifiedNoticeMillis(context: Context): Long =
    context.getSharedPreferences(APP_FLAGS_PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST_NOTICE_MILLIS, 0L)

  fun saveLastNotifiedNoticeMillis(context: Context, millis: Long) {
    context
      .getSharedPreferences(APP_FLAGS_PREFS, Context.MODE_PRIVATE)
      .edit()
      .putLong(KEY_LAST_NOTICE_MILLIS, millis)
      .apply()
  }

  fun loadLastNotifiedPhotoMillis(context: Context): Long =
    context.getSharedPreferences(APP_FLAGS_PREFS, Context.MODE_PRIVATE).getLong(KEY_LAST_PHOTO_MILLIS, 0L)

  fun saveLastNotifiedPhotoMillis(context: Context, millis: Long) {
    context
      .getSharedPreferences(APP_FLAGS_PREFS, Context.MODE_PRIVATE)
      .edit()
      .putLong(KEY_LAST_PHOTO_MILLIS, millis)
      .apply()
  }
}

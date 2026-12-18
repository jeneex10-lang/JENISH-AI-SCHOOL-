package com.example.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class UserRole(val displayName: String, val shortLabel: String) {
  STUDENT("Student", "Student"),
  PARENT("Parent", "Parent"),
  TEACHER("Teacher", "Teacher"),
  ADMIN("School Admin/Management", "Admin"),
}

enum class ExamType(
  val id: String,
  val label: String,
  val shortLabel: String,
  val defaultMaxMarks: Int = 80,
) {
  TEST("TEST", "TEST", "TEST", 80),
  UNIT_TEST_1("UNIT_TEST_1", "Unit Test 1", "UT 1", 80),
  UNIT_TEST_2("UNIT_TEST_2", "Unit Test 2", "UT 2", 80),
  HALF_YEARLY("HALF_YEARLY", "Half-Yearly", "Half-Yr", 80);

  companion object {
    fun fromId(id: String): ExamType = entries.firstOrNull { it.id == id } ?: TEST
  }
}

object SchoolConstants {
  const val SCHOOL_ID = "baravala_baval_pri"
  const val APP_TITLE = "BARAVALA AI SCHOOL"
  const val SCHOOL_NAME = "BARAVALA BAVAL PRI SCHOOL"
  const val CREDIT_BADGE = "MADE JENI\$H"
  const val STUDENT_PASSWORD = "JENISH"
  const val PARENT_PASSWORD = "APP BY JENISH"
  const val TEACHER_PASSWORD = "MADE BY JENISH"
  const val ADMIN_PASSWORD = "JENISH AI ADMIN"
  const val DEFAULT_MAX_MARKS = 80

  // 0 = Balvatika, 1..8 = Class 1..8
  val CLASSES = (0..8).toList()

  fun classDisplayName(classLevel: Int): String =
    if (classLevel == 0) "Balvatika" else "Class $classLevel"

  fun classShortLabel(classLevel: Int): String =
    if (classLevel == 0) "BV" else "C$classLevel"

  fun subjectsForClass(classLevel: Int): List<String> =
    when (classLevel) {
      0, 1, 2 -> listOf("Gujarati", "Ganit")
      3 -> listOf("Gujarati", "Ganit", "Paryavaran", "English")
      4, 5 -> listOf("Gujarati", "Ganit", "Paryavaran", "English", "Hindi")
      else -> listOf("Gujarati", "Ganit", "Science", "Social Science", "English", "Hindi", "Sanskrit")
    }

  fun requiredPasswordForRole(role: UserRole): String =
    when (role) {
      UserRole.STUDENT -> STUDENT_PASSWORD
      UserRole.PARENT -> PARENT_PASSWORD
      UserRole.TEACHER -> TEACHER_PASSWORD
      UserRole.ADMIN -> ADMIN_PASSWORD
    }

  fun isValidPasswordForRole(role: UserRole, password: String): Boolean =
    password == requiredPasswordForRole(role)
}

data class UserSession(
  val username: String,
  val role: UserRole,
  val selectedClass: Int, // 0 (Balvatika) or 1..8
)

data class PendingPasswordSetup(
  val username: String,
  val role: UserRole,
  val selectedClass: Int,
  val entityId: Int?, // studentId for STUDENT, teacherId for TEACHER, null for PARENT
)

object AcademicUtils {
  fun gradeForPercentage(pct: Float): String =
    when {
      pct >= 90f -> "A+"
      pct >= 80f -> "A"
      pct >= 70f -> "B+"
      pct >= 60f -> "B"
      pct >= 50f -> "C"
      pct >= 35f -> "D"
      else -> "E"
    }

  fun todayDateFormatted(): String =
    SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())

  fun todayShortDate(): String =
    SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date())

  fun todayDateWithDay(): String =
    SimpleDateFormat("dd MMM yyyy (EEEE)", Locale.getDefault()).format(Date())

  fun formatTimeStamp(millis: Long): String =
    SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))

  fun parseAttendanceEntries(csv: String): List<Pair<String?, Boolean>> =
    csv.split(",").mapNotNull { raw ->
      val trimmed = raw.trim()
      if (trimmed.isEmpty()) return@mapNotNull null
      val colonIdx = trimmed.indexOf(':')
      val (dateLabel, statusToken) =
        if (colonIdx >= 0) {
          trimmed.substring(0, colonIdx).trim().takeIf { it.isNotEmpty() } to
            trimmed.substring(colonIdx + 1).trim().uppercase()
        } else {
          null to trimmed.uppercase()
        }
      when (statusToken) {
        "P" -> dateLabel to true
        "A" -> dateLabel to false
        else -> null
      }
    }

  fun parseAttendanceHistory(csv: String): List<Boolean> =
    parseAttendanceEntries(csv).map { it.second }

  fun attendancePercentage(csv: String): Int {
    val days = parseAttendanceHistory(csv)
    if (days.isEmpty()) return 0
    val present = days.count { it }
    return ((present * 100f) / days.size).toInt().coerceIn(0, 100)
  }

  fun toggleTodayAttendance(csv: String, isPresentToday: Boolean): String {
    val entries = parseAttendanceEntries(csv).toMutableList()
    val status = if (isPresentToday) "P" else "A"
    if (entries.isEmpty()) {
      return status
    }
    val existingDate = entries.last().first
    entries[entries.lastIndex] = existingDate to isPresentToday
    return entries.joinToString(",") { (date, present) ->
      val flag = if (present) "P" else "A"
      if (date != null) "$date:$flag" else flag
    }
  }

  fun recordAttendanceForDate(
    existingCsv: String,
    lastDate: String,
    todayDate: String,
    shortDate: String,
    isPresentToday: Boolean,
  ): String {
    val entries = parseAttendanceEntries(existingCsv).toMutableList()
    val formattedToken = "$shortDate:${if (isPresentToday) "P" else "A"}"
    return if (entries.isEmpty()) {
      formattedToken
    } else if (lastDate == todayDate || entries.last().first == shortDate) {
      entries[entries.lastIndex] = shortDate to isPresentToday
      entries.joinToString(",") { (date, present) ->
        val flag = if (present) "P" else "A"
        if (date != null) "$date:$flag" else flag
      }
    } else {
      val base =
        entries.joinToString(",") { (date, present) ->
          val flag = if (present) "P" else "A"
          if (date != null) "$date:$flag" else flag
        }
      "$base,$formattedToken"
    }
  }
}

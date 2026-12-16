package com.example.data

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
  val defaultMaxMarks: Int,
) {
  UNIT_TEST_1("UNIT_TEST_1", "Unit Test 1", "UT 1", 50),
  UNIT_TEST_2("UNIT_TEST_2", "Unit Test 2", "UT 2", 50),
  HALF_YEARLY("HALF_YEARLY", "Half-Yearly", "Half-Yr", 100);

  companion object {
    fun fromId(id: String): ExamType = entries.firstOrNull { it.id == id } ?: UNIT_TEST_1
  }
}

object SchoolConstants {
  const val APP_TITLE = "BARAVALA AI SCHOOL"
  const val SCHOOL_NAME = "BARAVALA BAVAL PRI SCHOOL"
  const val CREDIT_BADGE = "MADE JENI\$H"
  const val STUDENT_PASSWORD = "JENISH"
  const val PARENT_PASSWORD = "APP BY JENISH"
  const val TEACHER_PASSWORD = "MADE BY JENISH"
  const val ADMIN_PASSWORD = "JENISH AI ADMIN"
  val CLASSES = (1..8).toList()
  val SUBJECTS = listOf("Maths", "Science", "English", "Gujarati", "Hindi", "Social Studies")

  fun requiredPasswordForRole(role: UserRole): String =
    when (role) {
      UserRole.STUDENT -> STUDENT_PASSWORD
      UserRole.PARENT -> PARENT_PASSWORD
      UserRole.TEACHER -> TEACHER_PASSWORD
      UserRole.ADMIN -> ADMIN_PASSWORD
    }
}

data class UserSession(
  val username: String,
  val role: UserRole,
  val selectedClass: Int, // 1..8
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

  fun parseAttendanceHistory(csv: String): List<Boolean> =
    csv.split(",").mapNotNull { token ->
      when (token.trim().uppercase()) {
        "P" -> true
        "A" -> false
        else -> null
      }
    }

  fun attendancePercentage(csv: String): Int {
    val days = parseAttendanceHistory(csv)
    if (days.isEmpty()) return 0
    val present = days.count { it }
    return ((present * 100f) / days.size).toInt().coerceIn(0, 100)
  }

  fun toggleTodayAttendance(csv: String, isPresentToday: Boolean): String {
    val days = parseAttendanceHistory(csv).toMutableList()
    if (days.isEmpty()) {
      return if (isPresentToday) "P" else "A"
    }
    days[days.lastIndex] = isPresentToday
    return days.joinToString(",") { if (it) "P" else "A" }
  }
}

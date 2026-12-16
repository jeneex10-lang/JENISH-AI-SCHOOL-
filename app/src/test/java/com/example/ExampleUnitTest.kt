package com.example

import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.SchoolConstants
import com.example.data.SchoolSeedData
import com.example.data.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun schoolConstants_enforcePasswordsBalvatikaAndClassSubjects() {
    assertEquals("JENISH", SchoolConstants.STUDENT_PASSWORD)
    assertTrue(SchoolConstants.isValidPasswordForRole(UserRole.STUDENT, "JENISH"))
    assertTrue(SchoolConstants.isValidPasswordForRole(UserRole.PARENT, "APP BY JENISH"))
    assertTrue(SchoolConstants.isValidPasswordForRole(UserRole.TEACHER, "MADE BY JENISH"))
    assertTrue(SchoolConstants.isValidPasswordForRole(UserRole.ADMIN, "JENISH AI ADMIN"))
    assertFalse(SchoolConstants.isValidPasswordForRole(UserRole.STUDENT, "BARAVALA AI"))
    assertFalse(SchoolConstants.isValidPasswordForRole(UserRole.PARENT, "BARAVALA AI"))
    assertFalse(SchoolConstants.isValidPasswordForRole(UserRole.TEACHER, "BARAVALA AI"))
    assertFalse(SchoolConstants.isValidPasswordForRole(UserRole.ADMIN, "BARAVALA AI"))

    assertEquals((0..8).toList(), SchoolConstants.CLASSES)
    assertEquals("Balvatika", SchoolConstants.classDisplayName(0))
    assertEquals(80, SchoolConstants.DEFAULT_MAX_MARKS)

    assertEquals(listOf("Gujarati", "Ganit"), SchoolConstants.subjectsForClass(0))
    assertEquals(listOf("Gujarati", "Ganit"), SchoolConstants.subjectsForClass(1))
    assertEquals(listOf("Gujarati", "Ganit"), SchoolConstants.subjectsForClass(2))
    assertEquals(
      listOf("Gujarati", "Ganit", "Paryavaran", "English"),
      SchoolConstants.subjectsForClass(3),
    )
    assertEquals(
      listOf("Gujarati", "Ganit", "Paryavaran", "English", "Hindi"),
      SchoolConstants.subjectsForClass(4),
    )
    for (cls in 6..8) {
      val subs = SchoolConstants.subjectsForClass(cls)
      assertTrue(subs.contains("Sanskrit"))
      assertTrue(subs.contains("Social Science"))
      assertTrue(subs.contains("Gujarati"))
      assertTrue(subs.contains("Ganit"))
    }
  }

  @Test
  fun seedData_coversBalvatikaThroughClass8And80Marks() {
    val students = SchoolSeedData.buildStudents().mapIndexed { index, student ->
      student.copy(id = index + 1)
    }
    assertEquals(54, students.size)
    for (cls in 0..8) {
      assertEquals(6, students.count { it.classLevel == cls })
    }

    val marks = SchoolSeedData.buildMarksForStudents(students)
    assertTrue(marks.all { it.maxMarks == 80 })
    val expectedMarksCount =
      students.sumOf { st ->
        ExamType.entries.size * SchoolConstants.subjectsForClass(st.classLevel).size
      }
    assertEquals(expectedMarksCount, marks.size)

    val notices = SchoolSeedData.buildInitialNotices()
    assertTrue(notices.any { it.targetClass == null })
    for (cls in 0..8) {
      assertTrue(notices.any { it.targetClass == cls })
    }
  }

  @Test
  fun academicUtils_computesAttendanceAndGradesAccurately() {
    val csv = "P,P,P,A,P"
    assertEquals(80, AcademicUtils.attendancePercentage(csv))
    val updated = AcademicUtils.toggleTodayAttendance(csv, false)
    assertEquals(60, AcademicUtils.attendancePercentage(updated))
    assertEquals("A+", AcademicUtils.gradeForPercentage(92f))
    assertEquals("A", AcademicUtils.gradeForPercentage(85f))
    assertEquals("B+", AcademicUtils.gradeForPercentage(74f))
  }

  @Test
  fun seedTeachers_andCustomPasswordDefaults_areInitializedCleanly() {
    val teachers = SchoolSeedData.buildInitialTeachers()
    assertTrue(teachers.any { it.username == "Ms. Patel" })
    assertTrue(teachers.all { it.customPassword == null })

    val students = SchoolSeedData.buildStudents()
    assertTrue(students.all { it.customPassword == null })
  }
}

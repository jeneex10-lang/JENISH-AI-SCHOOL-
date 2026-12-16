package com.example

import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.SchoolConstants
import com.example.data.SchoolSeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun schoolConstants_enforceStrictPasswordAndClasses1To8() {
    assertEquals("JENISH", SchoolConstants.requiredPasswordForRole(com.example.data.UserRole.STUDENT))
    assertEquals("APP BY JENISH", SchoolConstants.requiredPasswordForRole(com.example.data.UserRole.PARENT))
    assertEquals("MADE BY JENISH", SchoolConstants.requiredPasswordForRole(com.example.data.UserRole.TEACHER))
    assertEquals("JENISH AI ADMIN", SchoolConstants.requiredPasswordForRole(com.example.data.UserRole.ADMIN))
    assertEquals((1..8).toList(), SchoolConstants.CLASSES)
    assertEquals(6, SchoolConstants.SUBJECTS.size)
  }

  @Test
  fun seedData_coversAllClasses1To8AndAllExams() {
    val students = SchoolSeedData.buildStudents().mapIndexed { index, student ->
      student.copy(id = index + 1)
    }
    assertEquals(48, students.size)
    for (cls in 1..8) {
      assertEquals(6, students.count { it.classLevel == cls })
    }

    val marks = SchoolSeedData.buildMarksForStudents(students)
    assertEquals(48 * ExamType.entries.size * SchoolConstants.SUBJECTS.size, marks.size)

    val notices = SchoolSeedData.buildInitialNotices()
    assertTrue(notices.any { it.targetClass == null })
    for (cls in 1..8) {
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
}

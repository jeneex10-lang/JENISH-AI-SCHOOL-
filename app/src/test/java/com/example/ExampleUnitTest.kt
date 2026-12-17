package com.example

import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.SchoolConstants
import com.example.data.SchoolSeedData
import com.example.data.StudentEntity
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
    assertTrue(ExamType.entries.contains(ExamType.TEST))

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
  fun seedData_clearsOldStudentsAndNoticesAndSeedsTestMarksForNewStudents() {
    assertTrue(SchoolSeedData.buildStudents().isEmpty())
    assertTrue(SchoolSeedData.buildInitialNotices().isEmpty())

    val customStudent =
      StudentEntity(
        id = 1,
        name = "Test Student",
        rollNo = 1,
        classLevel = 4,
        parentName = "Parent",
        isPresentToday = true,
        attendanceHistoryCsv = "",
        lastAttendanceDate = "",
      )
    val marks = SchoolSeedData.buildMarksForStudents(listOf(customStudent))
    assertTrue(marks.all { it.maxMarks == 80 })
    assertTrue(marks.any { it.examType == ExamType.TEST.id })
    val expectedMarksCount =
      ExamType.entries.size * SchoolConstants.subjectsForClass(customStudent.classLevel).size
    assertEquals(expectedMarksCount, marks.size)
  }

  @Test
  fun academicUtils_startsAttendanceFromTodayDateAndComputesGrades() {
    val day1 =
      AcademicUtils.recordAttendanceForDate(
        existingCsv = "",
        lastDate = "",
        todayDate = "16 Dec 2026",
        shortDate = "16 Dec",
        isPresentToday = true,
      )
    assertEquals("16 Dec:P", day1)
    assertEquals(100, AcademicUtils.attendancePercentage(day1))

    val sameDayUpdated =
      AcademicUtils.recordAttendanceForDate(
        existingCsv = day1,
        lastDate = "16 Dec 2026",
        todayDate = "16 Dec 2026",
        shortDate = "16 Dec",
        isPresentToday = false,
      )
    assertEquals("16 Dec:A", sameDayUpdated)
    assertEquals(0, AcademicUtils.attendancePercentage(sameDayUpdated))

    val day2 =
      AcademicUtils.recordAttendanceForDate(
        existingCsv = day1,
        lastDate = "16 Dec 2026",
        todayDate = "17 Dec 2026",
        shortDate = "17 Dec",
        isPresentToday = false,
      )
    assertEquals("16 Dec:P,17 Dec:A", day2)
    assertEquals(50, AcademicUtils.attendancePercentage(day2))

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
  }
}

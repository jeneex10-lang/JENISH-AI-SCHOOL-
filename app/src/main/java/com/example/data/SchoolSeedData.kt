package com.example.data

object SchoolSeedData {

  // All previous sample students are removed; Teachers & Admin add real students directly.
  fun buildStudents(): List<StudentEntity> = emptyList()

  fun buildMarksForStudents(insertedStudents: List<StudentEntity>): List<MarkEntity> {
    if (insertedStudents.isEmpty()) return emptyList()
    val now = System.currentTimeMillis()
    val result = mutableListOf<MarkEntity>()
    for (student in insertedStudents) {
      val subjects = SchoolConstants.subjectsForClass(student.classLevel)
      for (examType in ExamType.entries) {
        for (subject in subjects) {
          result.add(
            MarkEntity(
              studentId = student.id,
              classLevel = student.classLevel,
              examType = examType.id,
              subject = subject,
              marksObtained = 0,
              maxMarks = SchoolConstants.DEFAULT_MAX_MARKS,
              updatedAtMillis = now,
            )
          )
        }
      }
    }
    return result
  }

  fun buildInitialMarkHistory(
    students: List<StudentEntity>,
    marks: List<MarkEntity>,
  ): List<MarkHistoryEntity> = emptyList()

  // All previous sample notices are removed; Teachers & Admin publish real announcements.
  fun buildInitialNotices(): List<NoticeEntity> = emptyList()

  fun buildInitialTeachers(): List<TeacherEntity> {
    val now = System.currentTimeMillis()
    return listOf(
      TeacherEntity(
        username = "Ms. Patel",
        assignedClass = 4,
        customPassword = null,
        createdAtMillis = now,
      )
    )
  }
}

package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SchoolRepository(private val schoolDao: SchoolDao) {
  private val seedMutex = Mutex()

  val allStudents: Flow<List<StudentEntity>> = schoolDao.observeAllStudents()
  val allMarks: Flow<List<MarkEntity>> = schoolDao.observeAllMarks()
  val allNotices: Flow<List<NoticeEntity>> = schoolDao.observeAllNotices()

  fun observeStudentsByClass(classLevel: Int): Flow<List<StudentEntity>> =
    schoolDao.observeStudentsByClass(classLevel)

  fun observeMarksForStudent(studentId: Int): Flow<List<MarkEntity>> =
    schoolDao.observeMarksForStudent(studentId)

  fun observeNoticesForClass(classLevel: Int): Flow<List<NoticeEntity>> =
    schoolDao.observeNoticesForClass(classLevel)

  suspend fun ensureSeeded() {
    seedMutex.withLock {
      if (schoolDao.getStudentCount() == 0) {
        val seedStudents = SchoolSeedData.buildStudents()
        val insertedIds = schoolDao.insertStudents(seedStudents)
        val studentsWithIds =
          seedStudents.mapIndexed { index, student ->
            student.copy(id = insertedIds[index].toInt())
          }
        val seedMarks = SchoolSeedData.buildMarksForStudents(studentsWithIds)
        schoolDao.insertMarks(seedMarks)
        schoolDao.insertNotices(SchoolSeedData.buildInitialNotices())
      }
    }
  }

  suspend fun saveMarks(marksToUpdate: List<MarkEntity>) {
    if (marksToUpdate.isNotEmpty()) {
      schoolDao.updateMarks(marksToUpdate)
    }
  }

  suspend fun saveAttendance(studentsToUpdate: List<StudentEntity>) {
    if (studentsToUpdate.isNotEmpty()) {
      schoolDao.updateStudents(studentsToUpdate)
    }
  }

  suspend fun publishNotice(
    title: String,
    message: String,
    targetClass: Int?,
    authorName: String,
    authorRole: String,
    category: String,
  ) {
    val notice =
      NoticeEntity(
        title = title.trim(),
        message = message.trim(),
        targetClass = targetClass,
        authorName = authorName.ifBlank { authorRole },
        authorRole = authorRole,
        category = category,
        createdAtMillis = System.currentTimeMillis(),
        dateLabel = "Just now",
      )
    schoolDao.insertNotice(notice)
  }

  suspend fun deleteNotice(noticeId: Int) {
    schoolDao.deleteNoticeById(noticeId)
  }
}

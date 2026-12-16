package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SchoolRepository(private val schoolDao: SchoolDao) {
  private val seedMutex = Mutex()

  val allStudents: Flow<List<StudentEntity>> = schoolDao.observeAllStudents()
  val allMarks: Flow<List<MarkEntity>> = schoolDao.observeAllMarks()
  val allMarkHistory: Flow<List<MarkHistoryEntity>> = schoolDao.observeAllMarkHistory()
  val allNotices: Flow<List<NoticeEntity>> = schoolDao.observeAllNotices()
  val allSharedPhotos: Flow<List<SharedPhotoEntity>> = schoolDao.observeAllSharedPhotos()
  val allTeachers: Flow<List<TeacherEntity>> = schoolDao.observeAllTeachers()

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
        schoolDao.insertMarkHistory(SchoolSeedData.buildInitialMarkHistory(studentsWithIds, seedMarks))
        schoolDao.insertNotices(SchoolSeedData.buildInitialNotices())
        schoolDao.insertTeachers(SchoolSeedData.buildInitialTeachers())
      }
    }
  }

  suspend fun addStudent(
    name: String,
    classLevel: Int,
    parentName: String,
    existingClassStudents: List<StudentEntity>,
  ): StudentEntity {
    val nextRoll = (existingClassStudents.maxOfOrNull { it.rollNo } ?: 0) + 1
    val defaultHistory = List(26) { "P" }.joinToString(",")
    val today = AcademicUtils.todayDateFormatted()
    val newStudent =
      StudentEntity(
        name = name.trim(),
        rollNo = nextRoll,
        classLevel = classLevel,
        parentName = parentName.trim().ifBlank { "Parent of ${name.trim()}" },
        isPresentToday = true,
        attendanceHistoryCsv = defaultHistory,
        lastAttendanceDate = today,
      )
    val newId = schoolDao.insertStudent(newStudent).toInt()
    val savedStudent = newStudent.copy(id = newId)

    val now = System.currentTimeMillis()
    val subjects = SchoolConstants.subjectsForClass(classLevel)
    val initialMarks = mutableListOf<MarkEntity>()
    for (exam in ExamType.entries) {
      for (subject in subjects) {
        initialMarks.add(
          MarkEntity(
            studentId = newId,
            classLevel = classLevel,
            examType = exam.id,
            subject = subject,
            marksObtained = 60,
            maxMarks = SchoolConstants.DEFAULT_MAX_MARKS,
            updatedAtMillis = now,
          )
        )
      }
    }
    schoolDao.insertMarks(initialMarks)
    return savedStudent
  }

  suspend fun deleteStudent(studentId: Int) {
    schoolDao.deleteMarksForStudent(studentId)
    schoolDao.deleteStudentById(studentId)
  }

  suspend fun saveMarks(
    marksToUpdate: List<MarkEntity>,
    students: List<StudentEntity>,
    updatedBy: String,
  ) {
    if (marksToUpdate.isEmpty()) return
    val now = System.currentTimeMillis()
    val dateLabel = AcademicUtils.formatTimeStamp(now)
    val studentMap = students.associateBy { it.id }

    val stampedMarks = marksToUpdate.map { it.copy(updatedAtMillis = now) }
    schoolDao.updateMarks(stampedMarks)

    val historyEntries =
      stampedMarks.map { mark ->
        val st = studentMap[mark.studentId]
        MarkHistoryEntity(
          studentId = mark.studentId,
          studentName = st?.name ?: "Student",
          rollNo = st?.rollNo ?: 1,
          classLevel = mark.classLevel,
          examType = mark.examType,
          subject = mark.subject,
          marksObtained = mark.marksObtained,
          maxMarks = mark.maxMarks,
          updatedBy = updatedBy,
          dateLabel = dateLabel,
          createdAtMillis = now,
        )
      }
    schoolDao.insertMarkHistory(historyEntries)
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
        dateLabel = "Just now (${AcademicUtils.todayDateFormatted()})",
      )
    schoolDao.insertNotice(notice)
  }

  suspend fun deleteNotice(noticeId: Int) {
    schoolDao.deleteNoticeById(noticeId)
  }

  suspend fun addSharedPhoto(
    title: String,
    caption: String,
    filePath: String,
    targetClass: Int?,
    teacherName: String,
  ) {
    val now = System.currentTimeMillis()
    val entity =
      SharedPhotoEntity(
        title = title.trim().ifBlank { "Class Photo" },
        caption = caption.trim(),
        filePath = filePath,
        targetClass = targetClass,
        teacherName = teacherName.ifBlank { "Teacher" },
        dateLabel = AcademicUtils.formatTimeStamp(now),
        createdAtMillis = now,
      )
    schoolDao.insertSharedPhoto(entity)
  }

  suspend fun deleteSharedPhoto(photoId: Int) {
    schoolDao.deleteSharedPhotoById(photoId)
  }

  suspend fun addTeacher(username: String, assignedClass: Int): TeacherEntity {
    val entity =
      TeacherEntity(
        username = username.trim(),
        assignedClass = assignedClass,
        customPassword = null,
        createdAtMillis = System.currentTimeMillis(),
      )
    val id = schoolDao.insertTeacher(entity).toInt()
    return entity.copy(id = id)
  }

  suspend fun deleteTeacher(teacherId: Int) {
    schoolDao.deleteTeacherById(teacherId)
  }

  suspend fun setTeacherCustomPassword(teacherId: Int, customPassword: String) {
    schoolDao.updateTeacherPassword(teacherId, customPassword)
  }

  suspend fun setStudentCustomPassword(studentId: Int, customPassword: String) {
    schoolDao.updateStudentPassword(studentId, customPassword)
  }

  suspend fun getParentAccount(username: String): ParentAccountEntity? =
    schoolDao.getParentAccount(username)

  suspend fun setParentCustomPassword(username: String, customPassword: String) {
    schoolDao.insertParentAccount(
      ParentAccountEntity(
        username = username.trim(),
        customPassword = customPassword,
        createdAtMillis = System.currentTimeMillis(),
      )
    )
  }
}

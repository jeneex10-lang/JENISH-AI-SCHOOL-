package com.example.data

import android.content.Context
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlin.random.Random
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

class FirestoreSchoolRepository(context: Context) {
  private val db = FirestoreClientProvider.getFirestore(context)
  private val seedMutex = Mutex()

  private val studentsRef get() = db?.collection("students")
  private val marksRef get() = db?.collection("marks")
  private val markHistoryRef get() = db?.collection("mark_history")
  private val noticesRef get() = db?.collection("notices")
  private val sharedPhotosRef get() = db?.collection("shared_photos")
  private val teachersRef get() = db?.collection("teachers")
  private val parentAccountsRef get() = db?.collection("parent_accounts")
  private val teacherSessionsRef get() = db?.collection("teacher_sessions")

  val allStudents: Flow<List<StudentEntity>> =
    studentsRef?.let { ref ->
      observeSchoolQuery(
          query = ref.whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID),
          path = "students",
          mapper = ::docToStudent,
        )
        .map { list -> list.sortedWith(compareBy<StudentEntity> { it.classLevel }.thenBy { it.rollNo }.thenBy { it.name }) }
    } ?: flowOf(emptyList())

  val allMarks: Flow<List<MarkEntity>> =
    marksRef?.let { ref ->
      observeSchoolQuery(
        query = ref.whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID),
        path = "marks",
        mapper = ::docToMark,
      )
    } ?: flowOf(emptyList())

  val allMarkHistory: Flow<List<MarkHistoryEntity>> =
    markHistoryRef?.let { ref ->
      observeSchoolQuery(
          query = ref.whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID),
          path = "mark_history",
          mapper = ::docToMarkHistory,
        )
        .map { list -> list.sortedByDescending { it.createdAtMillis } }
    } ?: flowOf(emptyList())

  val allNotices: Flow<List<NoticeEntity>> =
    noticesRef?.let { ref ->
      observeSchoolQuery(
          query = ref.whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID),
          path = "notices",
          mapper = ::docToNotice,
        )
        .map { list -> list.sortedByDescending { it.createdAtMillis } }
    } ?: flowOf(emptyList())

  val allSharedPhotos: Flow<List<SharedPhotoEntity>> =
    sharedPhotosRef?.let { ref ->
      observeSchoolQuery(
          query = ref.whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID),
          path = "shared_photos",
          mapper = ::docToSharedPhoto,
        )
        .map { list -> list.sortedByDescending { it.createdAtMillis } }
    } ?: flowOf(emptyList())

  val allTeachers: Flow<List<TeacherEntity>> =
    teachersRef?.let { ref ->
      observeSchoolQuery(
          query = ref.whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID),
          path = "teachers",
          mapper = ::docToTeacher,
        )
        .map { list -> list.sortedBy { it.username.lowercase() } }
    } ?: flowOf(emptyList())

  private fun currentUid(): String? = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()

  private fun nextPositiveLegacyId(): Int = Random.nextInt(100_000, 999_999_999)

  private fun slug(value: String): String =
    value.trim().lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "item" }

  private fun markDocId(studentId: Int, examType: String, subject: String): String =
    "m_${studentId}_${slug(examType)}_${slug(subject)}"

  suspend fun ensureSeeded(
    initialTeacherAlreadySeeded: Boolean = false,
    onTeachersSeeded: () -> Unit = {},
  ) {
    val uid = currentUid() ?: return
    val tRef = teachersRef ?: return
    seedMutex.withLock {
      try {
        val snap =
          tRef
            .whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
            .limit(1)
            .get()
            .await()
        if (!initialTeacherAlreadySeeded && snap.isEmpty) {
          val defaultTeacherDoc = tRef.document("teacher_ms_patel")
          val existing = defaultTeacherDoc.get().await()
          if (!existing.exists()) {
            val payload =
              mapOf(
                "schoolId" to SchoolConstants.SCHOOL_ID,
                "legacyId" to 1001,
                "username" to "Ms. Patel",
                "assignedClass" to 4,
                "createdByUid" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
            defaultTeacherDoc.set(payload).await()
          }
          onTeachersSeeded()
        } else if (!snap.isEmpty && !initialTeacherAlreadySeeded) {
          onTeachersSeeded()
        }
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "teachers/teacher_ms_patel")
      }
    }
  }

  suspend fun bindTeacherSessionIfClaimed(teacher: TeacherEntity) {
    val uid = currentUid() ?: return
    val tsRef = teacherSessionsRef ?: return
    val docId = teacher.docId.ifBlank { return }
    if (teacher.claimedByUid != uid) return
    try {
      tsRef
        .document(uid)
        .set(
          mapOf(
            "schoolId" to SchoolConstants.SCHOOL_ID,
            "teacherDocId" to docId,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "teacher_sessions/$uid")
    }
  }

  suspend fun addStudent(
    name: String,
    classLevel: Int,
    parentName: String,
    existingClassStudents: List<StudentEntity>,
  ): StudentEntity? {
    val uid = currentUid() ?: return null
    val firestore = db ?: return null
    val sRef = studentsRef ?: return null
    val mRef = marksRef ?: return null
    val nextRoll = (existingClassStudents.maxOfOrNull { it.rollNo } ?: 0) + 1
    val legacyId = nextPositiveLegacyId()
    val docId = "st_$legacyId"
    val cleanName = name.trim().take(100)
    val cleanParent = parentName.trim().ifBlank { "Parent of $cleanName" }.take(100)

    val studentPayload =
      mapOf(
        "schoolId" to SchoolConstants.SCHOOL_ID,
        "legacyId" to legacyId,
        "name" to cleanName,
        "rollNo" to nextRoll,
        "classLevel" to classLevel,
        "parentName" to cleanParent,
        "isPresentToday" to true,
        "attendanceHistoryCsv" to "",
        "lastAttendanceDate" to "",
        "createdByUid" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )

    return try {
      sRef.document(docId).set(studentPayload).await()

      val subjects = SchoolConstants.subjectsForClass(classLevel)
      val batch = firestore.batch()
      for (exam in ExamType.entries) {
        for (subject in subjects) {
          val mDocId = markDocId(legacyId, exam.id, subject)
          val markLegacyId = nextPositiveLegacyId()
          val markPayload =
            mapOf(
              "schoolId" to SchoolConstants.SCHOOL_ID,
              "legacyId" to markLegacyId,
              "studentId" to legacyId,
              "classLevel" to classLevel,
              "examType" to exam.id,
              "subject" to subject,
              "marksObtained" to 0,
              "maxMarks" to SchoolConstants.DEFAULT_MAX_MARKS,
              "createdByUid" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          batch.set(mRef.document(mDocId), markPayload)
        }
      }
      batch.commit().await()

      StudentEntity(
        id = legacyId,
        name = cleanName,
        rollNo = nextRoll,
        classLevel = classLevel,
        parentName = cleanParent,
        isPresentToday = true,
        attendanceHistoryCsv = "",
        lastAttendanceDate = "",
        customPassword = null,
        docId = docId,
        createdByUid = uid,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "students/$docId")
      null
    }
  }

  suspend fun deleteStudent(student: StudentEntity): Boolean {
    val firestore = db ?: return false
    val sRef = studentsRef ?: return false
    val mRef = marksRef ?: return false
    val targetDocId = student.docId.ifBlank { "st_${student.id}" }
    return try {
      val markDocs =
        mRef
          .whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
          .whereEqualTo("studentId", student.id)
          .get()
          .await()
      val batch = firestore.batch()
      markDocs.documents.forEach { batch.delete(it.reference) }
      batch.delete(sRef.document(targetDocId))
      batch.commit().await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "students/$targetDocId")
      false
    }
  }

  suspend fun saveMarks(
    marksToSave: List<MarkEntity>,
    students: List<StudentEntity>,
    updatedBy: String,
  ): Boolean {
    if (marksToSave.isEmpty()) return true
    val uid = currentUid() ?: return false
    val firestore = db ?: return false
    val mRef = marksRef ?: return false
    val mhRef = markHistoryRef ?: return false
    val now = System.currentTimeMillis()
    val dateLabel = AcademicUtils.formatTimeStamp(now)
    val studentMap = students.associateBy { it.id }

    return try {
      val batch = firestore.batch()
      for (mark in marksToSave) {
        val mDocId = mark.docId.ifBlank { markDocId(mark.studentId, mark.examType, mark.subject) }
        val docRef = mRef.document(mDocId)
        if (mark.docId.isNotBlank()) {
          batch.update(
            docRef,
            mapOf(
              "marksObtained" to mark.marksObtained,
              "maxMarks" to mark.maxMarks,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        } else {
          batch.set(
            docRef,
            mapOf(
              "schoolId" to SchoolConstants.SCHOOL_ID,
              "legacyId" to if (mark.id > 0) mark.id else nextPositiveLegacyId(),
              "studentId" to mark.studentId,
              "classLevel" to mark.classLevel,
              "examType" to mark.examType,
              "subject" to mark.subject,
              "marksObtained" to mark.marksObtained,
              "maxMarks" to mark.maxMarks,
              "createdByUid" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }

        val st = studentMap[mark.studentId]
        val historyId = nextPositiveLegacyId()
        val historyDocId = "mh_${now}_${historyId}"
        batch.set(
          mhRef.document(historyDocId),
          mapOf(
            "schoolId" to SchoolConstants.SCHOOL_ID,
            "legacyId" to historyId,
            "studentId" to mark.studentId,
            "studentName" to (st?.name ?: "Student").take(100),
            "rollNo" to (st?.rollNo ?: 1).coerceAtLeast(1),
            "classLevel" to mark.classLevel,
            "examType" to mark.examType,
            "subject" to mark.subject,
            "marksObtained" to mark.marksObtained,
            "maxMarks" to mark.maxMarks,
            "updatedBy" to updatedBy.take(100),
            "dateLabel" to dateLabel.take(60),
            "createdAtMillis" to now,
            "createdByUid" to uid,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "marks")
      false
    }
  }

  suspend fun saveAttendance(studentsToUpdate: List<StudentEntity>): Boolean {
    if (studentsToUpdate.isEmpty()) return true
    val firestore = db ?: return false
    val sRef = studentsRef ?: return false
    return try {
      val batch = firestore.batch()
      for (student in studentsToUpdate) {
        val docId = student.docId.ifBlank { "st_${student.id}" }
        batch.update(
          sRef.document(docId),
          mapOf(
            "isPresentToday" to student.isPresentToday,
            "attendanceHistoryCsv" to student.attendanceHistoryCsv.take(5000),
            "lastAttendanceDate" to student.lastAttendanceDate.take(40),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }
      batch.commit().await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "students")
      false
    }
  }

  suspend fun publishNotice(
    title: String,
    message: String,
    targetClass: Int?,
    authorName: String,
    authorRole: String,
    category: String,
    createdAtMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val uid = currentUid() ?: return false
    val nRef = noticesRef ?: return false
    val legacyId = nextPositiveLegacyId()
    val docId = "notice_${createdAtMillis}_$legacyId"
    val payload =
      mapOf(
          "schoolId" to SchoolConstants.SCHOOL_ID,
          "legacyId" to legacyId,
          "title" to title.trim().take(140),
          "message" to message.trim().take(2000),
          "targetClass" to targetClass,
          "authorName" to authorName.ifBlank { authorRole }.take(80),
          "authorRole" to authorRole.take(40),
          "category" to category.take(40),
          "createdAtMillis" to createdAtMillis,
          "dateLabel" to "Just now (${AcademicUtils.todayDateFormatted()})".take(60),
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        .filterValues { it != null }

    return try {
      nRef.document(docId).set(payload).await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "notices/$docId")
      false
    }
  }

  suspend fun deleteNotice(notice: NoticeEntity): Boolean {
    val nRef = noticesRef ?: return false
    val docId = notice.docId.ifBlank { return false }
    return try {
      nRef.document(docId).delete().await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "notices/$docId")
      false
    }
  }

  suspend fun addSharedPhoto(
    title: String,
    caption: String,
    photoBase64: String,
    targetClass: Int?,
    teacherName: String,
    createdAtMillis: Long = System.currentTimeMillis(),
  ): Boolean {
    val uid = currentUid() ?: return false
    val pRef = sharedPhotosRef ?: return false
    val legacyId = nextPositiveLegacyId()
    val docId = "photo_${createdAtMillis}_$legacyId"
    val payload =
      mapOf(
          "schoolId" to SchoolConstants.SCHOOL_ID,
          "legacyId" to legacyId,
          "title" to title.trim().ifBlank { "Class Photo" }.take(140),
          "caption" to caption.trim().take(500),
          "photoBase64" to photoBase64,
          "targetClass" to targetClass,
          "teacherName" to teacherName.ifBlank { "Teacher" }.take(80),
          "dateLabel" to AcademicUtils.formatTimeStamp(createdAtMillis).take(60),
          "createdAtMillis" to createdAtMillis,
          "createdByUid" to uid,
          "createdAt" to FieldValue.serverTimestamp(),
          "updatedAt" to FieldValue.serverTimestamp(),
        )
        .filterValues { it != null }

    return try {
      pRef.document(docId).set(payload).await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "shared_photos/$docId")
      false
    }
  }

  suspend fun deleteSharedPhoto(photo: SharedPhotoEntity): Boolean {
    val pRef = sharedPhotosRef ?: return false
    val docId = photo.docId.ifBlank { return false }
    return try {
      pRef.document(docId).delete().await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "shared_photos/$docId")
      false
    }
  }

  suspend fun addTeacher(username: String, assignedClass: Int): TeacherEntity? {
    val uid = currentUid() ?: return null
    val tRef = teachersRef ?: return null
    val cleanName = username.trim().take(80)
    val legacyId = nextPositiveLegacyId()
    val docId = "teacher_${slug(cleanName)}_${legacyId}"
    val payload =
      mapOf(
        "schoolId" to SchoolConstants.SCHOOL_ID,
        "legacyId" to legacyId,
        "username" to cleanName,
        "assignedClass" to assignedClass,
        "createdByUid" to uid,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
    return try {
      tRef.document(docId).set(payload).await()
      TeacherEntity(
        id = legacyId,
        username = cleanName,
        assignedClass = assignedClass,
        customPassword = null,
        createdAtMillis = System.currentTimeMillis(),
        docId = docId,
        claimedByUid = null,
        createdByUid = uid,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "teachers/$docId")
      null
    }
  }

  suspend fun deleteTeacher(teacher: TeacherEntity): Boolean {
    val tRef = teachersRef ?: return false
    val docId = teacher.docId.ifBlank { return false }
    return try {
      tRef.document(docId).delete().await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, "teachers/$docId")
      false
    }
  }

  suspend fun setTeacherCustomPassword(teacher: TeacherEntity, customPassword: String): Boolean {
    val uid = currentUid() ?: return false
    val tRef = teachersRef ?: return false
    val tsRef = teacherSessionsRef ?: return false
    val docId = teacher.docId.ifBlank { return false }
    return try {
      tRef
        .document(docId)
        .update(
          mapOf(
            "customPassword" to customPassword,
            "claimedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      tsRef
        .document(uid)
        .set(
          mapOf(
            "schoolId" to SchoolConstants.SCHOOL_ID,
            "teacherDocId" to docId,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "teachers/$docId")
      false
    }
  }

  suspend fun setStudentCustomPassword(student: StudentEntity, customPassword: String): Boolean {
    val uid = currentUid() ?: return false
    val sRef = studentsRef ?: return false
    val docId = student.docId.ifBlank { "st_${student.id}" }
    return try {
      sRef
        .document(docId)
        .update(
          mapOf(
            "customPassword" to customPassword,
            "claimedByUid" to uid,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "students/$docId")
      false
    }
  }

  suspend fun getParentAccount(username: String): ParentAccountEntity? {
    val paRef = parentAccountsRef ?: return null
    val targetLower = username.trim().lowercase()
    return try {
      val snap =
        paRef
          .whereEqualTo("schoolId", SchoolConstants.SCHOOL_ID)
          .get()
          .await()
      snap.documents
        .mapNotNull { docToParentAccount(it) }
        .firstOrNull { it.username.trim().lowercase() == targetLower }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "parent_accounts")
      null
    }
  }

  suspend fun setParentCustomPassword(username: String, customPassword: String): Boolean {
    val uid = currentUid() ?: return false
    val paRef = parentAccountsRef ?: return false
    val cleanName = username.trim().take(80)
    val docId = "parent_${slug(cleanName)}"
    return try {
      val existing = paRef.document(docId).get().await()
      if (existing.exists()) {
        paRef
          .document(docId)
          .update(
            mapOf(
              "customPassword" to customPassword,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        paRef
          .document(docId)
          .set(
            mapOf(
              "schoolId" to SchoolConstants.SCHOOL_ID,
              "legacyId" to nextPositiveLegacyId(),
              "username" to cleanName,
              "customPassword" to customPassword,
              "createdByUid" to uid,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "parent_accounts/$docId")
      false
    }
  }

  private fun docToStudent(doc: DocumentSnapshot): StudentEntity? {
    if (!doc.exists()) return null
    val legacyId = doc.estimateInt("legacyId")
    val name = doc.estimateString("name")
    if (legacyId <= 0 || name.isBlank()) return null
    return StudentEntity(
      id = legacyId,
      name = name,
      rollNo = doc.estimateInt("rollNo", 1),
      classLevel = doc.estimateInt("classLevel", 1),
      parentName = doc.estimateString("parentName"),
      isPresentToday = doc.estimateBool("isPresentToday", true),
      attendanceHistoryCsv = doc.estimateString("attendanceHistoryCsv"),
      lastAttendanceDate = doc.estimateString("lastAttendanceDate"),
      customPassword = doc.estimateNullableString("customPassword"),
      docId = doc.id,
      claimedByUid = doc.estimateNullableString("claimedByUid"),
      createdByUid = doc.estimateString("createdByUid"),
    )
  }

  private fun docToMark(doc: DocumentSnapshot): MarkEntity? {
    if (!doc.exists()) return null
    val studentId = doc.estimateInt("studentId")
    val subject = doc.estimateString("subject")
    if (studentId <= 0 || subject.isBlank()) return null
    return MarkEntity(
      id = doc.estimateInt("legacyId", 1),
      studentId = studentId,
      classLevel = doc.estimateInt("classLevel", 1),
      examType = doc.estimateString("examType", ExamType.TEST.id),
      subject = subject,
      marksObtained = doc.estimateInt("marksObtained", 0),
      maxMarks = doc.estimateInt("maxMarks", SchoolConstants.DEFAULT_MAX_MARKS),
      updatedAtMillis = doc.getTimestamp("updatedAt")?.toDate()?.time ?: 0L,
      docId = doc.id,
      createdByUid = doc.estimateString("createdByUid"),
    )
  }

  private fun docToMarkHistory(doc: DocumentSnapshot): MarkHistoryEntity? {
    if (!doc.exists()) return null
    val studentId = doc.estimateInt("studentId")
    if (studentId <= 0) return null
    return MarkHistoryEntity(
      id = doc.estimateInt("legacyId", 1),
      studentId = studentId,
      studentName = doc.estimateString("studentName", "Student"),
      rollNo = doc.estimateInt("rollNo", 1),
      classLevel = doc.estimateInt("classLevel", 1),
      examType = doc.estimateString("examType", ExamType.TEST.id),
      subject = doc.estimateString("subject"),
      marksObtained = doc.estimateInt("marksObtained", 0),
      maxMarks = doc.estimateInt("maxMarks", SchoolConstants.DEFAULT_MAX_MARKS),
      updatedBy = doc.estimateString("updatedBy"),
      dateLabel = doc.estimateString("dateLabel"),
      createdAtMillis = doc.estimateLong("createdAtMillis", 0L),
      docId = doc.id,
    )
  }

  private fun docToNotice(doc: DocumentSnapshot): NoticeEntity? {
    if (!doc.exists()) return null
    val title = doc.estimateString("title")
    if (title.isBlank()) return null
    return NoticeEntity(
      id = doc.estimateInt("legacyId", 1),
      title = title,
      message = doc.estimateString("message"),
      targetClass = doc.estimateNullableInt("targetClass"),
      authorName = doc.estimateString("authorName"),
      authorRole = doc.estimateString("authorRole"),
      category = doc.estimateString("category", "General"),
      createdAtMillis = doc.estimateLong("createdAtMillis", 0L),
      dateLabel = doc.estimateString("dateLabel"),
      docId = doc.id,
    )
  }

  private fun docToSharedPhoto(doc: DocumentSnapshot): SharedPhotoEntity? {
    if (!doc.exists()) return null
    val title = doc.estimateString("title")
    val base64 = doc.estimateNullableString("photoBase64")
    if (title.isBlank() || base64.isNullOrBlank()) return null
    return SharedPhotoEntity(
      id = doc.estimateInt("legacyId", 1),
      title = title,
      caption = doc.estimateString("caption"),
      filePath = "",
      targetClass = doc.estimateNullableInt("targetClass"),
      teacherName = doc.estimateString("teacherName", "Teacher"),
      dateLabel = doc.estimateString("dateLabel"),
      createdAtMillis = doc.estimateLong("createdAtMillis", 0L),
      docId = doc.id,
      photoBase64 = base64,
    )
  }

  private fun docToTeacher(doc: DocumentSnapshot): TeacherEntity? {
    if (!doc.exists()) return null
    val username = doc.estimateString("username")
    if (username.isBlank()) return null
    return TeacherEntity(
      id = doc.estimateInt("legacyId", 1),
      username = username,
      assignedClass = doc.estimateInt("assignedClass", 1),
      customPassword = doc.estimateNullableString("customPassword"),
      createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
      docId = doc.id,
      claimedByUid = doc.estimateNullableString("claimedByUid"),
      createdByUid = doc.estimateString("createdByUid"),
    )
  }

  private fun docToParentAccount(doc: DocumentSnapshot): ParentAccountEntity? {
    if (!doc.exists()) return null
    val username = doc.estimateString("username")
    val password = doc.estimateString("customPassword")
    if (username.isBlank() || password.isBlank()) return null
    return ParentAccountEntity(
      id = doc.estimateInt("legacyId", 1),
      username = username,
      customPassword = password,
      createdAtMillis = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L,
      docId = doc.id,
    )
  }
}

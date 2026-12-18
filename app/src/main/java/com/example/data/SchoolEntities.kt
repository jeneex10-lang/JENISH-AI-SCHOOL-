package com.example.data

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.Ignore
import androidx.room.PrimaryKey

@Keep
@Entity(tableName = "students")
data class StudentEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val name: String,
  val rollNo: Int,
  val classLevel: Int, // 0 = Balvatika, 1..8 = Class 1..8
  val parentName: String,
  val isPresentToday: Boolean,
  val attendanceHistoryCsv: String,
  val lastAttendanceDate: String = "",
  val customPassword: String? = null,
  @Ignore val docId: String = "",
  @Ignore val claimedByUid: String? = null,
  @Ignore val createdByUid: String = "",
) {
  constructor(
    id: Int,
    name: String,
    rollNo: Int,
    classLevel: Int,
    parentName: String,
    isPresentToday: Boolean,
    attendanceHistoryCsv: String,
    lastAttendanceDate: String = "",
    customPassword: String? = null,
  ) : this(
    id = id,
    name = name,
    rollNo = rollNo,
    classLevel = classLevel,
    parentName = parentName,
    isPresentToday = isPresentToday,
    attendanceHistoryCsv = attendanceHistoryCsv,
    lastAttendanceDate = lastAttendanceDate,
    customPassword = customPassword,
    docId = "",
    claimedByUid = null,
    createdByUid = "",
  )
}

@Keep
@Entity(tableName = "marks")
data class MarkEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val studentId: Int,
  val classLevel: Int,
  val examType: String,
  val subject: String,
  val marksObtained: Int,
  val maxMarks: Int,
  val updatedAtMillis: Long = 0L,
  @Ignore val docId: String = "",
  @Ignore val createdByUid: String = "",
) {
  constructor(
    id: Int,
    studentId: Int,
    classLevel: Int,
    examType: String,
    subject: String,
    marksObtained: Int,
    maxMarks: Int,
    updatedAtMillis: Long = 0L,
  ) : this(
    id = id,
    studentId = studentId,
    classLevel = classLevel,
    examType = examType,
    subject = subject,
    marksObtained = marksObtained,
    maxMarks = maxMarks,
    updatedAtMillis = updatedAtMillis,
    docId = "",
    createdByUid = "",
  )
}

@Keep
@Entity(tableName = "mark_history")
data class MarkHistoryEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val studentId: Int,
  val studentName: String,
  val rollNo: Int,
  val classLevel: Int,
  val examType: String,
  val subject: String,
  val marksObtained: Int,
  val maxMarks: Int,
  val updatedBy: String,
  val dateLabel: String,
  val createdAtMillis: Long,
  @Ignore val docId: String = "",
) {
  constructor(
    id: Int,
    studentId: Int,
    studentName: String,
    rollNo: Int,
    classLevel: Int,
    examType: String,
    subject: String,
    marksObtained: Int,
    maxMarks: Int,
    updatedBy: String,
    dateLabel: String,
    createdAtMillis: Long,
  ) : this(
    id = id,
    studentId = studentId,
    studentName = studentName,
    rollNo = rollNo,
    classLevel = classLevel,
    examType = examType,
    subject = subject,
    marksObtained = marksObtained,
    maxMarks = maxMarks,
    updatedBy = updatedBy,
    dateLabel = dateLabel,
    createdAtMillis = createdAtMillis,
    docId = "",
  )
}

@Keep
@Entity(tableName = "notices")
data class NoticeEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val title: String,
  val message: String,
  val targetClass: Int?, // null = All School (Balvatika & Classes 1-8)
  val authorName: String,
  val authorRole: String,
  val category: String,
  val createdAtMillis: Long,
  val dateLabel: String,
  @Ignore val docId: String = "",
) {
  constructor(
    id: Int,
    title: String,
    message: String,
    targetClass: Int?,
    authorName: String,
    authorRole: String,
    category: String,
    createdAtMillis: Long,
    dateLabel: String,
  ) : this(
    id = id,
    title = title,
    message = message,
    targetClass = targetClass,
    authorName = authorName,
    authorRole = authorRole,
    category = category,
    createdAtMillis = createdAtMillis,
    dateLabel = dateLabel,
    docId = "",
  )
}

@Keep
@Entity(tableName = "shared_photos")
data class SharedPhotoEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val title: String,
  val caption: String,
  val filePath: String,
  val targetClass: Int?, // null = All School (Balvatika & Classes 1-8)
  val teacherName: String,
  val dateLabel: String,
  val createdAtMillis: Long,
  @Ignore val docId: String = "",
  @Ignore val photoBase64: String? = null,
) {
  constructor(
    id: Int,
    title: String,
    caption: String,
    filePath: String,
    targetClass: Int?,
    teacherName: String,
    dateLabel: String,
    createdAtMillis: Long,
  ) : this(
    id = id,
    title = title,
    caption = caption,
    filePath = filePath,
    targetClass = targetClass,
    teacherName = teacherName,
    dateLabel = dateLabel,
    createdAtMillis = createdAtMillis,
    docId = "",
    photoBase64 = null,
  )
}

@Keep
@Entity(tableName = "teachers")
data class TeacherEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val username: String,
  val assignedClass: Int = 1,
  val customPassword: String? = null,
  val createdAtMillis: Long = 0L,
  @Ignore val docId: String = "",
  @Ignore val claimedByUid: String? = null,
  @Ignore val createdByUid: String = "",
) {
  constructor(
    id: Int,
    username: String,
    assignedClass: Int = 1,
    customPassword: String? = null,
    createdAtMillis: Long = 0L,
  ) : this(
    id = id,
    username = username,
    assignedClass = assignedClass,
    customPassword = customPassword,
    createdAtMillis = createdAtMillis,
    docId = "",
    claimedByUid = null,
    createdByUid = "",
  )
}

@Keep
@Entity(tableName = "parent_accounts")
data class ParentAccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val username: String,
  val customPassword: String,
  val createdAtMillis: Long = 0L,
  @Ignore val docId: String = "",
) {
  constructor(
    id: Int,
    username: String,
    customPassword: String,
    createdAtMillis: Long = 0L,
  ) : this(
    id = id,
    username = username,
    customPassword = customPassword,
    createdAtMillis = createdAtMillis,
    docId = "",
  )
}

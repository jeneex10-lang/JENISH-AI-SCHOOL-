package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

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
)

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
)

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
)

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
)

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
)

@Entity(tableName = "teachers")
data class TeacherEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val username: String,
  val assignedClass: Int = 1,
  val customPassword: String? = null,
  val createdAtMillis: Long = 0L,
)

@Entity(tableName = "parent_accounts")
data class ParentAccountEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val username: String,
  val customPassword: String,
  val createdAtMillis: Long = 0L,
)

package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "students")
data class StudentEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val name: String,
  val rollNo: Int,
  val classLevel: Int,
  val parentName: String,
  val isPresentToday: Boolean,
  val attendanceHistoryCsv: String,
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
)

@Entity(tableName = "notices")
data class NoticeEntity(
  @PrimaryKey(autoGenerate = true) val id: Int = 0,
  val title: String,
  val message: String,
  val targetClass: Int?, // null = school-wide (Classes 1-8, Teachers, Parents)
  val authorName: String,
  val authorRole: String,
  val category: String,
  val createdAtMillis: Long,
  val dateLabel: String,
)

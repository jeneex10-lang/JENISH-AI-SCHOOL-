package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SchoolDao {
  @Query("SELECT * FROM students ORDER BY classLevel ASC, rollNo ASC")
  fun observeAllStudents(): Flow<List<StudentEntity>>

  @Query("SELECT * FROM students WHERE classLevel = :classLevel ORDER BY rollNo ASC")
  fun observeStudentsByClass(classLevel: Int): Flow<List<StudentEntity>>

  @Query("SELECT * FROM marks ORDER BY classLevel ASC, studentId ASC")
  fun observeAllMarks(): Flow<List<MarkEntity>>

  @Query("SELECT * FROM marks WHERE studentId = :studentId")
  fun observeMarksForStudent(studentId: Int): Flow<List<MarkEntity>>

  @Query("SELECT * FROM notices ORDER BY createdAtMillis DESC")
  fun observeAllNotices(): Flow<List<NoticeEntity>>

  @Query(
    "SELECT * FROM notices WHERE targetClass IS NULL OR targetClass = :classLevel ORDER BY createdAtMillis DESC"
  )
  fun observeNoticesForClass(classLevel: Int): Flow<List<NoticeEntity>>

  @Query("SELECT COUNT(*) FROM students")
  suspend fun getStudentCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStudents(students: List<StudentEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMarks(marks: List<MarkEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotices(notices: List<NoticeEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotice(notice: NoticeEntity): Long

  @Update
  suspend fun updateStudents(students: List<StudentEntity>)

  @Update
  suspend fun updateMarks(marks: List<MarkEntity>)

  @Query("DELETE FROM notices WHERE id = :noticeId")
  suspend fun deleteNoticeById(noticeId: Int)
}

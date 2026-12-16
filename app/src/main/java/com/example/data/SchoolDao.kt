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

  @Query("SELECT * FROM mark_history ORDER BY createdAtMillis DESC")
  fun observeAllMarkHistory(): Flow<List<MarkHistoryEntity>>

  @Query("SELECT * FROM notices ORDER BY createdAtMillis DESC")
  fun observeAllNotices(): Flow<List<NoticeEntity>>

  @Query("SELECT COUNT(*) FROM students")
  suspend fun getStudentCount(): Int

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStudents(students: List<StudentEntity>): List<Long>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertStudent(student: StudentEntity): Long

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMarks(marks: List<MarkEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertMarkHistory(entries: List<MarkHistoryEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotices(notices: List<NoticeEntity>)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertNotice(notice: NoticeEntity): Long

  @Update
  suspend fun updateStudents(students: List<StudentEntity>)

  @Update
  suspend fun updateMarks(marks: List<MarkEntity>)

  @Query("DELETE FROM students WHERE id = :studentId")
  suspend fun deleteStudentById(studentId: Int)

  @Query("DELETE FROM marks WHERE studentId = :studentId")
  suspend fun deleteMarksForStudent(studentId: Int)

  @Query("DELETE FROM notices WHERE id = :noticeId")
  suspend fun deleteNoticeById(noticeId: Int)

  @Query("SELECT * FROM shared_photos ORDER BY createdAtMillis DESC")
  fun observeAllSharedPhotos(): Flow<List<SharedPhotoEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertSharedPhoto(photo: SharedPhotoEntity): Long

  @Query("DELETE FROM shared_photos WHERE id = :photoId")
  suspend fun deleteSharedPhotoById(photoId: Int)
}

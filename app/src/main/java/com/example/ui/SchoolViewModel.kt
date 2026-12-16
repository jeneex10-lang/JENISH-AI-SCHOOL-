package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.MarkEntity
import com.example.data.NoticeEntity
import com.example.data.SchoolConstants
import com.example.data.SchoolDatabase
import com.example.data.SchoolRepository
import com.example.data.StudentEntity
import com.example.data.UserRole
import com.example.data.UserSession
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SchoolViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: SchoolRepository

  init {
    val dao = SchoolDatabase.getDatabase(application).schoolDao()
    repository = SchoolRepository(dao)
    viewModelScope.launch { repository.ensureSeeded() }
  }

  val allStudents: StateFlow<List<StudentEntity>> =
    repository.allStudents.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allMarks: StateFlow<List<MarkEntity>> =
    repository.allMarks.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val allNotices: StateFlow<List<NoticeEntity>> =
    repository.allNotices.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  private val _session = MutableStateFlow<UserSession?>(null)
  val session: StateFlow<UserSession?> = _session.asStateFlow()

  private val _loginError = MutableStateFlow<String?>(null)
  val loginError: StateFlow<String?> = _loginError.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  fun clearLoginError() {
    _loginError.value = null
  }

  fun clearStatusBanner() {
    _statusBanner.value = null
  }

  fun login(username: String, password: String, role: UserRole, selectedClass: Int?) {
    val trimmedName = username.trim()
    if (trimmedName.isEmpty()) {
      _loginError.value = "Please enter your username to continue."
      return
    }
    if (password != SchoolConstants.requiredPasswordForRole(role)) {
      _loginError.value = "Invalid password! Please enter the correct password."
      return
    }
    if (selectedClass == null || selectedClass !in 1..8) {
      _loginError.value = "Please select a valid class (Class 1 to Class 8)."
      return
    }
    _loginError.value = null
    _session.value = UserSession(username = trimmedName, role = role, selectedClass = selectedClass)
  }

  fun logout() {
    _session.value = null
    _loginError.value = null
    _statusBanner.value = null
  }

  /**
   * Resolves the active student profile for Student or Parent portals. Matches by username (or
   * first name) in the selected class, or falls back to the first student (Roll No. 01) of that
   * class so Teacher updates immediately reflect.
   */
  fun resolveStudentForSession(
    students: List<StudentEntity>,
    session: UserSession,
    explicitStudentId: Int? = null,
  ): StudentEntity? {
    val classStudents = students.filter { it.classLevel == session.selectedClass }
    if (classStudents.isEmpty()) return null
    if (explicitStudentId != null) {
      classStudents.firstOrNull { it.id == explicitStudentId }?.let {
        return it
      }
    }
    val lower = session.username.trim().lowercase()
    return classStudents.firstOrNull {
      it.name.lowercase() == lower ||
        it.name.lowercase().startsWith("$lower ") ||
        it.parentName.lowercase() == lower
    } ?: classStudents.firstOrNull()
  }

  fun saveClassMarks(
    classLevel: Int,
    examType: ExamType,
    maxMarks: Int,
    editedMarks: Map<Pair<Int, String>, Int>,
  ) {
    viewModelScope.launch {
      val currentMarks =
        allMarks.value.filter { it.classLevel == classLevel && it.examType == examType.id }
      val updates =
        currentMarks.map { mark ->
          val newValue = editedMarks[mark.studentId to mark.subject]
          if (newValue != null) {
            mark.copy(marksObtained = newValue.coerceIn(0, maxMarks), maxMarks = maxMarks)
          } else {
            mark.copy(maxMarks = maxMarks, marksObtained = mark.marksObtained.coerceIn(0, maxMarks))
          }
        }
      repository.saveMarks(updates)
      _statusBanner.value =
        "Saved ${examType.label} marks for Class $classLevel — synced to Student & Parent portals!"
    }
  }

  fun saveClassAttendance(classLevel: Int, attendanceMap: Map<Int, Boolean>) {
    viewModelScope.launch {
      val classStudents = allStudents.value.filter { it.classLevel == classLevel }
      val updates =
        classStudents.mapNotNull { student ->
          val presentToday = attendanceMap[student.id] ?: return@mapNotNull null
          val updatedCsv = AcademicUtils.toggleTodayAttendance(student.attendanceHistoryCsv, presentToday)
          student.copy(isPresentToday = presentToday, attendanceHistoryCsv = updatedCsv)
        }
      repository.saveAttendance(updates)
      _statusBanner.value =
        "Attendance updated for Class $classLevel (${updates.count { it.isPresentToday }}/${updates.size} Present)"
    }
  }

  fun publishNotice(title: String, message: String, targetClass: Int?, category: String) {
    val activeSession = _session.value ?: return
    if (title.isBlank() || message.isBlank()) return
    viewModelScope.launch {
      repository.publishNotice(
        title = title,
        message = message,
        targetClass = targetClass,
        authorName = activeSession.username,
        authorRole = if (activeSession.role == UserRole.ADMIN) "Admin" else "Teacher",
        category = category,
      )
      _statusBanner.value =
        if (targetClass == null) {
          "School-wide announcement broadcast to all Classes 1–8!"
        } else {
          "Notice published exclusively to Class $targetClass Students & Parents!"
        }
    }
  }

  fun deleteNotice(noticeId: Int) {
    viewModelScope.launch {
      repository.deleteNotice(noticeId)
      _statusBanner.value = "Notice removed."
    }
  }
}

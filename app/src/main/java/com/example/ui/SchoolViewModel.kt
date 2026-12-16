package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.MarkEntity
import com.example.data.MarkHistoryEntity
import com.example.data.NoticeEntity
import com.example.data.ProfilePhotoStore
import com.example.data.SchoolConstants
import com.example.data.SchoolDatabase
import com.example.data.SchoolRepository
import com.example.data.SharedPhotoEntity
import com.example.data.StudentEntity
import com.example.data.UserRole
import com.example.data.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

  val allMarkHistory: StateFlow<List<MarkHistoryEntity>> =
    repository.allMarkHistory.stateIn(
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

  val allSharedPhotos: StateFlow<List<SharedPhotoEntity>> =
    repository.allSharedPhotos.stateIn(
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

  private val _profilePhoto = MutableStateFlow<ImageBitmap?>(null)
  val profilePhoto: StateFlow<ImageBitmap?> = _profilePhoto.asStateFlow()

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
    if (!SchoolConstants.isValidPasswordForRole(role, password)) {
      _loginError.value = "Invalid password! Please enter the correct password."
      return
    }
    if (selectedClass == null || selectedClass !in SchoolConstants.CLASSES) {
      _loginError.value = "Please select a valid class (Balvatika or Class 1 to Class 8)."
      return
    }
    _loginError.value = null
    val newSession = UserSession(username = trimmedName, role = role, selectedClass = selectedClass)
    _session.value = newSession
    viewModelScope.launch {
      _profilePhoto.value =
        if (role == UserRole.TEACHER) {
          withContext(Dispatchers.IO) {
            ProfilePhotoStore.loadPhoto(getApplication(), role, trimmedName)
          }
        } else {
          null
        }
    }
  }

  fun logout() {
    _session.value = null
    _loginError.value = null
    _statusBanner.value = null
    _profilePhoto.value = null
  }

  fun updateProfilePhoto(uri: Uri) {
    val active = _session.value ?: return
    if (active.role != UserRole.TEACHER) return
    viewModelScope.launch {
      val bitmap =
        withContext(Dispatchers.IO) {
          ProfilePhotoStore.savePhotoFromUri(getApplication(), active.role, active.username, uri)
        }
      if (bitmap != null) {
        _profilePhoto.value = bitmap
        _statusBanner.value = "Profile photo updated!"
      } else {
        _statusBanner.value = "Could not load selected photo."
      }
    }
  }

  fun removeProfilePhoto() {
    val active = _session.value ?: return
    if (active.role != UserRole.TEACHER) return
    viewModelScope.launch {
      withContext(Dispatchers.IO) {
        ProfilePhotoStore.clearPhoto(getApplication(), active.role, active.username)
      }
      _profilePhoto.value = null
      _statusBanner.value = "Profile photo removed."
    }
  }

  fun findTeacherAddedChild(
    students: List<StudentEntity>,
    childNameQuery: String,
    preferredClass: Int,
  ): StudentEntity? {
    val normalized = childNameQuery.trim().lowercase()
    if (normalized.isEmpty()) return null
    return students.firstOrNull {
      it.classLevel == preferredClass && it.name.trim().lowercase() == normalized
    } ?: students.firstOrNull {
      it.name.trim().lowercase() == normalized
    }
  }

  fun resolveStudentForSession(
    students: List<StudentEntity>,
    session: UserSession,
    explicitStudentId: Int? = null,
  ): StudentEntity? {
    if (explicitStudentId != null) {
      students.firstOrNull { it.id == explicitStudentId }?.let {
        return it
      }
    }
    if (session.role == UserRole.PARENT) {
      return null
    }
    val classStudents = students.filter { it.classLevel == session.selectedClass }
    if (classStudents.isEmpty()) return null
    val lower = session.username.trim().lowercase()
    return classStudents.firstOrNull {
      it.name.lowercase() == lower ||
        it.name.lowercase().startsWith("$lower ") ||
        it.parentName.lowercase() == lower
    } ?: classStudents.firstOrNull()
  }

  fun addStudent(
    name: String,
    classLevel: Int,
    parentName: String,
    onAdded: ((StudentEntity) -> Unit)? = null,
  ) {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      val classRoster = allStudents.value.filter { it.classLevel == classLevel }
      val created = repository.addStudent(trimmed, classLevel, parentName, classRoster)
      _statusBanner.value =
        "Added ${created.name} (${SchoolConstants.classDisplayName(classLevel)}, Roll ${created.rollNo})"
      onAdded?.invoke(created)
    }
  }

  fun deleteStudent(student: StudentEntity) {
    viewModelScope.launch {
      repository.deleteStudent(student.id)
      _statusBanner.value = "Removed ${student.name}."
    }
  }

  fun saveClassMarks(
    classLevel: Int,
    examType: ExamType,
    maxMarks: Int,
    editedMarks: Map<Pair<Int, String>, Int>,
  ) {
    val active = _session.value ?: return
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
      repository.saveMarks(
        marksToUpdate = updates,
        students = allStudents.value,
        updatedBy = "${active.username} (${active.role.shortLabel})",
      )
      _statusBanner.value =
        "Saved ${examType.label} marks for ${SchoolConstants.classDisplayName(classLevel)} — synced to all portals & Mark History!"
    }
  }

  fun saveClassAttendance(classLevel: Int, attendanceMap: Map<Int, Boolean>) {
    viewModelScope.launch {
      val todayDate = AcademicUtils.todayDateFormatted()
      val classStudents = allStudents.value.filter { it.classLevel == classLevel }
      val updates =
        classStudents.mapNotNull { student ->
          val presentToday = attendanceMap[student.id] ?: return@mapNotNull null
          val updatedCsv = AcademicUtils.toggleTodayAttendance(student.attendanceHistoryCsv, presentToday)
          student.copy(
            isPresentToday = presentToday,
            attendanceHistoryCsv = updatedCsv,
            lastAttendanceDate = todayDate,
          )
        }
      repository.saveAttendance(updates)
      _statusBanner.value =
        "Attendance saved for ${SchoolConstants.classDisplayName(classLevel)} ($todayDate) — ${updates.count { it.isPresentToday }}/${updates.size} Present"
    }
  }

  fun publishNotice(title: String, message: String, targetClass: Int?, category: String) {
    val activeSession = _session.value ?: return
    if (activeSession.role != UserRole.TEACHER && activeSession.role != UserRole.ADMIN) return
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
          "All-School announcement sent to Balvatika & Classes 1–8!"
        } else {
          "Announcement published to ${SchoolConstants.classDisplayName(targetClass)}!"
        }
    }
  }

  fun deleteNotice(noticeId: Int) {
    viewModelScope.launch {
      repository.deleteNotice(noticeId)
      _statusBanner.value = "Notice removed."
    }
  }

  fun sharePhoto(title: String, caption: String, targetClass: Int?, uri: Uri) {
    val activeSession = _session.value ?: return
    if (activeSession.role != UserRole.TEACHER) return
    viewModelScope.launch {
      val savedPath =
        withContext(Dispatchers.IO) {
          ProfilePhotoStore.saveSharedPhotoFromUri(getApplication(), uri)
        }
      if (savedPath == null) {
        _statusBanner.value = "Could not load selected photo."
        return@launch
      }
      repository.addSharedPhoto(
        title = title,
        caption = caption,
        filePath = savedPath,
        targetClass = targetClass,
        teacherName = activeSession.username,
      )
      _statusBanner.value =
        if (targetClass == null) {
          "Photo shared with All School (Students & Parents)!"
        } else {
          "Photo shared with ${SchoolConstants.classDisplayName(targetClass)} Students & Parents!"
        }
    }
  }

  fun deleteSharedPhoto(photo: SharedPhotoEntity) {
    val activeSession = _session.value ?: return
    if (activeSession.role != UserRole.TEACHER) return
    viewModelScope.launch {
      withContext(Dispatchers.IO) { ProfilePhotoStore.deleteFilePath(photo.filePath) }
      repository.deleteSharedPhoto(photo.id)
      _statusBanner.value = "Shared photo removed."
    }
  }
}

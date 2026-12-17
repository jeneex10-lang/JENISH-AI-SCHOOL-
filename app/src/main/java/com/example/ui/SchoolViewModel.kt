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
import com.example.data.PendingPasswordSetup
import com.example.data.ProfilePhotoStore
import com.example.data.SchoolConstants
import com.example.data.SchoolDatabase
import com.example.data.SchoolNotificationHelper
import com.example.data.SchoolRepository
import com.example.data.SessionStore
import com.example.data.SharedPhotoEntity
import com.example.data.StudentEntity
import com.example.data.TeacherEntity
import com.example.data.UserRole
import com.example.data.UserSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SchoolViewModel(application: Application) : AndroidViewModel(application) {
  private val repository: SchoolRepository

  val allStudents: StateFlow<List<StudentEntity>>
  val allMarks: StateFlow<List<MarkEntity>>
  val allMarkHistory: StateFlow<List<MarkHistoryEntity>>
  val allNotices: StateFlow<List<NoticeEntity>>
  val allSharedPhotos: StateFlow<List<SharedPhotoEntity>>
  val allTeachers: StateFlow<List<TeacherEntity>>

  private val _session = MutableStateFlow<UserSession?>(null)
  val session: StateFlow<UserSession?> = _session.asStateFlow()

  private val _pendingPasswordSetup = MutableStateFlow<PendingPasswordSetup?>(null)
  val pendingPasswordSetup: StateFlow<PendingPasswordSetup?> = _pendingPasswordSetup.asStateFlow()

  private val _loginError = MutableStateFlow<String?>(null)
  val loginError: StateFlow<String?> = _loginError.asStateFlow()

  private val _passwordSetupError = MutableStateFlow<String?>(null)
  val passwordSetupError: StateFlow<String?> = _passwordSetupError.asStateFlow()

  private val _statusBanner = MutableStateFlow<String?>(null)
  val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

  private val _profilePhoto = MutableStateFlow<ImageBitmap?>(null)
  val profilePhoto: StateFlow<ImageBitmap?> = _profilePhoto.asStateFlow()

  private val _verifiedParentChildId = MutableStateFlow<Int?>(null)
  val verifiedParentChildId: StateFlow<Int?> = _verifiedParentChildId.asStateFlow()

  private val _parentChildError = MutableStateFlow<String?>(null)
  val parentChildError: StateFlow<String?> = _parentChildError.asStateFlow()

  init {
    val dao = SchoolDatabase.getDatabase(application).schoolDao()
    repository = SchoolRepository(dao)

    allStudents =
      repository.allStudents.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )
    allMarks =
      repository.allMarks.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )
    allMarkHistory =
      repository.allMarkHistory.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )
    allNotices =
      repository.allNotices.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )
    allSharedPhotos =
      repository.allSharedPhotos.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )
    allTeachers =
      repository.allTeachers.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

    SchoolNotificationHelper.ensureChannel(application)

    // Restore persistent session across app restarts
    val savedSession = SessionStore.loadSession(application)
    if (savedSession != null) {
      _session.value = savedSession
      if (savedSession.role == UserRole.PARENT) {
        _verifiedParentChildId.value = SessionStore.loadVerifiedChildId(application)
      }
      if (savedSession.role == UserRole.TEACHER) {
        viewModelScope.launch {
          _profilePhoto.value =
            withContext(Dispatchers.IO) {
              ProfilePhotoStore.loadPhoto(application, savedSession.role, savedSession.username)
            }
        }
      }
    }

    viewModelScope.launch {
      ensureInitialSeed()
      if (savedSession != null) {
        when (savedSession.role) {
          UserRole.STUDENT -> {
            val students = repository.allStudents.first()
            val exists =
              students.any {
                it.classLevel == savedSession.selectedClass &&
                  it.name.trim().equals(savedSession.username.trim(), ignoreCase = true)
              }
            if (!exists) {
              logout()
            }
          }
          UserRole.TEACHER -> {
            val teachers = repository.allTeachers.first()
            val exists =
              teachers.any {
                it.username.trim().equals(savedSession.username.trim(), ignoreCase = true)
              }
            if (!exists) {
              logout()
            }
          }
          UserRole.PARENT -> {
            val childId = _verifiedParentChildId.value
            if (childId != null) {
              val students = repository.allStudents.first()
              if (students.none { it.id == childId }) {
                clearVerifiedParentChild()
              }
            }
          }
          UserRole.ADMIN -> Unit
        }
      }
    }
  }

  private suspend fun ensureInitialSeed() {
    val app = getApplication<Application>()
    repository.ensureSeeded(
      initialTeacherAlreadySeeded = SessionStore.isInitialTeacherSeeded(app),
      onTeachersSeeded = { SessionStore.markInitialTeacherSeeded(app) },
    )
  }

  fun clearLoginError() {
    _loginError.value = null
  }

  fun clearPasswordSetupError() {
    _passwordSetupError.value = null
  }

  fun clearStatusBanner() {
    _statusBanner.value = null
  }

  fun clearParentChildError() {
    _parentChildError.value = null
  }

  fun login(username: String, password: String, role: UserRole, selectedClass: Int?) {
    val trimmedName = username.trim()
    if (trimmedName.isEmpty()) {
      _loginError.value = "Please enter your username to continue."
      return
    }
    if (selectedClass == null || selectedClass !in SchoolConstants.CLASSES) {
      _loginError.value = "Please select a valid class (Balvatika or Class 1 to Class 8)."
      return
    }

    viewModelScope.launch {
      ensureInitialSeed()

      when (role) {
        UserRole.ADMIN -> {
          if (password != SchoolConstants.ADMIN_PASSWORD) {
            _loginError.value = "Invalid password! Please enter the correct Admin password."
            return@launch
          }
          completeSessionLogin(
            UserSession(username = trimmedName, role = UserRole.ADMIN, selectedClass = selectedClass)
          )
        }

        UserRole.TEACHER -> {
          val teachers = repository.allTeachers.first()
          val teacher =
            teachers.firstOrNull { it.username.trim().equals(trimmedName, ignoreCase = true) }
          if (teacher == null) {
            _loginError.value =
              "Teacher username \"$trimmedName\" not found! Ask Admin to add this teacher username first."
            return@launch
          }
          val customPass = teacher.customPassword
          if (customPass != null) {
            if (password != customPass) {
              _loginError.value =
                "Invalid password! Enter the personal password created for ${teacher.username}."
              return@launch
            }
            completeSessionLogin(
              UserSession(
                username = teacher.username,
                role = UserRole.TEACHER,
                selectedClass = selectedClass,
              )
            )
          } else {
            if (password != SchoolConstants.TEACHER_PASSWORD) {
              _loginError.value = "Invalid password! Please enter the correct Teacher password."
              return@launch
            }
            _loginError.value = null
            _passwordSetupError.value = null
            _pendingPasswordSetup.value =
              PendingPasswordSetup(
                username = teacher.username,
                role = UserRole.TEACHER,
                selectedClass = selectedClass,
                entityId = teacher.id,
              )
          }
        }

        UserRole.STUDENT -> {
          val students = repository.allStudents.first()
          val studentInClass =
            students.firstOrNull {
              it.classLevel == selectedClass && it.name.trim().equals(trimmedName, ignoreCase = true)
            }
          if (studentInClass == null) {
            val otherClass =
              students.firstOrNull { it.name.trim().equals(trimmedName, ignoreCase = true) }
            _loginError.value =
              if (otherClass != null) {
                "Student \"$trimmedName\" is added in ${SchoolConstants.classDisplayName(otherClass.classLevel)}. Please select that class."
              } else {
                "Student \"$trimmedName\" not found! Ask Teacher to add this student username first."
              }
            return@launch
          }
          val customPass = studentInClass.customPassword
          if (customPass != null) {
            if (password != customPass) {
              _loginError.value =
                "Invalid password! Enter the personal password created for ${studentInClass.name}."
              return@launch
            }
            completeSessionLogin(
              UserSession(
                username = studentInClass.name,
                role = UserRole.STUDENT,
                selectedClass = selectedClass,
              )
            )
          } else {
            if (password != SchoolConstants.STUDENT_PASSWORD) {
              _loginError.value = "Invalid password! Please enter the correct Student password."
              return@launch
            }
            _loginError.value = null
            _passwordSetupError.value = null
            _pendingPasswordSetup.value =
              PendingPasswordSetup(
                username = studentInClass.name,
                role = UserRole.STUDENT,
                selectedClass = selectedClass,
                entityId = studentInClass.id,
              )
          }
        }

        UserRole.PARENT -> {
          val parentAccount = repository.getParentAccount(trimmedName)
          if (parentAccount != null) {
            if (password != parentAccount.customPassword) {
              _loginError.value =
                "Invalid password! Enter the personal password created for ${parentAccount.username}."
              return@launch
            }
            completeSessionLogin(
              UserSession(
                username = parentAccount.username,
                role = UserRole.PARENT,
                selectedClass = selectedClass,
              )
            )
          } else {
            if (password != SchoolConstants.PARENT_PASSWORD) {
              _loginError.value = "Invalid password! Please enter the correct Parent password."
              return@launch
            }
            _loginError.value = null
            _passwordSetupError.value = null
            _pendingPasswordSetup.value =
              PendingPasswordSetup(
                username = trimmedName,
                role = UserRole.PARENT,
                selectedClass = selectedClass,
                entityId = null,
              )
          }
        }
      }
    }
  }

  fun cancelPasswordSetup() {
    _pendingPasswordSetup.value = null
    _passwordSetupError.value = null
  }

  fun completePasswordSetup(newPassword: String, confirmPassword: String) {
    val pending = _pendingPasswordSetup.value ?: return
    val trimmedNew = newPassword.trim()
    if (trimmedNew.length < 4) {
      _passwordSetupError.value = "Please create a password of at least 4 characters."
      return
    }
    if (newPassword != confirmPassword) {
      _passwordSetupError.value = "Passwords do not match. Please re-enter carefully."
      return
    }

    viewModelScope.launch {
      when (pending.role) {
        UserRole.STUDENT -> {
          val id = pending.entityId ?: return@launch
          repository.setStudentCustomPassword(id, trimmedNew)
        }
        UserRole.TEACHER -> {
          val id = pending.entityId ?: return@launch
          repository.setTeacherCustomPassword(id, trimmedNew)
        }
        UserRole.PARENT -> {
          repository.setParentCustomPassword(pending.username, trimmedNew)
        }
        UserRole.ADMIN -> Unit
      }
      _passwordSetupError.value = null
      _pendingPasswordSetup.value = null
      completeSessionLogin(
        UserSession(
          username = pending.username,
          role = pending.role,
          selectedClass = pending.selectedClass,
        )
      )
      _statusBanner.value = "Personal password created! Only your new password can access this account."
    }
  }

  private suspend fun completeSessionLogin(newSession: UserSession) {
    _loginError.value = null
    _session.value = newSession
    SessionStore.saveSession(getApplication(), newSession)
    _verifiedParentChildId.value = null
    _parentChildError.value = null
    _profilePhoto.value =
      if (newSession.role == UserRole.TEACHER) {
        withContext(Dispatchers.IO) {
          ProfilePhotoStore.loadPhoto(getApplication(), newSession.role, newSession.username)
        }
      } else {
        null
      }
  }

  fun logout() {
    SessionStore.clearSession(getApplication())
    _session.value = null
    _pendingPasswordSetup.value = null
    _loginError.value = null
    _passwordSetupError.value = null
    _statusBanner.value = null
    _profilePhoto.value = null
    _verifiedParentChildId.value = null
    _parentChildError.value = null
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

  fun verifyParentChild(childNameQuery: String, childPassword: String, preferredClass: Int) {
    val normalized = childNameQuery.trim().lowercase()
    if (normalized.isEmpty()) {
      _parentChildError.value = "Please enter your child's name."
      return
    }
    if (childPassword.isEmpty()) {
      _parentChildError.value = "Please enter your child's password."
      return
    }
    val students = allStudents.value
    val match =
      students.firstOrNull {
        it.classLevel == preferredClass && it.name.trim().lowercase() == normalized
      } ?: students.firstOrNull { it.name.trim().lowercase() == normalized }

    if (match == null) {
      _parentChildError.value =
        "No student named \"${childNameQuery.trim()}\" found. Only students added by the Teacher can be viewed."
      return
    }

    val expectedChildPassword = match.customPassword ?: SchoolConstants.STUDENT_PASSWORD
    if (childPassword != expectedChildPassword) {
      _parentChildError.value =
        "Incorrect child password for ${match.name}! Please enter the child's active password."
      return
    }

    _parentChildError.value = null
    _verifiedParentChildId.value = match.id
    SessionStore.saveVerifiedChildId(getApplication(), match.id)
    _statusBanner.value = "Verified ${match.name} (${SchoolConstants.classDisplayName(match.classLevel)})"
  }

  fun clearVerifiedParentChild() {
    _verifiedParentChildId.value = null
    _parentChildError.value = null
    SessionStore.saveVerifiedChildId(getApplication(), null)
  }

  fun resolveStudentForSession(
    students: List<StudentEntity>,
    session: UserSession,
    explicitStudentId: Int? = null,
  ): StudentEntity? {
    if (session.role == UserRole.PARENT) {
      val verifiedId = _verifiedParentChildId.value ?: return null
      return students.firstOrNull { it.id == verifiedId }
    }
    if (explicitStudentId != null) {
      students.firstOrNull { it.id == explicitStudentId }?.let {
        return it
      }
    }
    val classStudents = students.filter { it.classLevel == session.selectedClass }
    if (classStudents.isEmpty()) return null
    val lower = session.username.trim().lowercase()
    return classStudents.firstOrNull {
      it.name.trim().lowercase() == lower ||
        it.name.trim().lowercase().startsWith("$lower ") ||
        it.parentName.trim().lowercase() == lower
    } ?: classStudents.firstOrNull()
  }

  fun addTeacher(username: String, assignedClass: Int) {
    val active = _session.value ?: return
    if (active.role != UserRole.ADMIN) return
    val trimmed = username.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      val exists =
        allTeachers.value.any { it.username.trim().equals(trimmed, ignoreCase = true) }
      if (exists) {
        _statusBanner.value = "Teacher \"$trimmed\" already exists."
        return@launch
      }
      repository.addTeacher(trimmed, assignedClass)
      _statusBanner.value =
        "Added Teacher \"$trimmed\" (${SchoolConstants.classDisplayName(assignedClass)})"
    }
  }

  fun deleteTeacher(teacher: TeacherEntity) {
    val active = _session.value ?: return
    if (active.role != UserRole.ADMIN) return
    viewModelScope.launch {
      repository.deleteTeacher(teacher.id)
      _statusBanner.value = "Removed Teacher ${teacher.username}."
    }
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
      if (_verifiedParentChildId.value == student.id) {
        clearVerifiedParentChild()
      }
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
    val classStudents = allStudents.value.filter { it.classLevel == classLevel }
    if (classStudents.isEmpty()) return
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val subjects = SchoolConstants.subjectsForClass(classLevel)
      val existingMap =
        allMarks.value
          .filter { it.classLevel == classLevel && it.examType == examType.id }
          .associateBy { it.studentId to it.subject }

      val marksToSave = mutableListOf<MarkEntity>()
      for (student in classStudents) {
        for (subject in subjects) {
          val key = student.id to subject
          val existing = existingMap[key]
          val rawScore = editedMarks[key] ?: existing?.marksObtained ?: 0
          marksToSave.add(
            MarkEntity(
              id = existing?.id ?: 0,
              studentId = student.id,
              classLevel = classLevel,
              examType = examType.id,
              subject = subject,
              marksObtained = rawScore.coerceIn(0, maxMarks),
              maxMarks = maxMarks,
              updatedAtMillis = now,
            )
          )
        }
      }
      repository.saveMarks(
        marksToSave = marksToSave,
        students = allStudents.value,
        updatedBy = "${active.username} (${active.role.shortLabel})",
      )
      _statusBanner.value =
        "Saved ${examType.label} marks for ${SchoolConstants.classDisplayName(classLevel)} — synced to all portals & Mark History!"
    }
  }

  fun saveClassAttendance(classLevel: Int, attendanceMap: Map<Int, Boolean>) {
    val classStudents = allStudents.value.filter { it.classLevel == classLevel }
    if (classStudents.isEmpty()) return
    viewModelScope.launch {
      val todayDate = AcademicUtils.todayDateFormatted()
      val shortDate = AcademicUtils.todayShortDate()
      val updates =
        classStudents.map { student ->
          val presentToday = attendanceMap[student.id] ?: student.isPresentToday
          val updatedCsv =
            AcademicUtils.recordAttendanceForDate(
              existingCsv = student.attendanceHistoryCsv,
              lastDate = student.lastAttendanceDate,
              todayDate = todayDate,
              shortDate = shortDate,
              isPresentToday = presentToday,
            )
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
      val audience =
        if (targetClass == null) "All School (Balvatika & Classes 1–8)"
        else SchoolConstants.classDisplayName(targetClass)
      val notified =
        SchoolNotificationHelper.showUpdateNotification(
          context = getApplication(),
          title = "Announcement: ${title.trim()}",
          message = "$audience — ${message.trim()}",
        )
      _statusBanner.value =
        if (targetClass == null) {
          if (notified) "All-School announcement published & mobile notification sent!"
          else "All-School announcement published! (Turn on notifications to alert phone)"
        } else {
          if (notified) "Announcement published to ${SchoolConstants.classDisplayName(targetClass)} & notification sent!"
          else "Announcement published to ${SchoolConstants.classDisplayName(targetClass)}!"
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
      val audience =
        if (targetClass == null) "All School"
        else SchoolConstants.classDisplayName(targetClass)
      val notified =
        SchoolNotificationHelper.showPhotoNotification(
          context = getApplication(),
          title = "Photo Shared: ${title.trim().ifBlank { "Class Photo" }}",
          message = "Shared with $audience by ${activeSession.username}",
          filePath = savedPath,
        )
      _statusBanner.value =
        if (targetClass == null) {
          if (notified) "Photo shared with All School & mobile notification sent!"
          else "Photo shared with All School (Students & Parents)!"
        } else {
          if (notified) "Photo shared with ${SchoolConstants.classDisplayName(targetClass)} & notification sent!"
          else "Photo shared with ${SchoolConstants.classDisplayName(targetClass)} Students & Parents!"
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

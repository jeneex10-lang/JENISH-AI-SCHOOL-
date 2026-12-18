package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.FirestoreSchoolRepository
import com.example.data.GoogleAuthManager
import com.example.data.GoogleAuthResult
import com.example.data.MarkEntity
import com.example.data.MarkHistoryEntity
import com.example.data.NoticeEntity
import com.example.data.PendingPasswordSetup
import com.example.data.ProfilePhotoStore
import com.example.data.SchoolConstants
import com.example.data.SchoolNotificationHelper
import com.example.data.SessionStore
import com.example.data.SharedPhotoEntity
import com.example.data.StudentEntity
import com.example.data.TeacherEntity
import com.example.data.UserRole
import com.example.data.UserSession
import com.google.firebase.auth.FirebaseUser
import java.util.Collections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class SchoolViewModel(application: Application) : AndroidViewModel(application) {
  private val repository = FirestoreSchoolRepository(application)

  val googleUser: StateFlow<FirebaseUser?> = GoogleAuthManager.authStateFlow

  private val _googleAuthBusy = MutableStateFlow(false)
  val googleAuthBusy: StateFlow<Boolean> = _googleAuthBusy.asStateFlow()

  private val _googleAuthError = MutableStateFlow<String?>(null)
  val googleAuthError: StateFlow<String?> = _googleAuthError.asStateFlow()

  private val _isSyncingCloud = MutableStateFlow(false)
  val isSyncingCloud: StateFlow<Boolean> = _isSyncingCloud.asStateFlow()

  val allStudents: StateFlow<List<StudentEntity>> =
    googleUser
      .flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else repository.allStudents.catch { emit(emptyList()) }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val allMarks: StateFlow<List<MarkEntity>> =
    googleUser
      .flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else repository.allMarks.catch { emit(emptyList()) }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val allMarkHistory: StateFlow<List<MarkHistoryEntity>> =
    googleUser
      .flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else repository.allMarkHistory.catch { emit(emptyList()) }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val allNotices: StateFlow<List<NoticeEntity>> =
    googleUser
      .flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else repository.allNotices.catch { emit(emptyList()) }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val allSharedPhotos: StateFlow<List<SharedPhotoEntity>> =
    googleUser
      .flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else repository.allSharedPhotos.catch { emit(emptyList()) }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  val allTeachers: StateFlow<List<TeacherEntity>> =
    googleUser
      .flatMapLatest { user ->
        if (user == null) flowOf(emptyList()) else repository.allTeachers.catch { emit(emptyList()) }
      }
      .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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

  private val locallyPublishedNoticeTimes = Collections.synchronizedSet(mutableSetOf<Long>())
  private val locallyPublishedPhotoTimes = Collections.synchronizedSet(mutableSetOf<Long>())
  private var autoSignInAttempted = false

  init {
    SchoolNotificationHelper.ensureChannel(application)
    if (!GoogleAuthManager.isFirebaseConfigured(application)) {
      _googleAuthError.value =
        "Cloud sync config (google-services.json) is missing in this APK build. Download the APK directly from AI Studio or add GOOGLE_SERVICES_JSON to GitHub Secrets."
    }

    // Restore persistent portal session across app restarts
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

    // Seed default teacher and validate active session once Google Auth succeeds
    viewModelScope.launch {
      googleUser.collectLatest { user ->
        if (user == null) {
          _isSyncingCloud.value = false
          return@collectLatest
        }
        _isSyncingCloud.value = true
        ensureInitialSeed()
        val teachers = repository.allTeachers.first()
        val students = repository.allStudents.first()
        _isSyncingCloud.value = false

        val activeSaved = _session.value
        if (activeSaved != null) {
          when (activeSaved.role) {
            UserRole.STUDENT -> {
              val exists =
                students.any {
                  it.classLevel == activeSaved.selectedClass &&
                    it.name.trim().equals(activeSaved.username.trim(), ignoreCase = true)
                }
              if (!exists) logout()
            }
            UserRole.TEACHER -> {
              val teacher =
                teachers.firstOrNull {
                  it.username.trim().equals(activeSaved.username.trim(), ignoreCase = true)
                }
              if (teacher == null) {
                logout()
              } else {
                repository.bindTeacherSessionIfClaimed(teacher)
              }
            }
            UserRole.PARENT -> {
              val childId = _verifiedParentChildId.value
              if (childId != null && students.none { it.id == childId }) {
                clearVerifiedParentChild()
              }
            }
            UserRole.ADMIN -> Unit
          }
        }
      }
    }

    // Cross-device real-time Notice notifications for all connected mobile devices
    viewModelScope.launch {
      var baselineEstablished = SessionStore.loadLastNotifiedNoticeMillis(application) > 0L
      allNotices.collect { notices ->
        if (googleUser.value == null || notices.isEmpty()) return@collect
        val maxMillis = notices.maxOfOrNull { it.createdAtMillis } ?: 0L
        if (!baselineEstablished) {
          if (maxMillis > 0L) {
            SessionStore.saveLastNotifiedNoticeMillis(application, maxMillis)
          }
          baselineEstablished = true
          return@collect
        }

        val lastNotified = SessionStore.loadLastNotifiedNoticeMillis(application)
        val freshNotices =
          notices
            .filter {
              it.createdAtMillis > lastNotified &&
                !locallyPublishedNoticeTimes.contains(it.createdAtMillis)
            }
            .sortedBy { it.createdAtMillis }

        if (freshNotices.isNotEmpty()) {
          val activeSession = _session.value
          freshNotices.forEach { notice ->
            val relevantToUser =
              activeSession == null ||
                activeSession.role != UserRole.STUDENT ||
                notice.targetClass == null ||
                notice.targetClass == activeSession.selectedClass
            if (relevantToUser) {
              val audience =
                if (notice.targetClass == null) "All School"
                else SchoolConstants.classDisplayName(notice.targetClass)
              SchoolNotificationHelper.showUpdateNotification(
                context = application,
                title = "Notice: ${notice.title}",
                message = "$audience • ${notice.message}",
              )
            }
          }
          SessionStore.saveLastNotifiedNoticeMillis(
            application,
            maxOf(lastNotified, freshNotices.maxOf { it.createdAtMillis }),
          )
        } else if (maxMillis > lastNotified) {
          SessionStore.saveLastNotifiedNoticeMillis(application, maxMillis)
        }
      }
    }

    // Cross-device real-time Shared Photo notifications for all connected mobile devices
    viewModelScope.launch {
      var baselineEstablished = SessionStore.loadLastNotifiedPhotoMillis(application) > 0L
      allSharedPhotos.collect { photos ->
        if (googleUser.value == null || photos.isEmpty()) return@collect
        val maxMillis = photos.maxOfOrNull { it.createdAtMillis } ?: 0L
        if (!baselineEstablished) {
          if (maxMillis > 0L) {
            SessionStore.saveLastNotifiedPhotoMillis(application, maxMillis)
          }
          baselineEstablished = true
          return@collect
        }

        val lastNotified = SessionStore.loadLastNotifiedPhotoMillis(application)
        val freshPhotos =
          photos
            .filter {
              it.createdAtMillis > lastNotified &&
                !locallyPublishedPhotoTimes.contains(it.createdAtMillis)
            }
            .sortedBy { it.createdAtMillis }

        if (freshPhotos.isNotEmpty()) {
          val activeSession = _session.value
          freshPhotos.forEach { photo ->
            val relevantToUser =
              activeSession == null ||
                activeSession.role != UserRole.STUDENT ||
                photo.targetClass == null ||
                photo.targetClass == activeSession.selectedClass
            if (relevantToUser) {
              val audience =
                if (photo.targetClass == null) "All School"
                else SchoolConstants.classDisplayName(photo.targetClass)
              SchoolNotificationHelper.showPhotoNotification(
                context = application,
                title = "Photo Shared: ${photo.title}",
                message = "Shared with $audience by ${photo.teacherName}",
                filePath = photo.filePath.takeIf { it.isNotBlank() },
                photoBase64 = photo.photoBase64,
              )
            }
          }
          SessionStore.saveLastNotifiedPhotoMillis(
            application,
            maxOf(lastNotified, freshPhotos.maxOf { it.createdAtMillis }),
          )
        } else if (maxMillis > lastNotified) {
          SessionStore.saveLastNotifiedPhotoMillis(application, maxMillis)
        }
      }
    }
  }

  fun attemptAutoSignIn(context: Context) {
    if (autoSignInAttempted || googleUser.value != null) return
    autoSignInAttempted = true
    viewModelScope.launch {
      _googleAuthBusy.value = true
      GoogleAuthManager.attemptAutoSignIn(context)
      _googleAuthBusy.value = false
    }
  }

  fun signInWithGoogle(context: Context) {
    if (_googleAuthBusy.value) return
    viewModelScope.launch {
      _googleAuthBusy.value = true
      _googleAuthError.value = null
      when (val result = GoogleAuthManager.signInWithGoogle(context)) {
        is GoogleAuthResult.Success -> _googleAuthError.value = null
        GoogleAuthResult.Cancelled -> Unit
        is GoogleAuthResult.Error -> _googleAuthError.value = result.message
      }
      _googleAuthBusy.value = false
    }
  }

  fun signOutGoogle(context: Context) {
    viewModelScope.launch {
      logout()
      GoogleAuthManager.signOut(context)
    }
  }

  fun clearGoogleAuthError() {
    _googleAuthError.value = null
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
    if (googleUser.value == null) {
      _loginError.value = "Please sign in with Google first to sync with school cloud."
      return
    }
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
            repository.bindTeacherSessionIfClaimed(teacher)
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
      val saved =
        when (pending.role) {
          UserRole.STUDENT -> {
            val student = allStudents.value.firstOrNull { it.id == pending.entityId }
            if (student == null) false
            else repository.setStudentCustomPassword(student, trimmedNew)
          }
          UserRole.TEACHER -> {
            val teacher = allTeachers.value.firstOrNull { it.id == pending.entityId }
            if (teacher == null) false
            else repository.setTeacherCustomPassword(teacher, trimmedNew)
          }
          UserRole.PARENT -> {
            repository.setParentCustomPassword(pending.username, trimmedNew)
          }
          UserRole.ADMIN -> true
        }
      if (!saved) {
        _passwordSetupError.value = "Could not save password to cloud. Please check connection and retry."
        return@launch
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
      _statusBanner.value = "Personal password created & synced! Only your new password can access this account."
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
      val added = repository.addTeacher(trimmed, assignedClass)
      _statusBanner.value =
        if (added != null) {
          "Added Teacher \"$trimmed\" (${SchoolConstants.classDisplayName(assignedClass)}) & synced to cloud!"
        } else {
          "Could not add teacher. Please check network connection."
        }
    }
  }

  fun deleteTeacher(teacher: TeacherEntity) {
    val active = _session.value ?: return
    if (active.role != UserRole.ADMIN) return
    viewModelScope.launch {
      val deleted = repository.deleteTeacher(teacher)
      _statusBanner.value =
        if (deleted) "Removed Teacher ${teacher.username}." else "Could not remove teacher."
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
      if (created != null) {
        _statusBanner.value =
          "Added ${created.name} (${SchoolConstants.classDisplayName(classLevel)}, Roll ${created.rollNo}) & synced!"
        onAdded?.invoke(created)
      } else {
        _statusBanner.value = "Could not add student to cloud. Please retry."
      }
    }
  }

  fun deleteStudent(student: StudentEntity) {
    viewModelScope.launch {
      val deleted = repository.deleteStudent(student)
      if (deleted) {
        if (_verifiedParentChildId.value == student.id) {
          clearVerifiedParentChild()
        }
        _statusBanner.value = "Removed ${student.name}."
      } else {
        _statusBanner.value = "Only the Teacher who added ${student.name} or Admin can remove them."
      }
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
              docId = existing?.docId.orEmpty(),
              createdByUid = existing?.createdByUid.orEmpty(),
            )
          )
        }
      }
      val saved =
        repository.saveMarks(
          marksToSave = marksToSave,
          students = allStudents.value,
          updatedBy = "${active.username} (${active.role.shortLabel})",
        )
      _statusBanner.value =
        if (saved) {
          "Saved ${examType.label} marks for ${SchoolConstants.classDisplayName(classLevel)} — synced across all devices!"
        } else {
          "Could not save marks to cloud. Verify permissions or connection."
        }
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
      val saved = repository.saveAttendance(updates)
      _statusBanner.value =
        if (saved) {
          "Attendance saved for ${SchoolConstants.classDisplayName(classLevel)} ($todayDate) — ${updates.count { it.isPresentToday }}/${updates.size} Present"
        } else {
          "Could not save attendance to cloud. Please check permissions or connection."
        }
    }
  }

  fun publishNotice(title: String, message: String, targetClass: Int?, category: String) {
    val activeSession = _session.value ?: return
    if (activeSession.role != UserRole.TEACHER && activeSession.role != UserRole.ADMIN) return
    if (title.isBlank() || message.isBlank()) return
    viewModelScope.launch {
      val createdAtMillis = System.currentTimeMillis()
      locallyPublishedNoticeTimes.add(createdAtMillis)
      val published =
        repository.publishNotice(
          title = title,
          message = message,
          targetClass = targetClass,
          authorName = activeSession.username,
          authorRole = if (activeSession.role == UserRole.ADMIN) "Admin" else "Teacher",
          category = category,
          createdAtMillis = createdAtMillis,
        )
      if (!published) {
        locallyPublishedNoticeTimes.remove(createdAtMillis)
        _statusBanner.value = "Could not publish announcement to cloud. Please retry."
        return@launch
      }
      SessionStore.saveLastNotifiedNoticeMillis(getApplication(), createdAtMillis)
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
        if (notified) "Announcement sent to all devices & notification triggered!"
        else "Announcement synced to all devices! (Turn on notifications to alert phone)"
    }
  }

  fun deleteNotice(noticeId: Int) {
    val target = allNotices.value.firstOrNull { it.id == noticeId } ?: return
    viewModelScope.launch {
      val deleted = repository.deleteNotice(target)
      _statusBanner.value = if (deleted) "Notice removed." else "Could not remove notice."
    }
  }

  fun sharePhoto(title: String, caption: String, targetClass: Int?, uri: Uri) {
    val activeSession = _session.value ?: return
    if (activeSession.role != UserRole.TEACHER) return
    viewModelScope.launch {
      val encoded =
        withContext(Dispatchers.IO) {
          ProfilePhotoStore.encodeSharedPhotoFromUri(getApplication(), uri)
        }
      if (encoded == null) {
        _statusBanner.value = "Could not process selected photo."
        return@launch
      }
      val (localPath, photoBase64) = encoded
      val createdAtMillis = System.currentTimeMillis()
      locallyPublishedPhotoTimes.add(createdAtMillis)

      val shared =
        repository.addSharedPhoto(
          title = title,
          caption = caption,
          photoBase64 = photoBase64,
          targetClass = targetClass,
          teacherName = activeSession.username,
          createdAtMillis = createdAtMillis,
        )
      if (!shared) {
        locallyPublishedPhotoTimes.remove(createdAtMillis)
        _statusBanner.value = "Could not upload photo to cloud. Please retry."
        return@launch
      }
      SessionStore.saveLastNotifiedPhotoMillis(getApplication(), createdAtMillis)
      val audience =
        if (targetClass == null) "All School"
        else SchoolConstants.classDisplayName(targetClass)
      val notified =
        SchoolNotificationHelper.showPhotoNotification(
          context = getApplication(),
          title = "Photo Shared: ${title.trim().ifBlank { "Class Photo" }}",
          message = "Shared with $audience by ${activeSession.username}",
          filePath = localPath,
          photoBase64 = photoBase64,
        )
      _statusBanner.value =
        if (notified) "Photo shared across all devices & mobile notification sent!"
        else "Photo shared across all devices!"
    }
  }

  fun deleteSharedPhoto(photo: SharedPhotoEntity) {
    val activeSession = _session.value ?: return
    if (activeSession.role != UserRole.TEACHER) return
    viewModelScope.launch {
      withContext(Dispatchers.IO) { ProfilePhotoStore.deleteFilePath(photo.filePath) }
      val deleted = repository.deleteSharedPhoto(photo)
      _statusBanner.value = if (deleted) "Shared photo removed." else "Could not remove photo."
    }
  }
}

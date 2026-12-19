package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.MarkEntity
import com.example.data.MarkHistoryEntity
import com.example.data.NoticeEntity
import com.example.data.SchoolNotificationHelper
import com.example.data.SharedPhotoEntity
import com.example.data.StudentEntity
import com.example.data.TeacherEntity
import com.example.data.UserRole
import com.example.data.UserSession
import com.example.data.configureAppCheck
import com.example.ui.JenishAiViewModel
import com.example.ui.SchoolViewModel
import com.example.ui.components.SchoolFooterBar
import com.example.ui.components.SchoolTopHeader
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.AdminSection
import com.example.ui.screens.GoogleSignInGateScreen
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ParentPortalScreen
import com.example.ui.screens.StudentPortalScreen
import com.example.ui.screens.StudentSection
import com.example.ui.screens.TalkToJenishScreen
import com.example.ui.screens.TeacherPortalScreen
import com.example.ui.screens.TeacherSection
import com.example.ui.theme.BaravalaSchoolTheme
import com.example.ui.theme.StatusColors
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    enableEdgeToEdge()
    setContent {
      BaravalaSchoolTheme {
        val viewModel: SchoolViewModel = viewModel()
        BaravalaSchoolApp(viewModel = viewModel)
      }
    }
  }
}

private data class NavDestination(
  val label: String,
  val icon: ImageVector,
  val tag: String,
)

@Composable
fun BaravalaSchoolApp(viewModel: SchoolViewModel) {
  val context = LocalContext.current
  val googleUser by viewModel.googleUser.collectAsStateWithLifecycle()
  val googleAuthBusy by viewModel.googleAuthBusy.collectAsStateWithLifecycle()
  val googleAuthError by viewModel.googleAuthError.collectAsStateWithLifecycle()
  val isSyncingCloud by viewModel.isSyncingCloud.collectAsStateWithLifecycle()

  val session by viewModel.session.collectAsStateWithLifecycle()
  val pendingPasswordSetup by viewModel.pendingPasswordSetup.collectAsStateWithLifecycle()
  val loginError by viewModel.loginError.collectAsStateWithLifecycle()
  val passwordSetupError by viewModel.passwordSetupError.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val profilePhoto by viewModel.profilePhoto.collectAsStateWithLifecycle()
  val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
  val allTeachers by viewModel.allTeachers.collectAsStateWithLifecycle()
  val allMarks by viewModel.allMarks.collectAsStateWithLifecycle()
  val allMarkHistory by viewModel.allMarkHistory.collectAsStateWithLifecycle()
  val allNotices by viewModel.allNotices.collectAsStateWithLifecycle()
  val allSharedPhotos by viewModel.allSharedPhotos.collectAsStateWithLifecycle()
  val verifiedParentChildId by viewModel.verifiedParentChildId.collectAsStateWithLifecycle()
  val parentChildError by viewModel.parentChildError.collectAsStateWithLifecycle()

  var notificationsEnabled by remember {
    mutableStateOf(SchoolNotificationHelper.areNotificationsEnabled(context))
  }
  var dismissedNotificationBanner by rememberSaveable { mutableStateOf(false) }

  val notificationLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
      onResult = { granted ->
        notificationsEnabled = granted || SchoolNotificationHelper.areNotificationsEnabled(context)
      },
    )

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        notificationsEnabled = SchoolNotificationHelper.areNotificationsEnabled(context)
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  LaunchedEffect(Unit) {
    SchoolNotificationHelper.ensureChannel(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationsEnabled) {
      notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    viewModel.attemptAutoSignIn(context)
  }

  LaunchedEffect(statusBanner) {
    if (statusBanner != null) {
      delay(3500)
      viewModel.clearStatusBanner()
    }
  }

  Box(modifier = Modifier.fillMaxSize()) {
    val currentGoogleUser = googleUser
    if (currentGoogleUser == null) {
      GoogleSignInGateScreen(
        isLoading = googleAuthBusy,
        errorMessage = googleAuthError,
        onSignInClick = { viewModel.signInWithGoogle(context) },
        onClearError = viewModel::clearGoogleAuthError,
      )
    } else {
      key(currentGoogleUser.uid) {
        val activeSession = session
        var showTalkToJenish by rememberSaveable { mutableStateOf(false) }
        val jenishAiViewModel: JenishAiViewModel = viewModel(key = currentGoogleUser.uid)
        if (showTalkToJenish) {
          TalkToJenishScreen(
            viewModel = jenishAiViewModel,
            allStudents = allStudents,
            onClose = { showTalkToJenish = false },
          )
        } else if (activeSession == null) {
          LoginScreen(
            googleEmail = currentGoogleUser.email,
            isSyncingCloud = isSyncingCloud,
            loginError = loginError,
            pendingPasswordSetup = pendingPasswordSetup,
            passwordSetupError = passwordSetupError,
            onClearError = viewModel::clearLoginError,
            onClearPasswordSetupError = viewModel::clearPasswordSetupError,
            onLogin = { username, password, role, selectedClass ->
              viewModel.login(username, password, role, selectedClass)
            },
            onCompletePasswordSetup = viewModel::completePasswordSetup,
            onCancelPasswordSetup = viewModel::cancelPasswordSetup,
            onSwitchGoogleAccount = { viewModel.signOutGoogle(context) },
          )
        } else {
          AuthenticatedShell(
            session = activeSession,
            statusBanner = statusBanner,
            profilePhoto = profilePhoto,
            allStudents = allStudents,
            allTeachers = allTeachers,
            allMarks = allMarks,
            allMarkHistory = allMarkHistory,
            allNotices = allNotices,
            allSharedPhotos = allSharedPhotos,
            verifiedParentChildId = verifiedParentChildId,
            parentChildError = parentChildError,
            viewModel = viewModel,
            onOpenJenishAi = { showTalkToJenish = true },
          )
        }
      }
    }

    if (!notificationsEnabled && !dismissedNotificationBanner) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 6.dp,
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(horizontal = 16.dp, vertical = 72.dp)
            .fillMaxWidth()
            .testTag("notifications_prompt_banner"),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Filled.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Turn on notifications for notices & photos",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
          TextButton(
            onClick = {
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
              } else {
                val intent =
                  Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                  }
                runCatching { context.startActivity(intent) }
              }
              dismissedNotificationBanner = true
            },
            modifier = Modifier.testTag("turn_on_notifications_button"),
          ) {
            Text("Turn On")
          }
        }
      }
    }
  }
}

@Composable
private fun AuthenticatedShell(
  session: UserSession,
  statusBanner: String?,
  profilePhoto: ImageBitmap?,
  allStudents: List<StudentEntity>,
  allTeachers: List<TeacherEntity>,
  allMarks: List<MarkEntity>,
  allMarkHistory: List<MarkHistoryEntity>,
  allNotices: List<NoticeEntity>,
  allSharedPhotos: List<SharedPhotoEntity>,
  verifiedParentChildId: Int?,
  parentChildError: String?,
  viewModel: SchoolViewModel,
  onOpenJenishAi: () -> Unit,
) {
  var studentSection by rememberSaveable(session) { mutableStateOf(StudentSection.OVERVIEW) }
  var teacherSection by rememberSaveable(session) { mutableStateOf(TeacherSection.MARKS) }
  var adminSection by rememberSaveable(session) { mutableStateOf(AdminSection.DASHBOARD) }
  var selectedStudentId by rememberSaveable(session) { mutableStateOf<Int?>(null) }

  val classStudents = allStudents.filter { it.classLevel == session.selectedClass }
  val activeStudent =
    viewModel.resolveStudentForSession(
      students = allStudents,
      session = session,
      explicitStudentId = selectedStudentId,
    )
  val verifiedParentChild =
    if (verifiedParentChildId == null) null
    else allStudents.firstOrNull { it.id == verifiedParentChildId }

  val navItems: List<NavDestination> =
    when (session.role) {
      UserRole.STUDENT ->
        listOf(
          NavDestination("Overview", Icons.Filled.School, "nav_student_overview"),
          NavDestination("Attend", Icons.Filled.CalendarMonth, "nav_student_attendance"),
          NavDestination("Photos", Icons.Filled.PhotoLibrary, "nav_student_photos"),
          NavDestination("History", Icons.Filled.History, "nav_student_history"),
          NavDestination("Notices", Icons.Filled.Campaign, "nav_student_notices"),
        )
      UserRole.PARENT -> emptyList()
      UserRole.TEACHER ->
        listOf(
          NavDestination("Marks", Icons.Filled.EditNote, "nav_teacher_marks"),
          NavDestination("Attend", Icons.Filled.FactCheck, "nav_teacher_attendance"),
          NavDestination("Share", Icons.Filled.PhotoLibrary, "nav_teacher_share_photo"),
          NavDestination("History", Icons.Filled.History, "nav_teacher_history"),
          NavDestination("Notices", Icons.Filled.Campaign, "nav_teacher_notices"),
        )
      UserRole.ADMIN ->
        listOf(
          NavDestination("Overview", Icons.Filled.Dashboard, "nav_admin_overview"),
          NavDestination("Marks", Icons.Filled.EditNote, "nav_admin_marks"),
          NavDestination("Attend", Icons.Filled.FactCheck, "nav_admin_attendance"),
          NavDestination("History", Icons.Filled.History, "nav_admin_history"),
          NavDestination("Notices", Icons.Filled.Campaign, "nav_admin_notices"),
        )
    }

  val selectedNavIndex =
    when (session.role) {
      UserRole.STUDENT -> studentSection.ordinal
      UserRole.PARENT -> 0
      UserRole.TEACHER -> teacherSection.ordinal
      UserRole.ADMIN -> adminSection.ordinal
    }

  fun onNavSelect(index: Int) {
    when (session.role) {
      UserRole.STUDENT -> studentSection = StudentSection.entries[index]
      UserRole.PARENT -> Unit
      UserRole.TEACHER -> teacherSection = TeacherSection.entries[index]
      UserRole.ADMIN -> adminSection = AdminSection.entries[index]
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val isExpanded = maxWidth >= 840.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      topBar = {
        SchoolTopHeader(
          session = session,
          profilePhoto = if (session.role == UserRole.TEACHER) profilePhoto else null,
          onOpenJenishAi = onOpenJenishAi,
          onLogout = viewModel::logout,
        )
      },
      bottomBar = {
        Column(modifier = Modifier.fillMaxWidth()) {
          SchoolFooterBar(
            modifier =
              if (navItems.isEmpty() || isExpanded) Modifier.navigationBarsPadding()
              else Modifier,
          )
          if (navItems.isNotEmpty() && !isExpanded) {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
              navItems.forEachIndexed { idx, item ->
                NavigationBarItem(
                  selected = selectedNavIndex == idx,
                  onClick = { onNavSelect(idx) },
                  icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                  label = { Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  modifier = Modifier.testTag(item.tag),
                )
              }
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (navItems.isNotEmpty() && isExpanded) {
          NavigationRail(
            modifier = Modifier.fillMaxHeight(),
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            navItems.forEachIndexed { idx, item ->
              NavigationRailItem(
                selected = selectedNavIndex == idx,
                onClick = { onNavSelect(idx) },
                icon = { Icon(imageVector = item.icon, contentDescription = item.label) },
                label = { Text(item.label) },
                modifier = Modifier.testTag(item.tag),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
          when (session.role) {
            UserRole.STUDENT ->
              StudentPortalScreen(
                session = session,
                student = activeStudent,
                classStudents = classStudents,
                allStudents = allStudents,
                marks = allMarks,
                allMarkHistory = allMarkHistory,
                notices = allNotices,
                sharedPhotos = allSharedPhotos,
                selectedSection = studentSection,
                onSelectSection = { studentSection = it },
                selectedStudentId = activeStudent?.id,
                onSelectStudentId = { selectedStudentId = it },
              )
            UserRole.PARENT ->
              ParentPortalScreen(
                session = session,
                verifiedChild = verifiedParentChild,
                parentChildError = parentChildError,
                marks = allMarks,
                allMarkHistory = allMarkHistory,
                notices = allNotices,
                sharedPhotos = allSharedPhotos,
                onClearChildError = viewModel::clearParentChildError,
                onVerifyChild = viewModel::verifyParentChild,
                onClearVerifiedChild = viewModel::clearVerifiedParentChild,
              )
            UserRole.TEACHER ->
              TeacherPortalScreen(
                session = session,
                profilePhoto = profilePhoto,
                allStudents = allStudents,
                allMarks = allMarks,
                allMarkHistory = allMarkHistory,
                allNotices = allNotices,
                allSharedPhotos = allSharedPhotos,
                selectedSection = teacherSection,
                onSelectSection = { teacherSection = it },
                onUpdateProfilePhoto = viewModel::updateProfilePhoto,
                onRemoveProfilePhoto = viewModel::removeProfilePhoto,
                onAddStudent = { name, cls, parent -> viewModel.addStudent(name, cls, parent) },
                onDeleteStudent = viewModel::deleteStudent,
                onSaveMarks = viewModel::saveClassMarks,
                onSaveAttendance = viewModel::saveClassAttendance,
                onPublishNotice = viewModel::publishNotice,
                onDeleteNotice = viewModel::deleteNotice,
                onSharePhoto = viewModel::sharePhoto,
                onDeleteSharedPhoto = viewModel::deleteSharedPhoto,
              )
            UserRole.ADMIN ->
              AdminPortalScreen(
                session = session,
                allStudents = allStudents,
                allTeachers = allTeachers,
                allMarks = allMarks,
                allMarkHistory = allMarkHistory,
                allNotices = allNotices,
                selectedSection = adminSection,
                onSelectSection = { adminSection = it },
                onAddTeacher = viewModel::addTeacher,
                onDeleteTeacher = viewModel::deleteTeacher,
                onAddStudent = { name, cls, parent -> viewModel.addStudent(name, cls, parent) },
                onDeleteStudent = viewModel::deleteStudent,
                onSaveMarks = viewModel::saveClassMarks,
                onSaveAttendance = viewModel::saveClassAttendance,
                onPublishSchoolNotice = viewModel::publishNotice,
                onDeleteNotice = viewModel::deleteNotice,
              )
          }

          androidx.compose.animation.AnimatedVisibility(
            visible = statusBanner != null,
            modifier = Modifier.align(Alignment.TopCenter).padding(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = StatusColors.Success,
              shadowElevation = 6.dp,
              modifier = Modifier.testTag("status_banner"),
            ) {
              Text(
                text = statusBanner.orEmpty(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
              )
            }
          }
        }
      }
    }
  }
}

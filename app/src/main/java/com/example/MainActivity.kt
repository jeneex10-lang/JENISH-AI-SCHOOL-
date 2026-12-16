package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.UserRole
import com.example.data.UserSession
import com.example.ui.SchoolViewModel
import com.example.ui.components.SchoolFooterBar
import com.example.ui.components.SchoolTopHeader
import com.example.ui.screens.AdminPortalScreen
import com.example.ui.screens.AdminSection
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ParentPortalScreen
import com.example.ui.screens.StudentPortalScreen
import com.example.ui.screens.StudentSection
import com.example.ui.screens.TeacherPortalScreen
import com.example.ui.screens.TeacherSection
import com.example.ui.theme.BaravalaSchoolTheme
import com.example.ui.theme.StatusColors
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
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
  val session by viewModel.session.collectAsStateWithLifecycle()
  val loginError by viewModel.loginError.collectAsStateWithLifecycle()
  val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
  val allStudents by viewModel.allStudents.collectAsStateWithLifecycle()
  val allMarks by viewModel.allMarks.collectAsStateWithLifecycle()
  val allNotices by viewModel.allNotices.collectAsStateWithLifecycle()

  LaunchedEffect(statusBanner) {
    if (statusBanner != null) {
      delay(3500)
      viewModel.clearStatusBanner()
    }
  }

  val activeSession = session
  if (activeSession == null) {
    LoginScreen(
      loginError = loginError,
      onClearError = viewModel::clearLoginError,
      onLogin = { username, password, role, selectedClass ->
        viewModel.login(username, password, role, selectedClass)
      },
    )
    return
  }

  AuthenticatedShell(
    session = activeSession,
    statusBanner = statusBanner,
    allStudents = allStudents,
    allMarks = allMarks,
    allNotices = allNotices,
    viewModel = viewModel,
  )
}

@Composable
private fun AuthenticatedShell(
  session: UserSession,
  statusBanner: String?,
  allStudents: List<com.example.data.StudentEntity>,
  allMarks: List<com.example.data.MarkEntity>,
  allNotices: List<com.example.data.NoticeEntity>,
  viewModel: SchoolViewModel,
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

  val navItems: List<NavDestination> =
    when (session.role) {
      UserRole.STUDENT ->
        listOf(
          NavDestination("Overview", Icons.Filled.School, "nav_student_overview"),
          NavDestination("Attendance", Icons.Filled.CalendarMonth, "nav_student_attendance"),
          NavDestination("Notices", Icons.Filled.Campaign, "nav_student_notices"),
        )
      UserRole.PARENT -> emptyList() // Parent portal has dedicated Results/Attendance/Notices tabs
      UserRole.TEACHER ->
        listOf(
          NavDestination("Marks", Icons.Filled.EditNote, "nav_teacher_marks"),
          NavDestination("Attendance", Icons.Filled.FactCheck, "nav_teacher_attendance"),
          NavDestination("Notices", Icons.Filled.Campaign, "nav_teacher_notices"),
        )
      UserRole.ADMIN ->
        listOf(
          NavDestination("Overview", Icons.Filled.Dashboard, "nav_admin_overview"),
          NavDestination("Analytics", Icons.Filled.Analytics, "nav_admin_analytics"),
          NavDestination("Notice Hub", Icons.Filled.Campaign, "nav_admin_notices"),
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
                  label = { Text(item.label) },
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
                marks = allMarks,
                notices = allNotices,
                selectedSection = studentSection,
                onSelectSection = { studentSection = it },
                selectedStudentId = activeStudent?.id,
                onSelectStudentId = { selectedStudentId = it },
              )
            UserRole.PARENT ->
              ParentPortalScreen(
                session = session,
                student = activeStudent,
                classStudents = classStudents,
                marks = allMarks,
                notices = allNotices,
                selectedStudentId = activeStudent?.id,
                onSelectStudentId = { selectedStudentId = it },
              )
            UserRole.TEACHER ->
              TeacherPortalScreen(
                session = session,
                allStudents = allStudents,
                allMarks = allMarks,
                allNotices = allNotices,
                selectedSection = teacherSection,
                onSelectSection = { teacherSection = it },
                onSaveMarks = viewModel::saveClassMarks,
                onSaveAttendance = viewModel::saveClassAttendance,
                onPublishClassNotice = { title, msg, targetCls, cat ->
                  viewModel.publishNotice(title, msg, targetCls, cat)
                },
                onDeleteNotice = viewModel::deleteNotice,
              )
            UserRole.ADMIN ->
              AdminPortalScreen(
                allStudents = allStudents,
                allMarks = allMarks,
                allNotices = allNotices,
                selectedSection = adminSection,
                onSelectSection = { adminSection = it },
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

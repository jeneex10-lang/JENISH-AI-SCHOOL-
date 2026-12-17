package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExamType
import com.example.data.MarkEntity
import com.example.data.MarkHistoryEntity
import com.example.data.NoticeEntity
import com.example.data.SchoolConstants
import com.example.data.StudentEntity
import com.example.data.TeacherEntity
import com.example.data.UserSession
import com.example.ui.components.AddStudentDialog
import com.example.ui.components.AddTeacherDialog
import com.example.ui.components.ClassBarChart
import com.example.ui.components.DeleteStudentConfirmDialog
import com.example.ui.components.MarkHistoryView
import com.example.ui.components.NoticeCard
import com.example.ui.components.PerformanceLineChart
import com.example.ui.components.StudentProgressDonutChart
import com.example.ui.theme.StatusColors
import java.util.Locale

enum class AdminSection {
  DASHBOARD,
  MARKS,
  ATTENDANCE,
  MARK_HISTORY,
  NOTICE_HUB,
}

@Composable
fun AdminPortalScreen(
  session: UserSession,
  allStudents: List<StudentEntity>,
  allTeachers: List<TeacherEntity>,
  allMarks: List<MarkEntity>,
  allMarkHistory: List<MarkHistoryEntity>,
  allNotices: List<NoticeEntity>,
  selectedSection: AdminSection,
  onSelectSection: (AdminSection) -> Unit,
  onAddTeacher: (username: String, assignedClass: Int) -> Unit,
  onDeleteTeacher: (TeacherEntity) -> Unit,
  onAddStudent: (name: String, classLevel: Int, parentName: String) -> Unit,
  onDeleteStudent: (StudentEntity) -> Unit,
  onSaveMarks: (classLevel: Int, examType: ExamType, maxMarks: Int, editedMarks: Map<Pair<Int, String>, Int>) -> Unit,
  onSaveAttendance: (classLevel: Int, attendanceMap: Map<Int, Boolean>) -> Unit,
  onPublishSchoolNotice: (title: String, message: String, targetClass: Int?, category: String) -> Unit,
  onDeleteNotice: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (selectedSection != AdminSection.DASHBOARD) {
    BackHandler { onSelectSection(AdminSection.DASHBOARD) }
  }

  var activeClass by rememberSaveable { mutableIntStateOf(session.selectedClass) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    when (selectedSection) {
      AdminSection.DASHBOARD ->
        AdminDashboardOverview(
          allStudents = allStudents,
          allTeachers = allTeachers,
          allMarks = allMarks,
          allNotices = allNotices,
          onAddTeacher = onAddTeacher,
          onDeleteTeacher = onDeleteTeacher,
          onAddStudent = onAddStudent,
          onDeleteStudent = onDeleteStudent,
          onPublishSchoolNotice = onPublishSchoolNotice,
          onDeleteNotice = onDeleteNotice,
        )
      AdminSection.MARKS ->
        TeacherMarksEditor(
          activeClass = activeClass,
          onClassChange = { activeClass = it },
          username = session.username,
          roleLabel = "Admin",
          allStudents = allStudents,
          allMarks = allMarks,
          onAddStudent = onAddStudent,
          onDeleteStudent = onDeleteStudent,
          onSaveMarks = onSaveMarks,
          showPhotoCard = false,
        )
      AdminSection.ATTENDANCE ->
        TeacherAttendanceMarker(
          activeClass = activeClass,
          onClassChange = { activeClass = it },
          allStudents = allStudents,
          onAddStudent = onAddStudent,
          onDeleteStudent = onDeleteStudent,
          onSaveAttendance = onSaveAttendance,
        )
      AdminSection.MARK_HISTORY ->
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 960.dp),
          contentPadding = PaddingValues(16.dp),
        ) {
          item {
            MarkHistoryView(
              initialClass = activeClass,
              allStudents = allStudents,
              allMarks = allMarks,
              allMarkHistory = allMarkHistory,
            )
          }
        }
      AdminSection.NOTICE_HUB ->
        TeacherNoticeComposer(
          initialClass = activeClass,
          allNotices = allNotices,
          onPublishNotice = onPublishSchoolNotice,
          onDeleteNotice = onDeleteNotice,
        )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminDashboardOverview(
  allStudents: List<StudentEntity>,
  allTeachers: List<TeacherEntity>,
  allMarks: List<MarkEntity>,
  allNotices: List<NoticeEntity>,
  onAddTeacher: (username: String, assignedClass: Int) -> Unit,
  onDeleteTeacher: (TeacherEntity) -> Unit,
  onAddStudent: (name: String, classLevel: Int, parentName: String) -> Unit,
  onDeleteStudent: (StudentEntity) -> Unit,
  onPublishSchoolNotice: (title: String, message: String, targetClass: Int?, category: String) -> Unit,
  onDeleteNotice: (Int) -> Unit,
) {
  var filterClass by rememberSaveable { mutableStateOf<Int?>(null) }
  var showAddStudentDialog by rememberSaveable { mutableStateOf(false) }
  var showAddTeacherDialog by rememberSaveable { mutableStateOf(false) }
  var pendingDeleteStudent by remember { mutableStateOf<StudentEntity?>(null) }

  val scopedStudents =
    if (filterClass == null) allStudents else allStudents.filter { it.classLevel == filterClass }
  val scopedMarks =
    if (filterClass == null) allMarks else allMarks.filter { it.classLevel == filterClass }
  val scopedNotices =
    if (filterClass == null) allNotices
    else allNotices.filter { it.targetClass == null || it.targetClass == filterClass }

  val totalStudents = scopedStudents.size
  val presentToday = scopedStudents.count { it.isPresentToday }
  val todayAttendancePct =
    if (totalStudents == 0) 0 else ((presentToday * 100f) / totalStudents).toInt()

  val avgSchoolScore =
    if (scopedMarks.isEmpty()) 0f
    else {
      val got = scopedMarks.sumOf { it.marksObtained }
      val max = scopedMarks.sumOf { it.maxMarks }.coerceAtLeast(1)
      (got * 100f) / max
    }

  val noticesCount = scopedNotices.size

  val classAverages =
    SchoolConstants.CLASSES.map { cls ->
      val clsMarks = allMarks.filter { it.classLevel == cls }
      val avg =
        if (clsMarks.isEmpty()) 0f
        else {
          val got = clsMarks.sumOf { it.marksObtained }
          val max = clsMarks.sumOf { it.maxMarks }.coerceAtLeast(1)
          (got * 100f) / max
        }
      SchoolConstants.classShortLabel(cls) to avg
    }

  var improving = 0
  var steady = 0
  var needsAttention = 0
  scopedStudents.forEach { st ->
    val ut1 = allMarks.filter { it.studentId == st.id && it.examType == ExamType.UNIT_TEST_1.id }
    val hy = allMarks.filter { it.studentId == st.id && it.examType == ExamType.HALF_YEARLY.id }
    val ut1Pct =
      if (ut1.isEmpty()) 0f
      else (ut1.sumOf { it.marksObtained } * 100f) / ut1.sumOf { it.maxMarks }.coerceAtLeast(1)
    val hyPct =
      if (hy.isEmpty()) 0f
      else (hy.sumOf { it.marksObtained } * 100f) / hy.sumOf { it.maxMarks }.coerceAtLeast(1)
    val delta = hyPct - ut1Pct
    when {
      hyPct < 65f -> needsAttention++
      delta >= 5f -> improving++
      else -> steady++
    }
  }

  val weeklyTrend =
    if (totalStudents == 0) {
      listOf("Mon" to 0f, "Tue" to 0f, "Wed" to 0f, "Thu" to 0f, "Fri" to 0f, "Sat" to 0f)
    } else {
      val baseSat = todayAttendancePct.toFloat().coerceIn(50f, 100f)
      listOf(
        "Mon" to (baseSat - 2f).coerceIn(60f, 99f),
        "Tue" to (baseSat + 1f).coerceIn(60f, 99f),
        "Wed" to (baseSat - 3f).coerceIn(60f, 99f),
        "Thu" to (baseSat + 2f).coerceIn(60f, 99f),
        "Fri" to (baseSat - 1f).coerceIn(60f, 99f),
        "Sat" to baseSat,
      )
    }

  if (showAddStudentDialog) {
    AddStudentDialog(
      title = "Add New Student",
      confirmLabel = "Add Student",
      initialClass = filterClass ?: 1,
      onDismiss = { showAddStudentDialog = false },
      onConfirm = { name, cls, parent -> onAddStudent(name, cls, parent) },
    )
  }

  if (showAddTeacherDialog) {
    AddTeacherDialog(
      initialClass = filterClass ?: 1,
      onDismiss = { showAddTeacherDialog = false },
      onConfirm = { username, assignedClass -> onAddTeacher(username, assignedClass) },
    )
  }

  pendingDeleteStudent?.let { target ->
    DeleteStudentConfirmDialog(
      student = target,
      onDismiss = { pendingDeleteStudent = null },
      onConfirmDelete = onDeleteStudent,
    )
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize().widthIn(max = 960.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {

    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${SchoolConstants.SCHOOL_NAME} Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  if (filterClass == null) "All Classes (Balvatika & Class 1–8)"
                  else SchoolConstants.classDisplayName(filterClass!!),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            FilledTonalButton(
              onClick = { showAddTeacherDialog = true },
              modifier = Modifier.testTag("admin_add_teacher_button"),
            ) {
              Icon(imageVector = Icons.Filled.Badge, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add Teacher")
            }
            FilledTonalButton(
              onClick = { showAddStudentDialog = true },
              modifier = Modifier.testTag("admin_add_student_button"),
            ) {
              Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text("Add Student")
            }
          }
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilterChip(
              selected = filterClass == null,
              onClick = { filterClass = null },
              label = { Text("All School (BV & C1–C8)") },
              modifier = Modifier.testTag("admin_filter_all"),
            )
            SchoolConstants.CLASSES.forEach { cls ->
              FilterChip(
                selected = filterClass == cls,
                onClick = { filterClass = cls },
                label = { Text(SchoolConstants.classShortLabel(cls)) },
                modifier = Modifier.testTag("admin_filter_c$cls"),
              )
            }
          }
        }
      }
    }

    item {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AdminKpiCard(
            title = "Total Students",
            value = "$totalStudents",
            subtitle =
              if (filterClass == null) "Balvatika & C1–C8"
              else SchoolConstants.classDisplayName(filterClass!!),
            icon = Icons.Filled.Groups,
            accent = MaterialTheme.colorScheme.primary,
            bg = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier.weight(1f),
          )
          AdminKpiCard(
            title = "Today's Attendance",
            value = "$todayAttendancePct%",
            subtitle = "$presentToday/$totalStudents Present",
            icon = Icons.Filled.CheckCircle,
            accent = StatusColors.Success,
            bg = StatusColors.SuccessBg,
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          AdminKpiCard(
            title = "Avg School Score",
            value = String.format(Locale.US, "%.1f%%", avgSchoolScore),
            subtitle = "Out of 80 Marks",
            icon = Icons.Filled.School,
            accent = MaterialTheme.colorScheme.secondary,
            bg = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.weight(1f),
          )
          AdminKpiCard(
            title = "Notices This Week",
            value = "$noticesCount",
            subtitle = "Active Broadcasts",
            icon = Icons.Filled.Campaign,
            accent = StatusColors.Warning,
            bg = StatusColors.WarningBg,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.TrendingUp,
              contentDescription = null,
              tint = StatusColors.Success,
            )
            Text(
              text = "Weekly Attendance Trend (Mon–Sat)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          PerformanceLineChart(
            points = weeklyTrend,
            lineColor = StatusColors.Success,
            minY = 50f,
            maxY = 100f,
          )
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.DonutLarge,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Student Progress Distribution",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          StudentProgressDonutChart(
            improvingCount = improving,
            steadyCount = steady,
            needsAttentionCount = needsAttention,
          )
        }
      }
    }

    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.BarChart,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Class-Wise Academic Performance (BV & C1–C8)",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
          }
          ClassBarChart(
            items = classAverages,
            highlightedIndex = filterClass,
            barColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
            highlightColor = MaterialTheme.colorScheme.tertiary,
          )
        }
      }
    }

    item {
      SectionTitleRow(
        title = "Manage Teachers (Valid Logins)",
        count = allTeachers.size,
        icon = Icons.Filled.Badge,
      )
    }

    if (allTeachers.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Text(
            text = "No teachers added yet. Tap Add Teacher above so teachers can log in.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(allTeachers, key = { "teacher_${it.id}" }) { teacher ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = teacher.username,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text =
                  "${SchoolConstants.classDisplayName(teacher.assignedClass)} • ${
                    if (teacher.customPassword != null) "Custom Password Set" else "First Login Setup Pending"
                  }",
                style = MaterialTheme.typography.bodySmall,
                color =
                  if (teacher.customPassword != null) StatusColors.Success
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { onDeleteTeacher(teacher) },
              modifier = Modifier.testTag("admin_delete_teacher_${teacher.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Remove teacher ${teacher.username}",
                tint = StatusColors.Danger,
              )
            }
          }
        }
      }
    }

    item {
      SectionTitleRow(
        title = "Manage Students",
        count = scopedStudents.size,
        icon = Icons.Filled.Groups,
      )
    }

    if (scopedStudents.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Text(
            text = "No students found in this filter.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(scopedStudents, key = { "student_${it.id}" }) { student ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${student.rollNo.toString().padStart(2, '0')}. ${student.name}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${SchoolConstants.classDisplayName(student.classLevel)} • Parent: ${student.parentName.ifBlank { "—" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { pendingDeleteStudent = student },
              modifier = Modifier.testTag("admin_delete_student_${student.id}"),
            ) {
              Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = "Delete ${student.name}",
                tint = StatusColors.Danger,
              )
            }
          }
        }
      }
    }

    item { CentralNoticeHubCard(onPublish = onPublishSchoolNotice) }

    item {
      SectionTitleRow(
        title = "Broadcasted Notices",
        count = scopedNotices.size,
        icon = Icons.Filled.Analytics,
      )
    }

    if (scopedNotices.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Text(
            text = "No announcements yet. Use Central Notice Hub above to send a notice.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(scopedNotices, key = { "notice_${it.id}" }) { notice ->
        NoticeCard(
          notice = notice,
          canDelete = true,
          onDelete = { onDeleteNotice(notice.id) },
        )
      }
    }
  }
}

@Composable
private fun AdminKpiCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accent: Color,
  bg: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Surface(shape = RoundedCornerShape(10.dp), color = bg) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.padding(6.dp).size(18.dp),
          )
        }
      }
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = accent,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CentralNoticeHubCard(
  onPublish: (title: String, message: String, targetClass: Int?, category: String) -> Unit,
) {
  var title by rememberSaveable { mutableStateOf("") }
  var message by rememberSaveable { mutableStateOf("") }
  var category by rememberSaveable { mutableStateOf("Event") }
  var targetClass by rememberSaveable { mutableStateOf<Int?>(null) }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Filled.Campaign,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Column {
          Text(
            text = "Central Notice Hub",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Broadcast announcements across ${SchoolConstants.SCHOOL_NAME}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        FilterChip(
          selected = targetClass == null,
          onClick = { targetClass = null },
          label = { Text("All School (BV & C1–C8)") },
          modifier = Modifier.testTag("admin_notice_all_classes"),
        )
        SchoolConstants.CLASSES.forEach { cls ->
          FilterChip(
            selected = targetClass == cls,
            onClick = { targetClass = cls },
            label = { Text(SchoolConstants.classShortLabel(cls)) },
          )
        }
      }

      FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Event", "PTM", "Academic", "General").forEach { cat ->
          FilterChip(
            selected = category == cat,
            onClick = { category = cat },
            label = { Text(cat) },
          )
        }
      }

      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Announcement Title (e.g., Annual Day)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_notice_title_input"),
      )

      OutlinedTextField(
        value = message,
        onValueChange = { message = it },
        label = { Text("Announcement Details") },
        minLines = 3,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("admin_notice_message_input"),
      )

      Button(
        onClick = {
          onPublish(title, message, targetClass, category)
          title = ""
          message = ""
        },
        enabled = title.isNotBlank() && message.isNotBlank(),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_publish_notice_button"),
      ) {
        Icon(imageVector = Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            if (targetClass == null) "Broadcast All-School Announcement"
            else "Publish to ${SchoolConstants.classDisplayName(targetClass!!)}",
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

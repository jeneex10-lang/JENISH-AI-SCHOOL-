package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.MarkEntity
import com.example.data.MarkHistoryEntity
import com.example.data.NoticeEntity
import com.example.data.SchoolConstants
import com.example.data.StudentEntity
import com.example.data.UserSession
import com.example.ui.components.AddStudentDialog
import com.example.ui.components.MarkHistoryView
import com.example.ui.components.NoticeCard
import com.example.ui.components.PerformanceLineChart
import com.example.ui.theme.StatusColors
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ParentPortalScreen(
  session: UserSession,
  student: StudentEntity?,
  allStudents: List<StudentEntity>,
  marks: List<MarkEntity>,
  allMarkHistory: List<MarkHistoryEntity>,
  notices: List<NoticeEntity>,
  selectedStudentId: Int?,
  onSelectStudentId: (Int) -> Unit,
  onAddOrLinkChild: (childName: String, classLevel: Int, parentName: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Results, 1=Attendance, 2=Mark History, 3=Notices
  var selectedExam by rememberSaveable { mutableStateOf(ExamType.HALF_YEARLY) }
  var showAddChildDialog by rememberSaveable { mutableStateOf(false) }

  if (selectedTab != 0) {
    BackHandler { selectedTab = 0 }
  }

  val childClass = student?.classLevel ?: session.selectedClass
  val classStudents = allStudents.filter { it.classLevel == childClass }

  val childMarksAll = marks.filter { it.studentId == student?.id }
  fun avgForExam(exam: ExamType): Float {
    val list = childMarksAll.filter { it.examType == exam.id }
    if (list.isEmpty()) return 0f
    val got = list.sumOf { it.marksObtained }
    val max = list.sumOf { it.maxMarks }.coerceAtLeast(1)
    return (got * 100f) / max
  }

  val ut1Pct = avgForExam(ExamType.UNIT_TEST_1)
  val ut2Pct = avgForExam(ExamType.UNIT_TEST_2)
  val halfYrPct = avgForExam(ExamType.HALF_YEARLY)
  val growthDelta = halfYrPct - ut1Pct
  val attendancePct = AcademicUtils.attendancePercentage(student?.attendanceHistoryCsv.orEmpty())
  val lastDate =
    student?.lastAttendanceDate?.ifBlank { AcademicUtils.todayDateFormatted() }
      ?: AcademicUtils.todayDateFormatted()
  val classNotices = notices.filter { it.targetClass == null || it.targetClass == childClass }
  val ptmNotice = classNotices.firstOrNull { it.category == "PTM" }

  val activeMarks = childMarksAll.filter { it.examType == selectedExam.id }
  val activeTotal = activeMarks.sumOf { it.marksObtained }
  val activeMax = activeMarks.sumOf { it.maxMarks }.coerceAtLeast(1)
  val activePct = (activeTotal * 100f) / activeMax
  val activeGrade = AcademicUtils.gradeForPercentage(activePct)

  if (showAddChildDialog) {
    AddStudentDialog(
      title = "Add / View Child Report",
      confirmLabel = "View Report",
      initialClass = childClass,
      showParentNameField = false,
      onDismiss = { showAddChildDialog = false },
      onConfirm = { childName, chosenClass, _ ->
        onAddOrLinkChild(childName, chosenClass, session.username)
      },
    )
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Child Progress Overview Hero
      item {
        Card(
          shape = RoundedCornerShape(22.dp),
          elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        ) {
          Column(
            modifier =
              Modifier.fillMaxWidth()
                .background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.onPrimaryContainer,
                      )
                  )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                modifier = Modifier.size(50.dp),
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.2f),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Filled.FamilyRestroom,
                    contentDescription = "Parent Overview",
                    tint = Color.White,
                    modifier = Modifier.size(28.dp),
                  )
                }
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Child: ${student?.name ?: "Student"}",
                  style = MaterialTheme.typography.titleLarge,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                )
                Text(
                  text =
                    "${SchoolConstants.SCHOOL_NAME} • ${SchoolConstants.classDisplayName(childClass)} • Roll No. ${
                      (student?.rollNo ?: 1).toString().padStart(2, '0')
                    }",
                  style = MaterialTheme.typography.bodySmall,
                  color = Color.White.copy(alpha = 0.88f),
                )
              }
              FilledTonalButton(
                onClick = { showAddChildDialog = true },
                colors =
                  ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.White,
                    contentColor = MaterialTheme.colorScheme.primary,
                  ),
                modifier = Modifier.testTag("parent_add_child_button"),
              ) {
                Icon(
                  imageVector = Icons.Filled.PersonAdd,
                  contentDescription = null,
                  modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Child", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              ParentMetricTile(
                label = "Attendance",
                value = "$attendancePct%",
                modifier = Modifier.weight(1f),
              )
              ParentMetricTile(
                label = "Latest Score",
                value = String.format(Locale.US, "%.1f%%", halfYrPct),
                modifier = Modifier.weight(1f),
              )
              ParentMetricTile(
                label = "Growth",
                value =
                  String.format(
                    Locale.US,
                    "%s%.1f pts",
                    if (growthDelta >= 0f) "+" else "",
                    growthDelta,
                  ),
                modifier = Modifier.weight(1f),
              )
            }

            Surface(
              shape = RoundedCornerShape(14.dp),
              color = Color.White.copy(alpha = 0.16f),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f)),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.NotificationsActive,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(20.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = ptmNotice?.title ?: "Upcoming PTM Alert",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                  Text(
                    text =
                      ptmNotice?.message
                        ?: "Parent-Teacher Meeting scheduled this Saturday, 10:00 AM – 1:00 PM.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.9f),
                    maxLines = 2,
                  )
                }
              }
            }

            if (classStudents.size > 1) {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                classStudents.forEach { child ->
                  val selected = child.id == selectedStudentId
                  Surface(
                    onClick = { onSelectStudentId(child.id) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) Color.White else Color.White.copy(alpha = 0.15f),
                    modifier = Modifier.testTag("parent_child_chip_${child.rollNo}"),
                  ) {
                    Text(
                      text = child.name.substringBefore(" "),
                      style = MaterialTheme.typography.labelSmall,
                      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      color = if (selected) MaterialTheme.colorScheme.primary else Color.White,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                  }
                }
              }
            }
          }
        }
      }

      // Performance Growth Chart
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                  text = "Performance Growth",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
              }
              Surface(
                shape = RoundedCornerShape(50),
                color = if (growthDelta >= 0f) StatusColors.SuccessBg else StatusColors.WarningBg,
              ) {
                Text(
                  text =
                    String.format(
                      Locale.US,
                      "%s%.1f pts",
                      if (growthDelta >= 0f) "+" else "",
                      growthDelta,
                    ),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  color = if (growthDelta >= 0f) StatusColors.Success else StatusColors.Warning,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
              }
            }

            PerformanceLineChart(
              points =
                listOf(
                  "Unit Test 1" to ut1Pct,
                  "Unit Test 2" to ut2Pct,
                  "Half-Yearly" to halfYrPct,
                ),
              lineColor = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      // Quick Switching Tabs: Results, Attendance, History, Notices
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
          PrimaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
          ) {
            Tab(
              selected = selectedTab == 0,
              onClick = { selectedTab = 0 },
              text = { Text("Results", maxLines = 1) },
              modifier = Modifier.testTag("parent_tab_results"),
            )
            Tab(
              selected = selectedTab == 1,
              onClick = { selectedTab = 1 },
              text = { Text("Attendance", maxLines = 1) },
              modifier = Modifier.testTag("parent_tab_attendance"),
            )
            Tab(
              selected = selectedTab == 2,
              onClick = { selectedTab = 2 },
              text = { Text("History", maxLines = 1) },
              modifier = Modifier.testTag("parent_tab_history"),
            )
            Tab(
              selected = selectedTab == 3,
              onClick = { selectedTab = 3 },
              text = { Text("Notices", maxLines = 1) },
              modifier = Modifier.testTag("parent_tab_notices"),
            )
          }
        }
      }

      when (selectedTab) {
        0 -> {
          item {
            AcademicResultsCard(
              classLevel = childClass,
              selectedExam = selectedExam,
              onSelectExam = { selectedExam = it },
              marks = activeMarks,
              percentage = activePct,
              grade = activeGrade,
            )
          }
        }
        1 -> {
          item {
            AttendanceCalendarCard(
              attendancePct = attendancePct,
              isPresentToday = student?.isPresentToday ?: true,
              lastDate = lastDate,
              attendanceCsv = student?.attendanceHistoryCsv.orEmpty(),
              classLevel = childClass,
            )
          }
        }
        2 -> {
          item {
            MarkHistoryView(
              initialClass = childClass,
              allStudents = allStudents,
              allMarks = marks,
              allMarkHistory = allMarkHistory,
            )
          }
        }
        else -> {
          if (classNotices.isEmpty()) {
            item { EmptyNoticePlaceholder(classLevel = childClass) }
          } else {
            items(classNotices, key = { it.id }) { notice -> NoticeCard(notice = notice) }
          }
        }
      }
    }
  }
}

@Composable
private fun ParentMetricTile(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.16f),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.85f),
      )
    }
  }
}

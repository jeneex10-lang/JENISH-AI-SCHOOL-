package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryScrollableTabRow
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.MarkEntity
import com.example.data.MarkHistoryEntity
import com.example.data.NoticeEntity
import com.example.data.SchoolConstants
import com.example.data.SharedPhotoEntity
import com.example.data.StudentEntity
import com.example.data.UserSession
import com.example.ui.components.EmptySharedPhotoPlaceholder
import com.example.ui.components.MarkHistoryView
import com.example.ui.components.NoticeCard
import com.example.ui.components.PerformanceLineChart
import com.example.ui.components.SharedPhotoCard
import com.example.ui.theme.StatusColors
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ParentPortalScreen(
  session: UserSession,
  verifiedChild: StudentEntity?,
  parentChildError: String?,
  marks: List<MarkEntity>,
  allMarkHistory: List<MarkHistoryEntity>,
  notices: List<NoticeEntity>,
  sharedPhotos: List<SharedPhotoEntity>,
  onClearChildError: () -> Unit,
  onVerifyChild: (childNameQuery: String, childPassword: String, preferredClass: Int) -> Unit,
  onClearVerifiedChild: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val focusManager = LocalFocusManager.current
  var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0=Results, 1=Attendance, 2=History, 3=Notices, 4=Photos
  var selectedExam by rememberSaveable { mutableStateOf(ExamType.HALF_YEARLY) }
  var childNameInput by rememberSaveable(session) { mutableStateOf(verifiedChild?.name.orEmpty()) }
  var childPasswordInput by rememberSaveable(session) { mutableStateOf("") }
  var showChildPassword by rememberSaveable { mutableStateOf(false) }

  if (selectedTab != 0) {
    BackHandler { selectedTab = 0 }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Child Name + Child Password Verification Card
      item {
        Card(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.PersonSearch,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = "Enter Child's Name & Password",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text =
                    "Enter the exact student name added by Teacher along with your child's password to view only your child's data.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            OutlinedTextField(
              value = childNameInput,
              onValueChange = {
                childNameInput = it
                onClearChildError()
              },
              label = { Text("Child's Full Name (Added by Teacher)") },
              placeholder = { Text("e.g., Jenish Padaya") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("parent_child_name_input"),
            )

            OutlinedTextField(
              value = childPasswordInput,
              onValueChange = {
                childPasswordInput = it
                onClearChildError()
              },
              label = { Text("Child's Password") },
              placeholder = { Text("Enter child's student password") },
              leadingIcon = { Icon(imageVector = Icons.Filled.Lock, contentDescription = null) },
              trailingIcon = {
                IconButton(onClick = { showChildPassword = !showChildPassword }) {
                  Icon(
                    imageVector =
                      if (showChildPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                    contentDescription = if (showChildPassword) "Hide password" else "Show password",
                  )
                }
              },
              visualTransformation =
                if (showChildPassword) VisualTransformation.None else PasswordVisualTransformation(),
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Search),
              keyboardActions =
                KeyboardActions(
                  onSearch = {
                    focusManager.clearFocus()
                    onVerifyChild(childNameInput, childPasswordInput, session.selectedClass)
                  }
                ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().testTag("parent_child_password_input"),
            )

            AnimatedVisibility(visible = parentChildError != null) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = StatusColors.DangerBg,
                border = BorderStroke(1.dp, StatusColors.Danger.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth().testTag("parent_child_error_banner"),
              ) {
                Row(
                  modifier = Modifier.padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = StatusColors.Danger,
                  )
                  Text(
                    text = parentChildError.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = StatusColors.Danger,
                  )
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Button(
                onClick = {
                  focusManager.clearFocus()
                  onVerifyChild(childNameInput, childPasswordInput, session.selectedClass)
                },
                enabled = childNameInput.isNotBlank() && childPasswordInput.isNotEmpty(),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp).testTag("parent_find_child_button"),
              ) {
                Text("View My Child", fontWeight = FontWeight.Bold)
              }
              if (verifiedChild != null) {
                OutlinedButton(
                  onClick = {
                    childNameInput = ""
                    childPasswordInput = ""
                    onClearVerifiedChild()
                  },
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.height(48.dp).testTag("parent_clear_child_button"),
                ) {
                  Text("Clear")
                }
              }
            }
          }
        }
      }

      if (verifiedChild == null) {
        item {
          Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
            modifier = Modifier.testTag("parent_child_locked_card"),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(38.dp),
              )
              Text(
                text = "Child Verification Required",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
              )
              Text(
                text =
                  "Enter your child's name and your child's password above to unlock only their results, attendance, notices, and shared photos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
          }
        }
      } else {
        val childClass = verifiedChild.classLevel
        val childMarksAll = marks.filter { it.studentId == verifiedChild.id }

        fun avgForExam(exam: ExamType): Float {
          val list = childMarksAll.filter { it.examType == exam.id }
          if (list.isEmpty()) return 0f
          val got = list.sumOf { it.marksObtained }
          val max = list.sumOf { it.maxMarks }.coerceAtLeast(1)
          return (got * 100f) / max
        }

        val testPct = avgForExam(ExamType.TEST)
        val ut1Pct = avgForExam(ExamType.UNIT_TEST_1)
        val ut2Pct = avgForExam(ExamType.UNIT_TEST_2)
        val halfYrPct = avgForExam(ExamType.HALF_YEARLY)
        val growthDelta = halfYrPct - ut1Pct
        val attendancePct = AcademicUtils.attendancePercentage(verifiedChild.attendanceHistoryCsv)
        val lastDate = verifiedChild.lastAttendanceDate
        val classNotices = notices.filter { it.targetClass == null || it.targetClass == childClass }
        val classPhotos =
          sharedPhotos.filter { it.targetClass == null || it.targetClass == childClass }
        val ptmNotice = classNotices.firstOrNull { it.category == "PTM" }

        val activeMarks = childMarksAll.filter { it.examType == selectedExam.id }
        val activeTotal = activeMarks.sumOf { it.marksObtained }
        val activeMax = activeMarks.sumOf { it.maxMarks }.coerceAtLeast(1)
        val activePct = (activeTotal * 100f) / activeMax
        val activeGrade = AcademicUtils.gradeForPercentage(activePct)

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
                    text = "Child: ${verifiedChild.name}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                  )
                  Text(
                    text =
                      "${SchoolConstants.SCHOOL_NAME} • ${SchoolConstants.classDisplayName(childClass)} • Roll No. ${
                        verifiedChild.rollNo.toString().padStart(2, '0')
                      }",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.88f),
                  )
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
            }
          }
        }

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
                    "TEST" to testPct,
                    "UT 1" to ut1Pct,
                    "UT 2" to ut2Pct,
                    "Half-Yr" to halfYrPct,
                  ),
                lineColor = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        item {
          Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
          ) {
            PrimaryScrollableTabRow(
              selectedTabIndex = selectedTab,
              containerColor = MaterialTheme.colorScheme.surface,
              edgePadding = 8.dp,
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
              Tab(
                selected = selectedTab == 4,
                onClick = { selectedTab = 4 },
                text = { Text("Photos (${classPhotos.size})", maxLines = 1) },
                modifier = Modifier.testTag("parent_tab_photos"),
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
                isPresentToday = verifiedChild.isPresentToday,
                lastDate = lastDate,
                attendanceCsv = verifiedChild.attendanceHistoryCsv,
                classLevel = childClass,
              )
            }
          }
          2 -> {
            item {
              MarkHistoryView(
                initialClass = childClass,
                allStudents = listOf(verifiedChild),
                allMarks = childMarksAll,
                allMarkHistory = allMarkHistory.filter { it.studentId == verifiedChild.id },
                lockedToClassAndStudent = true,
              )
            }
          }
          3 -> {
            if (classNotices.isEmpty()) {
              item { EmptyNoticePlaceholder(classLevel = childClass) }
            } else {
              items(classNotices, key = { "parent_notice_${it.id}" }) { notice ->
                NoticeCard(notice = notice)
              }
            }
          }
          else -> {
            item {
              SectionTitleRow(
                title = "Shared Photos (${SchoolConstants.classDisplayName(childClass)})",
                count = classPhotos.size,
                icon = Icons.Filled.PhotoLibrary,
              )
            }
            if (classPhotos.isEmpty()) {
              item { EmptySharedPhotoPlaceholder(classLevel = childClass) }
            } else {
              items(classPhotos, key = { "parent_photo_${it.id}" }) { photo ->
                SharedPhotoCard(photo = photo)
              }
            }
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

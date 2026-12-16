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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.ExamType
import com.example.data.MarkEntity
import com.example.data.NoticeEntity
import com.example.data.SchoolConstants
import com.example.data.StudentEntity
import com.example.data.UserSession
import com.example.ui.components.NoticeCard
import com.example.ui.theme.StatusColors
import java.util.Locale

enum class TeacherSection {
  MARKS,
  ATTENDANCE,
  NOTICES,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherPortalScreen(
  session: UserSession,
  allStudents: List<StudentEntity>,
  allMarks: List<MarkEntity>,
  allNotices: List<NoticeEntity>,
  selectedSection: TeacherSection,
  onSelectSection: (TeacherSection) -> Unit,
  onSaveMarks: (classLevel: Int, examType: ExamType, maxMarks: Int, editedMarks: Map<Pair<Int, String>, Int>) -> Unit,
  onSaveAttendance: (classLevel: Int, attendanceMap: Map<Int, Boolean>) -> Unit,
  onPublishClassNotice: (title: String, message: String, targetClass: Int, category: String) -> Unit,
  onDeleteNotice: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (selectedSection != TeacherSection.MARKS) {
    BackHandler { onSelectSection(TeacherSection.MARKS) }
  }

  var activeClass by rememberSaveable { mutableIntStateOf(session.selectedClass) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    when (selectedSection) {
      TeacherSection.MARKS ->
        TeacherMarksEditor(
          activeClass = activeClass,
          onClassChange = { activeClass = it },
          allStudents = allStudents,
          allMarks = allMarks,
          onSaveMarks = onSaveMarks,
        )
      TeacherSection.ATTENDANCE ->
        TeacherAttendanceMarker(
          activeClass = activeClass,
          onClassChange = { activeClass = it },
          allStudents = allStudents,
          onSaveAttendance = onSaveAttendance,
        )
      TeacherSection.NOTICES ->
        TeacherNoticeComposer(
          initialClass = activeClass,
          allNotices = allNotices,
          onPublishClassNotice = onPublishClassNotice,
          onDeleteNotice = onDeleteNotice,
        )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClassSelectorCard(
  title: String,
  activeClass: Int,
  onClassChange: (Int) -> Unit,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
      )
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        SchoolConstants.CLASSES.forEach { classNum ->
          FilterChip(
            selected = activeClass == classNum,
            onClick = { onClassChange(classNum) },
            label = { Text("Class $classNum") },
            modifier = Modifier.testTag("teacher_class_chip_$classNum"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherMarksEditor(
  activeClass: Int,
  onClassChange: (Int) -> Unit,
  allStudents: List<StudentEntity>,
  allMarks: List<MarkEntity>,
  onSaveMarks: (Int, ExamType, Int, Map<Pair<Int, String>, Int>) -> Unit,
) {
  var selectedExam by rememberSaveable { mutableStateOf(ExamType.HALF_YEARLY) }
  var selectedSubject by rememberSaveable { mutableStateOf(SchoolConstants.SUBJECTS.first()) }
  var maxMarks by rememberSaveable { mutableIntStateOf(selectedExam.defaultMaxMarks) }

  val classStudents = allStudents.filter { it.classLevel == activeClass }
  val classExamMarks =
    allMarks.filter { it.classLevel == activeClass && it.examType == selectedExam.id }

  val draftMarks = remember { mutableStateMapOf<Pair<Int, String>, Int>() }

  // Sync draft state whenever class, exam, or DB marks update
  LaunchedEffect(activeClass, selectedExam, classExamMarks) {
    draftMarks.clear()
    classExamMarks.forEach { mark ->
      draftMarks[mark.studentId to mark.subject] = mark.marksObtained
    }
    classExamMarks.firstOrNull()?.let { first -> maxMarks = first.maxMarks }
  }

  // Live auto-calculated class average across all subjects for selected exam
  val avgPercentage =
    if (classStudents.isEmpty()) 0f
    else {
      var sumGot = 0
      var sumMax = 0
      classStudents.forEach { st ->
        SchoolConstants.SUBJECTS.forEach { subj ->
          sumGot += (draftMarks[st.id to subj] ?: 0).coerceIn(0, maxMarks)
          sumMax += maxMarks
        }
      }
      if (sumMax == 0) 0f else (sumGot * 100f) / sumMax
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      ClassSelectorCard(
        title = "Select Class (1–8) for Marks",
        activeClass = activeClass,
        onClassChange = onClassChange,
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.EditNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = "Manage Marks",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
            }
            Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer) {
              Text(
                text = String.format(Locale.US, "Class Avg: %.1f%%", avgPercentage),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              )
            }
          }

          Text("Exam Type", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExamType.entries.forEach { exam ->
              FilterChip(
                selected = selectedExam == exam,
                onClick = {
                  selectedExam = exam
                  maxMarks = exam.defaultMaxMarks
                },
                label = { Text(exam.label) },
                modifier = Modifier.testTag("teacher_exam_${exam.id}"),
              )
            }
          }

          Text("Max Marks Scale", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(50, 100).forEach { scale ->
              FilterChip(
                selected = maxMarks == scale,
                onClick = {
                  maxMarks = scale
                  draftMarks.keys.toList().forEach { key ->
                    val cur = draftMarks[key] ?: 0
                    if (cur > scale) draftMarks[key] = scale
                  }
                },
                label = { Text("Out of $scale") },
                modifier = Modifier.testTag("max_marks_$scale"),
              )
            }
          }

          Text("Subject", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            SchoolConstants.SUBJECTS.forEach { subj ->
              FilterChip(
                selected = selectedSubject == subj,
                onClick = { selectedSubject = subj },
                label = { Text(subj) },
                modifier = Modifier.testTag("teacher_subject_$subj"),
              )
            }
          }
        }
      }
    }

    items(classStudents, key = { it.id }) { student ->
      val key = student.id to selectedSubject
      val currentScore = draftMarks[key] ?: 0
      val studentTotal =
        SchoolConstants.SUBJECTS.sumOf { s -> (draftMarks[student.id to s] ?: 0).coerceIn(0, maxMarks) }
      val studentMax = maxMarks * SchoolConstants.SUBJECTS.size
      val studentPct = if (studentMax == 0) 0f else (studentTotal * 100f) / studentMax

      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${student.rollNo.toString().padStart(2, '0')}. ${student.name}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = String.format(Locale.US, "Overall: %.1f%% (%s)", studentPct, selectedSubject),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }

          IconButton(
            onClick = { draftMarks[key] = (currentScore - 1).coerceIn(0, maxMarks) },
            modifier = Modifier.testTag("dec_mark_${student.rollNo}"),
          ) {
            Icon(imageVector = Icons.Filled.Remove, contentDescription = "Decrease mark")
          }

          OutlinedTextField(
            value = currentScore.toString(),
            onValueChange = { raw ->
              val digits = raw.filter { it.isDigit() }
              val parsed = digits.toIntOrNull() ?: 0
              draftMarks[key] = parsed.coerceIn(0, maxMarks)
            },
            singleLine = true,
            suffix = { Text("/$maxMarks", style = MaterialTheme.typography.bodySmall) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.width(104.dp).testTag("mark_input_${student.rollNo}"),
          )

          IconButton(
            onClick = { draftMarks[key] = (currentScore + 1).coerceIn(0, maxMarks) },
            modifier = Modifier.testTag("inc_mark_${student.rollNo}"),
          ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = "Increase mark")
          }
        }
      }
    }

    item {
      Button(
        onClick = { onSaveMarks(activeClass, selectedExam, maxMarks, draftMarks.toMap()) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_marks_button"),
      ) {
        Icon(imageVector = Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Save Class $activeClass Marks & Sync Portals",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
private fun TeacherAttendanceMarker(
  activeClass: Int,
  onClassChange: (Int) -> Unit,
  allStudents: List<StudentEntity>,
  onSaveAttendance: (Int, Map<Int, Boolean>) -> Unit,
) {
  val classStudents = allStudents.filter { it.classLevel == activeClass }
  val draftAttendance = remember { mutableStateMapOf<Int, Boolean>() }

  LaunchedEffect(activeClass, classStudents) {
    draftAttendance.clear()
    classStudents.forEach { st -> draftAttendance[st.id] = st.isPresentToday }
  }

  val presentCount = classStudents.count { draftAttendance[it.id] ?: it.isPresentToday }

  LazyColumn(
    modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      ClassSelectorCard(
        title = "Select Class (1–8) for Attendance",
        activeClass = activeClass,
        onClassChange = onClassChange,
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.FactCheck,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(
                text = "Today's Roll Call — Class $activeClass",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "$presentCount of ${classStudents.size} students marked Present",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          OutlinedButton(
            onClick = { classStudents.forEach { draftAttendance[it.id] = true } },
            modifier = Modifier.testTag("mark_all_present_button"),
          ) {
            Text("All Present")
          }
        }
      }
    }

    items(classStudents, key = { it.id }) { student ->
      val isPresent = draftAttendance[student.id] ?: student.isPresentToday
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border =
          BorderStroke(
            1.dp,
            (if (isPresent) StatusColors.Success else StatusColors.Danger).copy(alpha = 0.3f),
          ),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "${student.rollNo.toString().padStart(2, '0')}. ${student.name}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = if (isPresent) "Status: Present" else "Status: Absent",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = if (isPresent) StatusColors.Success else StatusColors.Danger,
            )
          }
          Switch(
            checked = isPresent,
            onCheckedChange = { draftAttendance[student.id] = it },
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = StatusColors.Success,
                checkedTrackColor = StatusColors.SuccessBg,
              ),
            modifier = Modifier.testTag("attendance_switch_${student.rollNo}"),
          )
        }
      }
    }

    item {
      Button(
        onClick = { onSaveAttendance(activeClass, draftAttendance.toMap()) },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_attendance_button"),
      ) {
        Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = "Save Class $activeClass Attendance",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherNoticeComposer(
  initialClass: Int,
  allNotices: List<NoticeEntity>,
  onPublishClassNotice: (title: String, message: String, targetClass: Int, category: String) -> Unit,
  onDeleteNotice: (Int) -> Unit,
) {
  var targetClass by rememberSaveable { mutableIntStateOf(initialClass) }
  var title by rememberSaveable { mutableStateOf("") }
  var message by rememberSaveable { mutableStateOf("") }
  var category by rememberSaveable { mutableStateOf("Academic") }

  val filteredNotices =
    allNotices.filter { it.targetClass == targetClass || it.targetClass == null }

  LazyColumn(
    modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    item {
      Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.Campaign,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = "Class-Wise Notice Publisher",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }

          // Step 1
          StepBadgeHeader(stepNumber = 1, label = "Select Class (Classes 1 to 8)")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            SchoolConstants.CLASSES.forEach { classNum ->
              FilterChip(
                selected = targetClass == classNum,
                onClick = { targetClass = classNum },
                label = { Text("Class $classNum") },
                modifier = Modifier.testTag("notice_target_class_$classNum"),
              )
            }
          }

          // Step 2
          StepBadgeHeader(stepNumber = 2, label = "Write Notice")
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Academic", "Event", "PTM", "General").forEach { cat ->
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
            label = { Text("Notice Title") },
            placeholder = { Text("e.g., Class $targetClass Homework & Quiz") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("teacher_notice_title_input"),
          )
          OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("Notice Message") },
            placeholder = { Text("Write clear instructions for Class $targetClass students & parents...") },
            minLines = 3,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("teacher_notice_message_input"),
          )

          // Step 3
          StepBadgeHeader(stepNumber = 3, label = "Publish")
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
          ) {
            Text(
              text = "Target Audience: ONLY Students and Parents of Class $targetClass will receive this notice.",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.fillMaxWidth().padding(10.dp),
            )
          }

          Button(
            onClick = {
              onPublishClassNotice(title, message, targetClass, category)
              title = ""
              message = ""
            },
            enabled = title.isNotBlank() && message.isNotBlank(),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("publish_class_notice_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Publish to Class $targetClass", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    item {
      SectionTitleRow(
        title = "Class $targetClass & School Notices",
        count = filteredNotices.size,
        icon = Icons.Filled.Campaign,
      )
    }

    items(filteredNotices, key = { it.id }) { notice ->
      NoticeCard(
        notice = notice,
        canDelete = notice.targetClass == targetClass && notice.authorRole == "Teacher",
        onDelete = { onDeleteNotice(notice.id) },
      )
    }
  }
}

@Composable
private fun StepBadgeHeader(stepNumber: Int, label: String) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(8.dp),
      color = MaterialTheme.colorScheme.primary,
    ) {
      Text(
        text = "Step $stepNumber",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
      )
    }
    Text(
      text = label,
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
  }
}

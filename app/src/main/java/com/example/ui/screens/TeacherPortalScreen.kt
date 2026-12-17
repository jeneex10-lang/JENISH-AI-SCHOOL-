package com.example.ui.screens

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.ui.components.AccountPhotoCard
import com.example.ui.components.AddStudentDialog
import com.example.ui.components.DeleteStudentConfirmDialog
import com.example.ui.components.EmptySharedPhotoPlaceholder
import com.example.ui.components.MarkHistoryView
import com.example.ui.components.NoticeCard
import com.example.ui.components.SharedPhotoCard
import com.example.ui.theme.StatusColors
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class TeacherSection {
  MARKS,
  ATTENDANCE,
  SHARE_PHOTO,
  MARK_HISTORY,
  NOTICES,
}

@Composable
fun TeacherPortalScreen(
  session: UserSession,
  profilePhoto: ImageBitmap?,
  allStudents: List<StudentEntity>,
  allMarks: List<MarkEntity>,
  allMarkHistory: List<MarkHistoryEntity>,
  allNotices: List<NoticeEntity>,
  allSharedPhotos: List<SharedPhotoEntity>,
  selectedSection: TeacherSection,
  onSelectSection: (TeacherSection) -> Unit,
  onUpdateProfilePhoto: (Uri) -> Unit,
  onRemoveProfilePhoto: () -> Unit,
  onAddStudent: (name: String, classLevel: Int, parentName: String) -> Unit,
  onDeleteStudent: (StudentEntity) -> Unit,
  onSaveMarks: (classLevel: Int, examType: ExamType, maxMarks: Int, editedMarks: Map<Pair<Int, String>, Int>) -> Unit,
  onSaveAttendance: (classLevel: Int, attendanceMap: Map<Int, Boolean>) -> Unit,
  onPublishNotice: (title: String, message: String, targetClass: Int?, category: String) -> Unit,
  onDeleteNotice: (Int) -> Unit,
  onSharePhoto: (title: String, caption: String, targetClass: Int?, uri: Uri) -> Unit,
  onDeleteSharedPhoto: (SharedPhotoEntity) -> Unit,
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
          username = session.username,
          roleLabel = "Teacher",
          profilePhoto = profilePhoto,
          onUpdateProfilePhoto = onUpdateProfilePhoto,
          onRemoveProfilePhoto = onRemoveProfilePhoto,
          allStudents = allStudents,
          allMarks = allMarks,
          onAddStudent = onAddStudent,
          onDeleteStudent = onDeleteStudent,
          onSaveMarks = onSaveMarks,
        )
      TeacherSection.ATTENDANCE ->
        TeacherAttendanceMarker(
          activeClass = activeClass,
          onClassChange = { activeClass = it },
          allStudents = allStudents,
          onAddStudent = onAddStudent,
          onDeleteStudent = onDeleteStudent,
          onSaveAttendance = onSaveAttendance,
        )
      TeacherSection.SHARE_PHOTO ->
        TeacherSharePhotoComposer(
          allSharedPhotos = allSharedPhotos,
          onSharePhoto = onSharePhoto,
          onDeleteSharedPhoto = onDeleteSharedPhoto,
        )
      TeacherSection.MARK_HISTORY ->
        LazyColumn(
          modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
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
      TeacherSection.NOTICES ->
        TeacherNoticeComposer(
          initialClass = activeClass,
          allNotices = allNotices,
          onPublishNotice = onPublishNotice,
          onDeleteNotice = onDeleteNotice,
        )
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassSelectorCard(
  title: String,
  activeClass: Int,
  onClassChange: (Int) -> Unit,
  onAddStudentClick: (() -> Unit)? = null,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.weight(1f),
        )
        if (onAddStudentClick != null) {
          FilledTonalButton(
            onClick = onAddStudentClick,
            modifier = Modifier.testTag("add_student_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.PersonAdd,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Student")
          }
        }
      }
      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        SchoolConstants.CLASSES.forEach { classNum ->
          FilterChip(
            selected = activeClass == classNum,
            onClick = { onClassChange(classNum) },
            label = { Text(SchoolConstants.classDisplayName(classNum)) },
            modifier = Modifier.testTag("teacher_class_chip_$classNum"),
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherMarksEditor(
  activeClass: Int,
  onClassChange: (Int) -> Unit,
  username: String,
  roleLabel: String,
  allStudents: List<StudentEntity>,
  allMarks: List<MarkEntity>,
  onAddStudent: (name: String, classLevel: Int, parentName: String) -> Unit,
  onDeleteStudent: (StudentEntity) -> Unit,
  onSaveMarks: (Int, ExamType, Int, Map<Pair<Int, String>, Int>) -> Unit,
  profilePhoto: ImageBitmap? = null,
  onUpdateProfilePhoto: (Uri) -> Unit = {},
  onRemoveProfilePhoto: () -> Unit = {},
  showPhotoCard: Boolean = true,
) {
  var selectedExam by rememberSaveable { mutableStateOf(ExamType.TEST) }
  val classSubjects = SchoolConstants.subjectsForClass(activeClass)
  var selectedSubject by rememberSaveable(activeClass) { mutableStateOf(classSubjects.first()) }
  var maxMarks by rememberSaveable { mutableIntStateOf(SchoolConstants.DEFAULT_MAX_MARKS) }
  var showAddStudentDialog by rememberSaveable { mutableStateOf(false) }
  var pendingDeleteStudent by remember { mutableStateOf<StudentEntity?>(null) }

  if (selectedSubject !in classSubjects) {
    selectedSubject = classSubjects.first()
  }

  val classStudents = allStudents.filter { it.classLevel == activeClass }
  val classExamMarks =
    allMarks.filter { it.classLevel == activeClass && it.examType == selectedExam.id }

  val draftMarks = remember { mutableStateMapOf<Pair<Int, String>, Int>() }

  LaunchedEffect(activeClass, selectedExam, classExamMarks) {
    draftMarks.clear()
    classExamMarks.forEach { mark ->
      draftMarks[mark.studentId to mark.subject] = mark.marksObtained
    }
    classExamMarks.firstOrNull()?.let { first -> maxMarks = first.maxMarks }
  }

  val avgPercentage =
    if (classStudents.isEmpty()) 0f
    else {
      var sumGot = 0
      var sumMax = 0
      classStudents.forEach { st ->
        classSubjects.forEach { subj ->
          sumGot += (draftMarks[st.id to subj] ?: 0).coerceIn(0, maxMarks)
          sumMax += maxMarks
        }
      }
      if (sumMax == 0) 0f else (sumGot * 100f) / sumMax
    }

  if (showAddStudentDialog) {
    AddStudentDialog(
      title = "Add New Student",
      confirmLabel = "Add Student",
      initialClass = activeClass,
      onDismiss = { showAddStudentDialog = false },
      onConfirm = { name, cls, parent ->
        onAddStudent(name, cls, parent)
        onClassChange(cls)
      },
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
    modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    if (showPhotoCard) {
      item {
        AccountPhotoCard(
          username = username,
          roleLabel = roleLabel,
          profilePhoto = profilePhoto,
          onPhotoPicked = onUpdateProfilePhoto,
          onPhotoRemoved = onRemoveProfilePhoto,
        )
      }
    }

    item {
      ClassSelectorCard(
        title = "Select Class (Balvatika – Class 8)",
        activeClass = activeClass,
        onClassChange = onClassChange,
        onAddStudentClick = { showAddStudentDialog = true },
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
                onClick = { selectedExam = exam },
                label = { Text(exam.label) },
                modifier = Modifier.testTag("teacher_exam_${exam.id}"),
              )
            }
          }

          Text("Max Marks Scale", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(80, 50, 100).forEach { scale ->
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

          Text(
            text = "${SchoolConstants.classDisplayName(activeClass)} Subjects",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            classSubjects.forEach { subj ->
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

    if (classStudents.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.PersonAdd,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = "No students in ${SchoolConstants.classDisplayName(activeClass)} yet.",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Tap 'Add Student' above to add students and enter marks for ${selectedExam.label}.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(classStudents, key = { it.id }) { student ->
        val key = student.id to selectedSubject
        val currentScore = draftMarks[key] ?: 0
        val studentTotal =
          classSubjects.sumOf { s -> (draftMarks[student.id to s] ?: 0).coerceIn(0, maxMarks) }
        val studentMax = maxMarks * classSubjects.size
        val studentPct = if (studentMax == 0) 0f else (studentTotal * 100f) / studentMax

        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${student.rollNo.toString().padStart(2, '0')}. ${student.name}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = String.format(Locale.US, "Avg: %.1f%% • %s", studentPct, selectedSubject),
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
              modifier = Modifier.width(96.dp).testTag("mark_input_${student.rollNo}"),
            )

            IconButton(
              onClick = { draftMarks[key] = (currentScore + 1).coerceIn(0, maxMarks) },
              modifier = Modifier.testTag("inc_mark_${student.rollNo}"),
            ) {
              Icon(imageVector = Icons.Filled.Add, contentDescription = "Increase mark")
            }

            IconButton(
              onClick = { pendingDeleteStudent = student },
              modifier = Modifier.testTag("delete_student_${student.rollNo}"),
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

      item {
        Button(
          onClick = { onSaveMarks(activeClass, selectedExam, maxMarks, draftMarks.toMap()) },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_marks_button"),
        ) {
          Icon(imageVector = Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Save ${SchoolConstants.classDisplayName(activeClass)} ${selectedExam.label} Marks",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
fun TeacherAttendanceMarker(
  activeClass: Int,
  onClassChange: (Int) -> Unit,
  allStudents: List<StudentEntity>,
  onAddStudent: (name: String, classLevel: Int, parentName: String) -> Unit,
  onDeleteStudent: (StudentEntity) -> Unit,
  onSaveAttendance: (Int, Map<Int, Boolean>) -> Unit,
) {
  val classStudents = allStudents.filter { it.classLevel == activeClass }
  val draftAttendance = remember { mutableStateMapOf<Int, Boolean>() }
  var showAddStudentDialog by rememberSaveable { mutableStateOf(false) }
  var pendingDeleteStudent by remember { mutableStateOf<StudentEntity?>(null) }
  val todayAutomaticDate = remember { AcademicUtils.todayDateWithDay() }

  LaunchedEffect(activeClass, classStudents) {
    draftAttendance.clear()
    classStudents.forEach { st -> draftAttendance[st.id] = st.isPresentToday }
  }

  val presentCount = classStudents.count { draftAttendance[it.id] ?: it.isPresentToday }

  if (showAddStudentDialog) {
    AddStudentDialog(
      title = "Add New Student",
      confirmLabel = "Add Student",
      initialClass = activeClass,
      onDismiss = { showAddStudentDialog = false },
      onConfirm = { name, cls, parent ->
        onAddStudent(name, cls, parent)
        onClassChange(cls)
      },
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
    modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      ClassSelectorCard(
        title = "Select Class for Attendance",
        activeClass = activeClass,
        onClassChange = onClassChange,
        onAddStudentClick = { showAddStudentDialog = true },
      )
    }

    item {
      Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
      ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              Icon(
                imageVector = Icons.Filled.FactCheck,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Column {
                Text(
                  text = "Roll Call — ${SchoolConstants.classDisplayName(activeClass)}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "$presentCount of ${classStudents.size} Present",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
            OutlinedButton(
              onClick = { classStudents.forEach { draftAttendance[it.id] = true } },
              enabled = classStudents.isNotEmpty(),
              modifier = Modifier.testTag("mark_all_present_button"),
            ) {
              Text("All Present")
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CalendarToday,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "Starts Today (Auto Date): $todayAutomaticDate",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }
        }
      }
    }

    if (classStudents.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Filled.FactCheck,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(34.dp),
            )
            Text(
              text = "No students in ${SchoolConstants.classDisplayName(activeClass)} yet.",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Add students above to start marking attendance from today ($todayAutomaticDate).",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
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
              IconButton(
                onClick = { pendingDeleteStudent = student },
                modifier = Modifier.testTag("attendance_delete_student_${student.rollNo}"),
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

      item {
        Button(
          onClick = { onSaveAttendance(activeClass, draftAttendance.toMap()) },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_attendance_button"),
        ) {
          Icon(imageVector = Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Save ${SchoolConstants.classDisplayName(activeClass)} Attendance",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherNoticeComposer(
  initialClass: Int,
  allNotices: List<NoticeEntity>,
  onPublishNotice: (title: String, message: String, targetClass: Int?, category: String) -> Unit,
  onDeleteNotice: (Int) -> Unit,
) {
  // null = All School (Balvatika & Classes 1-8)
  var targetClass by rememberSaveable { mutableStateOf<Int?>(null) }
  var title by rememberSaveable { mutableStateOf("") }
  var message by rememberSaveable { mutableStateOf("") }
  var category by rememberSaveable { mutableStateOf("Academic") }

  val filteredNotices =
    if (targetClass == null) allNotices
    else allNotices.filter { it.targetClass == targetClass || it.targetClass == null }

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
              text = "Notice Board & Announcements",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
          }

          StepBadgeHeader(stepNumber = 1, label = "Select Audience (All School or Specific Class)")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilterChip(
              selected = targetClass == null,
              onClick = { targetClass = null },
              label = { Text("All School (All Classes)") },
              modifier = Modifier.testTag("notice_target_all_school"),
            )
            SchoolConstants.CLASSES.forEach { classNum ->
              FilterChip(
                selected = targetClass == classNum,
                onClick = { targetClass = classNum },
                label = { Text(SchoolConstants.classDisplayName(classNum)) },
                modifier = Modifier.testTag("notice_target_class_$classNum"),
              )
            }
          }

          StepBadgeHeader(stepNumber = 2, label = "Write Announcement / Notice")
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
            label = { Text("Announcement Title") },
            placeholder = {
              Text(
                if (targetClass == null) "e.g., School Holiday / Annual Day"
                else "e.g., ${SchoolConstants.classDisplayName(targetClass!!)} Homework"
              )
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("teacher_notice_title_input"),
          )
          OutlinedTextField(
            value = message,
            onValueChange = { message = it },
            label = { Text("Announcement Message") },
            minLines = 3,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("teacher_notice_message_input"),
          )

          StepBadgeHeader(stepNumber = 3, label = "Publish")
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
          ) {
            Text(
              text =
                if (targetClass == null)
                  "Target Audience: ALL classes (Balvatika & Class 1 to 8), Teachers & Parents."
                else
                  "Target Audience: ONLY Students & Parents of ${SchoolConstants.classDisplayName(targetClass!!)}.",
              style = MaterialTheme.typography.bodySmall,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.fillMaxWidth().padding(10.dp),
            )
          }

          Button(
            onClick = {
              onPublishNotice(title, message, targetClass, category)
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
            Text(
              text =
                if (targetClass == null) "Publish to All School"
                else "Publish to ${SchoolConstants.classDisplayName(targetClass!!)}",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    item {
      SectionTitleRow(
        title =
          if (targetClass == null) "All School & Class Notices"
          else "${SchoolConstants.classDisplayName(targetClass!!)} & School Notices",
        count = filteredNotices.size,
        icon = Icons.Filled.Campaign,
      )
    }

    if (filteredNotices.isEmpty()) {
      item {
        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        ) {
          Text(
            text = "No announcements yet. Write a notice above to broadcast and notify Students & Parents.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp),
          )
        }
      }
    } else {
      items(filteredNotices, key = { it.id }) { notice ->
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeacherSharePhotoComposer(
  allSharedPhotos: List<SharedPhotoEntity>,
  onSharePhoto: (title: String, caption: String, targetClass: Int?, uri: Uri) -> Unit,
  onDeleteSharedPhoto: (SharedPhotoEntity) -> Unit,
) {
  val context = LocalContext.current
  var targetClass by rememberSaveable { mutableStateOf<Int?>(null) }
  var title by rememberSaveable { mutableStateOf("") }
  var caption by rememberSaveable { mutableStateOf("") }
  var pickedUriString by rememberSaveable { mutableStateOf<String?>(null) }
  val pickedUri = pickedUriString?.let(Uri::parse)

  val previewBitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = pickedUriString) {
      value =
        if (pickedUri == null) null
        else {
          withContext(Dispatchers.IO) {
            runCatching {
              context.contentResolver.openInputStream(pickedUri)?.use { stream ->
                BitmapFactory.decodeStream(stream)?.asImageBitmap()
              }
            }.getOrNull()
          }
        }
    }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri -> if (uri != null) pickedUriString = uri.toString() },
    )

  val filteredPhotos =
    if (targetClass == null) allSharedPhotos
    else allSharedPhotos.filter { it.targetClass == null || it.targetClass == targetClass }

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
              imageVector = Icons.Filled.PhotoLibrary,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column {
              Text(
                text = "Share Photo",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Photos shared here appear in Student & Parent accounts.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          StepBadgeHeader(stepNumber = 1, label = "Select Audience (All School or Specific Class)")
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            FilterChip(
              selected = targetClass == null,
              onClick = { targetClass = null },
              label = { Text("All School (All Classes)") },
              modifier = Modifier.testTag("share_photo_target_all"),
            )
            SchoolConstants.CLASSES.forEach { cls ->
              FilterChip(
                selected = targetClass == cls,
                onClick = { targetClass = cls },
                label = { Text(SchoolConstants.classDisplayName(cls)) },
                modifier = Modifier.testTag("share_photo_target_class_$cls"),
              )
            }
          }

          StepBadgeHeader(stepNumber = 2, label = "Photo Title & Details")
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Photo Title (e.g., Science Activity)") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("share_photo_title_input"),
          )
          OutlinedTextField(
            value = caption,
            onValueChange = { caption = it },
            label = { Text("Caption / Note (Optional)") },
            minLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("share_photo_caption_input"),
          )

          StepBadgeHeader(stepNumber = 3, label = "Choose Photo & Share")
          OutlinedButton(
            onClick = {
              photoPickerLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
              )
            },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("choose_share_photo_button"),
          ) {
            Icon(
              imageVector = Icons.Filled.AddAPhoto,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(if (pickedUri == null) "Select Photo from Gallery" else "Change Selected Photo")
          }

          if (previewBitmap != null) {
            Image(
              bitmap = previewBitmap!!,
              contentDescription = "Selected photo preview",
              modifier =
                Modifier.fillMaxWidth()
                  .height(200.dp)
                  .clip(RoundedCornerShape(14.dp)),
              contentScale = ContentScale.Crop,
            )
          }

          Button(
            onClick = {
              val uri = pickedUri ?: return@Button
              onSharePhoto(title.ifBlank { "Class Photo" }, caption, targetClass, uri)
              title = ""
              caption = ""
              pickedUriString = null
            },
            enabled = pickedUri != null,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("submit_share_photo_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text =
                if (targetClass == null) "Share Photo to All School"
                else "Share Photo to ${SchoolConstants.classDisplayName(targetClass!!)}",
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    item {
      SectionTitleRow(
        title = "Shared Photos",
        count = filteredPhotos.size,
        icon = Icons.Filled.PhotoLibrary,
      )
    }

    if (filteredPhotos.isEmpty()) {
      item { EmptySharedPhotoPlaceholder(classLevel = targetClass ?: 0) }
    } else {
      items(filteredPhotos, key = { "teacher_shared_photo_${it.id}" }) { photo ->
        SharedPhotoCard(
          photo = photo,
          canDelete = true,
          onDelete = { onDeleteSharedPhoto(photo) },
        )
      }
    }
  }
}

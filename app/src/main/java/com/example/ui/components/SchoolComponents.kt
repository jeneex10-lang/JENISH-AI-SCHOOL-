package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AcademicUtils
import com.example.data.ExamType
import com.example.data.MarkEntity
import com.example.data.MarkHistoryEntity
import com.example.data.NoticeEntity
import com.example.data.ProfilePhotoStore
import com.example.data.SchoolConstants
import com.example.data.SharedPhotoEntity
import com.example.data.StudentEntity
import com.example.data.UserSession
import com.example.ui.theme.StatusColors
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun CreditBadge(modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.tertiaryContainer,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.AutoAwesome,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = SchoolConstants.CREDIT_BADGE,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
      )
    }
  }
}

@Composable
fun SchoolTopHeader(
  session: UserSession,
  profilePhoto: ImageBitmap? = null,
  onOpenJenishAi: (() -> Unit)? = null,
  onLogout: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    shadowElevation = 2.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_school_emblem),
          contentDescription = SchoolConstants.APP_TITLE,
          modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)),
          contentScale = ContentScale.Crop,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = SchoolConstants.APP_TITLE,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = SchoolConstants.SCHOOL_NAME,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        CreditBadge()
        IconButton(
          onClick = onLogout,
          modifier = Modifier.testTag("logout_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Logout,
            contentDescription = "Sign Out",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          if (profilePhoto != null && session.role == com.example.data.UserRole.TEACHER) {
            Image(
              bitmap = profilePhoto,
              contentDescription = "${session.username} photo",
              modifier = Modifier.size(26.dp).clip(CircleShape),
              contentScale = ContentScale.Crop,
            )
          }
          Text(
            text = "Hi, ${session.username}",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (onOpenJenishAi != null) {
            Surface(
              onClick = onOpenJenishAi,
              shape = RoundedCornerShape(50),
              color = MaterialTheme.colorScheme.primary,
              modifier =
                Modifier.minimumInteractiveComponentSize()
                  .testTag("header_talk_to_jenish_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Filled.RecordVoiceOver,
                  contentDescription = "TALK TO JENISH",
                  tint = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = "TALK TO JENISH",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onPrimary,
                  fontWeight = FontWeight.ExtraBold,
                  maxLines = 1,
                )
              }
            }
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
          ) {
            Text(
              text = SchoolConstants.classDisplayName(session.selectedClass),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun SchoolFooterBar(modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        text = "${SchoolConstants.APP_TITLE} • ${SchoolConstants.SCHOOL_NAME}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
      Spacer(modifier = Modifier.width(8.dp))
      CreditBadge()
    }
  }
}

@Composable
fun AccountPhotoCard(
  username: String,
  roleLabel: String,
  profilePhoto: ImageBitmap?,
  onPhotoPicked: (Uri) -> Unit,
  onPhotoRemoved: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia(),
      onResult = { uri -> uri?.let(onPhotoPicked) },
    )

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Surface(
        modifier = Modifier.size(56.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
      ) {
        if (profilePhoto != null) {
          Image(
            bitmap = profilePhoto,
            contentDescription = "$username profile photo",
            modifier = Modifier.fillMaxSize().clip(CircleShape),
            contentScale = ContentScale.Crop,
          )
        } else {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Filled.Person,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(28.dp),
            )
          }
        }
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = username,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "$roleLabel Account Photo",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedButton(
        onClick = {
          photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
          )
        },
        modifier = Modifier.testTag("pick_profile_photo_button"),
      ) {
        Icon(
          imageVector = Icons.Filled.AddAPhoto,
          contentDescription = null,
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(if (profilePhoto == null) "Add Photo" else "Change")
      }
      if (profilePhoto != null) {
        IconButton(
          onClick = onPhotoRemoved,
          modifier = Modifier.testTag("remove_profile_photo_button"),
        ) {
          Icon(
            imageVector = Icons.Filled.DeleteOutline,
            contentDescription = "Remove profile photo",
            tint = StatusColors.Danger,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddStudentDialog(
  title: String,
  confirmLabel: String,
  initialClass: Int,
  showParentNameField: Boolean = true,
  onDismiss: () -> Unit,
  onConfirm: (studentName: String, classLevel: Int, parentName: String) -> Unit,
) {
  var studentName by rememberSaveable { mutableStateOf("") }
  var parentName by rememberSaveable { mutableStateOf("") }
  var chosenClass by rememberSaveable { mutableIntStateOf(initialClass) }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null) },
    title = { Text(title, fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = studentName,
          onValueChange = { studentName = it },
          label = { Text("Student / Child Full Name") },
          placeholder = { Text("e.g., Aarav Patel") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_student_name_input"),
        )
        if (showParentNameField) {
          OutlinedTextField(
            value = parentName,
            onValueChange = { parentName = it },
            label = { Text("Parent Name (Optional)") },
            placeholder = { Text("e.g., Ramesh Patel") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("dialog_parent_name_input"),
          )
        }
        Text(
          text = "Select Class:",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          SchoolConstants.CLASSES.forEach { cls ->
            FilterChip(
              selected = chosenClass == cls,
              onClick = { chosenClass = cls },
              label = { Text(SchoolConstants.classDisplayName(cls)) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(studentName, chosenClass, parentName)
          onDismiss()
        },
        enabled = studentName.isNotBlank(),
        modifier = Modifier.testTag("dialog_confirm_add_student"),
      ) {
        Text(confirmLabel)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@Composable
fun DeleteStudentConfirmDialog(
  student: StudentEntity,
  onDismiss: () -> Unit,
  onConfirmDelete: (StudentEntity) -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Filled.DeleteOutline,
        contentDescription = null,
        tint = StatusColors.Danger,
      )
    },
    title = { Text("Delete Student?", fontWeight = FontWeight.Bold) },
    text = {
      Text(
        text =
          "Remove ${student.name} (${SchoolConstants.classDisplayName(student.classLevel)}, Roll ${student.rollNo}) and all their saved marks? This cannot be undone.",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirmDelete(student)
          onDismiss()
        },
        modifier = Modifier.testTag("dialog_confirm_delete_student"),
      ) {
        Text("Delete")
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("dialog_cancel_delete_student"),
      ) {
        Text("Cancel")
      }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTeacherDialog(
  initialClass: Int,
  onDismiss: () -> Unit,
  onConfirm: (username: String, assignedClass: Int) -> Unit,
) {
  var username by rememberSaveable { mutableStateOf("") }
  var assignedClass by rememberSaveable { mutableIntStateOf(initialClass) }

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { Icon(imageVector = Icons.Filled.PersonAdd, contentDescription = null) },
    title = { Text("Add New Teacher", fontWeight = FontWeight.Bold) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = username,
          onValueChange = { username = it },
          label = { Text("Teacher Username") },
          placeholder = { Text("e.g., Ramesh Sir") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("dialog_teacher_username_input"),
        )
        Text(
          text = "Only teachers added here can log into the Teacher portal.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = "Assigned Class:",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          SchoolConstants.CLASSES.forEach { cls ->
            FilterChip(
              selected = assignedClass == cls,
              onClick = { assignedClass = cls },
              label = { Text(SchoolConstants.classDisplayName(cls)) },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onConfirm(username, assignedClass)
          onDismiss()
        },
        enabled = username.isNotBlank(),
        modifier = Modifier.testTag("dialog_confirm_add_teacher"),
      ) {
        Text("Add Teacher")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel") }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarkHistoryView(
  initialClass: Int,
  allStudents: List<StudentEntity>,
  allMarks: List<MarkEntity>,
  allMarkHistory: List<MarkHistoryEntity>,
  modifier: Modifier = Modifier,
  lockedToClassAndStudent: Boolean = false,
) {
  var selectedClass by rememberSaveable(initialClass, lockedToClassAndStudent) {
    mutableIntStateOf(initialClass)
  }
  var selectedExam by rememberSaveable { mutableStateOf(ExamType.HALF_YEARLY) }

  val effectiveClass = if (lockedToClassAndStudent) initialClass else selectedClass
  val classStudents = allStudents.filter { it.classLevel == effectiveClass }
  val classSubjects = SchoolConstants.subjectsForClass(effectiveClass)
  val classMarks =
    allMarks.filter { it.classLevel == effectiveClass && it.examType == selectedExam.id }
  val classHistory = allMarkHistory.filter { it.classLevel == effectiveClass }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Card(
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.History,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "Mark History — ${SchoolConstants.classDisplayName(effectiveClass)}",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Subjects: ${classSubjects.joinToString(", ")} (80 Marks)",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        if (!lockedToClassAndStudent) {
          Text("Select Class", style = MaterialTheme.typography.labelMedium)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            SchoolConstants.CLASSES.forEach { cls ->
              FilterChip(
                selected = effectiveClass == cls,
                onClick = { selectedClass = cls },
                label = { Text(SchoolConstants.classDisplayName(cls)) },
                modifier = Modifier.testTag("history_class_chip_$cls"),
              )
            }
          }
        }

        Text("Exam", style = MaterialTheme.typography.labelMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ExamType.entries.forEach { exam ->
            FilterChip(
              selected = selectedExam == exam,
              onClick = { selectedExam = exam },
              label = { Text(exam.label) },
              modifier = Modifier.testTag("history_exam_chip_${exam.id}"),
            )
          }
        }
      }
    }

    // Class Mark Sheet Snapshot
    if (classStudents.isEmpty()) {
      Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Text(
          text = "No students found in ${SchoolConstants.classDisplayName(effectiveClass)}.",
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(16.dp),
        )
      }
    } else {
      classStudents.forEach { student ->
        val studentMarks = classMarks.filter { it.studentId == student.id }
        val totalGot = studentMarks.sumOf { it.marksObtained }
        val totalMax = studentMarks.sumOf { it.maxMarks }.coerceAtLeast(1)
        val pct = (totalGot * 100f) / totalMax
        val grade = AcademicUtils.gradeForPercentage(pct)

        Card(
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "${student.rollNo.toString().padStart(2, '0')}. ${student.name}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Surface(shape = RoundedCornerShape(8.dp), color = StatusColors.SuccessBg) {
                Text(
                  text =
                    String.format(
                      Locale.US,
                      "%d/%d • %.1f%% (%s)",
                      totalGot,
                      totalMax,
                      pct,
                      grade,
                    ),
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = StatusColors.Success,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              classSubjects.forEach { subject ->
                val mark = studentMarks.firstOrNull { it.subject == subject }
                val got = mark?.marksObtained ?: 0
                val max = mark?.maxMarks ?: SchoolConstants.DEFAULT_MAX_MARKS
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                ) {
                  Text(
                    text = "$subject: $got/$max",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }
    }

    // Recent Change History Log
    Text(
      text = "Recent Mark Updates (${classHistory.size})",
      style = MaterialTheme.typography.titleSmall,
      fontWeight = FontWeight.Bold,
    )
    if (classHistory.isEmpty()) {
      Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      ) {
        Text(
          text = "No saved updates yet for ${SchoolConstants.classDisplayName(effectiveClass)}.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(14.dp),
        )
      }
    } else {
      classHistory.take(25).forEach { entry ->
        Card(
          shape = RoundedCornerShape(14.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${entry.studentName} • ${entry.subject}",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${ExamType.fromId(entry.examType).label} • By ${entry.updatedBy} • ${entry.dateLabel}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = MaterialTheme.colorScheme.primaryContainer,
            ) {
              Text(
                text = "${entry.marksObtained}/${entry.maxMarks}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun CircularAttendanceGauge(
  percentage: Int,
  modifier: Modifier = Modifier,
  size: Dp = 112.dp,
  strokeWidth: Dp = 11.dp,
) {
  val animatedPct by
    animateFloatAsState(
      targetValue = percentage.coerceIn(0, 100) / 100f,
      animationSpec = tween(durationMillis = 700),
      label = "attendance_gauge",
    )
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val progressColor =
    when {
      percentage >= 85 -> StatusColors.Success
      percentage >= 70 -> StatusColors.Warning
      else -> StatusColors.Danger
    }

  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val strokePx = strokeWidth.toPx()
      drawArc(
        color = trackColor,
        startAngle = 0f,
        sweepAngle = 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
      drawArc(
        color = progressColor,
        startAngle = -90f,
        sweepAngle = animatedPct * 360f,
        useCenter = false,
        style = Stroke(width = strokePx, cap = StrokeCap.Round),
      )
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "$percentage%",
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = "Present",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun PerformanceLineChart(
  points: List<Pair<String, Float>>,
  lineColor: Color,
  modifier: Modifier = Modifier,
  minY: Float = 40f,
  maxY: Float = 100f,
) {
  if (points.isEmpty()) return
  val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
  val surfaceColor = MaterialTheme.colorScheme.surface

  Column(modifier = modifier.fillMaxWidth()) {
    Box(modifier = Modifier.fillMaxWidth().height(160.dp).padding(horizontal = 8.dp, vertical = 8.dp)) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val leftPad = 14.dp.toPx()
        val rightPad = 14.dp.toPx()
        val topPad = 14.dp.toPx()
        val bottomPad = 10.dp.toPx()
        val usableW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
        val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        for (step in 0..3) {
          val y = topPad + (usableH * step / 3f)
          drawLine(
            color = gridColor,
            start = Offset(leftPad, y),
            end = Offset(size.width - rightPad, y),
            strokeWidth = 1.dp.toPx(),
          )
        }

        val coords =
          points.mapIndexed { idx, (_, value) ->
            val x =
              if (points.size == 1) leftPad + usableW / 2f
              else leftPad + (idx.toFloat() / (points.size - 1)) * usableW
            val norm = ((value - minY) / (maxY - minY)).coerceIn(0f, 1f)
            val y = topPad + (1f - norm) * usableH
            Offset(x, y)
          }

        val areaPath =
          Path().apply {
            moveTo(coords.first().x, topPad + usableH)
            coords.forEach { pt -> lineTo(pt.x, pt.y) }
            lineTo(coords.last().x, topPad + usableH)
            close()
          }
        drawPath(
          path = areaPath,
          brush =
            Brush.verticalGradient(
              colors = listOf(lineColor.copy(alpha = 0.28f), lineColor.copy(alpha = 0.02f))
            ),
        )

        val linePath =
          Path().apply {
            coords.forEachIndexed { idx, pt ->
              if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
          }
        drawPath(
          path = linePath,
          color = lineColor,
          style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )

        coords.forEach { pt ->
          drawCircle(color = lineColor, radius = 6.dp.toPx(), center = pt)
          drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = pt)
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      points.forEach { (label, value) ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "${value.toInt()}%",
            style = MaterialTheme.typography.labelMedium,
            color = lineColor,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun ClassBarChart(
  items: List<Pair<String, Float>>,
  highlightedIndex: Int?,
  barColor: Color,
  highlightColor: Color,
  modifier: Modifier = Modifier,
) {
  if (items.isEmpty()) return
  val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)

  Column(modifier = modifier.fillMaxWidth()) {
    Row(
      modifier = Modifier.fillMaxWidth().height(160.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.Bottom,
    ) {
      items.forEachIndexed { index, (label, pct) ->
        val isHighlighted = highlightedIndex == index
        val activeColor = if (isHighlighted) highlightColor else barColor
        Column(
          modifier = Modifier.weight(1f),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.Bottom,
        ) {
          Text(
            text = "${pct.toInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = if (isHighlighted) highlightColor else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Canvas(modifier = Modifier.fillMaxWidth().height(115.dp)) {
            val barWidth = (size.width * 0.62f).coerceAtMost(26.dp.toPx())
            val left = (size.width - barWidth) / 2f
            drawRoundRect(
              color = trackColor,
              topLeft = Offset(left, 0f),
              size = Size(barWidth, size.height),
              cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            )
            val fillH = (pct.coerceIn(0f, 100f) / 100f) * size.height
            drawRoundRect(
              color = activeColor,
              topLeft = Offset(left, size.height - fillH),
              size = Size(barWidth, fillH),
              cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
            )
          }
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
            color = if (isHighlighted) highlightColor else MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
fun StudentProgressDonutChart(
  improvingCount: Int,
  steadyCount: Int,
  needsAttentionCount: Int,
  modifier: Modifier = Modifier,
) {
  val total = (improvingCount + steadyCount + needsAttentionCount).coerceAtLeast(1)
  val slices =
    listOf(
      Triple("Improving", improvingCount, StatusColors.Success),
      Triple("Steady", steadyCount, MaterialTheme.colorScheme.primary),
      Triple("Needs Attention", needsAttentionCount, StatusColors.Warning),
    )

  Row(
    modifier = modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    Box(modifier = Modifier.size(118.dp), contentAlignment = Alignment.Center) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val stroke = 20.dp.toPx()
        var startAngle = -90f
        slices.forEach { (_, count, color) ->
          val sweep = (count.toFloat() / total) * 360f
          if (sweep > 0f) {
            drawArc(
              color = color,
              startAngle = startAngle,
              sweepAngle = (sweep - 3f).coerceAtLeast(1f),
              useCenter = false,
              style = Stroke(width = stroke, cap = StrokeCap.Butt),
            )
          }
          startAngle += sweep
        }
      }
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
          text = "$total",
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Students",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      slices.forEach { (label, count, color) ->
        val pct = ((count * 100f) / total).toInt()
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
            Text(
              text = label,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Text(
            text = "$count ($pct%)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }
  }
}

@Composable
fun NoticeCard(
  notice: NoticeEntity,
  canDelete: Boolean = false,
  onDelete: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val (categoryColor, categoryBg, icon) =
    when (notice.category) {
      "Event" -> Triple(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer, Icons.Filled.Event)
      "PTM" -> Triple(StatusColors.Warning, StatusColors.WarningBg, Icons.Filled.Groups)
      "Academic" -> Triple(StatusColors.Success, StatusColors.SuccessBg, Icons.Filled.MenuBook)
      else -> Triple(MaterialTheme.colorScheme.secondary, MaterialTheme.colorScheme.secondaryContainer, Icons.Filled.Campaign)
    }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(shape = RoundedCornerShape(50), color = categoryBg) {
            Row(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = icon,
                contentDescription = null,
                tint = categoryColor,
                modifier = Modifier.size(13.dp),
              )
              Text(
                text = notice.category,
                style = MaterialTheme.typography.labelSmall,
                color = categoryColor,
                fontWeight = FontWeight.Bold,
              )
            }
          }
          Surface(
            shape = RoundedCornerShape(50),
            color =
              if (notice.targetClass == null) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
              else MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text =
                if (notice.targetClass == null) "All School (BV & C1–C8)"
                else "${SchoolConstants.classDisplayName(notice.targetClass)} Only",
              style = MaterialTheme.typography.labelSmall,
              color =
                if (notice.targetClass == null) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSecondaryContainer,
              fontWeight = FontWeight.SemiBold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        if (canDelete && onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_notice_${notice.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "Delete notice",
              tint = StatusColors.Danger,
            )
          }
        }
      }

      Text(
        text = notice.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = notice.message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "By ${notice.authorName} (${notice.authorRole})",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
          text = notice.dateLabel,
          style = MaterialTheme.typography.bodySmall,
          fontWeight = FontWeight.Medium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}

@Composable
fun SharedPhotoCard(
  photo: SharedPhotoEntity,
  canDelete: Boolean = false,
  onDelete: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val bitmap by
    produceState<ImageBitmap?>(initialValue = null, key1 = photo.filePath, key2 = photo.photoBase64) {
      value =
        withContext(Dispatchers.IO) {
          ProfilePhotoStore.loadImageBitmapFromPath(photo.filePath)
            ?: ProfilePhotoStore.decodeBase64ToImageBitmap(photo.photoBase64)
        }
    }

  Card(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.weight(1f),
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color =
              if (photo.targetClass == null) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
              else MaterialTheme.colorScheme.secondaryContainer,
          ) {
            Text(
              text =
                if (photo.targetClass == null) "All School (BV & C1–C8)"
                else SchoolConstants.classDisplayName(photo.targetClass),
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color =
                if (photo.targetClass == null) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Text(
            text = photo.dateLabel,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        if (canDelete && onDelete != null) {
          IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("delete_shared_photo_${photo.id}"),
          ) {
            Icon(
              imageVector = Icons.Filled.DeleteOutline,
              contentDescription = "Delete shared photo",
              tint = StatusColors.Danger,
            )
          }
        }
      }

      if (bitmap != null) {
        Image(
          bitmap = bitmap!!,
          contentDescription = photo.title,
          modifier =
            Modifier.fillMaxWidth()
              .height(220.dp)
              .clip(RoundedCornerShape(14.dp)),
          contentScale = ContentScale.Crop,
        )
      } else {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(140.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.surfaceVariant),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Filled.PhotoLibrary,
            contentDescription = photo.title,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(36.dp),
          )
        }
      }

      Text(
        text = photo.title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (photo.caption.isNotBlank()) {
        Text(
          text = photo.caption,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Text(
        text = "Shared by ${photo.teacherName} (Teacher)",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Medium,
      )
    }
  }
}

@Composable
fun EmptySharedPhotoPlaceholder(classLevel: Int) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.PhotoLibrary,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(34.dp),
      )
      Text(
        text = "No shared photos for ${SchoolConstants.classDisplayName(classLevel)} yet.",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "Photos shared from the Teacher Share Photo tab will appear here for Students & Parents.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

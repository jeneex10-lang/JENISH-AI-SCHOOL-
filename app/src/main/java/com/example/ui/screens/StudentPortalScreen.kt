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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.CircularAttendanceGauge
import com.example.ui.components.EmptySharedPhotoPlaceholder
import com.example.ui.components.MarkHistoryView
import com.example.ui.components.NoticeCard
import com.example.ui.components.SharedPhotoCard
import com.example.ui.theme.StatusColors
import java.util.Locale

enum class StudentSection {
  OVERVIEW,
  ATTENDANCE,
  PHOTOS,
  MARK_HISTORY,
  NOTICES,
}

@Composable
fun StudentPortalScreen(
  session: UserSession,
  student: StudentEntity?,
  classStudents: List<StudentEntity>,
  allStudents: List<StudentEntity>,
  marks: List<MarkEntity>,
  allMarkHistory: List<MarkHistoryEntity>,
  notices: List<NoticeEntity>,
  sharedPhotos: List<SharedPhotoEntity>,
  selectedSection: StudentSection,
  onSelectSection: (StudentSection) -> Unit,
  selectedStudentId: Int?,
  onSelectStudentId: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  if (selectedSection != StudentSection.OVERVIEW) {
    BackHandler { onSelectSection(StudentSection.OVERVIEW) }
  }

  var selectedExam by rememberSaveable { mutableStateOf(ExamType.HALF_YEARLY) }

  val displayName =
    if (student != null && student.name.lowercase().contains(session.username.trim().lowercase())) {
      student.name
    } else {
      session.username
    }

  val studentMarks =
    marks.filter { it.studentId == student?.id && it.examType == selectedExam.id }
  val totalObtained = studentMarks.sumOf { it.marksObtained }
  val totalMax = studentMarks.sumOf { it.maxMarks }.coerceAtLeast(1)
  val percentage = (totalObtained * 100f) / totalMax
  val grade = AcademicUtils.gradeForPercentage(percentage)
  val attendanceCsv = student?.attendanceHistoryCsv.orEmpty()
  val attendancePct = AcademicUtils.attendancePercentage(attendanceCsv)
  val lastDate = student?.lastAttendanceDate.orEmpty()
  val classNotices =
    notices.filter { it.targetClass == null || it.targetClass == session.selectedClass }
  val classPhotos =
    sharedPhotos.filter { it.targetClass == null || it.targetClass == session.selectedClass }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 860.dp),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        StudentProfileCard(
          displayName = displayName,
          rollNo = student?.rollNo ?: 1,
          classLevel = session.selectedClass,
          attendancePct = attendancePct,
          latestPct = percentage,
          grade = grade,
          classStudents = classStudents,
          activeStudentId = student?.id,
          onSelectStudentId = onSelectStudentId,
        )
      }

      when (selectedSection) {
        StudentSection.OVERVIEW -> {
          item {
            AcademicResultsCard(
              classLevel = session.selectedClass,
              selectedExam = selectedExam,
              onSelectExam = { selectedExam = it },
              marks = studentMarks,
              percentage = percentage,
              grade = grade,
            )
          }
          item {
            AttendanceSummaryCard(
              attendancePct = attendancePct,
              isPresentToday = student?.isPresentToday ?: true,
              lastDate = lastDate,
              attendanceCsv = attendanceCsv,
              onOpenCalendar = { onSelectSection(StudentSection.ATTENDANCE) },
            )
          }
          if (classPhotos.isNotEmpty()) {
            item {
              SectionTitleRow(
                title = "Shared Photos from Teacher",
                count = classPhotos.size,
                icon = Icons.Filled.PhotoLibrary,
              )
            }
            items(classPhotos.take(2), key = { "student_overview_photo_${it.id}" }) { photo ->
              SharedPhotoCard(photo = photo)
            }
          }
          item {
            SectionTitleRow(
              title = "${SchoolConstants.classDisplayName(session.selectedClass)} & School Notices",
              count = classNotices.size,
              icon = Icons.Filled.Campaign,
            )
          }
          if (classNotices.isEmpty()) {
            item { EmptyNoticePlaceholder(classLevel = session.selectedClass) }
          } else {
            items(classNotices.take(3), key = { "student_overview_notice_${it.id}" }) { notice ->
              NoticeCard(notice = notice)
            }
          }
        }
        StudentSection.ATTENDANCE -> {
          item {
            AttendanceCalendarCard(
              attendancePct = attendancePct,
              isPresentToday = student?.isPresentToday ?: true,
              lastDate = lastDate,
              attendanceCsv = attendanceCsv,
              classLevel = session.selectedClass,
            )
          }
        }
        StudentSection.PHOTOS -> {
          item {
            SectionTitleRow(
              title = "Shared Photos (${SchoolConstants.classDisplayName(session.selectedClass)})",
              count = classPhotos.size,
              icon = Icons.Filled.PhotoLibrary,
            )
          }
          if (classPhotos.isEmpty()) {
            item { EmptySharedPhotoPlaceholder(classLevel = session.selectedClass) }
          } else {
            items(classPhotos, key = { "student_gallery_photo_${it.id}" }) { photo ->
              SharedPhotoCard(photo = photo)
            }
          }
        }
        StudentSection.MARK_HISTORY -> {
          item {
            MarkHistoryView(
              initialClass = session.selectedClass,
              allStudents = allStudents,
              allMarks = marks,
              allMarkHistory = allMarkHistory,
            )
          }
        }
        StudentSection.NOTICES -> {
          item {
            SectionTitleRow(
              title = "Notices for ${SchoolConstants.classDisplayName(session.selectedClass)}",
              count = classNotices.size,
              icon = Icons.Filled.Campaign,
            )
          }
          if (classNotices.isEmpty()) {
            item { EmptyNoticePlaceholder(classLevel = session.selectedClass) }
          } else {
            items(classNotices, key = { "student_all_notice_${it.id}" }) { notice ->
              NoticeCard(notice = notice)
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StudentProfileCard(
  displayName: String,
  rollNo: Int,
  classLevel: Int,
  attendancePct: Int,
  latestPct: Float,
  grade: String,
  classStudents: List<StudentEntity>,
  activeStudentId: Int?,
  onSelectStudentId: (Int) -> Unit,
) {
  Card(
    shape = RoundedCornerShape(22.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .background(
            Brush.linearGradient(
              colors =
                listOf(
                  MaterialTheme.colorScheme.primary,
                  MaterialTheme.colorScheme.secondary,
                )
            )
          )
          .padding(18.dp)
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Surface(
            modifier = Modifier.size(56.dp),
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.2f),
            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.5f)),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = displayName,
                tint = Color.White,
                modifier = Modifier.size(30.dp),
              )
            }
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = displayName,
              style = MaterialTheme.typography.headlineSmall,
              fontWeight = FontWeight.Bold,
              color = Color.White,
            )
            Text(
              text = SchoolConstants.SCHOOL_NAME,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.9f),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              ProfilePill(
                icon = Icons.Filled.School,
                text = SchoolConstants.classDisplayName(classLevel),
              )
              ProfilePill(
                icon = Icons.Filled.Badge,
                text = "Roll No. ${rollNo.toString().padStart(2, '0')}",
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          HeroStatMini(
            label = "Score",
            value = String.format(Locale.US, "%.1f%%", latestPct),
            modifier = Modifier.weight(1f),
          )
          HeroStatMini(label = "Grade", value = grade, modifier = Modifier.weight(1f))
          HeroStatMini(
            label = "Attendance",
            value = "$attendancePct%",
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun ProfilePill(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  text: String,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = Color.White.copy(alpha = 0.2f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(13.dp),
      )
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun HeroStatMini(label: String, value: String, modifier: Modifier = Modifier) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.16f),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AcademicResultsCard(
  classLevel: Int,
  selectedExam: ExamType,
  onSelectExam: (ExamType) -> Unit,
  marks: List<MarkEntity>,
  percentage: Float,
  grade: String,
) {
  val subjects = SchoolConstants.subjectsForClass(classLevel)

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
            imageVector = Icons.Filled.EmojiEvents,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Academic Results (80 Marks)",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = StatusColors.SuccessBg,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = String.format(Locale.US, "%.1f%%", percentage),
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = StatusColors.Success,
            )
            Text(
              text = "Grade $grade",
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              color = StatusColors.Success,
            )
          }
        }
      }

      FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        ExamType.entries.forEach { exam ->
          FilterChip(
            selected = selectedExam == exam,
            onClick = { onSelectExam(exam) },
            label = { Text(exam.label) },
            modifier = Modifier.testTag("exam_chip_${exam.id}"),
          )
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        subjects.forEach { subject ->
          val mark = marks.firstOrNull { it.subject == subject }
          val obtained = mark?.marksObtained ?: 0
          val max = (mark?.maxMarks ?: SchoolConstants.DEFAULT_MAX_MARKS).coerceAtLeast(1)
          val ratio = (obtained.toFloat() / max).coerceIn(0f, 1f)
          val barColor =
            when {
              ratio >= 0.85f -> StatusColors.Success
              ratio >= 0.65f -> MaterialTheme.colorScheme.primary
              else -> StatusColors.Warning
            }

          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = subject,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
              )
              Text(
                text = "$obtained / $max (${(ratio * 100).toInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = barColor,
              )
            }
            LinearProgressIndicator(
              progress = { ratio },
              modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(50)),
              color = barColor,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              strokeCap = StrokeCap.Round,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun AttendanceSummaryCard(
  attendancePct: Int,
  isPresentToday: Boolean,
  lastDate: String,
  attendanceCsv: String,
  onOpenCalendar: () -> Unit,
) {
  val entries = AcademicUtils.parseAttendanceEntries(attendanceCsv)
  val presentCount = entries.count { it.second }
  val absentCount = entries.count { !it.second }

  Card(
    onClick = onOpenCalendar,
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
    modifier = Modifier.fillMaxWidth().testTag("attendance_summary_card"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      CircularAttendanceGauge(percentage = attendancePct, size = 104.dp)
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Attendance Tracker",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
        if (entries.isEmpty()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "Starts ${AcademicUtils.todayDateFormatted()}",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
          Text(
            text = "Not marked yet by Teacher",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        } else {
          Surface(
            shape = RoundedCornerShape(50),
            color = if (isPresentToday) StatusColors.SuccessBg else StatusColors.DangerBg,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = if (isPresentToday) StatusColors.Success else StatusColors.Danger,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text =
                  if (isPresentToday) "${lastDate.ifBlank { AcademicUtils.todayDateFormatted() }}: Present"
                  else "${lastDate.ifBlank { AcademicUtils.todayDateFormatted() }}: Absent",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isPresentToday) StatusColors.Success else StatusColors.Danger,
              )
            }
          }
          Text(
            text = "$presentCount Present • $absentCount Absent (${entries.size} school days)",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = "Marked by Teacher • Tap to view calendar →",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

@Composable
fun AttendanceCalendarCard(
  attendancePct: Int,
  isPresentToday: Boolean,
  lastDate: String,
  attendanceCsv: String,
  classLevel: Int,
) {
  val entries = AcademicUtils.parseAttendanceEntries(attendanceCsv)
  val presentCount = entries.count { it.second }
  val absentCount = entries.count { !it.second }

  Card(
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
            imageVector = Icons.Filled.CalendarMonth,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Column {
            Text(
              text = "Daily Attendance",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text =
                if (lastDate.isBlank()) {
                  "${SchoolConstants.classDisplayName(classLevel)} • Starts ${AcademicUtils.todayDateFormatted()}"
                } else {
                  "${SchoolConstants.classDisplayName(classLevel)} • Updated $lastDate"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
        CircularAttendanceGauge(percentage = attendancePct, size = 78.dp, strokeWidth = 8.dp)
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        AttendanceLegendPill(
          label = "Present ($presentCount)",
          color = StatusColors.Success,
          bg = StatusColors.SuccessBg,
          modifier = Modifier.weight(1f),
        )
        AttendanceLegendPill(
          label = "Absent ($absentCount)",
          color = StatusColors.Danger,
          bg = StatusColors.DangerBg,
          modifier = Modifier.weight(1f),
        )
        AttendanceLegendPill(
          label =
            when {
              entries.isEmpty() -> "Today: —"
              isPresentToday -> "Today: P"
              else -> "Today: A"
            },
          color = MaterialTheme.colorScheme.primary,
          bg = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.weight(1f),
        )
      }

      if (entries.isEmpty()) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text =
              "Attendance starts from today (${AcademicUtils.todayDateFormatted()}). Entries will appear here once Teacher saves today's attendance.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(16.dp),
          )
        }
      } else {
        val rows = entries.chunked(5)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          rows.forEachIndexed { rowIdx, week ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              for (colIdx in 0 until 5) {
                if (colIdx < week.size) {
                  val dayNumber = rowIdx * 5 + colIdx + 1
                  val (dateLabel, isPresent) = week[colIdx]
                  val isToday = dayNumber == entries.size
                  Surface(
                    modifier = Modifier.weight(1f).height(48.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isPresent) StatusColors.SuccessBg else StatusColors.DangerBg,
                    border =
                      if (isToday) BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
                      else BorderStroke(1.dp, (if (isPresent) StatusColors.Success else StatusColors.Danger).copy(alpha = 0.25f)),
                  ) {
                    Column(
                      modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.Center,
                    ) {
                      Text(
                        text = dateLabel ?: "Day $dayNumber",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isPresent) StatusColors.Success else StatusColors.Danger,
                        maxLines = 1,
                      )
                      Text(
                        text = if (isPresent) "Present" else "Absent",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isPresent) StatusColors.Success else StatusColors.Danger,
                      )
                    }
                  }
                } else {
                  Spacer(modifier = Modifier.weight(1f))
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AttendanceLegendPill(
  label: String,
  color: Color,
  bg: Color,
  modifier: Modifier = Modifier,
) {
  Surface(modifier = modifier, shape = RoundedCornerShape(12.dp), color = bg) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.Bold,
      color = color,
      textAlign = TextAlign.Center,
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
    )
  }
}

@Composable
fun SectionTitleRow(
  title: String,
  count: Int,
  icon: androidx.compose.ui.graphics.vector.ImageVector,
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
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
    }
    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.primaryContainer) {
      Text(
        text = "$count",
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      )
    }
  }
}

@Composable
fun EmptyNoticePlaceholder(classLevel: Int) {
  Card(
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = Icons.Filled.Campaign,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(36.dp),
      )
      Text(
        text = "No notices for ${SchoolConstants.classDisplayName(classLevel)} yet.",
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = "Announcements sent by Teachers or School Admin will appear here.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
    }
  }
}

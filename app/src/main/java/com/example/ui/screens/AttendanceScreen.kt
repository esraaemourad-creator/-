package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AttendanceRecord
import com.example.data.AttendanceStatus
import com.example.data.Classroom
import com.example.data.Student
import com.example.ui.components.ClassroomChipSelector
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StudentAvatarBadge
import com.example.ui.theme.AzureContainer
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.CoralWarning
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnAzureContainer
import com.example.ui.theme.OnCoralContainer
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.OnGoldContainer

@Composable
fun AttendanceScreen(
  classrooms: List<Classroom>,
  allStudents: List<Student>,
  attendanceRecords: List<AttendanceRecord>,
  selectedClassroomId: String?,
  selectedDateKey: String,
  onSelectClassroom: (String?) -> Unit,
  onShiftDate: (Int) -> Unit,
  onSetToday: () -> Unit,
  onUpdateStatus: (String, String, String, AttendanceStatus, AttendanceRecord?, List<Student>) -> Unit,
  onMarkAllPresent: (String, String, AttendanceRecord?, List<Student>) -> Unit,
) {
  val effectiveClassId = selectedClassroomId ?: classrooms.firstOrNull()?.id
  val classStudents = remember(allStudents, effectiveClassId) {
    if (effectiveClassId == null) emptyList()
    else allStudents.filter { it.classroomId == effectiveClassId }
  }
  val activeRecord = remember(attendanceRecords, effectiveClassId, selectedDateKey) {
    if (effectiveClassId == null) null
    else attendanceRecords.firstOrNull { it.classroomId == effectiveClassId && it.dateKey == selectedDateKey }
  }

  val presentCount = classStudents.count {
    AttendanceStatus.fromKey(activeRecord?.statuses?.get(it.id)) == AttendanceStatus.PRESENT
  }
  val absentCount = classStudents.count {
    AttendanceStatus.fromKey(activeRecord?.statuses?.get(it.id)) == AttendanceStatus.ABSENT
  }
  val lateCount = classStudents.count {
    AttendanceStatus.fromKey(activeRecord?.statuses?.get(it.id)) == AttendanceStatus.LATE
  }
  val excusedCount = classStudents.count {
    AttendanceStatus.fromKey(activeRecord?.statuses?.get(it.id)) == AttendanceStatus.EXCUSED
  }
  val attendanceRate = if (classStudents.isEmpty()) 0f else presentCount.toFloat() / classStudents.size.toFloat()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "att_header") {
      Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
          text = "سجل الحضور والغياب",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "تابع حضور طلابك يومياً واحفظ السجل فوراً",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (classrooms.isNotEmpty()) {
      item(key = "att_chips") {
        ClassroomChipSelector(
          classrooms = classrooms,
          selectedClassroomId = effectiveClassId,
          onSelect = onSelectClassroom,
        )
      }
    }

    // Date Stepper Card
    item(key = "date_stepper") {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 16.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(onClick = { onShiftDate(-1) }) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = stringResource(R.string.cd_prev_day),
            )
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = selectedDateKey,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
            )
            TextButton(onClick = onSetToday) {
              Text("الانتقال لليوم", style = MaterialTheme.typography.labelSmall)
            }
          }
          IconButton(onClick = { onShiftDate(1) }) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
              contentDescription = stringResource(R.string.cd_next_day),
            )
          }
        }
      }
    }

    if (effectiveClassId == null || classStudents.isEmpty()) {
      item(key = "att_empty") {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          EmptyStateCard(
            title = if (classrooms.isEmpty()) "أنشئ فصلاً أولاً" else "لا يوجد طلاب في هذا الفصل",
            subtitle = "بعد إضافة الطلاب إلى الفصل يمكنك تسجيل حضورهم وغيابهم يومياً بضغطة واحدة.",
            icon = Icons.Rounded.FactCheck,
          )
        }
      }
    } else {
      // Summary Stats Card
      item(key = "att_summary") {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "نسبة الحضور: ${(attendanceRate * 100).toInt()}%",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
              )
              Button(
                onClick = {
                  onMarkAllPresent(effectiveClassId, selectedDateKey, activeRecord, classStudents)
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier.testTag("mark_all_present_button"),
              ) {
                Icon(Icons.Rounded.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("الكل حاضر")
              }
            }

            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
              progress = { attendanceRate },
              color = EmeraldSuccess,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              strokeCap = StrokeCap.Round,
              modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50.dp)),
            )

            Spacer(Modifier.height(12.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AttendanceStatChip("حاضر", presentCount, EmeraldContainer, OnEmeraldContainer, Modifier.weight(1f))
              AttendanceStatChip("غائب", absentCount, CoralContainer, OnCoralContainer, Modifier.weight(1f))
              AttendanceStatChip("متأخر", lateCount, GoldContainer, OnGoldContainer, Modifier.weight(1f))
              AttendanceStatChip("مستأذن", excusedCount, AzureContainer, OnAzureContainer, Modifier.weight(1f))
            }
          }
        }
      }

      items(classStudents, key = { it.id }) { student ->
        val currentStatus = AttendanceStatus.fromKey(activeRecord?.statuses?.get(student.id))
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              StudentAvatarBadge(name = student.name, colorKey = student.avatarColorKey, size = 40.dp)
              Spacer(Modifier.width(12.dp))
              Text(
                text = student.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
            }
            Spacer(Modifier.height(10.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              AttendanceStatus.entries.forEach { status ->
                val selected = currentStatus == status
                val (selBg, selFg) = when (status) {
                  AttendanceStatus.PRESENT -> EmeraldSuccess to Color.White
                  AttendanceStatus.ABSENT -> CoralWarning to Color.White
                  AttendanceStatus.LATE -> Color(0xFFD49700) to Color.White
                  AttendanceStatus.EXCUSED -> MaterialTheme.colorScheme.primary to Color.White
                }
                Box(
                  modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (selected) selBg else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable {
                      onUpdateStatus(
                        effectiveClassId,
                        selectedDateKey,
                        student.id,
                        status,
                        activeRecord,
                        classStudents,
                      )
                    }
                    .padding(vertical = 8.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = status.labelAr,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) selFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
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
private fun AttendanceStatChip(
  label: String,
  count: Int,
  bg: Color,
  fg: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
    ) {
      Text(text = count.toString(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = fg)
      Text(text = label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
    }
  }
}

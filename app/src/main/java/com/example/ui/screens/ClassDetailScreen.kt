package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Classroom
import com.example.data.ClassroomPresets
import com.example.data.PointLog
import com.example.data.Student
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.QuickPointPill
import com.example.ui.components.StudentAvatarBadge
import com.example.ui.theme.BrandColorKey

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClassDetailScreen(
  classroom: Classroom,
  students: List<Student>,
  pointLogs: List<PointLog>,
  onBack: () -> Unit,
  onAddStudents: (List<String>) -> Unit,
  onAdjustPoints: (Student, delta: Int, reason: String, awardStar: Boolean) -> Unit,
  onUpdateStudentName: (Student, String) -> Unit,
  onDeleteStudent: (Student) -> Unit,
  onResetPoints: (List<Student>) -> Unit,
) {
  BackHandler(onBack = onBack)

  val haptics = LocalHapticFeedback.current
  var searchQuery by remember { mutableStateOf("") }
  var showAddDialog by remember { mutableStateOf(false) }
  var showResetConfirm by remember { mutableStateOf(false) }
  var activeStudent by remember { mutableStateOf<Student?>(null) }

  val filteredStudents = remember(students, searchQuery) {
    val q = searchQuery.trim()
    if (q.isEmpty()) students else students.filter { it.name.contains(q, ignoreCase = true) }
  }

  val accentColor = BrandColorKey.fromKey(classroom.colorKey).color

  Column(modifier = Modifier.fillMaxSize()) {
    // Top Header Bar
    Surface(
      color = accentColor,
      shadowElevation = 4.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("class_detail_back")) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.cd_back),
            tint = Color.White,
          )
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = classroom.name,
            style = MaterialTheme.typography.titleLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "${classroom.subject} • ${students.size} طالب",
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.88f),
          )
        }
        if (students.isNotEmpty()) {
          IconButton(onClick = { showResetConfirm = true }) {
            Icon(
              imageVector = Icons.Rounded.Refresh,
              contentDescription = "تصفير نقاط الفصل",
              tint = Color.White,
            )
          }
        }
        IconButton(
          onClick = { showAddDialog = true },
          modifier = Modifier.testTag("add_students_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.PersonAdd,
            contentDescription = stringResource(R.string.cd_add_student),
            tint = Color.White,
          )
        }
      }
    }

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (students.isNotEmpty()) {
        item(key = "search_bar") {
          OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("ابحث عن اسم طالب...") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          )
        }
      }

      if (filteredStudents.isEmpty()) {
        item(key = "empty_students") {
          EmptyStateCard(
            title = if (students.isEmpty()) "لا يوجد طلاب في هذا الفصل بعد" else "لا توجد نتائج مطابقة",
            subtitle = if (students.isEmpty()) "أضف اسماً واحداً أو الصق قائمة كاملة بأسماء الطلاب (كل اسم في سطر)." else "جرّب البحث باسم آخر.",
            icon = Icons.Rounded.PersonAdd,
            actionLabel = if (students.isEmpty()) "إضافة طلاب الآن" else null,
            onAction = if (students.isEmpty()) ({ showAddDialog = true }) else null,
          )
        }
      } else {
        items(filteredStudents, key = { it.id }) { student ->
          StudentInteractiveCard(
            student = student,
            onOpenDetail = { activeStudent = student },
            onQuickPoint = { delta, reason, star ->
              haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
              onAdjustPoints(student, delta, reason, star)
            },
          )
        }
      }
    }
  }

  if (showAddDialog) {
    AddStudentsDialog(
      onDismiss = { showAddDialog = false },
      onConfirm = { names ->
        onAddStudents(names)
        showAddDialog = false
      },
    )
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text("تصفير نقاط الفصل؟") },
      text = { Text("سيتم إعادة نقاط ونجوم جميع طلاب «${classroom.name}» إلى الصفر لبداية جولة تحفيز جديدة.") },
      confirmButton = {
        Button(
          onClick = {
            onResetPoints(students)
            showResetConfirm = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("تصفير النقاط")
        }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }

  activeStudent?.let { selected ->
    val liveStudent = students.firstOrNull { it.id == selected.id } ?: selected
    val studentLogs = pointLogs.filter { it.studentId == liveStudent.id }.take(8)
    var editingName by remember(liveStudent.id) { mutableStateOf(false) }
    var draftName by remember(liveStudent.id) { mutableStateOf(liveStudent.name) }

    AlertDialog(
      onDismissRequest = { activeStudent = null },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          StudentAvatarBadge(
            name = liveStudent.name,
            colorKey = liveStudent.avatarColorKey,
            size = 44.dp,
          )
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(liveStudent.name, style = MaterialTheme.typography.titleLarge)
            Text(
              text = "${liveStudent.points} نقطة • ${liveStudent.stars} نجمة",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          if (editingName) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedTextField(
                value = draftName,
                onValueChange = { if (it.length <= 80) draftName = it },
                label = { Text("تعديل الاسم") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              Button(
                onClick = {
                  onUpdateStudentName(liveStudent, draftName)
                  editingName = false
                },
                enabled = draftName.trim().isNotEmpty(),
              ) {
                Text("حفظ")
              }
            }
          }

          Text("تعزيز سريع بسبب مخصص:", style = MaterialTheme.typography.labelLarge)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ClassroomPresets.positiveRewards.forEach { preset ->
              QuickPointPill(
                label = "${preset.reason} (+${preset.delta})",
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                onClick = {
                  onAdjustPoints(liveStudent, preset.delta, preset.reason, preset.awardStar)
                },
              )
            }
            ClassroomPresets.encouragementReasons.forEach { preset ->
              QuickPointPill(
                label = "${preset.reason} (${preset.delta})",
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                onClick = {
                  onAdjustPoints(liveStudent, preset.delta, preset.reason, false)
                },
              )
            }
          }

          if (studentLogs.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Text("آخر التحركات:", style = MaterialTheme.typography.labelLarge)
            studentLogs.take(4).forEach { log ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = log.reason,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Text(
                  text = if (log.delta > 0) "+${log.delta}" else "${log.delta}",
                  style = MaterialTheme.typography.labelMedium,
                  color = if (log.delta > 0) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                )
              }
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedButton(
              onClick = { editingName = !editingName },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("الاسم")
            }
            OutlinedButton(
              onClick = {
                onDeleteStudent(liveStudent)
                activeStudent = null
              },
              colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.error,
              ),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("حذف")
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { activeStudent = null }) {
          Text("إغلاق")
        }
      },
    )
  }
}

@Composable
private fun StudentInteractiveCard(
  student: Student,
  onOpenDetail: () -> Unit,
  onQuickPoint: (delta: Int, reason: String, awardStar: Boolean) -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
      .clickable(onClick = onOpenDetail),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        StudentAvatarBadge(
          name = student.name,
          colorKey = student.avatarColorKey,
          size = 46.dp,
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = student.name,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (student.lastReason.isNotBlank()) {
            Text(
              text = student.lastReason,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Star,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = student.points.toString(),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        QuickPointPill(
          label = "+1",
          containerColor = MaterialTheme.colorScheme.tertiaryContainer,
          contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
          onClick = { onQuickPoint(1, "مشاركة سريعة", false) },
          modifier = Modifier.weight(1f),
        )
        QuickPointPill(
          label = "+2",
          containerColor = MaterialTheme.colorScheme.primaryContainer,
          contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
          onClick = { onQuickPoint(2, "مشاركة متميزة", true) },
          modifier = Modifier.weight(1f),
        )
        QuickPointPill(
          label = "+5",
          containerColor = MaterialTheme.colorScheme.secondaryContainer,
          contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
          onClick = { onQuickPoint(5, "إبداع وتميز", true) },
          modifier = Modifier.weight(1f),
        )
        QuickPointPill(
          label = "-1",
          containerColor = MaterialTheme.colorScheme.errorContainer,
          contentColor = MaterialTheme.colorScheme.onErrorContainer,
          onClick = { onQuickPoint(-1, "يحتاج تركيز", false) },
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
private fun AddStudentsDialog(
  onDismiss: () -> Unit,
  onConfirm: (List<String>) -> Unit,
) {
  var rawText by remember { mutableStateOf("") }
  val parsedNames = remember(rawText) {
    rawText.split('\n', ',', '،')
      .map { it.trim() }
      .filter { it.isNotEmpty() }
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إضافة طلاب للفصل", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = "اكتب اسماً واحداً أو الصق عدة أسماء (كل اسم في سطر جديد أو مفصول بفاصلة).",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
          value = rawText,
          onValueChange = { rawText = it },
          placeholder = { Text("أحمد محمد\nسارة خالد\nيوسف علي") },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("students_names_input"),
        )
        if (parsedNames.isNotEmpty()) {
          Text(
            text = "عدد الأسماء الجاهزة للإضافة: ${parsedNames.size}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(parsedNames) },
        enabled = parsedNames.isNotEmpty(),
        modifier = Modifier.testTag("confirm_add_students_button"),
      ) {
        Text("إضافة (${parsedNames.size})")
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

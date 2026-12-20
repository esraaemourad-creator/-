package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.StudentTask
import com.example.data.TaskPriority
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingPanel
import com.example.ui.theme.EmeraldSuccess

@Composable
fun StudentTasksTab(
  tasksState: UiState<List<StudentTask>>,
  onCreateTask: (title: String, subject: String, dueDate: String, priority: TaskPriority) -> Unit,
  onToggleTask: (StudentTask) -> Unit,
  onDeleteTask: (String) -> Unit,
) {
  var filterIndex by remember { mutableIntStateOf(0) } // 0=all, 1=pending, 2=done
  var showAddDialog by remember { mutableStateOf(false) }

  val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
  val filtered = remember(tasks, filterIndex) {
    when (filterIndex) {
      1 -> tasks.filter { !it.completed }
      2 -> tasks.filter { it.completed }
      else -> tasks
    }
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "tasks_header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("مهامي ودروسي", style = MaterialTheme.typography.headlineLarge)
          Text(
            text = "سجّل واجباتك وتابع إنجازك خطوة بخطوة",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Button(
          onClick = { showAddDialog = true },
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.testTag("add_student_task_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text("مهمة")
        }
      }
    }

    item(key = "task_filters") {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("الكل (${tasks.size})", "قيد التنفيذ", "مكتملة").forEachIndexed { idx, label ->
          FilterChip(
            selected = filterIndex == idx,
            onClick = { filterIndex = idx },
            label = { Text(label) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            ),
          )
        }
      }
    }

    when (tasksState) {
      is UiState.Loading -> item(key = "loading") { LoadingPanel() }
      is UiState.Error -> item(key = "error") { ErrorBannerCard(tasksState.message) }
      is UiState.Success -> {
        if (filtered.isEmpty()) {
          item(key = "empty") {
            EmptyStateCard(
              title = if (tasks.isEmpty()) "لا توجد مهام مسجلة بعد" else "لا توجد مهام في هذا القسم",
              subtitle = "أضف واجباً أو درساً لمراجعته وستُحفظ جميع مهامك تلقائياً في حسابك.",
              icon = Icons.Rounded.TaskAlt,
              actionLabel = if (tasks.isEmpty()) "إضافة أول مهمة" else null,
              onAction = if (tasks.isEmpty()) ({ showAddDialog = true }) else null,
            )
          }
        } else {
          items(filtered, key = { it.id }) { task ->
            val priority = TaskPriority.fromKey(task.priority)
            Surface(
              shape = MaterialTheme.shapes.large,
              color = MaterialTheme.colorScheme.surface,
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .clickable { onToggleTask(task) },
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  imageVector = if (task.completed) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                  contentDescription = if (task.completed) "مكتملة" else "غير مكتملة",
                  tint = if (task.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Spacer(Modifier.height(4.dp))
                  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                      Text(
                        text = task.subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = when (priority) {
                        TaskPriority.HIGH -> MaterialTheme.colorScheme.errorContainer
                        TaskPriority.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer
                        TaskPriority.LOW -> MaterialTheme.colorScheme.surfaceVariant
                      },
                    ) {
                      Text(
                        text = priority.labelAr,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (priority) {
                          TaskPriority.HIGH -> MaterialTheme.colorScheme.onErrorContainer
                          TaskPriority.MEDIUM -> MaterialTheme.colorScheme.onSecondaryContainer
                          TaskPriority.LOW -> MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      )
                    }
                    if (task.dueDate.isNotBlank()) {
                      Text(
                        text = task.dueDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  }
                }
                IconButton(onClick = { onDeleteTask(task.id) }) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_item),
                    tint = MaterialTheme.colorScheme.error,
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddStudentTaskDialog(
      onDismiss = { showAddDialog = false },
      onSave = { title, subject, due, prio ->
        onCreateTask(title, subject, due, prio)
        showAddDialog = false
      },
    )
  }
}

@Composable
private fun AddStudentTaskDialog(
  onDismiss: () -> Unit,
  onSave: (title: String, subject: String, dueDate: String, priority: TaskPriority) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var subject by remember { mutableStateOf("") }
  var dueDate by remember { mutableStateOf("") }
  var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إضافة مهمة دراسية", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = title,
          onValueChange = { if (it.length <= 120) title = it },
          label = { Text("عنوان المهمة أو الواجب") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("student_task_title_input"),
        )
        OutlinedTextField(
          value = subject,
          onValueChange = { if (it.length <= 60) subject = it },
          label = { Text("المادة الدراسية (مثال: العلوم)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = dueDate,
          onValueChange = { if (it.length <= 20) dueDate = it },
          label = { Text("تاريخ التسليم (اختياري)") },
          placeholder = { Text("مثال: الخميس القادم") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("الأولوية:", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          TaskPriority.entries.forEach { prio ->
            FilterChip(
              selected = priority == prio,
              onClick = { priority = prio },
              label = { Text(prio.labelAr) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MaterialTheme.colorScheme.primary,
                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              ),
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(title, subject, dueDate, priority) },
        enabled = title.trim().isNotEmpty(),
        modifier = Modifier.testTag("save_student_task_button"),
      ) {
        Text(stringResource(R.string.action_save))
      }
    },
    dismissButton = {
      OutlinedButton(onClick = onDismiss) {
        Text(stringResource(R.string.action_cancel))
      }
    },
  )
}

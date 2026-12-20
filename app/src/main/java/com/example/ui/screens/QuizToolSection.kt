package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.QuizQuestion
import com.example.data.Student
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.QuickPointPill

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizToolSection(
  questions: List<QuizQuestion>,
  studentsInClass: List<Student>,
  onCreateQuestion: (prompt: String, subject: String, options: List<String>, correctIndex: Int, points: Int) -> Unit,
  onDeleteQuestion: (String) -> Unit,
  onAwardStudent: (Student, delta: Int, reason: String) -> Unit,
) {
  var showAddDialog by remember { mutableStateOf(false) }
  var playingQuestion by remember { mutableStateOf<QuizQuestion?>(null) }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text("بنك المسابقات والأسئلة", style = MaterialTheme.typography.titleLarge)
        Text(
          text = "${questions.size} سؤال محفوظ للمسابقات الحية",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Button(
        onClick = { showAddDialog = true },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.testTag("add_question_button"),
      ) {
        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("سؤال")
      }
    }

    if (questions.isEmpty()) {
      EmptyStateCard(
        title = "لا توجد أسئلة بعد",
        subtitle = "أضف أسئلة اختيار من متعدد لإدارة مسابقات تفاعلية مشوّقة داخل الفصل ومنح النقاط للفائزين مباشرة.",
        icon = Icons.Rounded.Quiz,
        actionLabel = "إضافة أول سؤال",
        onAction = { showAddDialog = true },
      )
    } else {
      questions.forEach { question ->
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                  Text(
                    text = question.subject,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                  Text(
                    text = "+${question.points} نقطة",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                  )
                }
              }
              IconButton(onClick = { onDeleteQuestion(question.id) }) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = stringResource(R.string.cd_delete_item),
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }

            Spacer(Modifier.height(6.dp))
            Text(
              text = question.prompt,
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(10.dp))
            Button(
              onClick = { playingQuestion = question },
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("عرض السؤال في المسابقة")
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddQuestionDialog(
      onDismiss = { showAddDialog = false },
      onSave = { prompt, subject, options, correctIdx, pts ->
        onCreateQuestion(prompt, subject, options, correctIdx, pts)
        showAddDialog = false
      },
    )
  }

  playingQuestion?.let { q ->
    var selectedIdx by remember(q.id) { mutableIntStateOf(-1) }
    var revealed by remember(q.id) { mutableStateOf(false) }

    AlertDialog(
      onDismissRequest = { playingQuestion = null },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(Icons.Rounded.Quiz, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Spacer(Modifier.width(8.dp))
          Text("سؤال المسابقة (+${q.points} نقاط)", style = MaterialTheme.typography.titleLarge)
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = q.prompt,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
          q.options.forEachIndexed { idx, opt ->
            val isCorrect = idx == q.correctIndex.toInt()
            val isChosen = idx == selectedIdx
            val bg = when {
              revealed && isCorrect -> MaterialTheme.colorScheme.tertiaryContainer
              revealed && isChosen && !isCorrect -> MaterialTheme.colorScheme.errorContainer
              isChosen -> MaterialTheme.colorScheme.primaryContainer
              else -> MaterialTheme.colorScheme.surfaceVariant
            }
            val fg = when {
              revealed && isCorrect -> MaterialTheme.colorScheme.onTertiaryContainer
              revealed && isChosen && !isCorrect -> MaterialTheme.colorScheme.onErrorContainer
              isChosen -> MaterialTheme.colorScheme.onPrimaryContainer
              else -> MaterialTheme.colorScheme.onSurface
            }
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = bg,
              border = if (revealed && isCorrect) BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary) else null,
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !revealed) {
                  selectedIdx = idx
                  revealed = true
                },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = opt,
                  style = MaterialTheme.typography.bodyLarge,
                  color = fg,
                  fontWeight = FontWeight.SemiBold,
                  modifier = Modifier.weight(1f),
                )
                if (revealed && isCorrect) {
                  Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "إجابة صحيحة",
                    tint = MaterialTheme.colorScheme.tertiary,
                  )
                }
              }
            }
          }

          if (revealed && studentsInClass.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Star, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("امنح نقاط الإجابة الصحيحة لطالب:", style = MaterialTheme.typography.labelLarge)
            }
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              studentsInClass.take(8).forEach { stu ->
                QuickPointPill(
                  label = stu.name.split(" ").firstOrNull() ?: stu.name,
                  containerColor = MaterialTheme.colorScheme.secondaryContainer,
                  contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                  onClick = {
                    onAwardStudent(stu, q.points.toInt(), "إجابة مسابقة صحيحة")
                    playingQuestion = null
                  },
                )
              }
            }
          }
        }
      },
      confirmButton = {
        if (!revealed) {
          Button(onClick = { revealed = true }) {
            Text("إظهار الإجابة")
          }
        } else {
          Button(onClick = { playingQuestion = null }) {
            Text("تم")
          }
        }
      },
      dismissButton = {
        TextButton(onClick = { playingQuestion = null }) {
          Text("إغلاق")
        }
      },
    )
  }
}

@Composable
private fun AddQuestionDialog(
  onDismiss: () -> Unit,
  onSave: (prompt: String, subject: String, options: List<String>, correctIndex: Int, points: Int) -> Unit,
) {
  var prompt by remember { mutableStateOf("") }
  var subject by remember { mutableStateOf("عام") }
  var opt1 by remember { mutableStateOf("") }
  var opt2 by remember { mutableStateOf("") }
  var opt3 by remember { mutableStateOf("") }
  var opt4 by remember { mutableStateOf("") }
  var correctIdx by remember { mutableIntStateOf(0) }
  var points by remember { mutableIntStateOf(5) }

  val nonEmptyOptions = listOf(opt1, opt2, opt3, opt4).map { it.trim() }.filter { it.isNotEmpty() }
  val isValid = prompt.trim().isNotEmpty() && nonEmptyOptions.size >= 2 && correctIdx in nonEmptyOptions.indices

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("إضافة سؤال جديد", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = prompt,
          onValueChange = { if (it.length <= 300) prompt = it },
          label = { Text("نص السؤال") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = subject,
          onValueChange = { if (it.length <= 60) subject = it },
          label = { Text("المادة / التصنيف") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text("الخيارات (اختر الإجابة الصحيحة):", style = MaterialTheme.typography.labelMedium)
        listOf(
          0 to (opt1 to { v: String -> opt1 = v }),
          1 to (opt2 to { v: String -> opt2 = v }),
          2 to (opt3 to { v: String -> opt3 = v }),
          3 to (opt4 to { v: String -> opt4 = v }),
        ).forEach { (idx, pair) ->
          Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = correctIdx == idx, onClick = { correctIdx = idx })
            OutlinedTextField(
              value = pair.first,
              onValueChange = { if (it.length <= 120) pair.second(it) },
              placeholder = { Text("خيار ${idx + 1}") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("النقاط:", style = MaterialTheme.typography.labelLarge)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(2, 5, 10).forEach { pts ->
              Box(modifier = Modifier.clip(RoundedCornerShape(10.dp))) {
                QuickPointPill(
                  label = "+$pts",
                  containerColor = if (points == pts) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                  contentColor = if (points == pts) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                  onClick = { points = pts },
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onSave(prompt, subject, nonEmptyOptions, correctIdx.coerceIn(0, nonEmptyOptions.lastIndex), points)
        },
        enabled = isValid,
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

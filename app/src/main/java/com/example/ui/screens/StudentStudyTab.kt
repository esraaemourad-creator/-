package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Flashcard
import com.example.data.FocusSession
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.QuickPointPill
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import kotlinx.coroutines.delay

@Composable
fun StudentStudyTab(
  cardsState: UiState<List<Flashcard>>,
  sessionsState: UiState<List<FocusSession>>,
  onCreateCard: (front: String, back: String, subject: String) -> Unit,
  onToggleCardMastered: (Flashcard) -> Unit,
  onDeleteCard: (String) -> Unit,
  onLogFocusSession: (minutes: Int, subject: String) -> Unit,
) {
  var section by remember { mutableIntStateOf(0) } // 0 = Focus Timer, 1 = Flashcards
  var showAddCardDialog by remember { mutableStateOf(false) }

  val cards = (cardsState as? UiState.Success)?.data.orEmpty()
  val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "study_header") {
      Column {
        Text("المذاكرة والتركيز", style = MaterialTheme.typography.headlineLarge)
        Text(
          text = "نظّم وقت تركيزك وراجع معلوماتك عبر البطاقات الذكية",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item(key = "study_tabs") {
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        FilterChip(
          selected = section == 0,
          onClick = { section = 0 },
          label = { Text("مؤقت التركيز") },
          leadingIcon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = BrightGold,
          ),
        )
        FilterChip(
          selected = section == 1,
          onClick = { section = 1 },
          label = { Text("بطاقات المراجعة (${cards.size})") },
          leadingIcon = { Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp)) },
          colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
            selectedLeadingIconColor = BrightGold,
          ),
        )
      }
    }

    if (section == 0) {
      item(key = "focus_timer_card") {
        StudyFocusTimerCard(onLogFocusSession = onLogFocusSession)
      }
      if (sessions.isNotEmpty()) {
        item(key = "recent_sessions_title") {
          Text("آخر جلسات التركيز المسجلة", style = MaterialTheme.typography.titleMedium)
        }
        items(sessions.take(5), key = { it.id }) { session ->
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(session.subject.ifBlank { "مذاكرة مركزة" }, style = MaterialTheme.typography.titleSmall)
              }
              Text(
                text = "${session.minutes} دقيقة",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    } else {
      item(key = "cards_add_row") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("اضغط على البطاقة لإظهار الإجابة", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Button(
            onClick = { showAddCardDialog = true },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.testTag("add_flashcard_button"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("بطاقة")
          }
        }
      }

      if (cards.isEmpty()) {
        item(key = "cards_empty") {
          EmptyStateCard(
            title = "لا توجد بطاقات مراجعة بعد",
            subtitle = "أنشئ بطاقات سؤال وجواب لدروسك لاختبار حفظك ورفع نسبة إتقانك.",
            icon = Icons.Rounded.Style,
            actionLabel = "إضافة أول بطاقة",
            onAction = { showAddCardDialog = true },
          )
        }
      } else {
        items(cards, key = { it.id }) { card ->
          FlashcardItem(
            card = card,
            onToggleMastered = { onToggleCardMastered(card) },
            onDelete = { onDeleteCard(card.id) },
          )
        }
      }
    }
  }

  if (showAddCardDialog) {
    AddFlashcardDialog(
      onDismiss = { showAddCardDialog = false },
      onSave = { front, back, subject ->
        onCreateCard(front, back, subject)
        showAddCardDialog = false
      },
    )
  }
}

@Composable
private fun StudyFocusTimerCard(
  onLogFocusSession: (minutes: Int, subject: String) -> Unit,
) {
  var selectedMinutes by remember { mutableIntStateOf(25) }
  var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
  var running by remember { mutableStateOf(false) }
  var subject by remember { mutableStateOf("") }

  LaunchedEffect(running) {
    while (running && remainingSeconds > 0) {
      delay(1000L)
      remainingSeconds -= 1
      if (remainingSeconds == 0) {
        running = false
        onLogFocusSession(selectedMinutes, subject.ifBlank { "مذاكرة مركزة" })
      }
    }
  }

  val totalSeconds = selectedMinutes * 60
  val progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 0f
  val animatedProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(400), label = "study_ring")
  val ringColor by animateColorAsState(
    targetValue = when {
      remainingSeconds == 0 -> EmeraldSuccess
      progress <= 0.25f -> ChampionshipGold
      else -> EmeraldSuccess
    },
    label = "study_ring_color",
  )
  val elapsedMinutes = ((totalSeconds - remainingSeconds) / 60).coerceAtLeast(0)

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 4.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(20.dp),
    ) {
      OutlinedTextField(
        value = subject,
        onValueChange = { if (it.length <= 60) subject = it },
        label = { Text("ماذا تذاكر الآن؟ (اختياري)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Spacer(Modifier.height(18.dp))

      Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
        val track = MaterialTheme.colorScheme.surfaceVariant
        Canvas(modifier = Modifier.fillMaxSize()) {
          val stroke = 14.dp.toPx()
          val arcSize = Size(size.width - stroke, size.height - stroke)
          val topLeft = Offset(stroke / 2f, stroke / 2f)
          drawArc(track, -90f, 360f, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
          drawArc(ringColor, -90f, 360f * animatedProgress, false, topLeft, arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = String.format("%02d:%02d", remainingSeconds / 60, remainingSeconds % 60),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = if (running) "حافظ على تركيزك" else if (remainingSeconds == 0) "أحسنت! تم الحفظ" else "جاهز للبدء",
            style = MaterialTheme.typography.labelMedium,
            color = EmeraldSuccess,
          )
        }
      }

      Spacer(Modifier.height(16.dp))

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(15, 25, 45).forEach { mins ->
          val active = selectedMinutes == mins
          QuickPointPill(
            label = "$mins د",
            containerColor = if (active) RoyalBlue else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (active) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface,
            onClick = {
              running = false
              selectedMinutes = mins
              remainingSeconds = mins * 60
            },
            modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Button(
          onClick = {
            if (remainingSeconds == 0) remainingSeconds = selectedMinutes * 60
            running = !running
          },
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
          modifier = Modifier
            .weight(1f)
            .height(50.dp)
            .testTag("student_timer_toggle_button"),
        ) {
          Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text(if (running) "إيقاف مؤقت" else "ابدأ الجلسة")
        }
        IconButton(
          onClick = {
            running = false
            remainingSeconds = selectedMinutes * 60
          },
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = "إعادة ضبط المؤقت")
        }
      }

      if (elapsedMinutes >= 1 && !running) {
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
          onClick = {
            onLogFocusSession(elapsedMinutes, subject.ifBlank { "مذاكرة مركزة" })
            remainingSeconds = selectedMinutes * 60
          },
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text("حفظ $elapsedMinutes دقيقة تركيز الآن")
        }
      }
    }
  }
}

@Composable
private fun FlashcardItem(
  card: Flashcard,
  onToggleMastered: () -> Unit,
  onDelete: () -> Unit,
) {
  var showBack by remember(card.id) { mutableStateOf(false) }

  Surface(
    shape = MaterialTheme.shapes.large,
    color = if (showBack) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (card.mastered) 1.5.dp else 1.dp,
      color = if (card.mastered) EmeraldSuccess else MaterialTheme.colorScheme.outlineVariant,
    ),
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
      .clickable { showBack = !showBack },
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (showBack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondaryContainer,
        ) {
          Text(
            text = "${card.subject} • ${if (showBack) "الإجابة" else "السؤال"}",
            style = MaterialTheme.typography.labelSmall,
            color = if (showBack) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
        IconButton(onClick = onDelete) {
          Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_item), tint = MaterialTheme.colorScheme.error)
        }
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = if (showBack) card.back else card.front,
        style = MaterialTheme.typography.titleLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .fillMaxWidth()
          .padding(vertical = 8.dp),
      )
      Spacer(Modifier.height(10.dp))
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { showBack = !showBack }, modifier = Modifier.weight(1f)) {
          Text(if (showBack) "إظهار السؤال" else "إظهار الإجابة")
        }
        Button(
          onClick = onToggleMastered,
          colors = ButtonDefaults.buttonColors(
            containerColor = if (card.mastered) EmeraldSuccess else MaterialTheme.colorScheme.primary,
          ),
          modifier = Modifier.weight(1f),
        ) {
          Text(if (card.mastered) "متقنة ✓" else "أتقنتها")
        }
      }
    }
  }
}

@Composable
private fun AddFlashcardDialog(
  onDismiss: () -> Unit,
  onSave: (front: String, back: String, subject: String) -> Unit,
) {
  var front by remember { mutableStateOf("") }
  var back by remember { mutableStateOf("") }
  var subject by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("بطاقة مراجعة جديدة", style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = subject,
          onValueChange = { if (it.length <= 60) subject = it },
          label = { Text("المادة الدراسية") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = front,
          onValueChange = { if (it.length <= 200) front = it },
          label = { Text("السؤال / المفهوم") },
          maxLines = 3,
          modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
          value = back,
          onValueChange = { if (it.length <= 300) back = it },
          label = { Text("الإجابة / الشرح") },
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(front, back, subject) },
        enabled = front.trim().isNotEmpty() && back.trim().isNotEmpty(),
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

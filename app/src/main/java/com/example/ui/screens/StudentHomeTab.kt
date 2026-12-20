package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Flashcard
import com.example.data.FocusSession
import com.example.data.StudentTask
import com.example.data.TaskPriority
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingPanel
import com.example.ui.theme.AzureBright
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

@Composable
fun StudentHomeTab(
  studentName: String,
  tasksState: UiState<List<StudentTask>>,
  cardsState: UiState<List<Flashcard>>,
  sessionsState: UiState<List<FocusSession>>,
  onToggleTask: (StudentTask) -> Unit,
  onOpenTab: (Int) -> Unit,
  onOpenAiAssistant: () -> Unit = {},
  onSwitchRole: () -> Unit,
  onSignOut: () -> Unit,
) {
  var showSignOutConfirm by remember { mutableStateOf(false) }

  val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
  val cards = (cardsState as? UiState.Success)?.data.orEmpty()
  val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()

  val completedTasks = remember(tasks) { tasks.count { it.completed } }
  val masteredCards = remember(cards) { cards.count { it.mastered } }
  val totalFocusMinutes = remember(sessions) { sessions.sumOf { it.minutes } }
  val earnedPoints = remember(completedTasks, masteredCards, totalFocusMinutes) {
    (completedTasks * 10L) + (masteredCards * 5L) + totalFocusMinutes
  }
  val pendingTasks = remember(tasks) { tasks.filter { !it.completed }.take(5) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "student_header") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          border = BorderStroke(1.5.dp, ChampionshipGold),
          modifier = Modifier.size(48.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_altamayuz_logo),
            contentDescription = stringResource(R.string.cd_app_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = "مرحباً ${studentName.ifBlank { "بطل التميز" }}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "حساب طالب • منصة التميز",
            style = MaterialTheme.typography.bodySmall,
            color = EmeraldSuccess,
            fontWeight = FontWeight.SemiBold,
          )
        }
        IconButton(
          onClick = onSwitchRole,
          modifier = Modifier.testTag("student_switch_role_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = stringResource(R.string.cd_switch_role),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          onClick = { showSignOutConfirm = true },
          modifier = Modifier.testTag("student_sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Logout,
            contentDescription = stringResource(R.string.cd_sign_out),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Student Hero Summary Card (100% real computed Firestore values)
    item(key = "student_hero") {
      Surface(
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .background(
              Brush.linearGradient(
                colors = listOf(Color(0xFF065A43), EmeraldSuccess, RoyalBlue),
              )
            )
            .padding(20.dp),
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
              color = BrightGold.copy(alpha = 0.16f),
              radius = 90.dp.toPx(),
              center = Offset(size.width * 0.1f, size.height * 0.15f),
            )
            drawCircle(
              color = Color.White.copy(alpha = 0.08f),
              radius = 70.dp.toPx(),
              center = Offset(size.width * 0.92f, size.height * 0.85f),
            )
          }

          Column {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "ملخص إنجازاتي",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
              )
              Surface(
                shape = RoundedCornerShape(50.dp),
                color = BrightGold.copy(alpha = 0.24f),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = BrightGold,
                    modifier = Modifier.size(16.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = "$earnedPoints نقطة",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              StudentStatTile("مهام منجزة", "$completedTasks/${tasks.size}", false, Modifier.weight(1f))
              StudentStatTile("دقائق تركيز", "$totalFocusMinutes", true, Modifier.weight(1f))
              StudentStatTile("بطاقات متقنة", "$masteredCards", false, Modifier.weight(1f))
            }

            Spacer(Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              StudentQuickShortcut(
                label = "مهامي ودروسي",
                icon = Icons.Rounded.TaskAlt,
                onClick = { onOpenTab(1) },
                modifier = Modifier.weight(1f),
              )
              StudentQuickShortcut(
                label = "جلسة تركيز",
                icon = Icons.Rounded.Timer,
                onClick = { onOpenTab(2) },
                modifier = Modifier.weight(1f),
              )
            }

            Spacer(Modifier.height(10.dp))

            Button(
              onClick = onOpenAiAssistant,
              colors = ButtonDefaults.buttonColors(
                containerColor = ChampionshipGold,
                contentColor = Color(0xFF2B1D00),
              ),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("student_open_ai_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = stringResource(R.string.cd_open_ai_assistant),
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "المساعد الذكي • شرح الدروس وبطاقات المراجعة",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    item(key = "pending_title") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "مهامي القادمة",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        TextButton(onClick = { onOpenTab(1) }) {
          Text("عرض الكل")
        }
      }
    }

    when (tasksState) {
      is UiState.Loading -> item(key = "loading") { LoadingPanel() }
      is UiState.Error -> item(key = "error") { ErrorBannerCard(tasksState.message) }
      is UiState.Success -> {
        if (pendingTasks.isEmpty()) {
          item(key = "empty_tasks") {
            EmptyStateCard(
              title = if (tasks.isEmpty()) "ابدأ بتنظيم يومك الدراسي" else "أنجزت جميع مهامك!",
              subtitle = if (tasks.isEmpty()) {
                "أضف واجباتك أو دروسك القادمة لتتابع تقدمك وتجمع نقاط التميز."
              } else {
                "عمل رائع! يمكنك إضافة مهام جديدة أو مراجعة بطاقاتك في قسم المذاكرة."
              },
              icon = Icons.Rounded.AutoStories,
              actionLabel = "إضافة مهمة دراسية",
              onAction = { onOpenTab(1) },
            )
          }
        } else {
          items(pendingTasks, key = { it.id }) { task ->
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
                  contentDescription = null,
                  tint = if (task.completed) EmeraldSuccess else MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(26.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = buildString {
                      append(task.subject)
                      if (task.dueDate.isNotBlank()) {
                        append(" • ")
                        append(task.dueDate)
                      }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(8.dp),
                  color = when (priority) {
                    TaskPriority.HIGH -> MaterialTheme.colorScheme.errorContainer
                    TaskPriority.MEDIUM -> MaterialTheme.colorScheme.secondaryContainer
                    TaskPriority.LOW -> MaterialTheme.colorScheme.primaryContainer
                  },
                ) {
                  Text(
                    text = priority.labelAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = when (priority) {
                      TaskPriority.HIGH -> MaterialTheme.colorScheme.onErrorContainer
                      TaskPriority.MEDIUM -> MaterialTheme.colorScheme.onSecondaryContainer
                      TaskPriority.LOW -> MaterialTheme.colorScheme.onPrimaryContainer
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showSignOutConfirm) {
    AlertDialog(
      onDismissRequest = { showSignOutConfirm = false },
      title = { Text("تسجيل الخروج") },
      text = { Text("هل ترغب في تسجيل الخروج من حسابك؟ ستبقى جميع مهامك وبطاقاتك محفوظة بأمان.") },
      confirmButton = {
        Button(onClick = { showSignOutConfirm = false; onSignOut() }) {
          Text(stringResource(R.string.action_sign_out))
        }
      },
      dismissButton = {
        TextButton(onClick = { showSignOutConfirm = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun StudentStatTile(
  label: String,
  value: String,
  highlightGold: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (highlightGold) BrightGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = if (highlightGold) BrightGold else Color.White,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Color.White.copy(alpha = 0.88f),
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun StudentQuickShortcut(
  label: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(14.dp),
    color = Color.White.copy(alpha = 0.18f),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
    modifier = modifier
      .minimumInteractiveComponentSize()
      .clip(RoundedCornerShape(14.dp))
      .clickable(onClick = onClick),
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 10.dp),
    ) {
      Icon(icon, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
      Spacer(Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        maxLines = 1,
      )
    }
  }
}

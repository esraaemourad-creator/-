package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Flashcard
import com.example.data.FocusSession
import com.example.data.StudentTask
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

private data class RealAchievement(
  val title: String,
  val description: String,
  val current: Int,
  val target: Int,
  val icon: ImageVector,
)

@Composable
fun StudentProgressTab(
  studentName: String,
  tasks: List<StudentTask>,
  cards: List<Flashcard>,
  sessions: List<FocusSession>,
  onSwitchRole: () -> Unit,
) {
  val context = LocalContext.current

  val completedTasks = remember(tasks) { tasks.count { it.completed } }
  val masteredCards = remember(cards) { cards.count { it.mastered } }
  val totalMinutes = remember(sessions) { sessions.sumOf { it.minutes }.toInt() }
  val totalPoints = (completedTasks * 10) + (masteredCards * 5) + totalMinutes

  val achievements = remember(completedTasks, masteredCards, totalMinutes, cards.size) {
    listOf(
      RealAchievement("أول خطوة", "أنجز مهمة دراسية واحدة", completedTasks, 1, Icons.Rounded.TaskAlt),
      RealAchievement("نجم الالتزام", "أنجز 5 مهام دراسية", completedTasks, 5, Icons.Rounded.Star),
      RealAchievement("ساعة تركيز", "أكمل 60 دقيقة مذاكرة مركزة", totalMinutes, 60, Icons.Rounded.Timer),
      RealAchievement("صانع المعرفة", "أنشئ 5 بطاقات مراجعة", cards.size, 5, Icons.Rounded.Style),
      RealAchievement("بطل الإتقان", "أتقن 5 بطاقات مراجعة", masteredCards, 5, Icons.Rounded.AutoStories),
    )
  }

  val shareText = buildString {
    append("🏆 ملخص إنجازاتي في منصة التميز\n\n")
    append("الطالب/ة: ${studentName.ifBlank { "بطل التميز" }}\n")
    append("⭐ النقاط المكتسبة: $totalPoints نقطة\n")
    append("✅ المهام المنجزة: $completedTasks / ${tasks.size}\n")
    append("⏱️ دقائق التركيز: $totalMinutes دقيقة\n")
    append("📚 البطاقات المتقنة: $masteredCards / ${cards.size}\n")
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "prog_header") {
      Column {
        Text("إنجازاتي وشهاداتي", style = MaterialTheme.typography.headlineLarge)
        Text(
          text = "إحصائيات حقيقية تُحتسب تلقائياً من مهامك وجلساتك",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item(key = "prog_banner") {
      Surface(
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier
            .background(Brush.linearGradient(listOf(RoyalBlueDark, RoyalBlue, EmeraldSuccess)))
            .padding(22.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_altamayuz_logo),
            contentDescription = stringResource(R.string.cd_app_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier
              .size(64.dp)
              .clip(RoundedCornerShape(16.dp)),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = "$totalPoints نقطة تميز",
            style = MaterialTheme.typography.displayMedium,
            color = BrightGold,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = studentName.ifBlank { "طالب منصة التميز" },
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
          )
          Spacer(Modifier.height(14.dp))
          Button(
            onClick = {
              val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, shareText)
              }
              context.startActivity(Intent.createChooser(intent, "مشاركة إنجازاتي"))
            },
            colors = ButtonDefaults.buttonColors(
              containerColor = ChampionshipGold,
              contentColor = Color(0xFF2B1D00),
            ),
            shape = RoundedCornerShape(14.dp),
          ) {
            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("مشاركة ملخص إنجازاتي", fontWeight = FontWeight.Bold)
          }
        }
      }
    }

    item(key = "badges_title") {
      Text("أوسمة التقدم", style = MaterialTheme.typography.titleLarge)
    }

    items(achievements, key = { it.title }) { ach ->
      val ratio = (ach.current.toFloat() / ach.target.toFloat()).coerceIn(0f, 1f)
      val unlocked = ach.current >= ach.target
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
          width = if (unlocked) 1.5.dp else 1.dp,
          color = if (unlocked) ChampionshipGold else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .size(48.dp)
              .clip(CircleShape)
              .background(if (unlocked) ChampionshipGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = if (unlocked) Icons.Rounded.EmojiEvents else ach.icon,
              contentDescription = null,
              tint = if (unlocked) ChampionshipGold else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(26.dp),
            )
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(ach.title, style = MaterialTheme.typography.titleMedium)
              Text(
                text = "${ach.current.coerceAtMost(ach.target)} / ${ach.target}",
                style = MaterialTheme.typography.labelLarge,
                color = if (unlocked) EmeraldSuccess else MaterialTheme.colorScheme.primary,
              )
            }
            Text(
              text = ach.description,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
              progress = { ratio },
              color = if (unlocked) EmeraldSuccess else RoyalBlue,
              trackColor = MaterialTheme.colorScheme.surfaceVariant,
              strokeCap = StrokeCap.Round,
              modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(50.dp)),
            )
          }
        }
      }
    }

    item(key = "switch_role_footer") {
      OutlinedButton(
        onClick = onSwitchRole,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(50.dp),
      ) {
        Icon(Icons.Rounded.SwapHoriz, contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.role_switch_label))
      }
    }
  }
}

package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Classroom
import com.example.data.Student
import com.example.ui.components.ClassroomChipSelector
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.StudentAvatarBadge
import com.example.ui.theme.AzureBright
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGoldContainer
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

@Composable
fun LeaderboardScreen(
  teacherName: String,
  classrooms: List<Classroom>,
  allStudents: List<Student>,
  onAwardQuickPoint: (Student) -> Unit,
) {
  val context = LocalContext.current
  var filterClassId by remember { mutableStateOf<String?>(null) }
  var certificateStudent by remember { mutableStateOf<Student?>(null) }

  val ranked = remember(allStudents, filterClassId) {
    val list = if (filterClassId == null) allStudents else allStudents.filter { it.classroomId == filterClassId }
    list.sortedWith(compareByDescending<Student> { it.points }.thenBy { it.name })
  }

  val classroomNames = remember(classrooms) { classrooms.associate { it.id to it.name } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item(key = "lb_header") {
      Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
          text = "لوحة التميز والشرف",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "تتويج الأبطال وإصدار شهادات تقدير فورية",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (classrooms.isNotEmpty()) {
      item(key = "lb_filter") {
        ClassroomChipSelector(
          classrooms = classrooms,
          selectedClassroomId = filterClassId,
          onSelect = { filterClassId = it },
          includeAllOption = true,
          allLabel = "جميع الفصول",
        )
      }
    }

    if (ranked.isEmpty()) {
      item(key = "lb_empty") {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
          EmptyStateCard(
            title = "منصة التتويج تنتظر أبطالك",
            subtitle = "أضف فصولك وطلابك وابدأ بمنح النقاط لتظهر لوحة الشرف والمراكز الأولى هنا.",
            icon = Icons.Rounded.EmojiEvents,
          )
        }
      }
    } else {
      // Olympic Podium
      item(key = "lb_podium") {
        Surface(
          shape = RoundedCornerShape(28.dp),
          shadowElevation = 6.dp,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        ) {
          Box(
            modifier = Modifier
              .background(Brush.verticalGradient(listOf(RoyalBlueDark, RoyalBlue, AzureBright)))
              .padding(top = 20.dp, start = 12.dp, end = 12.dp, bottom = 0.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.Bottom,
            ) {
              // #2 Silver
              PodiumColumn(
                student = ranked.getOrNull(1),
                rank = 2,
                pillarHeight = 76.dp,
                medalColor = Color(0xFFD5E1EE),
                onTap = { ranked.getOrNull(1)?.let { certificateStudent = it } },
                modifier = Modifier.weight(1f),
              )
              // #1 Gold
              PodiumColumn(
                student = ranked.getOrNull(0),
                rank = 1,
                pillarHeight = 108.dp,
                medalColor = BrightGold,
                isChampion = true,
                onTap = { ranked.getOrNull(0)?.let { certificateStudent = it } },
                modifier = Modifier.weight(1f),
              )
              // #3 Bronze
              PodiumColumn(
                student = ranked.getOrNull(2),
                rank = 3,
                pillarHeight = 58.dp,
                medalColor = Color(0xFFE09F67),
                onTap = { ranked.getOrNull(2)?.let { certificateStudent = it } },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      itemsIndexed(ranked, key = { _, stu -> stu.id }) { index, student ->
        val className = classroomNames[student.classroomId].orEmpty()
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          border = if (index == 0) BorderStroke(1.5.dp, ChampionshipGold)
          else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(MaterialTheme.shapes.large)
            .clickable { certificateStudent = student },
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(
                  when (index) {
                    0 -> GoldContainer
                    1 -> MaterialTheme.colorScheme.primaryContainer
                    2 -> Color(0xFFFFE5CF)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                  }
                ),
              contentAlignment = Alignment.Center,
            ) {
              Text(
                text = "${index + 1}",
                style = MaterialTheme.typography.labelLarge,
                color = when (index) {
                  0 -> OnGoldContainer
                  1 -> MaterialTheme.colorScheme.onPrimaryContainer
                  else -> MaterialTheme.colorScheme.onSurface
                },
              )
            }

            Spacer(Modifier.width(12.dp))
            StudentAvatarBadge(name = student.name, colorKey = student.avatarColorKey, size = 42.dp)
            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = student.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              if (className.isNotBlank()) {
                Text(
                  text = className,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            IconButton(onClick = { onAwardQuickPoint(student) }) {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "منح نقطة تشجيعية",
                tint = ChampionshipGold,
              )
            }

            Surface(
              shape = RoundedCornerShape(10.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
              Text(
                text = "${student.points}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }

  certificateStudent?.let { stu ->
    val className = classroomNames[stu.classroomId].orEmpty()
    val shareText = buildString {
      append("🏆 شهادة شكر وتقدير من منصة التميز\n\n")
      append("يتقدم الأستاذ/ة ${teacherName.ifBlank { "التميز" }} بخالص التهنئة والتقدير للطالب/ة المتميز/ة:\n")
      append("✨ ${stu.name} ✨\n")
      if (className.isNotBlank()) append("الفصل: $className\n")
      append("الرصيد: ${stu.points} نقطة تميز ⭐ (${stu.stars} نجوم)\n")
      append("متمنين له/ها دوام التفوق والنجاح!")
    }

    AlertDialog(
      onDismissRequest = { certificateStudent = null },
      text = {
        Surface(
          shape = RoundedCornerShape(22.dp),
          color = Color(0xFFFFFCF0),
          border = BorderStroke(3.dp, ChampionshipGold),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(20.dp),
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
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = ChampionshipGold)
              Spacer(Modifier.width(4.dp))
              Text(
                text = "شهادة تميّز وتقدير",
                style = MaterialTheme.typography.headlineMedium,
                color = RoyalBlueDark,
              )
            }
            Spacer(Modifier.height(8.dp))
            Text(
              text = "تشهد منصة التميز بتفوق وتميز",
              style = MaterialTheme.typography.bodyMedium,
              color = Color(0xFF4A6282),
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = stu.name,
              style = MaterialTheme.typography.headlineLarge,
              color = RoyalBlue,
              fontWeight = FontWeight.ExtraBold,
              textAlign = TextAlign.Center,
            )
            if (className.isNotBlank()) {
              Text(
                text = className,
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF4A6282),
              )
            }
            Spacer(Modifier.height(10.dp))
            Surface(
              shape = RoundedCornerShape(50.dp),
              color = GoldContainer,
            ) {
              Text(
                text = "⭐ ${stu.points} نقطة تميز • ${stu.stars} نجمة",
                style = MaterialTheme.typography.labelLarge,
                color = OnGoldContainer,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
              )
            }
            Spacer(Modifier.height(12.dp))
            Text(
              text = "بإشراف: ${teacherName.ifBlank { "معلم/ة منصة التميز" }}",
              style = MaterialTheme.typography.bodySmall,
              color = RoyalBlueDark,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val intent = Intent(Intent.ACTION_SEND).apply {
              type = "text/plain"
              putExtra(Intent.EXTRA_TEXT, shareText)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة شهادة التميز"))
          },
          colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
        ) {
          Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.action_share_cert))
        }
      },
      dismissButton = {
        TextButton(onClick = { certificateStudent = null }) {
          Text("إغلاق")
        }
      },
    )
  }
}

@Composable
private fun PodiumColumn(
  student: Student?,
  rank: Int,
  pillarHeight: Dp,
  medalColor: Color,
  isChampion: Boolean = false,
  onTap: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.clickable(enabled = student != null, onClick = onTap),
  ) {
    if (student != null) {
      if (isChampion) {
        Icon(
          imageVector = Icons.Rounded.EmojiEvents,
          contentDescription = "المركز الأول",
          tint = BrightGold,
          modifier = Modifier.size(28.dp),
        )
      }
      Box(
        modifier = Modifier
          .size(if (isChampion) 58.dp else 46.dp)
          .clip(CircleShape)
          .background(medalColor.copy(alpha = 0.25f)),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = student.name.trim().firstOrNull()?.toString() ?: "ط",
          style = MaterialTheme.typography.titleLarge,
          color = medalColor,
          fontWeight = FontWeight.ExtraBold,
        )
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = student.name.split(" ").firstOrNull() ?: student.name,
        style = MaterialTheme.typography.labelLarge,
        color = Color.White,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = "${student.points} ن",
        style = MaterialTheme.typography.labelSmall,
        color = medalColor,
      )
      Spacer(Modifier.height(6.dp))
    }

    Box(
      modifier = Modifier
        .fillMaxWidth()
        .height(pillarHeight)
        .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
        .background(Color.White.copy(alpha = if (isChampion) 0.24f else 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "#$rank",
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = medalColor,
      )
    }
  }
}

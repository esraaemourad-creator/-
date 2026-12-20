package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.Classroom
import com.example.data.ClassroomPresets
import com.example.data.QuizQuestion
import com.example.data.Student
import com.example.ui.components.ClassroomChipSelector
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.QuickPointPill
import com.example.ui.components.StudentAvatarBadge
import com.example.ui.theme.AzureBright
import com.example.ui.theme.BrandColorKey
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ToolsScreen(
  initialToolIndex: Int,
  classrooms: List<Classroom>,
  allStudents: List<Student>,
  selectedClassroomId: String?,
  questions: List<QuizQuestion>,
  onSelectClassroom: (String?) -> Unit,
  onAwardPoints: (Student, delta: Int, reason: String, awardStar: Boolean) -> Unit,
  onCreateQuestion: (String, String, List<String>, Int, Int) -> Unit,
  onDeleteQuestion: (String) -> Unit,
) {
  var activeTool by remember(initialToolIndex) { mutableIntStateOf(initialToolIndex) }
  val effectiveClassId = selectedClassroomId ?: classrooms.firstOrNull()?.id
  val classStudents = remember(allStudents, effectiveClassId) {
    if (effectiveClassId == null) emptyList()
    else allStudents.filter { it.classroomId == effectiveClassId }
  }

  val toolTabs = listOf(
    "القرعة" to Icons.Rounded.Casino,
    "المؤقت" to Icons.Rounded.Timer,
    "المسابقات" to Icons.Rounded.Quiz,
    "المجموعات" to Icons.Rounded.Groups,
  )

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item(key = "tools_header") {
      Column(modifier = Modifier.padding(horizontal = 16.dp)) {
        Text(
          text = "الأدوات التفاعلية",
          style = MaterialTheme.typography.headlineLarge,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = "حوّل حصتك الدراسية إلى تجربة حماسية وتفاعلية",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item(key = "tool_tabs") {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        itemsIndexed(toolTabs) { index, (label, icon) ->
          val selected = activeTool == index
          FilterChip(
            selected = selected,
            onClick = { activeTool = index },
            label = { Text(label) },
            leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = MaterialTheme.colorScheme.primary,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
              selectedLeadingIconColor = BrightGold,
            ),
            modifier = Modifier.testTag("tool_tab_$index"),
          )
        }
      }
    }

    if (classrooms.isNotEmpty() && activeTool != 1) {
      item(key = "class_chips") {
        ClassroomChipSelector(
          classrooms = classrooms,
          selectedClassroomId = effectiveClassId,
          onSelect = onSelectClassroom,
        )
      }
    }

    item(key = "tool_body") {
      Box(modifier = Modifier.padding(horizontal = 16.dp)) {
        when (activeTool) {
          0 -> RandomPickerTool(
            students = classStudents,
            onAwardPoints = onAwardPoints,
          )
          1 -> CountdownTimerTool()
          2 -> QuizToolSection(
            questions = questions,
            studentsInClass = classStudents,
            onCreateQuestion = onCreateQuestion,
            onDeleteQuestion = onDeleteQuestion,
            onAwardStudent = { stu, delta, reason -> onAwardPoints(stu, delta, reason, true) },
          )
          3 -> TeamGeneratorTool(students = classStudents)
        }
      }
    }
  }
}

@Composable
private fun RandomPickerTool(
  students: List<Student>,
  onAwardPoints: (Student, delta: Int, reason: String, awardStar: Boolean) -> Unit,
) {
  val scope = rememberCoroutineScope()
  val haptics = LocalHapticFeedback.current
  var avoidRepeat by remember { mutableStateOf(true) }
  var pickedIds by remember(students) { mutableStateOf(setOf<String>()) }
  var displayedStudent by remember(students) { mutableStateOf<Student?>(null) }
  var isSpinning by remember { mutableStateOf(false) }

  val pool = remember(students, pickedIds, avoidRepeat) {
    if (!avoidRepeat) students
    else students.filter { it.id !in pickedIds }.ifEmpty { students }
  }

  if (students.isEmpty()) {
    EmptyStateCard(
      title = "أضف طلاباً أولاً لتشغيل القرعة",
      subtitle = "اختر فصلاً يحتوي على طلاب للبدء بالاختيار العشوائي المشوّق.",
      icon = Icons.Rounded.Casino,
    )
    return
  }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      shadowElevation = 8.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Box(
        modifier = Modifier
          .background(Brush.verticalGradient(listOf(RoyalBlueDark, RoyalBlue, AzureBright)))
          .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Surface(
            shape = CircleShape,
            color = if (isSpinning) BrightGold.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.16f),
            border = BorderStroke(2.5.dp, BrightGold),
            modifier = Modifier.size(92.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              if (displayedStudent != null) {
                Text(
                  text = displayedStudent!!.name.trim().firstOrNull()?.toString() ?: "؟",
                  style = MaterialTheme.typography.displayMedium,
                  color = BrightGold,
                )
              } else {
                Icon(
                  imageVector = Icons.Rounded.Casino,
                  contentDescription = null,
                  tint = BrightGold,
                  modifier = Modifier.size(44.dp),
                )
              }
            }
          }

          Spacer(Modifier.height(16.dp))

          Text(
            text = displayedStudent?.name ?: "جاهز للاختيار العشوائي!",
            style = MaterialTheme.typography.headlineLarge,
            color = Color.White,
            textAlign = TextAlign.Center,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = if (isSpinning) "جارٍ الاختيار..." else "المتاح في القرعة: ${pool.size} من ${students.size}",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.85f),
          )

          Spacer(Modifier.height(20.dp))

          Button(
            onClick = {
              if (isSpinning) return@Button
              isSpinning = true
              scope.launch {
                val activePool = if (!avoidRepeat) students else students.filter { it.id !in pickedIds }.ifEmpty {
                  pickedIds = emptySet()
                  students
                }
                repeat(12) { step ->
                  displayedStudent = students.random()
                  delay(55L + (step * 18L))
                }
                val winner = activePool.random()
                displayedStudent = winner
                if (avoidRepeat) {
                  pickedIds = if (pickedIds.size + 1 >= students.size) emptySet() else pickedIds + winner.id
                }
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                isSpinning = false
              }
            },
            enabled = !isSpinning,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = ChampionshipGold,
              contentColor = Color(0xFF2B1D00),
            ),
            modifier = Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("spin_picker_button"),
          ) {
            Icon(Icons.Rounded.Casino, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(
              text = if (isSpinning) "يتم السحب..." else "اختر طالباً عشوائياً",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.ExtraBold,
            )
          }

          if (displayedStudent != null && !isSpinning) {
            Spacer(Modifier.height(14.dp))
            Text(
              text = "تحفيز فوري للطالب المختار:",
              style = MaterialTheme.typography.labelMedium,
              color = BrightGold,
            )
            Spacer(Modifier.height(8.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              QuickPointPill(
                label = "+1",
                containerColor = Color.White.copy(alpha = 0.2f),
                contentColor = Color.White,
                onClick = { onAwardPoints(displayedStudent!!, 1, "مشاركة في القرعة", false) },
                modifier = Modifier.weight(1f),
              )
              QuickPointPill(
                label = "+2",
                containerColor = Color.White.copy(alpha = 0.25f),
                contentColor = Color.White,
                onClick = { onAwardPoints(displayedStudent!!, 2, "إجابة في القرعة", true) },
                modifier = Modifier.weight(1f),
              )
              QuickPointPill(
                label = "+5",
                containerColor = BrightGold,
                contentColor = Color(0xFF2B1D00),
                onClick = { onAwardPoints(displayedStudent!!, 5, "تألق في القرعة", true) },
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }

    Surface(
      shape = MaterialTheme.shapes.large,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text("عدم تكرار المختارين", style = MaterialTheme.typography.titleSmall)
          Text(
            text = "يضمن مشاركة جميع طلاب الفصل قبل إعادة الدورة",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Switch(checked = avoidRepeat, onCheckedChange = { avoidRepeat = it })
      }
    }
  }
}

@Composable
private fun CountdownTimerTool() {
  var totalSeconds by remember { mutableIntStateOf(180) }
  var remainingSeconds by remember { mutableIntStateOf(180) }
  var running by remember { mutableStateOf(false) }

  LaunchedEffect(running) {
    while (running && remainingSeconds > 0) {
      delay(1000L)
      remainingSeconds -= 1
      if (remainingSeconds == 0) {
        running = false
      }
    }
  }

  val progress = if (totalSeconds > 0) remainingSeconds.toFloat() / totalSeconds.toFloat() else 0f
  val animatedProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(400), label = "ring")
  val ringColor by animateColorAsState(
    targetValue = when {
      remainingSeconds == 0 -> MaterialTheme.colorScheme.error
      progress <= 0.25f -> MaterialTheme.colorScheme.error
      progress <= 0.5f -> ChampionshipGold
      else -> RoyalBlue
    },
    label = "ring_color",
  )

  val mins = remainingSeconds / 60
  val secs = remainingSeconds % 60

  Surface(
    shape = RoundedCornerShape(28.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 4.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(24.dp),
    ) {
      Text("مؤقت الأنشطة والحصة", style = MaterialTheme.typography.titleLarge)
      Spacer(Modifier.height(18.dp))

      Box(
        modifier = Modifier.size(210.dp),
        contentAlignment = Alignment.Center,
      ) {
        val trackColor = MaterialTheme.colorScheme.surfaceVariant
        Canvas(modifier = Modifier.fillMaxSize()) {
          val stroke = 16.dp.toPx()
          val arcSize = Size(size.width - stroke, size.height - stroke)
          val topLeft = Offset(stroke / 2f, stroke / 2f)
          drawArc(
            color = trackColor,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
          drawArc(
            color = ringColor,
            startAngle = -90f,
            sweepAngle = 360f * animatedProgress,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = String.format("%02d:%02d", mins, secs),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.ExtraBold,
            color = if (remainingSeconds == 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
          )
          if (remainingSeconds == 0) {
            Text(
              text = "انتهى الوقت!",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      }

      Spacer(Modifier.height(16.dp))

      // Preset Chips
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(1 to "1 د", 3 to "3 د", 5 to "5 د", 10 to "10 د").forEach { (m, label) ->
          val active = totalSeconds == m * 60
          QuickPointPill(
            label = label,
            containerColor = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
            contentColor = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            onClick = {
              running = false
              totalSeconds = m * 60
              remainingSeconds = m * 60
            },
            modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      // Controls Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = {
            if (!running) {
              val next = (totalSeconds - 30).coerceAtLeast(30)
              totalSeconds = next
              remainingSeconds = next
            }
          },
        ) {
          Icon(Icons.Rounded.Remove, contentDescription = "إنقاص 30 ثانية")
        }

        Button(
          onClick = {
            if (remainingSeconds == 0) remainingSeconds = totalSeconds
            running = !running
          },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier
            .weight(1f)
            .height(52.dp)
            .testTag("timer_toggle_button"),
        ) {
          Icon(
            imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription = null,
          )
          Spacer(Modifier.width(6.dp))
          Text(if (running) "إيقاف مؤقت" else "ابدأ المؤقت")
        }

        IconButton(
          onClick = {
            running = false
            remainingSeconds = totalSeconds
          },
        ) {
          Icon(Icons.Rounded.Refresh, contentDescription = "إعادة ضبط المؤقت")
        }

        IconButton(
          onClick = {
            if (!running) {
              val next = (totalSeconds + 30).coerceAtMost(3600)
              totalSeconds = next
              remainingSeconds = next
            }
          },
        ) {
          Icon(Icons.Rounded.Add, contentDescription = "زيادة 30 ثانية")
        }
      }
    }
  }
}

@Composable
private fun TeamGeneratorTool(students: List<Student>) {
  var teamCount by remember { mutableIntStateOf(2) }
  var shuffleSeed by remember { mutableIntStateOf(0) }

  if (students.size < 2) {
    EmptyStateCard(
      title = "أضف طالبين على الأقل",
      subtitle = "اختر فصلاً يضم طالبين أو أكثر لتقسيمهم إلى فرق متوازنة عشوائياً.",
      icon = Icons.Rounded.Groups,
    )
    return
  }

  val teams = remember(students, teamCount, shuffleSeed) {
    val shuffled = students.shuffled()
    List(teamCount) { idx ->
      shuffled.filterIndexed { i, _ -> i % teamCount == idx }
    }
  }

  val colorKeys = listOf(BrandColorKey.ROYAL, BrandColorKey.GOLD, BrandColorKey.EMERALD, BrandColorKey.CORAL)

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("عدد الفرق:", style = MaterialTheme.typography.titleSmall)
      listOf(2, 3, 4).forEach { count ->
        QuickPointPill(
          label = "$count فرق",
          containerColor = if (teamCount == count) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
          contentColor = if (teamCount == count) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
          onClick = { teamCount = count },
        )
      }
      Spacer(Modifier.weight(1f))
      OutlinedButton(onClick = { shuffleSeed += 1 }) {
        Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(4.dp))
        Text("خلط")
      }
    }

    teams.forEachIndexed { idx, members ->
      val color = colorKeys[idx % colorKeys.size]
      val title = ClassroomPresets.teamNames[idx % ClassroomPresets.teamNames.size]
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, color.color.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Star, contentDescription = null, tint = color.color, modifier = Modifier.size(20.dp))
              Spacer(Modifier.width(6.dp))
              Text(title, style = MaterialTheme.typography.titleMedium, color = color.color)
            }
            Text("${members.size} طلاب", style = MaterialTheme.typography.labelMedium)
          }
          Spacer(Modifier.height(8.dp))
          members.forEach { member ->
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(vertical = 4.dp),
            ) {
              StudentAvatarBadge(name = member.name, colorKey = color.key, size = 32.dp)
              Spacer(Modifier.width(10.dp))
              Text(member.name, style = MaterialTheme.typography.bodyLarge)
            }
          }
        }
      }
    }
  }
}

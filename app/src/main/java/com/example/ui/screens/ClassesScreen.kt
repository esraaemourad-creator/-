package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Class
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.Classroom
import com.example.data.Student
import com.example.ui.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBannerCard
import com.example.ui.components.LoadingPanel
import com.example.ui.theme.AzureBright
import com.example.ui.theme.BrandColorKey
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

@Composable
fun ClassesScreen(
  teacherName: String,
  classroomsState: UiState<List<Classroom>>,
  studentsState: UiState<List<Student>>,
  onOpenClassroom: (String) -> Unit,
  onCreateClassroom: (name: String, subject: String, grade: String, colorKey: String) -> Unit,
  onUpdateClassroom: (id: String, name: String, subject: String, grade: String, colorKey: String) -> Unit,
  onDeleteClassroom: (Classroom, List<String>) -> Unit,
  onQuickOpenTool: (Int) -> Unit,
  onOpenAiAssistant: () -> Unit = {},
  onSwitchRole: () -> Unit = {},
  onSignOut: () -> Unit,
) {
  var showCreateDialog by remember { mutableStateOf(false) }
  var editingClassroom by remember { mutableStateOf<Classroom?>(null) }
  var deletingClassroom by remember { mutableStateOf<Classroom?>(null) }
  var showSignOutConfirm by remember { mutableStateOf(false) }

  val classrooms = (classroomsState as? UiState.Success)?.data.orEmpty()
  val allStudents = (studentsState as? UiState.Success)?.data.orEmpty()
  val totalPoints = remember(allStudents) { allStudents.sumOf { it.points.coerceAtLeast(0L) } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Brand Header Bar
    item(key = "header") {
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
            text = "مرحباً أستاذ/ة ${teacherName.ifBlank { "التميز" }}",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = stringResource(R.string.app_tagline),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        IconButton(
          onClick = onSwitchRole,
          modifier = Modifier.testTag("teacher_switch_role_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.SwapHoriz,
            contentDescription = stringResource(R.string.cd_switch_role),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
        IconButton(
          onClick = { showSignOutConfirm = true },
          modifier = Modifier.testTag("sign_out_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Logout,
            contentDescription = stringResource(R.string.cd_sign_out),
            tint = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    // Royal Blue & Gold Hero Dashboard Card
    item(key = "hero_card") {
      Surface(
        shape = RoundedCornerShape(26.dp),
        shadowElevation = 6.dp,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Box(
          modifier = Modifier
            .background(
              Brush.linearGradient(
                colors = listOf(RoyalBlueDark, RoyalBlue, AzureBright),
              )
            )
            .padding(20.dp),
        ) {
          Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
              color = ChampionshipGold.copy(alpha = 0.16f),
              radius = 90.dp.toPx(),
              center = Offset(size.width * 0.08f, size.height * 0.1f),
            )
            drawCircle(
              color = Color.White.copy(alpha = 0.07f),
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
                text = "ملخص اليوم الدراسي",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
              )
              Surface(
                shape = RoundedCornerShape(50.dp),
                color = BrightGold.copy(alpha = 0.22f),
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
                    text = "منصة التميز",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrightGold,
                  )
                }
              }
            }

            Spacer(Modifier.height(16.dp))

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HeroStatPill(
                label = "الفصول",
                value = classrooms.size.toString(),
                modifier = Modifier.weight(1f),
              )
              HeroStatPill(
                label = "الطلاب",
                value = allStudents.size.toString(),
                modifier = Modifier.weight(1f),
              )
              HeroStatPill(
                label = "النقاط",
                value = totalPoints.toString(),
                accentGold = true,
                modifier = Modifier.weight(1f),
              )
            }

            Spacer(Modifier.height(16.dp))

            // Quick Interactive Tool Shortcuts
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              HeroShortcutButton(
                label = "القرعة الذكية",
                icon = Icons.Rounded.Casino,
                onClick = { onQuickOpenTool(0) },
                modifier = Modifier.weight(1f),
              )
              HeroShortcutButton(
                label = "مؤقت الحصة",
                icon = Icons.Rounded.Timer,
                onClick = { onQuickOpenTool(1) },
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
                .testTag("teacher_open_ai_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = stringResource(R.string.cd_open_ai_assistant),
                modifier = Modifier.size(20.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "المساعد الذكي • توليد أسئلة وتحضير الدروس",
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

    // Section Title + Add Button
    item(key = "section_title") {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "فصولي الدراسية",
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Button(
          onClick = { showCreateDialog = true },
          shape = RoundedCornerShape(14.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
          modifier = Modifier.testTag("add_classroom_button"),
        ) {
          Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(stringResource(R.string.action_add_class))
        }
      }
    }

    when (classroomsState) {
      is UiState.Loading -> item(key = "loading") { LoadingPanel() }
      is UiState.Error -> item(key = "error") { ErrorBannerCard(classroomsState.message) }
      is UiState.Success -> {
        if (classrooms.isEmpty()) {
          item(key = "empty") {
            EmptyStateCard(
              title = "ابدأ بإنشاء فصلك الأول",
              subtitle = "أضف فصولك الدراسية ثم سجّل أسماء طلابك لبدء التحفيز بالنقاط، رصد الحضور، وتشغيل المسابقات التفاعلية.",
              icon = Icons.Rounded.Class,
              actionLabel = "إنشاء فصل جديد",
              onAction = { showCreateDialog = true },
            )
          }
        } else {
          items(classrooms, key = { it.id }) { classroom ->
            val classStudents = allStudents.filter { it.classroomId == classroom.id }
            val classPoints = classStudents.sumOf { it.points.coerceAtLeast(0L) }
            ClassroomCard(
              classroom = classroom,
              actualStudentCount = classStudents.size,
              totalPoints = classPoints,
              onClick = { onOpenClassroom(classroom.id) },
              onEdit = { editingClassroom = classroom },
              onDelete = { deletingClassroom = classroom },
            )
          }
        }
      }
    }
  }

  if (showCreateDialog) {
    ClassroomFormDialog(
      title = "إنشاء فصل جديد",
      initialName = "",
      initialSubject = "",
      initialGrade = "",
      initialColorKey = BrandColorKey.ROYAL.key,
      onDismiss = { showCreateDialog = false },
      onSave = { name, subject, grade, colorKey ->
        onCreateClassroom(name, subject, grade, colorKey)
        showCreateDialog = false
      },
    )
  }

  editingClassroom?.let { cls ->
    ClassroomFormDialog(
      title = "تعديل بيانات الفصل",
      initialName = cls.name,
      initialSubject = cls.subject,
      initialGrade = cls.gradeLevel,
      initialColorKey = cls.colorKey,
      onDismiss = { editingClassroom = null },
      onSave = { name, subject, grade, colorKey ->
        onUpdateClassroom(cls.id, name, subject, grade, colorKey)
        editingClassroom = null
      },
    )
  }

  deletingClassroom?.let { cls ->
    val stuIds = allStudents.filter { it.classroomId == cls.id }.map { it.id }
    AlertDialog(
      onDismissRequest = { deletingClassroom = null },
      title = { Text("حذف الفصل «${cls.name}»؟") },
      text = {
        Text("سيتم حذف الفصل وجميع الطلاب المسجلين فيه (${stuIds.size} طالب). لا يمكن التراجع عن هذا الإجراء.")
      },
      confirmButton = {
        Button(
          onClick = {
            onDeleteClassroom(cls, stuIds)
            deletingClassroom = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text(stringResource(R.string.action_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { deletingClassroom = null }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }

  if (showSignOutConfirm) {
    AlertDialog(
      onDismissRequest = { showSignOutConfirm = false },
      title = { Text("تسجيل الخروج") },
      text = { Text("هل ترغب في تسجيل الخروج من حسابك؟ ستبقى جميع بياناتك محفوظة بأمان في السحابة.") },
      confirmButton = {
        Button(
          onClick = {
            showSignOutConfirm = false
            onSignOut()
          },
        ) {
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
private fun HeroStatPill(
  label: String,
  value: String,
  accentGold: Boolean = false,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = if (accentGold) BrightGold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.14f),
    modifier = modifier,
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.ExtraBold,
        color = if (accentGold) BrightGold else Color.White,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = Color.White.copy(alpha = 0.86f),
      )
    }
  }
}

@Composable
private fun HeroShortcutButton(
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
      modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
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

@Composable
private fun ClassroomCard(
  classroom: Classroom,
  actualStudentCount: Int,
  totalPoints: Long,
  onClick: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
) {
  val brandColor = BrandColorKey.fromKey(classroom.colorKey)
  var menuExpanded by remember { mutableStateOf(false) }

  Surface(
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(MaterialTheme.shapes.large)
      .clickable(onClick = onClick)
      .testTag("classroom_card_${classroom.id}"),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(56.dp)
          .clip(RoundedCornerShape(16.dp))
          .background(brandColor.color),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Groups,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(28.dp),
        )
      }

      Spacer(Modifier.width(14.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = classroom.name,
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = buildString {
            append(classroom.subject)
            if (classroom.gradeLevel.isNotBlank()) {
              append(" • ")
              append(classroom.gradeLevel)
            }
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primaryContainer,
          ) {
            Text(
              text = "$actualStudentCount طالب",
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
              text = "$totalPoints نقطة",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
      }

      Box {
        IconButton(onClick = { menuExpanded = true }) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
            contentDescription = "خيارات الفصل",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        DropdownMenu(
          expanded = menuExpanded,
          onDismissRequest = { menuExpanded = false },
        ) {
          DropdownMenuItem(
            text = { Text("تعديل") },
            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onEdit()
            },
          )
          DropdownMenuItem(
            text = { Text("حذف") },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
            onClick = {
              menuExpanded = false
              onDelete()
            },
          )
        }
      }
    }
  }
}

@Composable
private fun ClassroomFormDialog(
  title: String,
  initialName: String,
  initialSubject: String,
  initialGrade: String,
  initialColorKey: String,
  onDismiss: () -> Unit,
  onSave: (name: String, subject: String, grade: String, colorKey: String) -> Unit,
) {
  var name by remember { mutableStateOf(initialName) }
  var subject by remember { mutableStateOf(initialSubject) }
  var grade by remember { mutableStateOf(initialGrade) }
  var colorKey by remember { mutableStateOf(initialColorKey) }

  val isValid = name.trim().isNotEmpty() && subject.trim().isNotEmpty()

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title, style = MaterialTheme.typography.titleLarge) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { if (it.length <= 80) name = it },
          label = { Text("اسم الفصل (مثال: الصف الخامس أ)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("classroom_name_input"),
        )
        OutlinedTextField(
          value = subject,
          onValueChange = { if (it.length <= 60) subject = it },
          label = { Text("المادة الدراسية (مثال: الرياضيات)") },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("classroom_subject_input"),
        )
        OutlinedTextField(
          value = grade,
          onValueChange = { if (it.length <= 40) grade = it },
          label = { Text("المرحلة الدراسية (اختياري)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(2.dp))
        Text(
          text = "لون بطاقة الفصل",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          BrandColorKey.entries.forEach { keyItem ->
            val selected = keyItem.key == colorKey
            Box(
              modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(34.dp)
                .clip(CircleShape)
                .background(keyItem.color)
                .border(
                  width = if (selected) 3.dp else 0.dp,
                  color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                  shape = CircleShape,
                )
                .clickable { colorKey = keyItem.key },
            )
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSave(name, subject, grade, colorKey) },
        enabled = isValid,
        modifier = Modifier.testTag("save_classroom_button"),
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

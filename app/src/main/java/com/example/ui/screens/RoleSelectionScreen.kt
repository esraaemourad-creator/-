package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountRole
import com.example.ui.theme.AzureBright
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark

@Composable
fun RoleSelectionScreen(
  userName: String,
  currentRole: AccountRole?,
  isBusy: Boolean,
  canNavigateBack: Boolean,
  onSelectRole: (AccountRole) -> Unit,
  onBack: () -> Unit,
  onSignOut: () -> Unit,
) {
  if (canNavigateBack) {
    BackHandler(onBack = onBack)
  }

  var chosenRole by remember(currentRole) { mutableStateOf(currentRole) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(RoyalBlueDark, RoyalBlue, AzureBright),
        )
      ),
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        color = Color.White.copy(alpha = 0.08f),
        radius = size.width * 0.52f,
        center = Offset(size.width * 0.5f, size.height * 0.16f),
      )
      drawCircle(
        color = ChampionshipGold.copy(alpha = 0.12f),
        radius = size.width * 0.35f,
        center = Offset(size.width * 0.1f, size.height * 0.88f),
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 22.dp, vertical = 18.dp)
        .widthIn(max = 540.dp)
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (canNavigateBack) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("role_back_button")) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.cd_back),
              tint = Color.White,
            )
          }
        } else {
          Spacer(Modifier.size(48.dp))
        }

        Surface(
          shape = RoundedCornerShape(20.dp),
          border = BorderStroke(2.dp, BrightGold),
          shadowElevation = 10.dp,
          modifier = Modifier.size(74.dp),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_altamayuz_logo),
            contentDescription = stringResource(R.string.cd_app_logo),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
          )
        }

        IconButton(onClick = onSignOut, modifier = Modifier.testTag("role_sign_out_button")) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Logout,
            contentDescription = stringResource(R.string.cd_sign_out),
            tint = Color.White,
          )
        }
      }

      Spacer(Modifier.height(18.dp))

      if (userName.isNotBlank()) {
        Surface(
          shape = RoundedCornerShape(50.dp),
          color = Color.White.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.5f)),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Star,
              contentDescription = null,
              tint = BrightGold,
              modifier = Modifier.size(16.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = "أهلاً بك، $userName",
              style = MaterialTheme.typography.labelLarge,
              color = Color.White,
            )
          }
        }
        Spacer(Modifier.height(12.dp))
      }

      Text(
        text = stringResource(R.string.role_select_title),
        style = MaterialTheme.typography.displayMedium,
        color = Color.White,
        textAlign = TextAlign.Center,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.role_select_subtitle),
        style = MaterialTheme.typography.bodyLarge,
        color = Color.White.copy(alpha = 0.88f),
        textAlign = TextAlign.Center,
      )

      Spacer(Modifier.height(26.dp))

      // Option 1: Teacher
      RoleChoiceCard(
        title = stringResource(R.string.role_teacher_title),
        subtitle = stringResource(R.string.role_teacher_desc),
        highlights = listOf("الفصول والطلاب", "الحضور والنقاط", "القرعة والمسابقات"),
        icon = Icons.Rounded.School,
        accentColor = RoyalBlue,
        selected = chosenRole == AccountRole.TEACHER,
        onClick = { chosenRole = AccountRole.TEACHER },
        testTag = "role_teacher_card",
      )

      Spacer(Modifier.height(16.dp))

      // Option 2: Student
      RoleChoiceCard(
        title = stringResource(R.string.role_student_title),
        subtitle = stringResource(R.string.role_student_desc),
        highlights = listOf("مهامي ودروسي", "مؤقت التركيز", "بطاقات المراجعة"),
        icon = Icons.Rounded.AutoStories,
        accentColor = EmeraldSuccess,
        selected = chosenRole == AccountRole.STUDENT,
        onClick = { chosenRole = AccountRole.STUDENT },
        testTag = "role_student_card",
      )

      Spacer(Modifier.height(26.dp))

      Button(
        onClick = { chosenRole?.let(onSelectRole) },
        enabled = chosenRole != null && !isBusy,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = ChampionshipGold,
          contentColor = Color(0xFF2B1D00),
          disabledContainerColor = Color.White.copy(alpha = 0.25f),
          disabledContentColor = Color.White.copy(alpha = 0.65f),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("confirm_role_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(24.dp),
            color = Color(0xFF2B1D00),
            strokeWidth = 2.5.dp,
          )
        } else {
          Text(
            text = when (chosenRole) {
              AccountRole.TEACHER -> "الدخول إلى واجهة المدرس"
              AccountRole.STUDENT -> "الدخول إلى واجهة الطالب"
              null -> "اختر نوع حسابك للمتابعة"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      TextButton(onClick = onSignOut) {
        Text(
          text = "تسجيل الخروج واستخدام حساب آخر",
          color = Color.White.copy(alpha = 0.85f),
          style = MaterialTheme.typography.labelMedium,
        )
      }
    }
  }
}

@Composable
private fun RoleChoiceCard(
  title: String,
  subtitle: String,
  highlights: List<String>,
  icon: ImageVector,
  accentColor: Color,
  selected: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val borderColor by animateColorAsState(
    targetValue = if (selected) BrightGold else Color.White.copy(alpha = 0.25f),
    label = "role_border",
  )
  val borderWidth by animateDpAsState(
    targetValue = if (selected) 3.dp else 1.dp,
    animationSpec = spring(dampingRatio = 0.65f),
    label = "role_border_w",
  )
  val bgColor by animateColorAsState(
    targetValue = if (selected) Color.White else Color.White.copy(alpha = 0.94f),
    label = "role_bg",
  )

  Surface(
    shape = RoundedCornerShape(24.dp),
    color = bgColor,
    border = BorderStroke(borderWidth, borderColor),
    shadowElevation = if (selected) 14.dp else 4.dp,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(24.dp))
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Column(modifier = Modifier.padding(18.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          modifier = Modifier
            .size(60.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(accentColor.copy(alpha = 0.14f)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accentColor,
            modifier = Modifier.size(32.dp),
          )
        }

        Spacer(Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.ExtraBold,
            color = RoyalBlueDark,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFF4A6282),
          )
        }

        Spacer(Modifier.width(8.dp))

        Icon(
          imageVector = if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription = null,
          tint = if (selected) accentColor else Color(0xFF9EB3CE),
          modifier = Modifier.size(28.dp),
        )
      }

      Spacer(Modifier.height(12.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        highlights.forEach { label ->
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = accentColor.copy(alpha = 0.1f),
            modifier = Modifier.weight(1f),
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelSmall,
              color = accentColor,
              fontWeight = FontWeight.Bold,
              textAlign = TextAlign.Center,
              maxLines = 1,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            )
          }
        }
      }
    }
  }
}

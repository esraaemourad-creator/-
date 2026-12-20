package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.attemptAutoSignIn
import com.example.auth.onGoogleSignInClicked
import com.example.ui.theme.AzureBright
import com.example.ui.theme.BrightGold
import com.example.ui.theme.ChampionshipGold
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueDark
import kotlinx.coroutines.Job

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val scrollState = rememberScrollState()
  val credentialManager = remember(context) {
    runCatching { CredentialManager.create(context) }.getOrNull()
  }

  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }
  var visible by remember { mutableStateOf(false) }
  var autoSignInJob by remember { mutableStateOf<Job?>(null) }

  LaunchedEffect(Unit) {
    visible = true
    autoSignInJob = attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = onAuthSuccess,
      onUnauthenticated = { autoSignInJob = null },
      scope = scope,
    )
  }

  LaunchedEffect(errorMessage) {
    if (errorMessage != null) {
      scrollState.animateScrollTo(scrollState.maxValue)
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colors = listOf(RoyalBlueDark, RoyalBlue, AzureBright),
        )
      ),
  ) {
    // Subtle decorative radial glows and stars matching the app icon atmosphere
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        color = Color.White.copy(alpha = 0.08f),
        radius = size.width * 0.55f,
        center = Offset(size.width * 0.5f, size.height * 0.22f),
      )
      drawCircle(
        color = ChampionshipGold.copy(alpha = 0.12f),
        radius = size.width * 0.35f,
        center = Offset(size.width * 0.12f, size.height * 0.85f),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.05f),
        radius = size.width * 0.25f,
        center = Offset(size.width * 0.88f, size.height * 0.14f),
      )
    }

    Column(
      modifier = Modifier
        .fillMaxSize()
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(scrollState)
        .padding(horizontal = 24.dp, vertical = 20.dp)
        .widthIn(max = 520.dp)
        .align(Alignment.Center),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { -it / 4 },
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          // Uploaded official app logo framed with a golden championship halo
          Surface(
            shape = RoundedCornerShape(32.dp),
            border = BorderStroke(3.dp, BrightGold),
            shadowElevation = 18.dp,
            color = AzureBright,
            modifier = Modifier
              .size(148.dp)
              .shadow(24.dp, RoundedCornerShape(32.dp), spotColor = ChampionshipGold),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_altamayuz_logo),
              contentDescription = stringResource(R.string.cd_app_logo),
              contentScale = ContentScale.Crop,
              modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(30.dp)),
            )
          }

          Spacer(Modifier.height(24.dp))

          Surface(
            shape = RoundedCornerShape(50.dp),
            color = Color.White.copy(alpha = 0.16f),
            border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.55f)),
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
                text = stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }

          Spacer(Modifier.height(16.dp))

          Text(
            text = stringResource(R.string.auth_welcome_title),
            style = MaterialTheme.typography.displayMedium,
            color = Color.White,
            textAlign = TextAlign.Center,
          )

          Spacer(Modifier.height(10.dp))

          Text(
            text = stringResource(R.string.auth_welcome_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White.copy(alpha = 0.88f),
            textAlign = TextAlign.Center,
          )
        }
      }

      Spacer(Modifier.height(28.dp))

      // Feature Highlights Card
      Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AuthFeatureRow(
            icon = Icons.Rounded.Groups,
            title = "إدارة الفصول والطلاب والنقاط",
            subtitle = "تحفيز فوري بالنجوم وسجل كامل لكل فصل",
          )
          AuthFeatureRow(
            icon = Icons.Rounded.AutoAwesome,
            title = "أدوات تفاعلية ومسابقات حية",
            subtitle = "القرعة الذكية، مؤقت الحصة، بنك الأسئلة والمجموعات",
          )
          AuthFeatureRow(
            icon = Icons.Rounded.FactCheck,
            title = "حضور وغياب بلمسة واحدة",
            subtitle = "إحصائيات يومية وتقارير واضحة لكل يوم دراسي",
          )
          AuthFeatureRow(
            icon = Icons.Rounded.EmojiEvents,
            title = "لوحة شرف وشهادات تقدير",
            subtitle = "تتويج الأوائل ومشاركة الشهادات فوراً",
          )
        }
      }

      Spacer(Modifier.height(24.dp))

      if (errorMessage != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.errorContainer,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("auth_error_banner"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(14.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.ErrorOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              textAlign = TextAlign.Start,
              modifier = Modifier.weight(1f),
            )
          }
        }
        Spacer(Modifier.height(12.dp))
      }

      // Championship Gold Google Sign-In CTA
      Button(
        onClick = {
          // Cancel any in-flight silent auto-sign-in so Credential Manager calls never collide
          autoSignInJob?.cancel()
          autoSignInJob = null
          errorMessage = null
          isLoading = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
              isLoading = false
              onAuthSuccess()
            },
            onAuthError = { msg ->
              isLoading = false
              errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = { msg ->
              isLoading = false
              errorMessage = msg
            },
          )
        },
        enabled = !isLoading,
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = ChampionshipGold,
          contentColor = Color(0xFF2B1D00),
          disabledContainerColor = ChampionshipGold.copy(alpha = 0.8f),
          disabledContentColor = Color(0xFF2B1D00),
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("google_sign_in_button"),
      ) {
        if (isLoading) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            color = Color(0xFF2B1D00),
            strokeWidth = 2.5.dp,
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.auth_signing_in),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.Star,
            contentDescription = null,
            modifier = Modifier.size(22.dp),
          )
          Spacer(Modifier.width(10.dp))
          Text(
            text = stringResource(R.string.auth_sign_in_google),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
          )
        }
      }

      Spacer(Modifier.height(14.dp))

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.CloudDone,
          contentDescription = null,
          tint = Color.White.copy(alpha = 0.8f),
          modifier = Modifier.size(16.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.auth_cloud_badge),
          style = MaterialTheme.typography.labelMedium,
          color = Color.White.copy(alpha = 0.85f),
        )
      }
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier = Modifier
        .size(40.dp)
        .clip(CircleShape)
        .background(BrightGold.copy(alpha = 0.22f)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = BrightGold,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(Modifier.width(12.dp))
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = Color.White,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.8f),
      )
    }
  }
}

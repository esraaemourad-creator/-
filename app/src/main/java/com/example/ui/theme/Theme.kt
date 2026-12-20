package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val AlTamayuzDarkColorScheme = darkColorScheme(
  primary = AzureSky,
  onPrimary = Color(0xFF002452),
  primaryContainer = RoyalBlueDark,
  onPrimaryContainer = AzureContainer,
  secondary = BrightGold,
  onSecondary = Color(0xFF3E2900),
  secondaryContainer = Color(0xFF5A3F00),
  onSecondaryContainer = GoldContainer,
  tertiary = Color(0xFF4CE0A8),
  onTertiary = Color(0xFF003824),
  tertiaryContainer = Color(0xFF005136),
  onTertiaryContainer = EmeraldContainer,
  error = Color(0xFFFF8F9A),
  onError = Color(0xFF5E0F1A),
  errorContainer = Color(0xFF831F2C),
  onErrorContainer = CoralContainer,
  background = DarkBackground,
  onBackground = DarkTextPrimary,
  surface = DarkSurface,
  onSurface = DarkTextPrimary,
  surfaceVariant = DarkSurfaceVariant,
  onSurfaceVariant = DarkTextSecondary,
  outline = DarkOutline,
  outlineVariant = Color(0xFF1F3B61),
)

private val AlTamayuzLightColorScheme = lightColorScheme(
  primary = RoyalBlue,
  onPrimary = Color.White,
  primaryContainer = AzureContainer,
  onPrimaryContainer = OnAzureContainer,
  secondary = ChampionshipGold,
  onSecondary = OnGoldContainer,
  secondaryContainer = GoldContainer,
  onSecondaryContainer = OnGoldContainer,
  tertiary = EmeraldSuccess,
  onTertiary = Color.White,
  tertiaryContainer = EmeraldContainer,
  onTertiaryContainer = OnEmeraldContainer,
  error = CoralWarning,
  onError = Color.White,
  errorContainer = CoralContainer,
  onErrorContainer = OnCoralContainer,
  background = LightBackground,
  onBackground = LightTextPrimary,
  surface = LightSurface,
  onSurface = LightTextPrimary,
  surfaceVariant = LightSurfaceVariant,
  onSurfaceVariant = LightTextSecondary,
  outline = LightOutline,
  outlineVariant = LightOutlineVariant,
)

private val AlTamayuzShapes = Shapes(
  small = RoundedCornerShape(10.dp),
  medium = RoundedCornerShape(16.dp),
  large = RoundedCornerShape(22.dp),
  extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AlTamayuzTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  content: @Composable () -> Unit,
) {
  val colorScheme = if (darkTheme) AlTamayuzDarkColorScheme else AlTamayuzLightColorScheme

  // Enforce RTL layout across the entire Arabic educational platform
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = AlTamayuzTypography,
      shapes = AlTamayuzShapes,
      content = content,
    )
  }
}

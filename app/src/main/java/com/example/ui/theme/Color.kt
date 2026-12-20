package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand colors directly inspired by the official Al-Tamayuz icon
val RoyalBlue = Color(0xFF0147A6)
val RoyalBlueDark = Color(0xFF002F73)
val AzureBright = Color(0xFF0163CD)
val AzureSky = Color(0xFF3E8EF7)
val AzureContainer = Color(0xFFDCEBFF)
val OnAzureContainer = Color(0xFF002961)

val ChampionshipGold = Color(0xFFF5B700)
val BrightGold = Color(0xFFFFD147)
val DeepGold = Color(0xFF9F6F00)
val GoldContainer = Color(0xFFFFF2C6)
val OnGoldContainer = Color(0xFF3A2800)

// Supporting academic status colors
val EmeraldSuccess = Color(0xFF0E8058)
val EmeraldContainer = Color(0xFFD6F5E8)
val OnEmeraldContainer = Color(0xFF003824)

val CoralWarning = Color(0xFFC93B4B)
val CoralContainer = Color(0xFFFFE2E5)
val OnCoralContainer = Color(0xFF5A0A14)

val IndigoAccent = Color(0xFF4A43C4)
val IndigoContainer = Color(0xFFE6E4FF)

// Light Neutrals
val LightBackground = Color(0xFFF2F7FD)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE7F0FB)
val LightOutline = Color(0xFFC6D8F0)
val LightOutlineVariant = Color(0xFFDCE8F8)
val LightTextPrimary = Color(0xFF0B1F3A)
val LightTextSecondary = Color(0xFF4A6282)

// Dark Neutrals
val DarkBackground = Color(0xFF07162B)
val DarkSurface = Color(0xFF0E2340)
val DarkSurfaceVariant = Color(0xFF173157)
val DarkOutline = Color(0xFF284874)
val DarkTextPrimary = Color(0xFFEEF4FC)
val DarkTextSecondary = Color(0xFFA2BADB)

// Card Accent helper mapping matching Firestore colorKey enum
enum class BrandColorKey(
  val key: String,
  val labelAr: String,
  val color: Color,
  val containerLight: Color,
) {
  ROYAL("ROYAL", "ملكي", RoyalBlue, Color(0xFFE0ECFF)),
  AZURE("AZURE", "سماوي", AzureBright, Color(0xFFD8F0FF)),
  EMERALD("EMERALD", "زمردي", EmeraldSuccess, Color(0xFFD8F5EA)),
  GOLD("GOLD", "ذهبي", Color(0xFFD49700), Color(0xFFFFF3CC)),
  CORAL("CORAL", "مرجاني", CoralWarning, Color(0xFFFFE3E7)),
  INDIGO("INDIGO", "نيلي", IndigoAccent, Color(0xFFE7E5FF));

  companion object {
    fun fromKey(raw: String): BrandColorKey =
      entries.firstOrNull { it.key == raw } ?: ROYAL
  }
}

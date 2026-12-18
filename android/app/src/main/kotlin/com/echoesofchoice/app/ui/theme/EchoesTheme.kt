package com.echoesofchoice.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

enum class ReadingTheme(val label: String) {
  AUTO("Auto"),
  PAPER("Paper"),
  MIDNIGHT("Midnight"),
  STONE("Stone"),
}

@Immutable
data class EchoesPalette(
  val canvas: Color,
  val card: Color,
  val cardMuted: Color,
  val ink: Color,
  val inkMuted: Color,
  val accent: Color,
  val onAccent: Color,
  val dockGlass: Color,
  val glassSurface: Color,
  val glassBorderTop: Color,
  val glassBorderBottom: Color,
  val isDark: Boolean,
)

val PaperPalette = EchoesPalette(
  canvas = Color(0xFFF6F2E9),
  card = Color(0xFFFFFDF8),
  cardMuted = Color(0xFFF1EADF),
  ink = Color(0xFF24201B),
  inkMuted = Color(0xFF635C52),
  accent = Color(0xFFB4532A),
  onAccent = Color(0xFFFFFDF8),
  dockGlass = Color(0xE8FFFDF8),
  glassSurface = Color(0xD9FFFDF8),
  glassBorderTop = Color(0x3324201B),
  glassBorderBottom = Color(0x1424201B),
  isDark = false,
)

val MidnightPalette = EchoesPalette(
  canvas = Color(0xFF131417),
  card = Color(0xFF1B1D22),
  cardMuted = Color(0xFF22252C),
  ink = Color(0xFFEFECE6),
  inkMuted = Color(0xFF9A968E),
  accent = Color(0xFFD99B52),
  onAccent = Color(0xFF141311),
  dockGlass = Color(0xD91C1F26),
  glassSurface = Color(0xCC1C1F26),
  glassBorderTop = Color(0x28FFFFFF),
  glassBorderBottom = Color(0x0AFFFFFF),
  isDark = true,
)

val StonePalette = EchoesPalette(
  canvas = Color(0xFFF3F4F6),
  card = Color(0xFFFFFFFF),
  cardMuted = Color(0xFFE8EAEE),
  ink = Color(0xFF16181D),
  inkMuted = Color(0xFF666D7A),
  accent = Color(0xFF8F492C),
  onAccent = Color(0xFFFFFFFF),
  dockGlass = Color(0xE8FFFFFF),
  glassSurface = Color(0xD9FFFFFF),
  glassBorderTop = Color(0x2916181D),
  glassBorderBottom = Color(0x0F16181D),
  isDark = false,
)

val LocalEchoesPalette = staticCompositionLocalOf { PaperPalette }

val CoverPillTint = Color(0xFFE8B46D)

@Composable
fun themeSwatchColor(theme: ReadingTheme): Color = when (theme) {
  ReadingTheme.AUTO -> if (isSystemInDarkTheme()) MidnightPalette.canvas else PaperPalette.canvas
  ReadingTheme.PAPER -> PaperPalette.canvas
  ReadingTheme.MIDNIGHT -> MidnightPalette.canvas
  ReadingTheme.STONE -> StonePalette.canvas
}

@Composable
fun EchoesTheme(
  readingTheme: ReadingTheme = ReadingTheme.MIDNIGHT,
  content: @Composable () -> Unit,
) {
  val palette = when (readingTheme) {
    ReadingTheme.AUTO -> if (isSystemInDarkTheme()) MidnightPalette else PaperPalette
    ReadingTheme.PAPER -> PaperPalette
    ReadingTheme.MIDNIGHT -> MidnightPalette
    ReadingTheme.STONE -> StonePalette
  }

  val colorScheme = if (palette.isDark) {
    darkColorScheme(
      background = palette.canvas,
      surface = palette.card,
      surfaceVariant = palette.cardMuted,
      primary = palette.accent,
      onPrimary = palette.onAccent,
      onBackground = palette.ink,
      onSurface = palette.ink,
      outline = palette.inkMuted.copy(alpha = 0.38f),
    )
  } else {
    lightColorScheme(
      background = palette.canvas,
      surface = palette.card,
      surfaceVariant = palette.cardMuted,
      primary = palette.accent,
      onPrimary = palette.onAccent,
      onBackground = palette.ink,
      onSurface = palette.ink,
      outline = palette.inkMuted.copy(alpha = 0.38f),
    )
  }

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window
      if (window != null) {
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = !palette.isDark
        controller.isAppearanceLightNavigationBars = !palette.isDark
      }
    }
  }

  CompositionLocalProvider(LocalEchoesPalette provides palette) {
    MaterialTheme(colorScheme = colorScheme, content = content)
  }
}

object EchoesType {
  fun prose(fontSizeSp: Float): TextStyle = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = fontSizeSp.sp,
    lineHeight = (fontSizeSp * 1.68f).sp,
    fontWeight = FontWeight.Normal,
  )

  val titleSerif = TextStyle(
    fontFamily = FontFamily.Serif,
    fontSize = 22.sp,
    lineHeight = 28.sp,
    fontWeight = FontWeight.Bold,
    letterSpacing = (-0.3).sp,
  )
}

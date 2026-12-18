package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// --- Dark IDE Palette ---
val DarkBg = Color(0xFF0E141B)
val DarkSurface = Color(0xFF141C26)
val DarkSurfaceVariant = Color(0xFF1B2634)
val DarkGutterBg = Color(0xFF111922)
val DarkOutline = Color(0xFF283648)
val DarkPrimary = Color(0xFF2DD4BF)
val DarkOnPrimary = Color(0xFF052924)
val DarkPrimaryContainer = Color(0xFF123E3B)
val DarkOnPrimaryContainer = Color(0xFF99F6E4)
val DarkSecondary = Color(0xFFF2B866)
val DarkOnSecondary = Color(0xFF332000)
val DarkSecondaryContainer = Color(0xFF3A2B12)
val DarkOnSecondaryContainer = Color(0xFFFFDEA8)
val DarkOnSurface = Color(0xFFE6EDF3)
val DarkOnSurfaceVariant = Color(0xFF8FA1B3)
val DarkError = Color(0xFFF87171)

// --- High-Contrast Light Field Palette ---
val LightBg = Color(0xFFF8FAFC)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFEBF0F5)
val LightGutterBg = Color(0xFFEEF3F8)
val LightOutline = Color(0xFFCBD5E1)
val LightPrimary = Color(0xFF0F766E)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFCCFBF1)
val LightOnPrimaryContainer = Color(0xFF0F3D38)
val LightSecondary = Color(0xFFB45309)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFEF3C7)
val LightOnSecondaryContainer = Color(0xFF451A03)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)
val LightError = Color(0xFFDC2626)

@Immutable
data class SyntaxPalette(
  val codeBackground: Color,
  val gutterBackground: Color,
  val gutterDivider: Color,
  val lineNumber: Color,
  val activeLineBackground: Color,
  val foldBadgeBackground: Color,
  val foldBadgeText: Color,
  val keyword: Color,
  val instruction: Color,
  val userRoutine: Color,
  val comment: Color,
  val stringLiteral: Color,
  val numberLiteral: Color,
  val preprocessor: Color,
  val constant: Color,
  val operator: Color,
  val plainText: Color,
  val searchMatchBg: Color,
  val activeSearchMatchBg: Color,
  val loggerBadgeBg: Color,
  val loggerBadgeText: Color
)

val DarkSyntaxPalette = SyntaxPalette(
  codeBackground = DarkBg,
  gutterBackground = DarkGutterBg,
  gutterDivider = DarkOutline,
  lineNumber = Color(0xFF5D7185),
  activeLineBackground = Color(0xFF1A2636),
  foldBadgeBackground = Color(0xFF1F2E40),
  foldBadgeText = Color(0xFF7DD3FC),
  keyword = Color(0xFF56D4DD),
  instruction = Color(0xFFF2B866),
  userRoutine = Color(0xFFC084FC),
  comment = Color(0xFF6E8494),
  stringLiteral = Color(0xFF7EE787),
  numberLiteral = Color(0xFFA5D6FF),
  preprocessor = Color(0xFFFF7B72),
  constant = Color(0xFF79C0FF),
  operator = Color(0xFF94A3B8),
  plainText = DarkOnSurface,
  searchMatchBg = Color(0x55F2B866),
  activeSearchMatchBg = Color(0xAAEAB308),
  loggerBadgeBg = Color(0xFF134E4A),
  loggerBadgeText = Color(0xFF5EEAD4)
)

val LightSyntaxPalette = SyntaxPalette(
  codeBackground = LightBg,
  gutterBackground = LightGutterBg,
  gutterDivider = LightOutline,
  lineNumber = Color(0xFF64748B),
  activeLineBackground = Color(0xFFE2E8F0),
  foldBadgeBackground = Color(0xFFE0F2FE),
  foldBadgeText = Color(0xFF0369A1),
  keyword = Color(0xFF0369A1),
  instruction = Color(0xFFB45309),
  userRoutine = Color(0xFF7E22CE),
  comment = Color(0xFF526577),
  stringLiteral = Color(0xFF15803D),
  numberLiteral = Color(0xFF1D4ED8),
  preprocessor = Color(0xFFBE123C),
  constant = Color(0xFF0E7490),
  operator = Color(0xFF475569),
  plainText = LightOnSurface,
  searchMatchBg = Color(0x55F59E0B),
  activeSearchMatchBg = Color(0xAAFBBF24),
  loggerBadgeBg = Color(0xFFCCFBF1),
  loggerBadgeText = Color(0xFF0F766E)
)

val LocalSyntaxPalette = staticCompositionLocalOf { DarkSyntaxPalette }

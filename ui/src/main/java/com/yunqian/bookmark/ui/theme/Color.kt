package com.yunqian.bookmark.ui.theme

import androidx.compose.ui.graphics.Color

// ═══════════════════════════════════════════════════════════════
// Light Theme Colors
// ═══════════════════════════════════════════════════════════════

val SnowCanvas = Color(0xFFFAFAFA)
val PureSurface = Color(0xFFFFFFFF)
val CharcoalInk = Color(0xFF1C1C1E)
val MutedSteel = Color(0xFF7C7C82)
val WhisperBorder = Color(0xFFE5E5EA)
val FrostTint = Color(0xFFF2F2F7)

// Deep Blue Accent — single accent, saturation 72%
val DeepBlue = Color(0xFF1A56DB)
val DeepBlueLight = Color(0x1A1A56DB)  // 10% opacity
val DeepBlueContainer = Color(0x0D1A56DB) // 5% opacity

// Semantic Colors
val SuccessMoss = Color(0xFF34C759)
val WarningAmber = Color(0xFFFF9500)
val ErrorCoral = Color(0xFFFF3B30)

// ═══════════════════════════════════════════════════════════════
// Dark Theme Colors
// ═══════════════════════════════════════════════════════════════

val DeepCharcoal = Color(0xFF1C1C1E)
val ElevatedSurface = Color(0xFF2C2C2E)
val SnowText = Color(0xFFF2F2F7)
val MutedSilver = Color(0xFF636366)
val DimBorder = Color(0xFF3A3A3C)
val DarkTint = Color(0xFF2C2C2E)

val DeepBlueDark = Color(0xFF4B8BF5)
val DeepBlueGlow = Color(0x264B8BF5)  // 15% opacity

val SuccessBright = Color(0xFF30D158)
val WarningBright = Color(0xFFFFB340)
val ErrorBright = Color(0xFF696961)

// ═══════════════════════════════════════════════════════════════
// Legacy Colors (kept for backward compatibility during migration)
// ═══════════════════════════════════════════════════════════════

@Deprecated("Use DeepBlue instead", replaceWith = ReplaceWith("DeepBlue"))
val CopperAccent = DeepBlue
@Deprecated("Use DeepBlueDark instead", replaceWith = ReplaceWith("DeepBlueDark"))
val CopperAccentDark = DeepBlueDark
@Deprecated("Use MutedSteel instead", replaceWith = ReplaceWith("MutedSteel"))
val PurpleGrey80 = MutedSteel
@Deprecated("Use ErrorCoral instead", replaceWith = ReplaceWith("ErrorCoral"))
val Pink80 = ErrorCoral
@Deprecated("Use DeepBlue instead", replaceWith = ReplaceWith("DeepBlue"))
val Purple40 = DeepBlue
@Deprecated("Use MutedSteel instead", replaceWith = ReplaceWith("MutedSteel"))
val PurpleGrey40 = MutedSteel
@Deprecated("Use ErrorCoral instead", replaceWith = ReplaceWith("ErrorCoral"))
val Pink40 = ErrorCoral

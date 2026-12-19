package com.companionai.app.ui.theme

import androidx.compose.ui.graphics.Color

val StudioObsidian = Color(0xFF0B0E14)
val StudioSurface = Color(0xFF131822)
val StudioSurfaceElevated = Color(0xFF1A2230)
val StudioBorder = Color(0xFF263042)

val InkPrimary = Color(0xFFF4F6FA)
val InkSecondary = Color(0xFF96A3B8)
val InkMuted = Color(0xFF64728A)

val AccentCyan = Color(0xFF2BD4E0)
val AccentAmber = Color(0xFFF5A524)
val AccentCrimson = Color(0xFFEF476F)
val AccentEmerald = Color(0xFF2EC4B6)

fun parseHexColor(hex: String, fallback: Color = AccentCyan): Color = runCatching {
    Color(android.graphics.Color.parseColor(hex))
}.getOrDefault(fallback)

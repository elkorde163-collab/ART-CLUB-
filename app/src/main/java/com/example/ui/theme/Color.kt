package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// ART CLUB Luxury Dark Palette (Obsidian, Royal Purple & Metallic Gold)
val ObsidianBlack = Color(0xFF08050E)
val DeepVoid = Color(0xFF0E0818)
val DarkViolet = Color(0xFF150C26)
val PlumSurface = Color(0xFF1E1136)
val ElevatedViolet = Color(0xFF29174A)
val RoyalPurple = Color(0xFF6D28D9)
val VividPurple = Color(0xFF8B5CF6)
val SoftLavender = Color(0xFFD8B4FE)

val MetallicGold = Color(0xFFD4AF37)
val ChampagneGold = Color(0xFFF3E5AB)
val AntiqueGold = Color(0xFFA67C1E)
val WarmIvory = Color(0xFFF8F4EC)
val MutedLilac = Color(0xFFB8A9D0)
val HairlinePurple = Color(0xFF3A2463)

// ART CLUB Luxury Light Palette (Warm Alabaster, Pearl Cream, Royal Plum & Deep Gold)
val AlabasterLight = Color(0xFFFAF6EE)
val CreamSurface = Color(0xFFF2EADF)
val PearlCard = Color(0xFFFFFFFF)
val SoftSandContainer = Color(0xFFEBE1D0)
val DeepPlumText = Color(0xFF1E1035)
val MutedPlumText = Color(0xFF5D4B7A)
val DeepGoldAccent = Color(0xFF9C7212)
val LightHairlineGold = Color(0xFFD7C7A5)

// Semantic Status Tokens
val StatusEmerald = Color(0xFF16A34A)
val StatusAmber = Color(0xFFD97706)
val StatusCrimson = Color(0xFFDC2626)
val StatusCyan = Color(0xFF0284C7)

fun parseHexColor(hex: String?, fallback: Color): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

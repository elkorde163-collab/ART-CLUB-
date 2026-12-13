package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val ArtClubShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

data class LuxuryPalette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val cardStart: Color,
    val cardEnd: Color,
    val cardHighlightStart: Color,
    val cardHighlightEnd: Color,
    val goldAccent: Color,
    val headlineGold: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val borderHairline: Color,
    val topBarBg: Color,
    val navBarBg: Color,
    val bubbleMine: Color,
    val bubbleOther: Color
)

private val DarkLuxuryPalette = LuxuryPalette(
    isDark = true,
    background = ObsidianBlack,
    surface = DarkViolet,
    cardStart = PlumSurface,
    cardEnd = DarkViolet,
    cardHighlightStart = ElevatedViolet,
    cardHighlightEnd = DarkViolet,
    goldAccent = MetallicGold,
    headlineGold = ChampagneGold,
    textPrimary = WarmIvory,
    textSecondary = MutedLilac,
    borderHairline = HairlinePurple,
    topBarBg = ObsidianBlack.copy(alpha = 0.96f),
    navBarBg = DarkViolet,
    bubbleMine = RoyalPurple.copy(alpha = 0.35f),
    bubbleOther = PlumSurface
)

private val LightLuxuryPalette = LuxuryPalette(
    isDark = false,
    background = AlabasterLight,
    surface = CreamSurface,
    cardStart = PearlCard,
    cardEnd = CreamSurface,
    cardHighlightStart = Color(0xFFFFFBF2),
    cardHighlightEnd = SoftSandContainer,
    goldAccent = DeepGoldAccent,
    headlineGold = DeepPlumText,
    textPrimary = DeepPlumText,
    textSecondary = MutedPlumText,
    borderHairline = LightHairlineGold,
    topBarBg = AlabasterLight.copy(alpha = 0.97f),
    navBarBg = PearlCard,
    bubbleMine = RoyalPurple.copy(alpha = 0.14f),
    bubbleOther = PearlCard
)

val LocalLuxuryPalette = staticCompositionLocalOf { DarkLuxuryPalette }

val MaterialTheme.luxury: LuxuryPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalLuxuryPalette.current

@Composable
fun ArtClubTheme(
    darkTheme: Boolean = true,
    primaryAccentHex: String = "#D4AF37",
    secondaryAccentHex: String = "#6D28D9",
    content: @Composable () -> Unit
) {
    val goldAccent = parseHexColor(primaryAccentHex, MetallicGold)
    val purpleAccent = parseHexColor(secondaryAccentHex, RoyalPurple)

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = goldAccent,
            onPrimary = ObsidianBlack,
            primaryContainer = ElevatedViolet,
            onPrimaryContainer = ChampagneGold,
            secondary = purpleAccent,
            onSecondary = WarmIvory,
            secondaryContainer = PlumSurface,
            onSecondaryContainer = SoftLavender,
            tertiary = VividPurple,
            onTertiary = WarmIvory,
            background = ObsidianBlack,
            onBackground = WarmIvory,
            surface = DarkViolet,
            onSurface = WarmIvory,
            surfaceVariant = PlumSurface,
            onSurfaceVariant = MutedLilac,
            outline = HairlinePurple,
            outlineVariant = Color(0xFF2C1B4E),
            error = StatusCrimson,
            onError = WarmIvory
        )
    } else {
        lightColorScheme(
            primary = DeepGoldAccent,
            onPrimary = PearlCard,
            primaryContainer = SoftSandContainer,
            onPrimaryContainer = DeepPlumText,
            secondary = purpleAccent,
            onSecondary = PearlCard,
            secondaryContainer = Color(0xFFEDE9FE),
            onSecondaryContainer = DeepPlumText,
            tertiary = VividPurple,
            onTertiary = PearlCard,
            background = AlabasterLight,
            onBackground = DeepPlumText,
            surface = PearlCard,
            onSurface = DeepPlumText,
            surfaceVariant = CreamSurface,
            onSurfaceVariant = MutedPlumText,
            outline = LightHairlineGold,
            outlineVariant = Color(0xFFE5D8BC),
            error = StatusCrimson,
            onError = PearlCard
        )
    }

    val luxuryPalette = if (darkTheme) {
        DarkLuxuryPalette.copy(goldAccent = goldAccent)
    } else {
        LightLuxuryPalette
    }

    CompositionLocalProvider(LocalLuxuryPalette provides luxuryPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ArtClubTypography,
            shapes = ArtClubShapes,
            content = content
        )
    }
}

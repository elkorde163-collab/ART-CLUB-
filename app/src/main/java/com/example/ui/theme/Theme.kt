package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val ArtClubShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ArtClubTheme(
    primaryAccentHex: String = "#D4AF37",
    secondaryAccentHex: String = "#6D28D9",
    content: @Composable () -> Unit
) {
    val goldAccent = parseHexColor(primaryAccentHex, MetallicGold)
    val purpleAccent = parseHexColor(secondaryAccentHex, RoyalPurple)

    val colorScheme = darkColorScheme(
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = ArtClubTypography,
        shapes = ArtClubShapes,
        content = content
    )
}

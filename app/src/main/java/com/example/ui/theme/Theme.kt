package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val PdflyLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = BlushContainer,
    onPrimaryContainer = CrimsonDeep,
    secondary = CoralAccent,
    onSecondary = Color.White,
    secondaryContainer = CoralSoft,
    onSecondaryContainer = Color(0xFF7D2414),
    tertiary = ToolBlue,
    onTertiary = Color.White,
    tertiaryContainer = ToolBlueSoft,
    onTertiaryContainer = Color(0xFF173B8F),
    background = PaperCanvas,
    onBackground = InkPrimary,
    surface = PaperSurface,
    onSurface = InkPrimary,
    surfaceVariant = PaperSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = PaperOutline,
    outlineVariant = Color(0xFFEDE4DF),
    error = StatusDanger,
    onError = Color.White,
)

private val PdflyDarkColorScheme = darkColorScheme(
    primary = CrimsonDarkPrimary,
    onPrimary = Color(0xFF470818),
    primaryContainer = CrimsonDarkContainer,
    onPrimaryContainer = Color(0xFFFFD9DF),
    secondary = Color(0xFFFFA18F),
    onSecondary = Color(0xFF4F160C),
    secondaryContainer = Color(0xFF5D271C),
    onSecondaryContainer = Color(0xFFFFDCD5),
    tertiary = Color(0xFF93B4FF),
    onTertiary = Color(0xFF0A286E),
    tertiaryContainer = Color(0xFF183675),
    onTertiaryContainer = Color(0xFFD8E5FF),
    background = DarkCanvas,
    onBackground = DarkInkPrimary,
    surface = DarkSurface,
    onSurface = DarkInkPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkSecondary,
    outline = DarkOutline,
    outlineVariant = Color(0xFF312829),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

val PdflyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun PdflyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) PdflyDarkColorScheme else PdflyLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = PdflyTypography,
        shapes = PdflyShapes,
        content = content,
    )
}

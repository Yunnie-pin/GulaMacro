package id.gulamacro.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.gulamacro.data.PaletteChoice

internal val LightColors = lightColorScheme(
    primary = TealDark,
    onPrimary = Color.White,
    primaryContainer = TealBackground,
    onPrimaryContainer = TealDark,
    secondary = Gold,
    onSecondary = Ink,
    secondaryContainer = GoldLight,
    onSecondaryContainer = Ink,
    tertiary = Coral,
    onTertiary = Color.White,
    background = SurfaceBase,
    onBackground = Ink,
    surface = SurfaceCard,
    onSurface = Ink,
    surfaceVariant = Cream,
    onSurfaceVariant = Ink,
    surfaceContainerLowest = SurfaceCard,
    surfaceContainerLow = SurfaceCard,
    surfaceContainer = SurfaceCard,
    surfaceContainerHigh = SurfaceCard,
    surfaceContainerHighest = TealBackground,
    inverseSurface = Ink,
    inverseOnSurface = SurfaceBase,
    inversePrimary = Gold,
    outline = Outline,
    outlineVariant = OutlineLight,
    error = ErrorRed,
    onError = Color.White,
)

internal val DarkColors = darkColorScheme(
    primary = TealLight,
    onPrimary = NightBase,
    primaryContainer = NightTeal,
    onPrimaryContainer = TealLight,
    secondary = Gold,
    onSecondary = Ink,
    secondaryContainer = NightGold,
    onSecondaryContainer = GoldLight,
    tertiary = Coral,
    onTertiary = NightBase,
    background = NightBase,
    onBackground = NightText,
    surface = NightCard,
    onSurface = NightText,
    surfaceVariant = NightField,
    onSurfaceVariant = NightText,
    surfaceContainerLowest = NightCard,
    surfaceContainerLow = NightCard,
    // Menus open on top of cards, and shadows do not show in the dark.
    surfaceContainer = NightField,
    surfaceContainerHigh = NightCard,
    surfaceContainerHighest = NightField,
    inverseSurface = SurfaceBase,
    inverseOnSurface = Ink,
    inversePrimary = TealDark,
    outline = NightOutline,
    outlineVariant = NightOutlineSoft,
    error = NightError,
    onError = NightBase,
)

/** For details that matter less than the text around them. */
internal val ColorScheme.muted: Color get() = onSurface.copy(alpha = 0.7f)

/** Background and text of the header. A large area of the dark theme's light primary color would glare at night. */
internal fun ColorScheme.headerColors(dark: Boolean): Pair<Color, Color> =
    if (dark) primaryContainer to onSurface else primary to onPrimary

private fun headline(size: Int, spacing: Int, weight: FontWeight = FontWeight.ExtraBold) =
    TextStyle(fontSize = size.sp, letterSpacing = spacing.sp, fontWeight = weight)

private fun body(size: Int) = TextStyle(fontSize = size.sp, fontWeight = FontWeight.Medium)

private val GulaTypography = Typography(
    displaySmall = headline(size = 36, spacing = 2),
    headlineMedium = headline(size = 24, spacing = 2),
    headlineSmall = headline(size = 18, spacing = 1),
    titleLarge = headline(size = 18, spacing = 1),
    titleMedium = headline(size = 16, spacing = 0, weight = FontWeight.Bold),
    bodyLarge = body(14),
    bodyMedium = body(14),
    bodySmall = body(12),
    labelMedium = body(12),
    labelSmall = body(10),
)

private val GulaShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp),
)

@Composable
fun GulaTheme(palette: PaletteChoice, content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = remember(palette, dark) { colorsOf(palette, dark) },
        typography = GulaTypography,
        shapes = GulaShapes,
        content = content,
    )
}

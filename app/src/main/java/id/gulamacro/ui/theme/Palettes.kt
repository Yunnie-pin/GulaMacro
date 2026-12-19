package id.gulamacro.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import id.gulamacro.data.PaletteChoice

/** [main] colors text, icons and surfaces; [accent] colors buttons and highlights. */
internal class Palette(val main: Color, val accent: Color)

/** Null for the app's own colors. */
internal val PaletteChoice.palette: Palette?
    get() = when (this) {
        PaletteChoice.GULA -> null
        PaletteChoice.HOLOGRAM -> Palette(Color(0xFF2F8FA8), Color(0xFF8EE08F))
        PaletteChoice.BRASS -> Palette(Color(0xFF7C9440), Color(0xFFDDA94A))
        PaletteChoice.SAKURA -> Palette(Color(0xFFD9607C), Color(0xFFFFB3C7))
        PaletteChoice.LOLLIPOP -> Palette(Color(0xFF5B62C8), Color(0xFFFFA070))
        PaletteChoice.NEON -> Palette(Color(0xFF4F46C8), Color(0xFFE6F03C))
        PaletteChoice.CLASSIC -> Palette(Color(0xFF39C5BB), Color(0xFFFF8FB8))
        PaletteChoice.ARCADE -> Palette(Color(0xFFE23FAE), Color(0xFF5AD3F2))
        PaletteChoice.ROSE -> Palette(Color(0xFF5A4BA8), Color(0xFFFF7F95))
        PaletteChoice.MIDNIGHT -> Palette(Color(0xFF7B4FD0), Color(0xFFCDB2F7))
        PaletteChoice.MINT_CHOCOLATE -> Palette(Color(0xFF6FB8A0), Color(0xFF8A4B32))
        PaletteChoice.SPARKLER -> Palette(Color(0xFF4A5FA8), Color(0xFFFFA347))
        PaletteChoice.SPECTRUM -> Palette(Color(0xFF5E8A5A), Color(0xFFC79BFA))
        PaletteChoice.LUCKY_CAT -> Palette(Color(0xFF1F9D6B), Color(0xFFFF8560))
        PaletteChoice.VAMPIRE -> Palette(Color(0xFF6B8A80), Color(0xFFF291A6))
        PaletteChoice.BUBBLEGUM -> Palette(Color(0xFF2A9D94), Color(0xFFFBA6DC))
        PaletteChoice.PAINT -> Palette(Color(0xFF5AA9B8), Color(0xFFB02CA8))
    }

internal fun colorsOf(choice: PaletteChoice, dark: Boolean): ColorScheme {
    val palette = choice.palette
    return when {
        palette == null -> if (dark) DarkColors else LightColors
        dark -> darkColorsOf(palette)
        else -> lightColorsOf(palette)
    }
}

private fun lightColorsOf(palette: Palette): ColorScheme {
    val background = lerp(Color.White, palette.main, 0.08f)
    val tile = lerp(Color.White, palette.main, 0.14f)
    val field = lerp(Color.White, palette.accent, 0.12f)
    val primary = palette.main.readableOn(listOf(background, tile, field), toward = Ink)
    return LightColors.copy(
        primary = primary,
        primaryContainer = tile,
        onPrimaryContainer = primary,
        secondary = palette.accent,
        onSecondary = textOn(palette.accent),
        secondaryContainer = lerp(Color.White, palette.accent, 0.4f),
        background = background,
        surfaceVariant = field,
        surfaceContainerHighest = tile,
        outline = lerp(palette.main, Color.Gray, 0.5f).readableOn(listOf(background, field), toward = Ink, minimum = VISIBLE),
        outlineVariant = lerp(Color.White, palette.main, 0.4f),
        inverseOnSurface = background,
        inversePrimary = palette.accent.readableOn(listOf(Ink), toward = Color.White),
    )
}

private fun darkColorsOf(palette: Palette): ColorScheme {
    fun night(strength: Float) = lerp(NightNeutral, palette.main, strength)
    val background = night(0.04f)
    val card = night(0.1f)
    val field = night(0.18f)
    val tile = night(0.24f)
    val chip = lerp(NightNeutral, palette.accent, 0.3f)
    val primary = palette.main.readableOn(listOf(background, card, field, tile), toward = Color.White)
    return DarkColors.copy(
        primary = primary,
        onPrimary = background,
        primaryContainer = tile,
        onPrimaryContainer = primary,
        secondary = palette.accent,
        onSecondary = textOn(palette.accent),
        secondaryContainer = chip,
        onSecondaryContainer = palette.accent.readableOn(listOf(chip), toward = Color.White),
        background = background,
        surface = card,
        surfaceVariant = field,
        surfaceContainerLowest = card,
        surfaceContainerLow = card,
        surfaceContainer = field,
        surfaceContainerHigh = card,
        surfaceContainerHighest = field,
        outline = lerp(palette.main, Color.Gray, 0.5f).readableOn(listOf(background, card, field), toward = Color.White, minimum = VISIBLE),
        outlineVariant = night(0.4f),
        inversePrimary = palette.main.readableOn(listOf(SurfaceBase), toward = Ink),
    )
}

/** WCAG contrast, from 1 (the same) to 21 (black on white). */
internal fun contrast(a: Color, b: Color): Float {
    val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
    return (light + 0.05f) / (dark + 0.05f)
}

private fun textOn(back: Color) = listOf(Ink, Color.White).maxBy { contrast(it, back) }

/** This color, moved [toward] another only as far as the [minimum] contrast needs. */
private fun Color.readableOn(backs: List<Color>, toward: Color, minimum: Float = READABLE): Color =
    (0..STEPS).map { lerp(this, toward, it / STEPS.toFloat()) }
        .first { color -> backs.all { contrast(color, it) >= minimum } }

private const val STEPS = 20

// A little above WCAG AA: 4.5 for text, 3 for lines.
private const val READABLE = 4.6f
private const val VISIBLE = 3.1f

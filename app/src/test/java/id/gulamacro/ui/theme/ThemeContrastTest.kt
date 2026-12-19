package id.gulamacro.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import id.gulamacro.data.PaletteChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA: 4.5:1 for text, 3:1 for lines that show where a control is. */
class ThemeContrastTest {

    private fun assertContrast(name: String, minimum: Float, front: Color, backs: List<Color>) = backs.forEach {
        val actual = contrast(front, it)
        assertTrue("$name: $actual is below $minimum", actual >= minimum)
    }

    private fun assertReadable(theme: String, colors: ColorScheme, dark: Boolean) = with(colors) {
        assertContrast("$theme text", 4.5f, onSurface, listOf(surface, background, surfaceVariant))
        assertContrast("$theme muted text", 4.5f, muted.compositeOver(surface), listOf(surface))
        assertContrast("$theme primary text", 4.5f, primary, listOf(surface, background, surfaceVariant))
        assertContrast("$theme error text", 4.5f, error, listOf(surface, surfaceVariant))
        assertContrast("$theme icon tile", 4.5f, onPrimaryContainer, listOf(primaryContainer))
        assertContrast("$theme switch", 4.5f, onPrimary, listOf(primary))
        assertContrast("$theme gold button", 4.5f, onSecondary, listOf(secondary))
        assertContrast("$theme selected chip", 4.5f, onSecondaryContainer, listOf(secondaryContainer))
        assertContrast("$theme snackbar", 4.5f, inverseOnSurface, listOf(inverseSurface))
        assertContrast("$theme snackbar action", 4.5f, inversePrimary, listOf(inverseSurface))
        headerColors(dark).let { (back, text) -> assertContrast("$theme header", 4.5f, text, listOf(back)) }
        assertContrast("$theme outline", 3f, outline, listOf(surface, background, surfaceVariant))
    }

    @Test
    fun `text on any header picture is readable`() =
        assertContrast("picture", 4.5f, Color.White, listOf(PictureShade.compositeOver(Color.White), PictureShade.compositeOver(Color.Black)))

    @Test
    fun `contrast runs from 1 to 21`() {
        assertEquals(1f, contrast(Color.White, Color.White), 0.01f)
        assertEquals(21f, contrast(Color.Black, Color.White), 0.01f)
    }

    @Test
    fun `every palette is readable in the light`() = PaletteChoice.entries.forEach {
        assertReadable("light $it", colorsOf(it, dark = false), dark = false)
    }

    @Test
    fun `every palette is readable in the dark`() = PaletteChoice.entries.forEach {
        assertReadable("dark $it", colorsOf(it, dark = true), dark = true)
    }

    @Test
    fun `menus stand out from cards in the dark`() = PaletteChoice.entries.forEach {
        val colors = colorsOf(it, dark = true)
        assertNotEquals(colors.surface, colors.surfaceContainer)
    }

    @Test
    fun `lines follow the palette`() = PaletteChoice.entries.filter { it != PaletteChoice.GULA }.forEach {
        val light = colorsOf(it, dark = false)
        val dark = colorsOf(it, dark = true)
        assertNotEquals("light $it", LightColors.outline to LightColors.outlineVariant, light.outline to light.outlineVariant)
        assertNotEquals("dark $it", DarkColors.outline to DarkColors.outlineVariant, dark.outline to dark.outlineVariant)
    }

    @Test
    fun `no two palettes look the same`() {
        val looks = PaletteChoice.entries.map { colorsOf(it, dark = false) }.map { it.primary to it.secondary }
        assertEquals(looks.size, looks.toSet().size)
    }
}

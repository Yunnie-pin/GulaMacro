package id.gulamacro.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** WCAG AA: 4.5:1 for text, 3:1 for lines that show where a control is. */
class ThemeContrastTest {

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }

    private fun assertContrast(name: String, minimum: Float, front: Color, backs: List<Color>) = backs.forEach {
        val actual = contrast(front, it)
        assertTrue("$name: $actual is below $minimum", actual >= minimum)
    }

    private fun assertReadable(theme: String, colors: ColorScheme) = with(colors) {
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
        assertContrast("$theme outline", 3f, outline, listOf(surface, background, surfaceVariant))
    }

    @Test
    fun `light theme is readable`() = assertReadable("light", LightColors)

    @Test
    fun `menus stand out from cards in the dark`() = assertNotEquals(DarkColors.surface, DarkColors.surfaceContainer)

    @Test
    fun `dark theme is readable`() = assertReadable("dark", DarkColors)
}

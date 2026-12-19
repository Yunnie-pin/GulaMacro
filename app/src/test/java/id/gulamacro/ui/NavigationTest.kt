package id.gulamacro.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationTest {

    @Test
    fun `every screen survives encoding`() {
        val screens = listOf(
            Screen.Macros,
            Screen.Log,
            Screen.Settings,
            Screen.Permissions,
            Screen.Ai,
            Screen.QuickRun,
            Screen.Variables,
            Screen.Editor(null),
            Screen.Editor("2f1c-uuid"),
            Screen.Template(3),
            Screen.Pasted("{\n  \"name\": \"template:1\"\n}"),
        )

        assertEquals(screens, screens.map { Screen.decode(it.encode()) })
    }
}

package id.gulamacro.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "settings.json")

    @Test
    fun `follows the phone until a theme is chosen`() {
        assertEquals(Settings(ThemeChoice.PHONE), SettingsStore(file).settings.value)
    }

    @Test
    fun `every theme is saved and reloaded`() = ThemeChoice.entries.forEach { theme ->
        SettingsStore(file).setTheme(theme)

        assertEquals(Settings(theme), SettingsStore(file).settings.value)
    }

    @Test
    fun `pausing is saved and keeps the theme`() {
        SettingsStore(file).apply {
            setTheme(ThemeChoice.DARK)
            setPaused(true)
        }

        assertEquals(Settings(ThemeChoice.DARK, paused = true), SettingsStore(file).settings.value)
    }

    @Test
    fun `an unreadable file or an unknown theme gives the defaults`() = listOf("{broken", """{"theme":"sepia"}""").forEach {
        file.writeText(it)

        assertEquals(it, Settings(), SettingsStore(file).settings.value)
    }
}

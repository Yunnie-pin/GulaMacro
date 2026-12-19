package id.gulamacro.data

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ThemeChoice {
    @SerialName("phone")
    PHONE,

    @SerialName("light")
    LIGHT,

    @SerialName("dark")
    DARK,
}

/** The colors of the app; each one has a light and a dark version. */
@Serializable
enum class PaletteChoice {
    GULA,
    HOLOGRAM,
    BRASS,
    SAKURA,
    LOLLIPOP,
    NEON,
    CLASSIC,
    ARCADE,
    ROSE,
    MIDNIGHT,
    MINT_CHOCOLATE,
    SPARKLER,
    SPECTRUM,
    LUCKY_CAT,
    VAMPIRE,
    BUBBLEGUM,
    PAINT,
}

/** What the header of the macro list looks like. */
@Serializable
enum class HeaderChoice { PLAIN, PICTURE, HIDDEN }

/** Choices for the whole app. The language is not here: Android keeps it. */
@Serializable
data class Settings(
    val theme: ThemeChoice = ThemeChoice.PHONE,
    val paused: Boolean = false,
    val palette: PaletteChoice = PaletteChoice.GULA,
    val header: HeaderChoice = HeaderChoice.PLAIN,
)

class SettingsStore(private val file: File) {

    private val state = MutableStateFlow(load())
    val settings: StateFlow<Settings> = state.asStateFlow()

    fun setTheme(theme: ThemeChoice) = update { it.copy(theme = theme) }

    fun setPalette(palette: PaletteChoice) = update { it.copy(palette = palette) }

    fun setHeader(header: HeaderChoice) = update { it.copy(header = header) }

    /** Stops every trigger without touching the macros' own switches. */
    fun setPaused(paused: Boolean) = update { it.copy(paused = paused) }

    @Synchronized
    private fun update(change: (Settings) -> Settings) {
        val updated = change(state.value)
        file.writeTextAtomically(StorageJson.encodeToString(Settings.serializer(), updated))
        state.value = updated
    }

    // Settings take seconds to redo, so an unreadable file simply gives the defaults.
    private fun load(): Settings {
        if (!file.exists()) return Settings()
        return try {
            StorageJson.decodeFromString(Settings.serializer(), file.readText())
        } catch (e: IllegalArgumentException) {
            Settings()
        }
    }
}

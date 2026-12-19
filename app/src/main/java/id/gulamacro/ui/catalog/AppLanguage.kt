package id.gulamacro.ui.catalog

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import id.gulamacro.R
import java.util.Locale

/** The languages of the app. Android 13 and newer keep the choice per app, for notifications and tiles as well. */
enum class AppLanguage(private val tag: String, @StringRes val label: Int) {
    PHONE("", R.string.follow_phone),
    ENGLISH("en", R.string.language_english),
    INDONESIAN("id", R.string.language_indonesian),
    ;

    /** Android recreates the screen by itself afterwards. */
    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun apply(context: Context) {
        context.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(tag)
    }

    companion object {
        @RequiresApi(Build.VERSION_CODES.TIRAMISU)
        fun current(context: Context): AppLanguage {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            return if (locales.isEmpty) PHONE else of(locales[0])
        }

        // Compared as locales because Java has two codes for Indonesian, "in" and "id".
        fun of(locale: Locale): AppLanguage =
            entries.firstOrNull { it != PHONE && Locale.forLanguageTag(it.tag).language == locale.language } ?: PHONE
    }
}

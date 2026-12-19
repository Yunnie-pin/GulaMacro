package id.gulamacro.ui.catalog

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {

    @Test
    fun `finds the language whatever the region or the code for Indonesian`() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.of(Locale.UK))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.of(Locale.forLanguageTag("id-ID")))
        assertEquals(AppLanguage.INDONESIAN, AppLanguage.of(Locale("in")))
        assertEquals(AppLanguage.PHONE, AppLanguage.of(Locale.FRENCH))
    }
}

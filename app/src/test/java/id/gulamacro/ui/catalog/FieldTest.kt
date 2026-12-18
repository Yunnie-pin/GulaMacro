package id.gulamacro.ui.catalog

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FieldTest {

    @Test
    fun `required text needs a value, optional text does not`() {
        assertFalse(Field.Text("title", 0).isValid(" "))
        assertTrue(Field.Text("title", 0).isValid("Hello"))
        assertTrue(Field.Text("text", 0, optional = true).isValid(null))
    }

    @Test
    fun `number must be in range`() {
        val field = Field.Number("percent", 0, 0..100)

        assertTrue(field.isValid("100"))
        assertFalse(field.isValid("101"))
        assertFalse(field.isValid("abc"))
        assertFalse(field.isValid(null))
    }

    @Test
    fun `a duration is stored in milliseconds within its range`() {
        val field = Field.Duration("millis", 0, 0..3_600_000)

        assertTrue(field.isValid("3600000"))
        assertFalse(field.isValid("3660000"))
        assertFalse(field.isValid("99999999999999"))
        assertFalse(field.isValid("soon"))
    }

    @Test
    fun `options accept only listed values`() {
        val field = Field.Options("state", 0, listOf(Choice("on", 0), Choice("off", 0)))

        assertTrue(field.isValid("on"))
        assertFalse(field.isValid("maybe"))
    }

    @Test
    fun `time must look like HH-mm`() {
        assertTrue(Field.Time("time", 0).isValid("07:30"))
        assertFalse(Field.Time("time", 0).isValid("7.30"))
    }

    @Test
    fun `days are optional but must be known when given`() {
        val field = Field.Days("days", 0)

        assertTrue(field.isValid(null))
        assertTrue(field.isValid("MON,FRI"))
        assertFalse(field.isValid("FUNDAY"))
    }

    @Test
    fun `a place needs coordinates, other values from the phone are free text`() {
        val place = Field.FromDevice("place", 0, DeviceValue.CURRENT_PLACE)

        assertTrue(place.isValid("-6.2088, 106.8456"))
        assertFalse(place.isValid("Jakarta"))
        assertTrue(Field.FromDevice("ssid", 0, DeviceValue.CURRENT_WIFI).isValid("Home 5G"))
        assertFalse(Field.FromDevice("ssid", 0, DeviceValue.CURRENT_WIFI).isValid(""))
    }

    @Test
    fun `variable names use letters, digits and underscores`() {
        val field = Field.Variable("name", 0)

        assertTrue(field.isValid("door_count2"))
        assertFalse(field.isValid("2doors"))
        assertFalse(field.isValid("door count"))
        assertFalse(field.isValid("trigger.percent"))
        assertFalse(field.isValid(null))
    }

    @Test
    fun `app needs a package name`() {
        val field = Field.App("package", 0)

        assertTrue(field.isValid("com.android.chrome"))
        assertTrue(field.isValid("org.example_app.v2"))
        assertFalse(field.isValid("chrome"))
        assertFalse(field.isValid("com..chrome"))
        assertFalse(field.isValid("1com.app"))
        assertFalse(field.isValid(null))
    }
}

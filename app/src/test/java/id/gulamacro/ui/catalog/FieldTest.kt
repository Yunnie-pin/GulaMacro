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

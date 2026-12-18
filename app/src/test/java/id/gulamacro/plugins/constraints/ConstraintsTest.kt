package id.gulamacro.plugins.constraints

import id.gulamacro.core.model.ConstraintConfig
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek.SUNDAY
import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ConstraintsTest {

    private fun timeRange(at: String, from: String, to: String) =
        TimeRangeConstraint { LocalTime.parse(at) }
            .isSatisfied(ConstraintConfig("time_range", mapOf("from" to from, "to" to to)))

    @Test
    fun `time range within one day`() {
        assertTrue(timeRange(at = "09:00", from = "08:00", to = "17:00"))
        assertTrue(timeRange(at = "08:00", from = "08:00", to = "17:00"))
        assertFalse(timeRange(at = "17:00", from = "08:00", to = "17:00"))
        assertFalse(timeRange(at = "07:59", from = "08:00", to = "17:00"))
    }

    @Test
    fun `time range crossing midnight`() {
        assertTrue(timeRange(at = "23:30", from = "22:00", to = "06:00"))
        assertTrue(timeRange(at = "05:59", from = "22:00", to = "06:00"))
        assertFalse(timeRange(at = "06:00", from = "22:00", to = "06:00"))
        assertFalse(timeRange(at = "12:00", from = "22:00", to = "06:00"))
    }

    @Test
    fun `day of week`() {
        val weekdays = ConstraintConfig("day_of_week", mapOf("days" to "MON,TUE,WED,THU,FRI"))

        assertTrue(DayOfWeekConstraint { MONDAY }.isSatisfied(weekdays))
        assertFalse(DayOfWeekConstraint { SUNDAY }.isSatisfied(weekdays))
    }

    @Test
    fun `battery level`() {
        val below20 = ConstraintConfig("battery_level", mapOf("op" to "below", "percent" to "20"))

        assertTrue(BatteryLevelConstraint { 15 }.isSatisfied(below20))
        assertFalse(BatteryLevelConstraint { 50 }.isSatisfied(below20))
    }

    private fun variable(actual: String?, op: String, value: String): Boolean {
        val variables = if (actual == null) emptyMap() else mapOf("count" to actual)
        return VariableConstraint { variables }
            .isSatisfied(ConstraintConfig("variable", mapOf("name" to "count", "op" to op, "value" to value)))
    }

    @Test
    fun `variable compares numbers as numbers and the rest as text`() {
        assertTrue(variable("10", "greater", "9"))
        assertTrue(variable("9", "less", "10"))
        assertTrue(variable("1.0", "equals", "1"))
        assertTrue(variable("home", "equals", "home"))
        assertTrue(variable("home", "not_equals", "work"))
        assertFalse(variable("5", "greater", "5"))
    }

    @Test
    fun `a variable never set counts as zero and as empty`() {
        assertTrue(variable(null, "equals", "0"))
        assertTrue(variable(null, "equals", ""))
        assertTrue(variable(null, "less", "1"))
        assertFalse(variable(null, "equals", "home"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `text cannot be greater than a number`() {
        variable("home", "greater", "1")
    }

    @Test
    fun `charging state`() {
        val charging = ConstraintConfig("charging_state", mapOf("state" to "charging"))
        val discharging = ConstraintConfig("charging_state", mapOf("state" to "discharging"))

        assertTrue(ChargingStateConstraint { true }.isSatisfied(charging))
        assertFalse(ChargingStateConstraint { false }.isSatisfied(charging))
        assertTrue(ChargingStateConstraint { false }.isSatisfied(discharging))
    }
}

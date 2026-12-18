package id.gulamacro.core.plugin

import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeParseException

// Invalid params throw IllegalArgumentException; the engine reports it as a failed run.

fun Map<String, String>.requireString(key: String): String =
    this[key]?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("Missing '$key'")

fun Map<String, String>.requireInt(key: String, range: IntRange): Int {
    val value = requireString(key).toIntOrNull()
    require(value != null && value in range) { "'$key' must be a number in $range" }
    return value
}

fun Map<String, String>.requireOneOf(key: String, options: Set<String>): String {
    val value = requireString(key)
    require(value in options) { "'$key' must be one of $options" }
    return value
}

private val VARIABLE_NAME = Regex("[A-Za-z_][A-Za-z0-9_]*")

/** Letters, digits and underscores, so a name always works inside "{name}" and never clashes with "{trigger.x}". */
fun Map<String, String>.requireVariableName(key: String): String {
    val name = requireString(key)
    require(VARIABLE_NAME.matches(name)) { "'$key' may only use letters, digits and _" }
    return name
}

/** Parses lines such as "name: value"; blank lines are skipped and a missing param is an empty list. */
fun Map<String, String>.requirePairs(key: String, separator: Char): List<Pair<String, String>> =
    this[key].orEmpty().lines().filter { it.isNotBlank() }.map { line ->
        val name = line.substringBefore(separator, "").trim()
        require(name.isNotEmpty()) { "Every line of '$key' must look like name${separator}value" }
        name to line.substringAfter(separator).trim()
    }

data class Place(val latitude: Double, val longitude: Double)

/** Parses "latitude,longitude", the format map apps copy. */
fun Map<String, String>.requirePlace(key: String): Place {
    val numbers = requireString(key).split(',').map { it.trim().toDoubleOrNull() }
    val latitude = numbers.first()
    val longitude = numbers.last()
    require(numbers.size == 2 && latitude != null && longitude != null && latitude in -90.0..90.0 && longitude in -180.0..180.0) {
        "'$key' must look like -6.2088,106.8456"
    }
    return Place(latitude, longitude)
}

/** Parses "HH:mm". */
fun Map<String, String>.requireTime(key: String): LocalTime = try {
    LocalTime.parse(requireString(key))
} catch (e: DateTimeParseException) {
    throw IllegalArgumentException("'$key' must look like 07:30", e)
}

/** Parses "MON,TUE,..."; a missing value means every day. */
fun Map<String, String>.days(key: String = "days"): Set<DayOfWeek> {
    val tokens = this[key]?.split(',')?.map { it.trim().uppercase() }?.filter { it.isNotEmpty() }
    if (tokens.isNullOrEmpty()) return DayOfWeek.entries.toSet()
    return tokens.map { token ->
        DayOfWeek.entries.firstOrNull { token.length == 3 && it.name.startsWith(token) }
            ?: throw IllegalArgumentException("Unknown day '$token'")
    }.toSet()
}

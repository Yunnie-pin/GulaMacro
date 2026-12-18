package id.gulamacro.data

import kotlinx.serialization.json.Json

// Unknown keys are ignored so files written by a newer app version still load after a downgrade.
internal val StorageJson = Json { ignoreUnknownKeys = true }

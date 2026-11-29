package com.salahview.core.settings

import kotlinx.serialization.json.Json

/** JSON encoding of [SalahSettings], tolerant of unknown/invalid fields. */
object SettingsCodec {
    val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        encodeDefaults = true
        isLenient = false
        explicitNulls = false
        prettyPrint = true
    }

    fun encode(settings: SalahSettings): String = json.encodeToString(SalahSettings.serializer(), settings)

    /** Decodes and sanitizes; returns null only if the text is not a JSON object at all. */
    fun decodeOrNull(text: String): SalahSettings? = try {
        SettingsValidator.sanitize(json.decodeFromString(SalahSettings.serializer(), text))
    } catch (_: Exception) {
        null
    }
}

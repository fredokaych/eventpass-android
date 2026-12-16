package com.fredokaych.eventpass.util

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

/**
 * Reads and writes the text encoded in a ticket's QR code.
 *
 * The code is a small JSON document so that a ticket can never be presented
 * for the wrong event: {"ticket":"<uuid>","event":"<uuid>"}. Codes that are a
 * bare UUID (for example from an older build or a printed list) are still
 * accepted; the event is then the one the organiser selected in the app.
 */
object QrPayload {
    data class Parsed(val ticketCode: String, val eventId: String?)

    private val json = Json { ignoreUnknownKeys = true }
    private val uuidPattern = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    fun encode(ticketCode: String, eventId: String): String = buildJsonObject {
        put("ticket", JsonPrimitive(ticketCode))
        put("event", JsonPrimitive(eventId))
    }.toString()

    fun decode(text: String): Parsed? {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return null
        val element = runCatching { json.parseToJsonElement(trimmed) }.getOrNull()
        if (element is JsonObject) {
            val ticket = element.string("ticket")?.takeIf(::isUuid)
            val event = element.string("event")?.takeIf(::isUuid)
            if (ticket != null) return Parsed(ticket, event)
        }
        if (isUuid(trimmed)) return Parsed(trimmed, null)
        return null
    }

    fun isUuid(value: String): Boolean = uuidPattern.matches(value)

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.content
}

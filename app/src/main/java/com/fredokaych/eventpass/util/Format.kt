package com.fredokaych.eventpass.util

import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.exceptions.RestException
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The human-readable text of a REST error. The SDK stores the server's
 * "message" field as the description and its short error code separately.
 */
fun RestException.serverMessage(): String? =
    listOf(description, message, error).firstOrNull { !it.isNullOrBlank() }

/** Turns library exceptions into one short sentence that is safe to show. */
fun Throwable.toUserMessage(): String = when {
    this is HttpRequestException -> NO_CONNECTION
    else -> userMessage(
        serverText = (this as? RestException)?.serverMessage() ?: message.orEmpty(),
        // Messages from the database and our own checks are written for users;
        // anything else (library internals) gets the generic sentence.
        writtenForUser = this is RestException || this is IllegalStateException,
    )
}

const val NO_CONNECTION = "No connection. Check your internet and try again."

internal fun userMessage(serverText: String, writtenForUser: Boolean): String {
    val lower = serverText.lowercase(Locale.ROOT)
    return when {
        lower.contains("invalid login credentials") -> "Wrong email or password."
        lower.contains("email_not_confirmed") || lower.contains("email not confirmed") ->
            "Please confirm your email address first. Check your inbox."
        lower.contains("user already registered") -> "An account with this email already exists. Log in instead."
        lower.contains("password should be at least") -> "Password must be at least 6 characters."
        lower.contains("rate limit") || lower.contains("too many") -> "Too many attempts. Wait a minute and try again."
        lower.contains("network") || lower.contains("failed to connect") -> NO_CONNECTION
        serverText.isNotBlank() && writtenForUser -> serverText
        else -> "Something went wrong. Please try again."
    }
}

/** For example "Sun, 14 Mar 2027 · 12:00 PM". */
private const val displayPattern = "EEE, d MMM yyyy · h:mm a"

/**
 * Formats the ISO-8601 timestamp stored by Postgres (for example
 * "2027-03-14T09:00:00+00:00") in the device's time zone. Returns null when
 * the value is empty or cannot be parsed.
 */
fun formatTimestamp(value: String?, pattern: String = displayPattern): String? {
    if (value.isNullOrBlank()) return null
    val parsed = runCatching { OffsetDateTime.parse(value) }.getOrNull() ?: return null
    // The formatter is built per call so a change of the device language is picked up.
    val format = DateTimeFormatter.ofPattern(pattern, Locale.getDefault())
    return parsed.atZoneSameInstant(ZoneId.systemDefault()).format(format)
}

/** Time only, used for check-in times next to a registration. */
const val timePattern = "h:mm a"

/** True when the event's start time has passed in the device's time zone. */
fun isPast(value: String, now: OffsetDateTime = OffsetDateTime.now()): Boolean {
    val parsed = runCatching { OffsetDateTime.parse(value) }.getOrNull() ?: return false
    return parsed.isBefore(now)
}

/** True when the database refused an account deletion because the user is a sole owner. */
internal fun isSoleOwnerText(serverText: String): Boolean {
    val lower = serverText.lowercase(Locale.ROOT)
    return "owner" in lower && "organisation" in lower
}

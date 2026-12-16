package com.fredokaych.eventpass.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The signed-in user's public details (table: profiles). */
@Serializable
data class Profile(
    val id: String,
    @SerialName("full_name") val fullName: String = "",
    val phone: String? = null,
    val email: String? = null,
)

/** A church, school, company or NGO that runs events (table: organisations). */
@Serializable
data class Organisation(
    val id: String,
    val name: String,
    val slug: String? = null,
    val description: String? = null,
)

/**
 * An event (table: events). Timestamps arrive as ISO-8601 text from PostgREST
 * and are formatted with [com.fredokaych.eventpass.util.formatEventDate].
 */
@Serializable
data class Event(
    val id: String,
    @SerialName("organisation_id") val organisationId: String,
    val title: String,
    val description: String? = null,
    val category: String? = null,
    val venue: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    @SerialName("event_date") val eventDate: String,
    @SerialName("registration_deadline") val registrationDeadline: String? = null,
    val capacity: Int? = null,
    @SerialName("seats_taken") val seatsTaken: Int = 0,
    val status: String = "published",
)

/** One person's ticket for one event (table: registrations). */
@Serializable
data class Registration(
    val id: String,
    @SerialName("event_id") val eventId: String,
    @SerialName("user_id") val userId: String,
    @SerialName("ticket_code") val ticketCode: String,
    val status: String = "registered",
    @SerialName("registered_at") val registeredAt: String = "",
)

/** A registration joined with its event, for the "My tickets" screen. */
data class Ticket(
    val registration: Registration,
    val event: Event,
)

/** A row returned by the event_registrations() database function. */
@Serializable
data class RegistrationRow(
    @SerialName("registration_id") val registrationId: String,
    @SerialName("ticket_code") val ticketCode: String,
    @SerialName("attendee_name") val attendeeName: String,
    @SerialName("attendee_email") val attendeeEmail: String? = null,
    @SerialName("attendee_phone") val attendeePhone: String? = null,
    @SerialName("registration_status") val registrationStatus: String = "registered",
    @SerialName("registered_at") val registeredAt: String? = null,
    @SerialName("checked_in_at") val checkedInAt: String? = null,
)

/**
 * The reply from the register_for_event, check_in_ticket and undo_check_in
 * database functions. `code` says what happened; `message` is safe to show.
 */
data class RpcReply(
    val success: Boolean,
    val code: String,
    val message: String,
    val registrationId: String? = null,
    val ticketCode: String? = null,
    val attendeeName: String? = null,
) {
    companion object {
        val AlreadyRegistered = "already_registered"
        val FullyBooked = "fully_booked"
        val AlreadyCheckedIn = "already_checked_in"
        val InvalidTicket = "invalid_ticket"
    }
}

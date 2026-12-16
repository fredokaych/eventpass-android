package com.fredokaych.eventpass.data.repository

import com.fredokaych.eventpass.data.model.Event
import com.fredokaych.eventpass.data.model.Registration
import com.fredokaych.eventpass.data.model.RegistrationRow
import com.fredokaych.eventpass.data.model.RpcReply
import com.fredokaych.eventpass.data.model.Ticket
import com.fredokaych.eventpass.data.remote.Supabase.toReply
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Everything the app reads and writes about events, tickets and check-ins. */
class EventRepository(private val client: SupabaseClient) {

    private val postgrest get() = client.postgrest

    /** Published events, soonest first. Search and category filtering happen on the device. */
    suspend fun listPublished(): List<Event> = postgrest.from("events").select {
        filter { eq("status", "published") }
        order("event_date", Order.ASCENDING)
    }.decodeList<Event>()

    suspend fun get(eventId: String): Event? = postgrest.from("events").select {
        filter { eq("id", eventId) }
        limit(1)
    }.decodeList<Event>().firstOrNull()

    private suspend fun listByIds(ids: List<String>): List<Event> {
        if (ids.isEmpty()) return emptyList()
        return postgrest.from("events").select {
            filter { isIn("id", ids) }
        }.decodeList<Event>()
    }

    /** Events the signed-in user may manage (own, organisation member or event admin). */
    suspend fun listManaged(): List<Event> = postgrest.rpc("events_i_manage").decodeList<Event>()

    /** Registers the signed-in user. The database enforces capacity and deadlines. */
    suspend fun register(eventId: String): RpcReply = postgrest.rpc(
        "register_for_event",
        buildJsonObject { put("p_event_id", eventId) },
    ).toReply()

    /** The signed-in user's tickets, newest registration first. */
    suspend fun myTickets(): List<Ticket> {
        val userId = client.auth.currentUserOrNull()?.id ?: return emptyList()
        val registrations = postgrest.from("registrations").select {
            filter {
                eq("user_id", userId)
                eq("status", "registered")
            }
            order("registered_at", Order.DESCENDING)
        }.decodeList<Registration>()
        val events = listByIds(registrations.map { it.eventId }.distinct()).associateBy { it.id }
        return registrations.mapNotNull { registration ->
            events[registration.eventId]?.let { Ticket(registration, it) }
        }
    }

    /** Names, contacts and check-in state of everyone registered for an event (organisers only). */
    suspend fun registrations(eventId: String): List<RegistrationRow> = postgrest.rpc(
        "event_registrations",
        buildJsonObject { put("p_event_id", eventId) },
    ).decodeList<RegistrationRow>()

    /** Marks one ticket as present. The database verifies that it belongs to the event. */
    suspend fun checkIn(ticketCode: String, eventId: String): RpcReply = postgrest.rpc(
        "check_in_ticket",
        buildJsonObject {
            put("p_ticket_code", ticketCode)
            put("p_event_id", eventId)
        },
    ).toReply()

    suspend fun undoCheckIn(registrationId: String): RpcReply = postgrest.rpc(
        "undo_check_in",
        buildJsonObject { put("p_registration_id", registrationId) },
    ).toReply()
}

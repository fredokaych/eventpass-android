package com.fredokaych.eventpass.ui.checkin

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fredokaych.eventpass.data.model.Event
import com.fredokaych.eventpass.data.model.RegistrationRow
import com.fredokaych.eventpass.data.repository.EventRepository
import com.fredokaych.eventpass.util.QrPayload
import com.fredokaych.eventpass.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** What the last scan or manual check-in did. */
data class CheckInOutcome(val success: Boolean, val message: String, val attendeeName: String? = null)

data class CheckInUiState(
    val loading: Boolean = true,
    val event: Event? = null,
    val rows: List<RegistrationRow> = emptyList(),
    val error: String? = null,
    /** False while the last result is shown, so one ticket is not counted twice. */
    val scanning: Boolean = true,
    val outcome: CheckInOutcome? = null,
    val query: String = "",
    val busy: Boolean = false,
) {
    val checkedInCount: Int get() = rows.count { it.checkedInAt != null }

    /** Rows whose name or ticket code contains the search text. */
    val visibleRows: List<RegistrationRow> get() {
        val text = query.trim()
        if (text.isEmpty()) return rows
        return rows.filter {
            it.attendeeName.contains(text, ignoreCase = true) ||
                it.ticketCode.contains(text, ignoreCase = true)
        }
    }
}

/** Check-in desk of one event: scans, manual search and undo. */
class CheckInViewModel(private val repository: EventRepository, private val eventId: String) : ViewModel() {

    var state by mutableStateOf(CheckInUiState())
        private set

    init {
        load()
    }

    fun load() = viewModelScope.launch {
        state = state.copy(loading = true, error = null)
        try {
            val event = repository.get(eventId)
            if (event == null) {
                state = state.copy(loading = false, error = "This event could not be found.")
                return@launch
            }
            val rows = repository.registrations(eventId)
            state = state.copy(loading = false, event = event, rows = rows)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(loading = false, error = failure.toUserMessage())
        }
    }

    /** Handles the text of a scanned QR code (also used for pasted codes). */
    fun handleCode(code: String) {
        if (state.busy) return
        val parsed = QrPayload.decode(code)
        when {
            parsed == null -> state = state.copy(
                outcome = CheckInOutcome(false, "That is not an EventPass ticket."),
                scanning = false,
            )
            parsed.eventId != null && parsed.eventId != eventId -> state = state.copy(
                outcome = CheckInOutcome(false, "This ticket belongs to a different event."),
                scanning = false,
            )
            else -> checkIn(parsed.ticketCode)
        }
    }

    /** Checks in a ticket code; the database verifies that it belongs to this event. */
    fun checkIn(ticketCode: String) = viewModelScope.launch {
        state = state.copy(busy = true, outcome = null)
        try {
            val reply = repository.checkIn(ticketCode, eventId)
            val outcome = CheckInOutcome(reply.success, reply.message, reply.attendeeName)
            state = state.copy(busy = false, outcome = outcome, scanning = false)
            if (reply.success) state = state.copy(rows = repository.registrations(eventId))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(busy = false, outcome = CheckInOutcome(false, failure.toUserMessage()), scanning = false)
        }
    }

    /** Called by the manual search field when the text looks like a ticket code. */
    fun search(query: String) {
        state = state.copy(query = query, outcome = null)
        val parsed = QrPayload.decode(query)
        if (parsed != null && !state.busy) {
            state = state.copy(scanning = false)
            if (parsed.eventId == null || parsed.eventId == eventId) checkIn(parsed.ticketCode)
        }
    }

    fun undoCheckIn(registrationId: String) = viewModelScope.launch {
        try {
            val reply = repository.undoCheckIn(registrationId)
            state = state.copy(
                outcome = CheckInOutcome(reply.success, reply.message),
                rows = repository.registrations(eventId),
                scanning = false,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(outcome = CheckInOutcome(false, failure.toUserMessage()))
        }
    }

    /** Clears the last result and lets the scanner accept the next ticket. */
    fun scanNext() {
        state = state.copy(outcome = null, scanning = true, query = "")
    }
}

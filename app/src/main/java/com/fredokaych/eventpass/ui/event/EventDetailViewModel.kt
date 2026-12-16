package com.fredokaych.eventpass.ui.event

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fredokaych.eventpass.data.model.Event
import com.fredokaych.eventpass.data.repository.EventRepository
import com.fredokaych.eventpass.util.isPast
import com.fredokaych.eventpass.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class EventDetailUiState(
    val loading: Boolean = true,
    val event: Event? = null,
    /** The id of the signed-in user's registration, when they already have one. */
    val registrationId: String? = null,
    val busy: Boolean = false,
    /** The latest outcome of the Register button, shown above it. */
    val notice: String? = null,
    val noticeIsError: Boolean = false,
    val error: String? = null,
) {
    val registrationClosed: Boolean
        get() {
            val event = event ?: return true
            return event.status != "published" || isPast(event.eventDate) ||
                (event.registrationDeadline != null && isPast(event.registrationDeadline))
        }

    val fullyBooked: Boolean
        get() = event?.capacity?.let { event.seatsTaken >= it } ?: false
}

/** Shows one event and registers the signed-in user for it. */
class EventDetailViewModel(private val repository: EventRepository, private val eventId: String) : ViewModel() {

    var state by mutableStateOf(EventDetailUiState())
        private set

    init {
        load()
    }

    fun load() = viewModelScope.launch {
        state = state.copy(loading = true, error = null)
        try {
            val event = repository.get(eventId)
                ?: throw IllegalStateException("This event is no longer available.")
            val registration = repository.myTickets().firstOrNull { it.event.id == eventId }?.registration
            state = state.copy(loading = false, event = event, registrationId = registration?.id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(loading = false, error = failure.toUserMessage())
        }
    }

    /** Registers, then remembers the new ticket so the button turns into "View ticket". */
    fun register(onRegistered: (registrationId: String) -> Unit) = viewModelScope.launch {
        state = state.copy(busy = true, notice = null)
        try {
            val reply = repository.register(eventId)
            if (reply.success) {
                val registrationId = reply.registrationId
                state = state.copy(busy = false, notice = reply.message, registrationId = registrationId)
                if (registrationId != null) onRegistered(registrationId)
            } else {
                state = state.copy(busy = false, notice = reply.message, noticeIsError = true)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(busy = false, notice = failure.toUserMessage(), noticeIsError = true)
        }
    }
}

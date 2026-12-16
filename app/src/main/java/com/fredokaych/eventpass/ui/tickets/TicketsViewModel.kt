package com.fredokaych.eventpass.ui.tickets

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fredokaych.eventpass.data.model.Ticket
import com.fredokaych.eventpass.data.repository.EventRepository
import com.fredokaych.eventpass.util.isPast
import com.fredokaych.eventpass.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class TicketsUiState(
    val loading: Boolean = true,
    val tickets: List<Ticket> = emptyList(),
    val error: String? = null,
) {
    val upcoming: List<Ticket> get() = tickets.filterNot { isPast(it.event.eventDate) }
    val past: List<Ticket> get() = tickets.filter { isPast(it.event.eventDate) }
}

/** Loads the signed-in user's tickets and one ticket in detail. */
class TicketsViewModel(private val repository: EventRepository) : ViewModel() {

    var state by mutableStateOf(TicketsUiState())
        private set

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        state = state.copy(loading = true, error = null)
        try {
            state = state.copy(loading = false, tickets = repository.myTickets())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(loading = false, error = failure.toUserMessage())
        }
    }

    /** Finds one ticket after the list has loaded (the detail screen is opened from a link). */
    suspend fun ticket(registrationId: String): Ticket? {
        state.tickets.firstOrNull { it.registration.id == registrationId }?.let { return it }
        return runCatching { repository.myTickets().firstOrNull { it.registration.id == registrationId } }.getOrNull()
    }
}

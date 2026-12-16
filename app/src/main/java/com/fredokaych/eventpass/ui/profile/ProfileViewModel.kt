package com.fredokaych.eventpass.ui.profile

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fredokaych.eventpass.data.model.Profile
import com.fredokaych.eventpass.data.model.Ticket
import com.fredokaych.eventpass.data.repository.AuthRepository
import com.fredokaych.eventpass.data.repository.EventRepository
import com.fredokaych.eventpass.data.repository.isSoleOwnerBlock
import com.fredokaych.eventpass.util.isPast
import com.fredokaych.eventpass.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class ProfileUiState(
    val loading: Boolean = true,
    val profile: Profile? = null,
    val tickets: List<Ticket> = emptyList(),
    val busy: Boolean = false,
    val notice: String? = null,
    val noticeIsError: Boolean = false,
    val error: String? = null,
) {
    /** Events whose start time has passed: the user's attendance history. */
    val pastEvents: List<Ticket> get() = tickets.filter { isPast(it.event.eventDate) }
}

/** Profile details, event history, sign-out and account deletion. */
class ProfileViewModel(
    private val auth: AuthRepository,
    private val events: EventRepository,
) : ViewModel() {

    var state by mutableStateOf(ProfileUiState())
        private set

    init {
        load()
    }

    fun load() = viewModelScope.launch {
        state = state.copy(loading = true, error = null)
        try {
            val profile = auth.profile()
            val tickets = events.myTickets()
            state = state.copy(loading = false, profile = profile, tickets = tickets)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(loading = false, error = failure.toUserMessage())
        }
    }

    fun saveDetails(fullName: String, phone: String) = viewModelScope.launch {
        when {
            fullName.trim().length < 2 -> state = state.copy(notice = "Enter your full name.", noticeIsError = true)
            else -> {
                state = state.copy(busy = true)
                try {
                    auth.updateProfile(fullName, phone)
                    state = state.copy(busy = false, notice = "Your details were updated.", noticeIsError = false)
                    state = state.copy(profile = auth.profile())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Throwable) {
                    state = state.copy(busy = false, notice = failure.toUserMessage(), noticeIsError = true)
                }
            }
        }
    }

    fun dismissNotice() {
        state = state.copy(notice = null)
    }

    /** Deletes the account and its data; the session then ends and the app returns to log in. */
    fun deleteAccount() = viewModelScope.launch {
        state = state.copy(busy = true)
        try {
            auth.deleteAccount()
            auth.signOut()
            state = state.copy(busy = false)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            val blocked = failure.isSoleOwnerBlock()
            state = state.copy(
                busy = false,
                noticeIsError = true,
                notice = if (blocked) {
                    "You are the only owner of an organisation. Make someone else an owner, or delete the organisation in the dashboard, before deleting your account."
                } else {
                    failure.toUserMessage()
                },
            )
        }
    }

    fun signOut() = viewModelScope.launch {
        try {
            auth.signOut()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(notice = failure.toUserMessage(), noticeIsError = true)
        }
    }
}

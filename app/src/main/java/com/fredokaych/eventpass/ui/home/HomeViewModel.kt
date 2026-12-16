package com.fredokaych.eventpass.ui.home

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

data class HomeUiState(
    val loading: Boolean = true,
    val events: List<Event> = emptyList(),
    val query: String = "",
    val category: String? = null,
    val error: String? = null,
) {
    /** The categories that exist in the loaded events, alphabetically. */
    val categories: List<String> get() = events.mapNotNull { it.category?.takeIf(String::isNotBlank) }.distinct().sorted()

    /** Events after the search text and the category chip are applied. */
    val visibleEvents: List<Event> get() {
        val text = query.trim()
        return events.filter { event ->
            val inCategory = category == null || event.category == category
            val matchesText = text.isEmpty() ||
                event.title.contains(text, ignoreCase = true) ||
                event.venue.orEmpty().contains(text, ignoreCase = true)
            inCategory && matchesText
        }
    }
}

/** Loads the published, upcoming events and keeps the search and category filters. */
class HomeViewModel(private val repository: EventRepository) : ViewModel() {

    var state by mutableStateOf(HomeUiState())
        private set

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        state = state.copy(loading = true, error = null)
        try {
            val upcoming = repository.listPublished().filterNot { isPast(it.eventDate) }
            state = state.copy(loading = false, events = upcoming)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(loading = false, error = failure.toUserMessage())
        }
    }

    fun setQuery(query: String) {
        state = state.copy(query = query)
    }

    fun selectCategory(category: String?) {
        state = state.copy(category = category)
    }
}

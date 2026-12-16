package com.fredokaych.eventpass.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fredokaych.eventpass.R
import com.fredokaych.eventpass.di.AppContainer
import com.fredokaych.eventpass.ui.components.EventCard
import com.fredokaych.eventpass.ui.components.LoadingState
import com.fredokaych.eventpass.ui.components.MessageState
import com.fredokaych.eventpass.ui.components.ScreenFrame

/** Lists upcoming events with a search field and category chips. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(container: AppContainer, onOpenEvent: (String) -> Unit) {
    val viewModel: HomeViewModel = viewModel { HomeViewModel(container.requireEvents()) }
    val state = viewModel.state

    ScreenFrame(
        title = stringResource(R.string.app_name),
        actions = {
            IconButton(onClick = viewModel::refresh) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_retry))
            }
        },
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search events or venues") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = stringResource(R.string.action_search)) },
                trailingIcon = {
                    if (state.query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_clear_search))
                        }
                    }
                },
                singleLine = true,
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    FilterChip(selected = state.category == null, onClick = { viewModel.selectCategory(null) }, label = { Text("All") })
                }
                items(state.categories, key = { it }) { category ->
                    FilterChip(selected = state.category == category, onClick = { viewModel.selectCategory(category) }, label = { Text(category) })
                }
            }
            when {
                state.loading -> LoadingState()
                state.error != null -> MessageState(
                    icon = Icons.Default.SearchOff,
                    title = "Could not load events",
                    text = state.error,
                    actionLabel = stringResource(R.string.action_retry),
                    onAction = viewModel::refresh,
                )
                state.visibleEvents.isEmpty() -> MessageState(
                    icon = Icons.Default.SearchOff,
                    title = "No events found",
                    text = "Try another search or choose a different category.",
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.visibleEvents, key = { it.id }) { event ->
                        EventCard(event = event, onClick = { onOpenEvent(event.id) })
                    }
                }
            }
        }
    }
}

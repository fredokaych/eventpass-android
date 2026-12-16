package com.fredokaych.eventpass.ui.event

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.fredokaych.eventpass.R
import com.fredokaych.eventpass.di.AppContainer
import com.fredokaych.eventpass.ui.components.LoadingState
import com.fredokaych.eventpass.ui.components.MessageState
import com.fredokaych.eventpass.ui.components.ScreenFrame
import com.fredokaych.eventpass.ui.components.Tag
import com.fredokaych.eventpass.util.formatTimestamp

/** Everything known about one event, with the Register button at the bottom. */
@Composable
fun EventDetailScreen(
    container: AppContainer,
    eventId: String,
    onBack: () -> Unit,
    onOpenTicket: (registrationId: String) -> Unit,
) {
    val viewModel: EventDetailViewModel = viewModel(key = eventId) { EventDetailViewModel(container.requireEvents(), eventId) }
    val state = viewModel.state
    val event = state.event

    ScreenFrame(title = event?.title ?: "Event", onBack = onBack) { padding ->
        when {
            state.loading -> LoadingState(Modifier.padding(padding))
            event == null -> MessageState(
                icon = Icons.Default.Close,
                title = "Could not open this event",
                text = state.error ?: "It may have been removed.",
                modifier = Modifier.padding(padding),
                actionLabel = stringResource(R.string.action_retry),
                onAction = viewModel::load,
            )
            else -> Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
            ) {
                if (!event.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = event.imageUrl,
                        contentDescription = stringResource(R.string.cd_event_image),
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentScale = ContentScale.Crop,
                    )
                }
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        event.category?.takeIf { it.isNotBlank() }?.let { Tag(it) }
                        if (event.status != "published") Tag(event.status, accent = true)
                    }
                    Text(event.title, style = MaterialTheme.typography.headlineSmall)
                    DetailLine(Icons.Default.Event, formatTimestamp(event.eventDate) ?: "")
                    event.venue?.takeIf { it.isNotBlank() }?.let { DetailLine(Icons.Default.LocationOn, it) }
                    event.registrationDeadline?.let { deadline ->
                        DetailLine(Icons.Default.LockClock, "Register by ${formatTimestamp(deadline) ?: deadline}")
                    }
                    event.capacity?.let { capacity ->
                        DetailLine(Icons.Default.AccessTime, "${event.seatsTaken} of $capacity seats taken")
                    }
                    event.description?.takeIf { it.isNotBlank() }?.let { description ->
                        Spacer(Modifier.height(4.dp))
                        Text("About this event", style = MaterialTheme.typography.titleMedium)
                        Text(description, style = MaterialTheme.typography.bodyMedium)
                    }

                    state.notice?.let { notice ->
                        Text(
                            notice,
                            color = if (state.noticeIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    RegisterSection(
                        state = state,
                        onRegister = { viewModel.register(onOpenTicket) },
                        onViewTicket = onOpenTicket,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun RegisterSection(
    state: EventDetailUiState,
    onRegister: () -> Unit,
    onViewTicket: (String) -> Unit,
) {
    val registrationId = state.registrationId
    when {
        registrationId != null -> Button(onClick = { onViewTicket(registrationId) }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Registered - view your ticket", fontWeight = FontWeight.SemiBold)
        }
        state.fullyBooked -> OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Fully booked")
        }
        state.registrationClosed -> OutlinedButton(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("Registration closed")
        }
        else -> Button(
            onClick = onRegister,
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) {
            if (state.busy) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp) else Text("Register for this event", fontWeight = FontWeight.SemiBold)
        }
    }
}

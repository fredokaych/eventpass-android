package com.fredokaych.eventpass.ui.tickets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fredokaych.eventpass.R
import com.fredokaych.eventpass.data.model.Ticket
import com.fredokaych.eventpass.di.AppContainer
import com.fredokaych.eventpass.ui.components.LoadingState
import com.fredokaych.eventpass.ui.components.MessageState
import com.fredokaych.eventpass.ui.components.QrCodeImage
import com.fredokaych.eventpass.ui.components.ScreenFrame
import com.fredokaych.eventpass.ui.theme.BrandBlue
import com.fredokaych.eventpass.util.QrPayload
import com.fredokaych.eventpass.util.formatTimestamp

/** "My tickets": upcoming and past registrations of the signed-in user. */
@Composable
fun MyTicketsScreen(container: AppContainer, onOpenTicket: (String) -> Unit, onBrowseEvents: () -> Unit) {
    val viewModel: TicketsViewModel = viewModel { TicketsViewModel(container.requireEvents()) }
    val state = viewModel.state

    ScreenFrame(title = stringResource(R.string.nav_tickets)) { padding ->
        when {
            state.loading -> LoadingState(Modifier.padding(padding))
            state.error != null -> MessageState(
                icon = Icons.Default.ConfirmationNumber,
                title = "Could not load your tickets",
                text = state.error,
                modifier = Modifier.padding(padding),
                actionLabel = stringResource(R.string.action_retry),
                onAction = viewModel::refresh,
            )
            state.tickets.isEmpty() -> MessageState(
                icon = Icons.Default.ConfirmationNumber,
                title = "No tickets yet",
                text = "Register for an event and its ticket will appear here.",
                modifier = Modifier.padding(padding),
                actionLabel = "Browse events",
                onAction = onBrowseEvents,
            )
            else -> LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (state.upcoming.isNotEmpty()) {
                    item { SectionLabel("Upcoming") }
                    items(state.upcoming, key = { it.registration.id }) { ticket ->
                        TicketRow(ticket, onClick = { onOpenTicket(ticket.registration.id) })
                    }
                }
                if (state.past.isNotEmpty()) {
                    item { SectionLabel("Past") }
                    items(state.past, key = { it.registration.id }) { ticket ->
                        TicketRow(ticket, onClick = { onOpenTicket(ticket.registration.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun TicketRow(ticket: Ticket, onClick: () -> Unit) {
    val event = ticket.event
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Default.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(event.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    formatTimestamp(event.eventDate) ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!event.venue.isNullOrBlank()) {
                    Text(event.venue.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** The ticket itself: event details and the QR code the organiser scans at the door. */
@Composable
fun TicketDetailScreen(
    container: AppContainer,
    registrationId: String,
    onBack: () -> Unit,
) {
    val viewModel: TicketsViewModel = viewModel { TicketsViewModel(container.requireEvents()) }
    val ticket by produceState<Ticket?>(initialValue = null, registrationId) {
        value = viewModel.ticket(registrationId)
    }
    val attendeeName by produceState<String?>(initialValue = null) {
        value = runCatching { container.requireAuth().profile()?.fullName }.getOrNull()
    }

    ScreenFrame(title = stringResource(R.string.nav_tickets), onBack = onBack) { padding ->
        val loaded = ticket
        when {
            loaded == null -> LoadingState(Modifier.padding(padding))
            else -> Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TicketCard(loaded, attendeeName)
                Spacer(Modifier.height(16.dp))
                Text(
                    "Show this code at the entrance. The organiser scans it to check you in.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun TicketCard(ticket: Ticket, attendeeName: String?) {
    val event = ticket.event
    val code = ticket.registration.ticketCode
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Default.QrCode2, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(32.dp))
                Text(event.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(
                    formatTimestamp(event.eventDate) ?: "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                event.venue?.takeIf { it.isNotBlank() }?.let { venue ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            venue,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                attendeeName?.let {
                    Text(it, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                }
            }
            Perforation()
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                QrCodeImage(
                    content = QrPayload.encode(code, event.id),
                    modifier = Modifier.size(240.dp),
                )
                Text("Ticket ${code.take(8).uppercase()}", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

/** The dashed tear line between the event details and the code. */
@Composable
private fun Perforation() {
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(Modifier.fillMaxWidth().height(2.dp)) {
        drawLine(
            color = lineColor,
            start = Offset(24.dp.toPx(), size.height / 2),
            end = Offset(size.width - 24.dp.toPx(), size.height / 2),
            strokeWidth = 2.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)),
        )
    }
}

package com.fredokaych.eventpass.ui.checkin

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NoPhotography
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fredokaych.eventpass.R
import com.fredokaych.eventpass.data.model.Event
import com.fredokaych.eventpass.data.model.RegistrationRow
import com.fredokaych.eventpass.data.repository.EventRepository
import com.fredokaych.eventpass.di.AppContainer
import com.fredokaych.eventpass.ui.components.EventCard
import com.fredokaych.eventpass.ui.components.LoadingState
import com.fredokaych.eventpass.ui.components.MessageState
import com.fredokaych.eventpass.ui.components.ScreenFrame
import com.fredokaych.eventpass.ui.scan.QrScanner
import com.fredokaych.eventpass.ui.theme.DangerRed
import com.fredokaych.eventpass.ui.theme.SuccessGreen
import com.fredokaych.eventpass.util.formatTimestamp
import com.fredokaych.eventpass.util.timePattern
import com.fredokaych.eventpass.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** The "Check-in" tab: the events the signed-in user may manage. */
@Composable
fun CheckInScreen(container: AppContainer, onOpenEvent: (String) -> Unit) {
    val viewModel: ManagedEventsViewModel = viewModel { ManagedEventsViewModel(container.requireEvents()) }
    val state = viewModel.state

    ScreenFrame(
        title = stringResource(R.string.nav_check_in),
        actions = {
            IconButton(onClick = viewModel::refresh) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_retry))
            }
        },
    ) { padding ->
        when {
            state.loading -> LoadingState(Modifier.padding(padding))
            state.error != null -> MessageState(
                icon = Icons.Default.QrCodeScanner,
                title = "Could not load your events",
                text = state.error,
                modifier = Modifier.padding(padding),
                actionLabel = stringResource(R.string.action_retry),
                onAction = viewModel::refresh,
            )
            state.events.isEmpty() -> MessageState(
                icon = Icons.Default.QrCodeScanner,
                title = "No events to manage",
                text = "You can check in tickets for events you created in the EventPass dashboard, for your organisation's events, and for events where an organiser added you as an administrator.",
                modifier = Modifier.padding(padding),
            )
            else -> LazyColumn(
                modifier = Modifier.padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(state.events, key = { it.id }) { event ->
                    EventCard(event = event, onClick = { onOpenEvent(event.id) })
                }
            }
        }
    }
}

private data class ManagedEventsUiState(
    val loading: Boolean = true,
    val events: List<Event> = emptyList(),
    val error: String? = null,
)

private class ManagedEventsViewModel(private val repository: EventRepository) : ViewModel() {
    var state by mutableStateOf(ManagedEventsUiState())
        private set

    init {
        refresh()
    }

    fun refresh() = viewModelScope.launch {
        state = state.copy(loading = true, error = null)
        try {
            state = state.copy(loading = false, events = repository.listManaged())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(loading = false, error = failure.toUserMessage())
        }
    }
}

/** The check-in desk for one event: scanner, result, manual search and the registration list. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventCheckInScreen(container: AppContainer, eventId: String, onBack: () -> Unit) {
    val viewModel: CheckInViewModel = viewModel(key = eventId) { CheckInViewModel(container.requireEvents(), eventId) }
    val state = viewModel.state
    val context = LocalContext.current
    var cameraGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        cameraGranted = it
    }
    // Ask for the camera the first time the desk opens.
    LaunchedEffect(Unit) {
        if (!cameraGranted) permissionLauncher.launch(Manifest.permission.CAMERA)
    }
    val haptics = LocalHapticFeedback.current
    LaunchedEffect(state.outcome) {
        if (state.outcome != null) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    ScreenFrame(
        title = stringResource(R.string.nav_check_in),
        onBack = onBack,
        actions = {
            IconButton(onClick = viewModel::load) {
                Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.action_retry))
            }
        },
    ) { padding ->
        when {
            state.loading -> LoadingState(Modifier.padding(padding))
            state.event == null -> MessageState(
                icon = Icons.Default.QrCodeScanner,
                title = "Could not open the check-in desk",
                text = state.error ?: "Only organisers of this event can check tickets in.",
                modifier = Modifier.padding(padding),
                actionLabel = stringResource(R.string.action_retry),
                onAction = viewModel::load,
            )
            else -> LazyColumn(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(state.event.title, style = MaterialTheme.typography.headlineSmall)
                        Text(
                            formatTimestamp(state.event.eventDate) ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        state.event.venue?.takeIf { it.isNotBlank() }?.let { venue ->
                            Text(venue, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        StatCard(
                            value = state.checkedInCount.toString(),
                            label = "Checked in",
                            modifier = Modifier.weight(1f),
                            highlight = true,
                        )
                        StatCard(value = state.rows.size.toString(), label = "Registered", modifier = Modifier.weight(1f))
                    }
                }
                state.outcome?.let { outcome ->
                    item { OutcomeBanner(outcome, onScanNext = viewModel::scanNext) }
                }
                item {
                    ScannerCard(
                        cameraGranted = cameraGranted,
                        scanning = state.scanning,
                        busy = state.busy,
                        onCode = viewModel::handleCode,
                        onScanNext = viewModel::scanNext,
                        onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                    )
                }
                item {
                    OutlinedTextField(
                        value = state.query,
                        onValueChange = viewModel::search,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text("Search by name or ticket code") },
                        supportingText = { Text("Paste or type a full ticket code to check that ticket in.") },
                        singleLine = true,
                    )
                }
                item {
                    Text(
                        "Registrations (${state.rows.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                if (state.visibleRows.isEmpty()) {
                    item {
                        Text(
                            if (state.rows.isEmpty()) "Nobody has registered yet." else "No registration matches your search.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(state.visibleRows, key = { it.registrationId }) { row ->
                    RegistrationRowView(
                        row = row,
                        busy = state.busy,
                        onCheckIn = { viewModel.checkIn(row.ticketCode) },
                        onUndo = { viewModel.undoCheckIn(row.registrationId) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun StatCard(value: String, label: String, modifier: Modifier = Modifier, highlight: Boolean = false) {
    Card(
        modifier = modifier,
        colors = if (highlight) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(value, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OutcomeBanner(outcome: CheckInOutcome, onScanNext: () -> Unit) {
    val color = if (outcome.success) SuccessGreen else DangerRed
    Card(colors = CardDefaults.cardColors(containerColor = color)) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color.White)
                Text(
                    if (outcome.success) (outcome.attendeeName?.let { "$it checked in" } ?: "Checked in") else "Not checked in",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(outcome.message, color = Color.White, style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onScanNext) {
                Text(stringResource(R.string.action_scan_again), color = Color.White)
            }
        }
    }
}

@Composable
private fun ScannerCard(
    cameraGranted: Boolean,
    scanning: Boolean,
    busy: Boolean,
    onCode: (String) -> Unit,
    onScanNext: () -> Unit,
    onRequestPermission: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().height(280.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Black),
    ) {
        if (!cameraGranted) {
            Column(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Icon(Icons.Default.NoPhotography, contentDescription = null, tint = Color.White, modifier = Modifier.size(48.dp))
                Text(
                    "Camera access is off. Allow it to scan tickets, or use the search field below.",
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                TextButton(onClick = onRequestPermission) { Text("Allow camera", color = Color.White) }
            }
            return@Card
        }
        Box(modifier = Modifier.fillMaxSize()) {
            QrScanner(onCode = onCode, enabled = scanning && !busy, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color(0xAA000000))
                    .padding(12.dp),
            ) {
                if (scanning) {
                    Text("Point the camera at a ticket", color = Color.White, textAlign = TextAlign.Center)
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (busy) "Checking in…" else "Scanner paused",
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.size(8.dp))
                        Button(onClick = onScanNext, enabled = !busy) { Text(stringResource(R.string.action_scan_again)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RegistrationRowView(
    row: RegistrationRow,
    busy: Boolean,
    onCheckIn: () -> Unit,
    onUndo: () -> Unit,
) {
    val checkedInAt = row.checkedInAt
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(row.attendeeName, style = MaterialTheme.typography.titleMedium)
            val contact = listOfNotNull(row.attendeeEmail, row.attendeePhone).joinToString(" · ")
            if (contact.isNotBlank()) {
                Text(contact, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = if (checkedInAt != null) {
                    "Checked in ${formatTimestamp(checkedInAt, timePattern)}"
                } else {
                    "Ticket ${row.ticketCode.take(8).uppercase()}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (checkedInAt != null) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (checkedInAt != null) FontWeight.SemiBold else FontWeight.Normal,
            )
        }
        if (checkedInAt != null) {
            TextButton(onClick = onUndo, enabled = !busy) { Text("Undo", color = MaterialTheme.colorScheme.error) }
        } else {
            TextButton(onClick = onCheckIn, enabled = !busy && row.registrationStatus == "registered") { Text("Check in") }
        }
    }
}

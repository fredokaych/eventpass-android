package com.fredokaych.eventpass.ui.profile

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fredokaych.eventpass.R
import com.fredokaych.eventpass.di.AppContainer
import com.fredokaych.eventpass.ui.components.ConfirmDialog
import com.fredokaych.eventpass.ui.components.LoadingState
import com.fredokaych.eventpass.ui.components.MessageState
import com.fredokaych.eventpass.ui.components.ScreenFrame
import com.fredokaych.eventpass.ui.theme.BrandBlue
import com.fredokaych.eventpass.util.formatTimestamp

/** Profile details, event history and account actions. */
@Composable
fun ProfileScreen(container: AppContainer, onOpenTicket: (String) -> Unit) {
    val viewModel: ProfileViewModel = viewModel {
        ProfileViewModel(container.requireAuth(), container.requireEvents())
    }
    val state = viewModel.state
    var showEdit by rememberSaveable { mutableStateOf(false) }
    var showDelete by rememberSaveable { mutableStateOf(false) }

    ScreenFrame(title = stringResource(R.string.nav_profile)) { padding ->
        when {
            state.loading -> LoadingState(Modifier.padding(padding))
            state.profile == null -> MessageState(
                icon = Icons.Default.Person,
                title = "Could not load your profile",
                text = state.error ?: "Try again in a moment.",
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
                item { Header(state = state, onEdit = { showEdit = true }) }
                state.notice?.let { notice ->
                    item {
                        Text(
                            notice,
                            color = if (state.noticeIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                item { SectionLabel("History") }
                if (state.pastEvents.isEmpty()) {
                    item {
                        Text(
                            "Events you registered for will appear here once they have taken place.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.pastEvents, key = { it.registration.id }) { ticket ->
                        HistoryRow(title = ticket.event.title, date = formatTimestamp(ticket.event.eventDate) ?: "", onClick = { onOpenTicket(ticket.registration.id) })
                    }
                }
                item { HorizontalDivider() }
                item { SectionLabel("Account") }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedButton(onClick = viewModel::signOut, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Icon(Icons.Default.Logout, contentDescription = null)
                            Spacer(Modifier.size(8.dp))
                            Text("Sign out")
                        }
                        TextButton(onClick = { showDelete = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Spacer(Modifier.size(8.dp))
                            Text("Delete my account", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showEdit) {
        EditProfileDialog(
            currentName = state.profile?.fullName.orEmpty(),
            currentPhone = state.profile?.phone.orEmpty(),
            busy = state.busy,
            onSave = { name, phone ->
                viewModel.saveDetails(name, phone)
                showEdit = false
            },
            onDismiss = { showEdit = false },
        )
    }
    if (showDelete) {
        ConfirmDialog(
            title = "Delete your account?",
            text = "This removes your profile, your tickets and your registration history. It cannot be undone. If you are the only owner of an organisation, you must transfer ownership or delete that organisation first.",
            confirmLabel = "Delete account",
            onConfirm = {
                showDelete = false
                viewModel.deleteAccount()
            },
            onDismiss = { showDelete = false },
            destructive = true,
        )
    }
}

@Composable
private fun Header(state: ProfileUiState, onEdit: () -> Unit) {
    val profile = state.profile ?: return
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .background(BrandBlue, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                profile.fullName.take(1).uppercase(),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
        Spacer(Modifier.size(16.dp))
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(profile.fullName, style = MaterialTheme.typography.titleLarge)
            profile.email?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            profile.phone?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        TextButton(onClick = onEdit) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(4.dp))
            Text("Edit")
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun HistoryRow(title: String, date: String, onClick: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Event, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TextButton(onClick = onClick) { Text("Ticket") }
    }
}

@Composable
private fun EditProfileDialog(
    currentName: String,
    currentPhone: String,
    busy: Boolean,
    onSave: (name: String, phone: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(currentName) }
    var phone by rememberSaveable { mutableStateOf(currentPhone) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Your details") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Full name") }, singleLine = true)
                OutlinedTextField(phone, { phone = it }, label = { Text("Phone number") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name, phone) }, enabled = !busy) {
                if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp) else Text("Save")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

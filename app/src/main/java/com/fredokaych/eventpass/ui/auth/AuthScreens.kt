package com.fredokaych.eventpass.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fredokaych.eventpass.R
import com.fredokaych.eventpass.di.AppContainer
import com.fredokaych.eventpass.ui.components.EventPassLogo

/** The scrollable page shared by every auth screen: logo, title and form fields. */
@Composable
private fun AuthPage(
    title: String,
    subtitle: String,
    icon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (icon == null) {
            EventPassLogo()
            Text(stringResource(R.string.tagline), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(64.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun PasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    imeAction: ImeAction,
    onDone: () -> Unit,
) {
    var visible by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (visible) "Hide password" else "Show password",
                )
            }
        },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone() }),
    )
}

@Composable
private fun PrimaryButton(label: String, busy: Boolean, onClick: () -> Unit) {
    Button(onClick = onClick, enabled = !busy, modifier = Modifier.fillMaxWidth().height(52.dp)) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        } else {
            Text(label, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun Messages(state: AuthUiState) {
    state.error?.let {
        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
    state.info?.let {
        Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
    }
}

@Composable
fun LoginScreen(container: AppContainer, onRegister: () -> Unit, onForgotPassword: () -> Unit) {
    val viewModel: AuthViewModel = viewModel { AuthViewModel(container.requireAuth()) }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    val state = viewModel.state
    val submit: () -> Unit = { viewModel.logIn(email, password) }

    AuthPage(title = "Welcome back", subtitle = "Log in to see your tickets and register for events.") {
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
        )
        PasswordField(value = password, onValueChange = { password = it }, label = "Password", imeAction = ImeAction.Done, onDone = submit)
        Messages(state)
        PrimaryButton("Log in", state.busy, submit)
        TextButton(onClick = onForgotPassword) { Text("Forgot your password?") }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("New to EventPass?", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onRegister) { Text("Create an account") }
        }
    }
}

@Composable
fun RegisterScreen(container: AppContainer, onBack: () -> Unit, onNeedsConfirmation: (String) -> Unit) {
    val viewModel: AuthViewModel = viewModel { AuthViewModel(container.requireAuth()) }
    var fullName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    val state = viewModel.state
    val submit: () -> Unit = {
        viewModel.register(fullName, email, phone, password, confirmation, onNeedsConfirmation)
    }

    AuthPage(title = "Create your account", subtitle = "One account for every event you attend.") {
        OutlinedTextField(fullName, { fullName = it }, label = { Text("Full name") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next))
        OutlinedTextField(email, { email = it }, label = { Text("Email address") }, singleLine = true, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next))
        OutlinedTextField(
            phone,
            { phone = it },
            label = { Text("Phone number (optional)") },
            supportingText = { Text("Kenyan number, for example 0712345678") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone, imeAction = ImeAction.Next),
        )
        PasswordField(password, { password = it }, "Password (at least 6 characters)", ImeAction.Next) {}
        PasswordField(confirmation, { confirmation = it }, "Confirm password", ImeAction.Done, submit)
        Messages(state)
        PrimaryButton("Create account", state.busy, submit)
        TextButton(onClick = onBack) { Text("I already have an account") }
    }
}

@Composable
fun VerifyEmailScreen(container: AppContainer, email: String, onOpenLogin: () -> Unit) {
    val viewModel: AuthViewModel = viewModel { AuthViewModel(container.requireAuth()) }
    val state = viewModel.state

    AuthPage(
        title = "Check your inbox",
        subtitle = "We sent a confirmation link to $email. Open it on this phone to activate your account, then log in.",
        icon = Icons.Default.MarkEmailRead,
    ) {
        Messages(state)
        PrimaryButton("Resend the email", state.busy) {
            viewModel.resendConfirmation(email)
        }
        TextButton(onClick = onOpenLogin) { Text("I have confirmed my email") }
    }
}

@Composable
fun ForgotPasswordScreen(container: AppContainer, onBack: () -> Unit) {
    val viewModel: AuthViewModel = viewModel { AuthViewModel(container.requireAuth()) }
    var email by rememberSaveable { mutableStateOf("") }
    val state = viewModel.state
    val submit: () -> Unit = { viewModel.requestPasswordReset(email) }

    AuthPage(title = "Reset your password", subtitle = "Enter your email address and we will send you a link to choose a new one.") {
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { submit() }),
        )
        Messages(state)
        PrimaryButton("Send reset link", state.busy, submit)
        TextButton(onClick = onBack) { Text("Back to log in") }
    }
}

/** Shown when the app was opened through the reset link and the user is signed in again. */
@Composable
fun NewPasswordScreen(container: AppContainer, onDone: () -> Unit) {
    val viewModel: AuthViewModel = viewModel { AuthViewModel(container.requireAuth()) }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    val state = viewModel.state
    val submit: () -> Unit = { viewModel.saveNewPassword(password, confirmation, onDone) }

    AuthPage(title = "Choose a new password", subtitle = "Your reset link worked. Pick a new password for your account.") {
        PasswordField(password, { password = it }, "New password (at least 6 characters)", ImeAction.Next) {}
        PasswordField(confirmation, { confirmation = it }, "Confirm new password", ImeAction.Done, submit)
        Messages(state)
        PrimaryButton("Save password", state.busy, submit)
        TextButton(onClick = onDone) { Text("Skip for now") }
    }
}

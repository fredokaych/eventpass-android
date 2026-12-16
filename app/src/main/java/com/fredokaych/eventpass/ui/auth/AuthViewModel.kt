package com.fredokaych.eventpass.ui.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fredokaych.eventpass.data.repository.AuthRepository
import com.fredokaych.eventpass.util.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

data class AuthUiState(
    val busy: Boolean = false,
    /** A sentence explaining the last failure, or null. */
    val error: String? = null,
    /** A confirmation such as "we sent you a link", or null. */
    val info: String? = null,
)

/** Runs the sign-in, sign-up and password-reset actions of the auth screens. */
class AuthViewModel(private val auth: AuthRepository) : ViewModel() {

    var state by mutableStateOf(AuthUiState())
        private set

    fun logIn(email: String, password: String) = launch {
        when {
            !email.isValidEmail() -> fail("Enter the email address you registered with.")
            password.isEmpty() -> fail("Enter your password.")
            else -> auth.signIn(email, password)
        }
    }

    /**
     * Creates the account. When Supabase wants the address confirmed first,
     * [onNeedsConfirmation] receives the email so the screen can explain the
     * next step; otherwise the session starts and the app moves on by itself.
     */
    fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        confirmation: String,
        onNeedsConfirmation: (String) -> Unit,
    ) = launch {
        val trimmedEmail = email.trim()
        when {
            fullName.trim().length < 2 -> fail("Enter your full name.")
            !trimmedEmail.isValidEmail() -> fail("Enter a valid email address.")
            phone.isNotBlank() && !phone.isValidPhone() ->
                fail("Enter a Kenyan phone number such as 0712345678 or +254712345678.")
            password.length < 6 -> fail("Password must be at least 6 characters.")
            password != confirmation -> fail("The two passwords do not match.")
            else -> {
                val confirmed = auth.signUp(fullName, trimmedEmail, phone, password)
                if (!confirmed) onNeedsConfirmation(trimmedEmail)
            }
        }
    }

    fun resendConfirmation(email: String) = launch {
        auth.resendConfirmation(email)
        state = state.copy(info = "We sent a new link to $email.")
    }

    fun requestPasswordReset(email: String) = launch {
        when {
            !email.isValidEmail() -> fail("Enter the email address you registered with.")
            else -> {
                auth.requestPasswordReset(email.trim())
                state = state.copy(info = "If an account exists for ${email.trim()}, we sent a link to it. Open the link on this phone to choose a new password.")
            }
        }
    }

    /** Saves the password chosen after the user opened the reset link. */
    fun saveNewPassword(password: String, confirmation: String, onSaved: () -> Unit) = launch {
        when {
            password.length < 6 -> fail("Password must be at least 6 characters.")
            password != confirmation -> fail("The two passwords do not match.")
            else -> {
                auth.setNewPassword(password)
                onSaved()
            }
        }
    }

    fun dismissMessages() {
        state = state.copy(error = null, info = null)
    }

    private fun fail(message: String) {
        state = state.copy(error = message)
    }

    private fun launch(action: suspend () -> Unit) = viewModelScope.launch {
        state = AuthUiState(busy = true)
        try {
            action()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Throwable) {
            state = state.copy(error = failure.toUserMessage())
        }
        state = state.copy(busy = false)
    }
}

private val emailPattern = Regex("^[A-Za-z0-9.+_-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
private val phonePattern = Regex("^(\\+?254|0)(7|1)\\d{8}$")

fun String.isValidEmail(): Boolean = emailPattern.matches(trim())

/** Kenyan mobile numbers: 07XXXXXXXX, 01XXXXXXXX, +2547XXXXXXXX or 2547XXXXXXXX. */
fun String.isValidPhone(): Boolean = phonePattern.matches(replace(" ", "").replace("-", ""))

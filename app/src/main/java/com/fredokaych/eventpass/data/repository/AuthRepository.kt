package com.fredokaych.eventpass.data.repository

import android.content.Intent
import com.fredokaych.eventpass.data.model.Profile
import com.fredokaych.eventpass.data.remote.Supabase
import com.fredokaych.eventpass.util.isSoleOwnerText
import com.fredokaych.eventpass.util.serverMessage
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.handleDeeplinks
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.auth.user.UserSession
import io.github.jan.supabase.exceptions.RestException
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Sign-up, log-in, password reset, profile and account deletion. The session
 * itself is kept by the Supabase SDK, which also refreshes its access token.
 */
class AuthRepository(private val client: SupabaseClient) {

    private val auth get() = client.auth
    private val postgrest get() = client.postgrest

    /** Loading -> SignedOut, or Authenticated once a session is stored or created. */
    val sessionStatus: StateFlow<SessionStatus> get() = auth.sessionStatus

    val currentUserId: String? get() = auth.currentUserOrNull()?.id

    val isEmailConfirmed: Boolean get() = auth.currentUserOrNull()?.emailConfirmedAt != null

    /**
     * Creates the account. Returns true when Supabase signed the user in
     * straight away (its "Confirm email" setting is off), and false when the
     * user must first confirm their email address.
     */
    suspend fun signUp(fullName: String, email: String, phone: String, password: String): Boolean {
        val user = auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject {
                put("full_name", fullName.trim())
                if (phone.isNotBlank()) put("phone", phone.trim())
            }
        }
        // The SDK returns no user at all when it signed the user in directly.
        return user == null || user.emailConfirmedAt != null
    }

    suspend fun signIn(email: String, password: String) {
        auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
    }

    /** Sends the "confirm your email" message again. */
    suspend fun resendConfirmation(email: String) {
        auth.resendEmail(OtpType.Email.SIGNUP, email.trim())
    }

    /** Asks Supabase to email a "choose a new password" link. */
    suspend fun requestPasswordReset(email: String) {
        auth.resetPasswordForEmail(email.trim(), Supabase.PASSWORD_RESET_URL)
    }

    /** Called after the user opened the reset link and is signed in again. */
    suspend fun setNewPassword(password: String) {
        auth.updateUser { this.password = password }
    }

    suspend fun signOut() {
        auth.signOut()
    }

    /** Tries again to refresh the stored session after the network came back. */
    suspend fun retrySession() {
        auth.refreshCurrentSession()
    }

    suspend fun profile(): Profile? {
        val userId = currentUserId ?: return null
        return postgrest.from("profiles").select {
            filter { eq("id", userId) }
            limit(1)
        }.decodeList<Profile>().firstOrNull()
    }

    suspend fun updateProfile(fullName: String, phone: String) {
        val userId = currentUserId ?: return
        postgrest.from("profiles").update(
            buildJsonObject {
                put("full_name", fullName.trim())
                put("phone", phone.trim().ifBlank { null })
            },
        ) {
            filter { eq("id", userId) }
        }
    }

    /**
     * Deletes the signed-in account and everything attached to it. Supabase
     * refuses with an error while the user is the only owner of an organisation.
     */
    suspend fun deleteAccount() {
        postgrest.rpc("delete_own_account")
    }

    /** Lets the Supabase SDK read the confirmation or reset link the app was opened with. */
    fun handleDeepLink(
        intent: Intent,
        onSession: (UserSession) -> Unit,
        onError: (Throwable) -> Unit = {},
    ) = client.handleDeeplinks(intent, onSession, onError)
}

/** True when the database refused the deletion because the user is a sole owner. */
fun Throwable.isSoleOwnerBlock(): Boolean =
    (this as? RestException)?.serverMessage()?.let(::isSoleOwnerText) ?: false

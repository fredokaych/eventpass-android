package com.fredokaych.eventpass.di

import android.content.Context
import com.fredokaych.eventpass.EventPassApp
import com.fredokaych.eventpass.data.remote.Supabase
import com.fredokaych.eventpass.data.repository.AuthRepository
import com.fredokaych.eventpass.data.repository.EventRepository
import io.github.jan.supabase.SupabaseClient
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * The one place where the repositories are created. Screens ask the
 * Application for this container instead of opening their own connections,
 * so every screen shares one Supabase client and one stored session.
 */
class AppContainer(supabaseUrl: String, publishableKey: String) {

    /** False until secrets.properties provides the project URL and key (debug builds only). */
    val isConfigured = supabaseUrl.isNotBlank() && publishableKey.isNotBlank()

    private val client: SupabaseClient? =
        if (isConfigured) Supabase.createClient(supabaseUrl, publishableKey) else null

    val authRepository: AuthRepository? = client?.let(::AuthRepository)
    val eventRepository: EventRepository? = client?.let(::EventRepository)

    /**
     * True from the moment the app is opened through a password-reset link
     * until the new password has been saved. The root screen shows the
     * "choose a new password" screen while this flag is set.
     */
    val passwordResetRequested = MutableStateFlow(false)

    /** For screens that are only reachable in a configured build. */
    fun requireAuth(): AuthRepository = checkNotNull(authRepository) { "Supabase is not configured" }

    fun requireEvents(): EventRepository = checkNotNull(eventRepository) { "Supabase is not configured" }
}

/** Gives composables access to the shared container. */
fun Context.appContainer(): AppContainer = (applicationContext as EventPassApp).container

package com.fredokaych.eventpass.data.remote

import com.fredokaych.eventpass.data.model.RpcReply
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.postgrest.result.PostgrestResult
import io.github.jan.supabase.serializer.KotlinXSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * Creates the one Supabase client the whole app shares, and reads the JSON
 * replies of the database functions.
 */
object Supabase {

    /** Custom URL scheme of the links Supabase emails to the user. */
    const val DEEP_LINK_SCHEME = "eventpass"

    /** Host of the link that confirms a sign-up. */
    const val SIGN_UP_HOST = "login-callback"

    /** Host of the link that lets the user choose a new password. */
    const val PASSWORD_RESET_HOST = "reset-password"

    val PASSWORD_RESET_URL = "$DEEP_LINK_SCHEME://$PASSWORD_RESET_HOST"

    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }

    fun createClient(url: String, publishableKey: String): SupabaseClient = createSupabaseClient(url, publishableKey) {
        defaultSerializer = KotlinXSerializer(json)
        install(Auth) {
            scheme = DEEP_LINK_SCHEME
            host = SIGN_UP_HOST
            autoLoadFromStorage = true
            alwaysAutoRefresh = true
        }
        install(Postgrest)
    }

    /** Turns the JSON object returned by a database function into [RpcReply]. */
    fun PostgrestResult.toReply(): RpcReply {
        val obj = decodeAs<JsonObject>()
        return RpcReply(
            success = obj.bool("success"),
            code = obj.text("code"),
            message = obj.text("message"),
            registrationId = obj.string("registration_id"),
            ticketCode = obj.string("ticket_code"),
            attendeeName = obj.string("attendee_name"),
        )
    }

    private fun JsonObject.bool(key: String): Boolean =
        (this[key] as? JsonPrimitive)?.booleanOrNull ?: false

    private fun JsonObject.text(key: String): String = string(key) ?: ""

    /** The text of a JSON string, or null when the key is missing or holds null. */
    private fun JsonObject.string(key: String): String? {
        val primitive = this[key] as? JsonPrimitive ?: return null
        if (primitive is JsonNull) return null
        return primitive.content.takeIf { it.isNotEmpty() }
    }
}

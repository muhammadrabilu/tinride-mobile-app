package com.tinride.shared.data.local.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

/** The signed-in user, as the server sends it (GET /users/me, and inside the login response). */
@Serializable
data class User(
    val id: String? = null,
    val name: String? = null,
    val email: String? = null,
    val phoneNumber: String? = null,
    val profileImage: String? = null,
    // Collected at sign up (spec 02 Auth): "Plateau", "Jos North"
    val state: String? = null,
    val localGovernment: String? = null,
    /** The chosen buddy avatar (design 29 Profile): bear, rabbit, fox, panda, cat; null shows initials. */
    val avatar: String? = null,
    /** Rider (or driver) rating and trip count, for the profile header. */
    val rating: Double? = null,
    val trips: Int? = null,
    // Kept as the raw string so a role the app doesn't know yet can't break decoding of the whole user
    val role: String? = null,
) {
    val userRole: UserRole get() = UserRole.from(role)

    val firstName: String? get() = name?.trim()?.split(" ")?.firstOrNull()?.takeIf { it.isNotEmpty() }

    /** "Jos North, Plateau", or null when sign up didn't collect it. */
    val area: String? get() = listOfNotNull(localGovernment, state).filter { it.isNotBlank() }.joinToString(", ").ifEmpty { null }
}

/**
 * Who the account is (spec: Passenger, Driver, Park, Admin). Passengers, drivers and motor-park operators use the
 * phone app, each with their own home and bottom bar; admins use the desktop admin app. Aikas (Tin Ride staff who run
 * errands) are dispatched by admins and have no app of their own in the spec.
 */
enum class UserRole {
    PASSENGER, DRIVER, PARK, ADMIN;

    companion object {
        // Missing or unknown roles fall back to passenger, the least-privileged phone experience
        fun from(value: String?): UserRole = entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: PASSENGER
    }
}

/** Passenger sign up (design 02); the code then goes by SMS as at login (docs/api/auth.md). */
@kotlinx.serialization.Serializable
data class PassengerSignup(
    val name: String,
    val phoneNumber: String,
    val state: String,
    val localGovernment: String,
    // Always sent: the app's Json leaves out default values; explicit so the server never has to guess
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault val channel: String = "WHATSAPP",
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault val role: String = "passenger",
)

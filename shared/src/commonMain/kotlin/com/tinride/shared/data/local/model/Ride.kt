package com.tinride.shared.data.local.model

import kotlinx.serialization.Serializable

// City rides (spec 19 Places, 20 Book, 26 Live Trip, 27 Scan). API contract: docs/api/rides.md.
// Enum-like fields are Strings on the wire with a typed getter, so a value the app doesn't know yet can't break
// decoding of the whole response (same as User.role).

/** A point the passenger can be picked up at or go to. */
@Serializable
data class Place(
    val id: String? = null,
    val name: String = "",
    val address: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
)

/** A saved place: "Home", "Office", "Church". */
@Serializable
data class SavedPlace(
    val label: String = "",
    val place: Place? = null,
)

/** Car, keke or motorcycle. Fares scale by vehicle (car × 1.0, keke × 0.7, motorcycle × 0.55; the server applies it). */
enum class Vehicle(val label: String) {
    CAR("Car"), KEKE("Keke"), MOTORCYCLE("Motorcycle");

    companion object {
        fun from(value: String?): Vehicle? = entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
    }
}

/** What the server quotes for a route: one option per vehicle. */
@Serializable
data class RideEstimate(
    val distanceKm: Double? = null,
    val durationMin: Int? = null,
    val highDemand: Boolean = false,
    val options: List<RideOption> = emptyList(),
    /** The road route as Google's encoded polyline, drawn on the Book map. */
    val route: String? = null,
)

@Serializable
data class RideOption(
    val vehicle: String? = null,
    /** Total in naira, booking fee included, as the passenger will pay it. */
    val fare: Long = 0,
    /** Minutes until a driver of this type can reach the pickup. */
    val pickupEtaMin: Int? = null,
) {
    val vehicleType: Vehicle? get() = Vehicle.from(vehicle)
}

/** Where a ride is. Unknown values read as [UNKNOWN] so the screen can still show the rest. */
enum class RideStatus {
    /** Looking for a driver. */
    SEARCHING,

    /** A driver accepted and is driving to the pickup. */
    ACCEPTED,

    /** The driver is at the pickup; the waiting timer runs and the passenger scans the driver's ID. */
    ARRIVED,

    /** On the way to the destination. */
    IN_PROGRESS,
    COMPLETED,
    CANCELLED,
    UNKNOWN;

    val isActive: Boolean get() = this in listOf(SEARCHING, ACCEPTED, ARRIVED, IN_PROGRESS)
    val canCancel: Boolean get() = this in listOf(SEARCHING, ACCEPTED, ARRIVED)

    companion object {
        fun from(value: String?): RideStatus = entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: UNKNOWN
    }
}

@Serializable
data class Ride(
    val id: String = "",
    val status: String? = null,
    val pickup: Place? = null,
    val dropoff: Place? = null,
    val vehicle: String? = null,
    val goAndCome: Boolean = false,
    /** The fare quoted when booking. */
    val fare: Long = 0,
    /** Fare plus waiting fees so far; what the passenger pays in cash if the trip ended now. */
    val fareSoFar: Long? = null,
    val distanceKm: Double? = null,
    val durationMin: Int? = null,
    /** The 4-digit code the passenger tells the driver at pickup. */
    val pin: String? = null,
    val driver: RideDriver? = null,
    /** Minutes until the driver reaches the pickup, while ACCEPTED. */
    val driverEtaMin: Int? = null,
    /** When the driver arrived (epoch ms); the waiting timer counts from here. */
    val arrivedAt: Long? = null,
    /** Naira per minute of waiting after the driver arrives (spec: ₦25). */
    val waitingFeePerMin: Long = 25,
    /** Whether the passenger has scanned the driver's ID card for this ride. */
    val driverVerified: Boolean = false,
    val cancelReason: String? = null,
    /** The road route (encoded polyline), for the map. */
    val route: String? = null,
    /** Where the driver is now, while they're on this ride. */
    val driverLocation: LatLng? = null,
    /** Cancelled because no driver could take it (not by anyone): Live Trip offers Try again. */
    val noDriverFound: Boolean = false,
    /** After the trip: the passenger's rating of the driver (null until given), and whether they can still rate (24 h). */
    val myRating: MyRating? = null,
    val canRate: Boolean = false,
) {
    val rideStatus: RideStatus get() = RideStatus.from(status)
    val vehicleType: Vehicle? get() = Vehicle.from(vehicle)
}

@Serializable
data class RideDriver(
    val id: String? = null,
    val name: String? = null,
    val phoneNumber: String? = null,
    val rating: Double? = null,
    val trips: Int? = null,
    /** NIN checked by Tin Ride. */
    val ninVerified: Boolean = false,
    /** "Toyota Corolla" */
    val vehicleModel: String? = null,
    val vehicleColor: String? = null,
    val plateNumber: String? = null,
)

/** The answer to scanning a driver's ID card QR for a ride. */
@Serializable
data class DriverCheck(
    /** True when the card belongs to this ride's driver and is valid. */
    val valid: Boolean = false,
    val message: String? = null,
)
/** A position sent by the backend. */
@Serializable
data class LatLng(val lat: Double = 0.0, val lng: Double = 0.0)

package com.tinride.shared.data.local.model

import kotlinx.serialization.Serializable

// Activity (design 18). API contract: docs/api/activity.md.

/** One line in Activity: a ride, an errand, a scheduled ride or a receipt. */
@Serializable
data class ActivityItem(
    val id: String = "",
    /** "Bauchi Road, Jos North → Jos Main Market" */
    val title: String = "",
    /** Epoch ms: when it happened (or is scheduled for). Groups the list by day. */
    val at: Long = 0,
    val vehicle: String? = null,
    val distanceKm: Double? = null,
    /** Naira paid; null when nothing was charged (cancelled). */
    val amount: Long? = null,
    /** COMPLETED, CANCELLED, SCHEDULED, IN_PROGRESS, ... */
    val status: String? = null,
    /** The other person, shortened: "Ahmed D." (drivers' trips, 37). */
    val person: String? = null,
) {
    val vehicleType: Vehicle? get() = Vehicle.from(vehicle)
}

/** A ride booked for later (design 22). */
@Serializable
data class ScheduledRide(
    val id: String = "",
    val pickup: Place? = null,
    val dropoff: Place? = null,
    val vehicle: String? = null,
    /** Epoch ms of the pickup. */
    val at: Long = 0,
    /** ONCE or WEEKDAYS. */
    val repeat: String = "ONCE",
    val goAndCome: Boolean = false,
)

/**
 * One finished trip (GET /driver/trips/{id}, /rides/{id}/details). Times are epoch ms. [tripFare] booked, [waitingFee]
 * added by waiting, [total] paid (null when cancelled); [commission] and [kept] only for drivers. [person]: the driver
 * for passengers, the passenger ("Amina M.") for drivers; [vehicleDetails] the driver's car, for passengers.
 */
@Serializable
data class TripDetails(
    val id: String = "",
    val status: String = "",
    val pickup: Place? = null,
    val dropoff: Place? = null,
    val vehicle: String? = null,
    val goAndCome: Boolean = false,
    val requestedAt: Long = 0,
    val startedAt: Long? = null,
    val endedAt: Long? = null,
    val distanceKm: Double? = null,
    val durationMin: Int? = null,
    val tripFare: Long = 0,
    val waitingFee: Long = 0,
    val total: Long? = null,
    val commission: Long? = null,
    val kept: Long? = null,
    val cancelReason: String? = null,
    val person: String? = null,
    val vehicleDetails: String? = null,
    val route: String? = null,
    /** What you gave this trip (null until rated), and whether you can still rate it (24 hours after the end). */
    val myRating: MyRating? = null,
    val canRate: Boolean = false,
) {
    val vehicleType: Vehicle? get() = Vehicle.from(vehicle)
}

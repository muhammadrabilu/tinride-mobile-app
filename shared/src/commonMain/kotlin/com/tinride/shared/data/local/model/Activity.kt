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

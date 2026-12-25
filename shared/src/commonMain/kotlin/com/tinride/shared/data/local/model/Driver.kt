package com.tinride.shared.data.local.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

// Driver home (design 35). API contract: docs/api/driver.md.

/** Today's numbers and availability for the driver header and commission card. Missing values show "—". */
@Serializable
data class DriverSummary(
    val online: Boolean = false,
    /** Naira the driver collected today (cash). */
    val todayEarnings: Long? = null,
    val todayTrips: Int? = null,
    val onlineMinutes: Int? = null,
    /** Unpaid 13% commission; the account is flagged at [commissionLimit]. */
    val commissionOwed: Long? = null,
    val commissionLimit: Long = 5_000,
    /** Flagged for unpaid commission: can't go online; [flagMessage] says what to do. */
    val flagged: Boolean = false,
    val flagMessage: String? = null,
)

/** A ride offered to the driver ("NEW RIDE REQUEST"). */
@Serializable
data class RideRequest(
    val id: String = "",
    val pickup: Place? = null,
    val pickupDistanceKm: Double? = null,
    val pickupEtaMin: Int? = null,
    val dropoff: Place? = null,
    val tripDistanceKm: Double? = null,
    val tripDurationMin: Int? = null,
    /** Cash fare the passenger pays. */
    val fare: Long = 0,
    /** Tin Ride's 13% of [fare]. */
    val commission: Long = 0,
    /** What the driver keeps: [fare] − [commission]. */
    val driverKeeps: Long = 0,
    /** Seconds left to answer (the ringed number on the card). */
    val expiresInSec: Int? = null,
)

/** Trips tab (37): this week after the fee, then the trips (ActivityItem with [ActivityItem.person]). */
@Serializable
data class DriverTrips(
    val weekKept: Long? = null,
    val weekTrips: Int? = null,
    val weekDistanceKm: Double? = null,
    val rating: Double? = null,
    val items: List<ActivityItem> = emptyList(),
    /** Pages of 30; [hasMore]: scroll for the next. */
    val page: Int = 0,
    val hasMore: Boolean = false,
)

/** Earnings (39) for today, this week or this month. */
@Serializable
data class DriverEarnings(
    /** "Mon to Sat, 9 to 14 Nov" */
    val label: String? = null,
    val kept: Long = 0,
    val faresCollected: Long = 0,
    val commission: Long = 0,
    /** Trips and errands. */
    val jobs: Int = 0,
    /** Week only: what was kept each day, Monday first. */
    val days: List<DayKept> = emptyList(),
    val commissionOwed: Long? = null,
    val commissionLimit: Long = 5_000,
    val flagged: Boolean = false,
)

@Serializable
data class DayKept(val label: String = "", val kept: Long = 0, val today: Boolean = false)

/** Commission (40): owed, the flag limit, recent jobs and where to pay. */
@Serializable
data class DriverCommission(
    val owed: Long = 0,
    val limit: Long = 5_000,
    val recent: List<CommissionLine> = emptyList(),
    val bankName: String? = null,
    val accountNumber: String? = null,
    val accountName: String? = null,
    /** A receipt was uploaded and is waiting for Tin HQ to check it. */
    val receiptPending: Boolean = false,
    /** Paid ahead (naira): used up by the next rides' commission. */
    val credit: Long = 0,
    /** Flagged (by the system at the limit, or by Tin HQ): no going online until it's cleared. */
    val flagged: Boolean = false,
    val flaggedManually: Boolean = false,
    val flagReason: String? = null,
    /** The last receipt was rejected and nothing newer was sent: Tin HQ's reason. */
    val rejectedReason: String? = null,
    /** Tin Ride receipts for approved payments, newest first. */
    val receipts: List<CommissionReceipt> = emptyList(),
)

/** A Tin Ride receipt (TR-PAY-000123); [url] opens the PDF for a day (signed, no login needed). */
@Serializable
data class CommissionReceipt(val number: String = "", val amount: Long = 0, val method: String = "", val issuedAt: String? = null, val url: String? = null)

@Serializable
data class CommissionLine(val title: String = "", val fare: Long = 0, val commission: Long = 0)

/** The driver's Tin Ride ID card (38); passengers scan [qr] (an opaque code, see docs/api/rides.md). */
@Serializable
data class DriverIdCard(
    val name: String = "",
    val idNumber: String = "",
    val vehicle: String? = null,
    val vehicleType: String? = null,
    val plate: String? = null,
    /** "Dec 2026" */
    val validUntil: String? = null,
    val approved: Boolean = false,
    val qr: String = "",
)

/** Driver tools (33): busy zones for a time window, and the services the driver takes. */
@Serializable
data class DriverTools(
    val zones: List<DemandZone> = emptyList(),
    val services: DriverServices = DriverServices(),
)

@Serializable
data class DemandZone(
    val name: String = "",
    /** VERY_BUSY, BUSY or QUIET */
    val level: String = "BUSY",
    val multiplier: Double = 1.0,
    val minutesAway: Int? = null,
    /** Where on the heat map, 0..1 across and down. */
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    /** 0..1: how big the heat spot is. */
    val heat: Float = 0.5f,
    /** Short name on the map: "Terminus". */
    val short: String? = null,
)

@Serializable
data class DriverServices(
    val rides: Boolean = true,
    val errands: Boolean = true,
    val deliveries: Boolean = true,
    val goAndCome: Boolean = true,
    val scheduled: Boolean = false,
)

/** The driver's current trip (36). */
@Serializable
data class DriverTrip(
    val id: String = "",
    /** TO_PICKUP, ARRIVED, IN_TRIP, COMPLETED, CANCELLED */
    val status: String = "TO_PICKUP",
    val passenger: TripPassenger = TripPassenger(),
    val pickup: Place? = null,
    val dropoff: Place? = null,
    val fare: Long = 0,
    val etaMin: Int? = null,
    val distanceKm: Double? = null,
    /** The next turn, when the server has one. */
    val instruction: NavInstruction? = null,
    /** 0..1 along the drawn route. */
    val progress: Float? = null,
    /** The road route (encoded polyline), for the map. */
    val route: String? = null,
    /** After the trip: the driver's rating of the passenger, and whether they can still rate. */
    val myRating: MyRating? = null,
    val canRate: Boolean = false,
)

@Serializable
data class TripPassenger(val name: String = "", val rating: Double? = null, val trips: Int? = null, val phone: String? = null)

@Serializable
data class NavInstruction(val distanceM: Int = 0, val text: String = "", /** LEFT, RIGHT, STRAIGHT */ val turn: String = "STRAIGHT")

/** Where a new driver is in registration (34): six steps, done up to [step] − 1; [step] is the current one. */
@Serializable
data class DriverOnboarding(
    val approved: Boolean = false,
    /** PENDING, APPROVED, REJECTED or SUSPENDED; with [statusReason], Tin HQ's reason for the last two. */
    val status: String? = null,
    val statusReason: String? = null,
    /** 1 Apply · 2 NIN and next of kin · 3 Office visit · 4 Document check · 5 Training · 6 Approved */
    val step: Int = 2,
    val appointment: OfficeAppointment? = null,
    /** What to bring; [DocumentToBring.note] is "Valid", "Recent", … */
    val documents: List<DocumentToBring> = emptyList(),
)

@Serializable
data class OfficeAppointment(
    /** "Mon 16 Nov · 10:00 AM" */
    val at: String = "",
    val address: String = "",
)

@Serializable
data class DocumentToBring(val name: String = "", val note: String? = null)

/** 32 Verify your identity. */
/** 03 Driver sign up; the code then goes by [channel] as at login. */
@Serializable
data class DriverSignup(
    val firstName: String,
    val lastName: String,
    /** ISO date: 1990-05-14 */
    val dateOfBirth: String,
    /** MALE, FEMALE or OTHER */
    val gender: String,
    val phoneNumber: String,
    val channel: String,
    // Always sent: the app's Json leaves out default values, and the server needs the role to know it's a driver
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault val role: String = "driver",
)

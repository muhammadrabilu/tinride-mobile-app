package com.tinride.admin.api

import kotlinx.serialization.Serializable

// Everything has a default so a new or missing field never fails a screen.

@Serializable
data class Page<T>(
    val items: List<T> = emptyList(),
    val page: Int = 0,
    val size: Int = 50,
    val total: Long = 0,
)

@Serializable
data class OtpSent(
    // Milliseconds until another code can be requested
    val resentCount: Long? = null,
)

/** A driver as Tin HQ sees it (GET admin/drivers). status: PENDING, APPROVED, REJECTED, SUSPENDED. */
@Serializable
data class AdminDriver(
    val id: String = "",
    val name: String? = null,
    val phoneNumber: String? = null,
    val status: String = "PENDING",
    val statusReason: String? = null,
    val signedUpAt: String? = null,
    val dateOfBirth: String? = null,
    val gender: String? = null,
    val idNumber: String? = null,
    val approvedAt: String? = null,
    val vehicleType: String? = null,
    val vehicleModel: String? = null,
    val vehicleColor: String? = null,
    val plateNumber: String? = null,
    val online: Boolean = false,
    val completedTrips: Long = 0,
    val profileImage: String? = null,
    /** Unpaid commission (naira) and whether they're flagged for it. */
    val commissionOwed: Long = 0,
    val flagged: Boolean = false,
    val flagReason: String? = null,
    /** The driver deleted their account: no name or number; trips and payments stay. Can't be undone. */
    val deleted: Boolean = false,
    /** The average of their last 100 ratings (null under 3), how many in all, and "low": under 4.0 over 10 or more. */
    val rating: Double? = null,
    val ratingCount: Int = 0,
    val lowRating: Boolean = false,
)

/** One passenger's rating of a driver (GET admin/drivers/{id}/ratings). [at]: ISO time. */
@Serializable
data class AdminRating(
    val rideId: String = "",
    val rideTitle: String = "",
    val stars: Int = 0,
    val tags: List<String> = emptyList(),
    val note: String? = null,
    val at: String = "",
)

/** 4.94 → "4.9"; null (fewer than 3 ratings) → "—". */
fun ratingText(rating: Double?): String = rating?.let { "%.1f".format(java.util.Locale.ROOT, it) } ?: "—"

/**
 * A commission payment (GET admin/payments). method: BANK_TRANSFER, CASH, REVERSAL; status: PENDING, APPROVED,
 * REJECTED. Links (proof, receipt) are signed and open in the browser for a day.
 */
@Serializable
data class AdminPayment(
    val id: String = "",
    val driverId: String = "",
    val driverName: String? = null,
    val driverPhone: String? = null,
    val driverIdNumber: String? = null,
    val method: String = "BANK_TRANSFER",
    val status: String = "PENDING",
    val claimedAmount: Long? = null,
    val amount: Long? = null,
    val driverOwes: Long = 0,
    val proofUrl: String? = null,
    val proofType: String? = null,
    val createdAt: String? = null,
    val reviewedAt: String? = null,
    val reviewedBy: String? = null,
    val rejectReason: String? = null,
    val note: String? = null,
    val receiptNumber: String? = null,
    val receiptUrl: String? = null,
    val reversed: Boolean = false,
)

@Serializable
data class FlagEntry(val flagged: Boolean = false, val reason: String? = null, val by: String? = null, val owed: Long = 0, val at: String? = null)

/** A driver's commission: owed, the flag (by hand or automatic), payments, and when they were flagged or cleared. */
@Serializable
data class DriverCommission(
    val owed: Long = 0,
    val credit: Long = 0,
    val limit: Long = 5_000,
    val flagged: Boolean = false,
    val flaggedManually: Boolean = false,
    val flagReason: String? = null,
    val flaggedAt: String? = null,
    val payments: List<AdminPayment> = emptyList(),
    val flagHistory: List<FlagEntry> = emptyList(),
)

@Serializable
data class AmountBody(val amount: Long? = null, val note: String? = null)

/** The vehicle as checked at the office (PUT admin/drivers/{id}/vehicle). */
@Serializable
data class DriverApproval(val vehicleType: String, val vehicleModel: String, val vehicleColor: String, val plateNumber: String)

/** The fare rules HQ sets (GET/PUT admin/fares): naira amounts, multipliers (×) and percentages. */
@Serializable
data class FareRules(
    val baseFare: Long = 350,
    val perKm: Long = 100,
    val perMinute: Long = 15,
    val minimumFare: Long = 600,
    val highDemandMultiplier: Double = 1.3,
    val carFactor: Double = 1.0,
    val kekeFactor: Double = 0.7,
    val motorcycleFactor: Double = 0.55,
    val goAndComeMultiplier: Double = 2.0,
    val bookingFeePercent: Double = 2.0,
    val waitingFeePerMinute: Long = 25,
    val commissionPercent: Double = 13.0,
    val commissionLimit: Long = 5_000,
)

/** The settings, who changed them last, and what they make of an example trip. */
@Serializable
data class Fares(
    val rules: FareRules = FareRules(),
    val updatedAt: String? = null,
    val updatedBy: String? = null,
    val exampleKm: Double = 5.0,
    val exampleMinutes: Int = 15,
    val exampleFares: Map<String, Long> = emptyMap(),
)

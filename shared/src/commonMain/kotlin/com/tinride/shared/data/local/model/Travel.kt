package com.tinride.shared.data.local.model

import kotlinx.serialization.Serializable

// Travel by park (designs 07 Travel, 08 Park detail, 09 Confirm details, 10 My bookings). API: docs/api/travel.md.

/** A popular route from the passenger's city (07): "Jos → Abuja · 230 km · ~4.5 h · 5 parks · from ₦10,500". */
@Serializable
data class TravelRoute(
    val from: String = "",
    val to: String = "",
    val distanceKm: Int? = null,
    /** "~4.5 h" */
    val duration: String? = null,
    val parks: Int = 0,
    val fromPrice: Long? = null,
)

/** A motor park as passengers see it. */
@Serializable
data class TravelPark(
    val id: String = "",
    val name: String = "",
    val address: String? = null,
    val phone: String? = null,
    /** "Gold verified"; null when not verified. */
    val badge: String? = null,
    val rating: Double? = null,
    val onTimePercent: Int? = null,
    val trips: Int? = null,
    val yearsOnTinRide: Int? = null,
    /** "Air conditioning", "Free WiFi", "Phone charging", "Luggage space", "Luxury 18-seater" */
    val amenities: List<String> = emptyList(),
    val reviews: List<ParkReview> = emptyList(),
    val goodToKnow: List<String> = emptyList(),
) {
    /** "Plateau Express Park" → "PE" */
    val initials: String get() = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
}

@Serializable
data class ParkReview(val name: String = "", val stars: Int = 5, val text: String = "")

/** One search result: a park on the route, its cheapest seat and next departure that day. */
@Serializable
data class ParkResult(
    val park: TravelPark = TravelPark(),
    val price: Long? = null,
    /** "6:30 AM" */
    val nextDeparture: String? = null,
    val seatsLeft: Int? = null,
)

/** A departure (08): a time, the vehicle's seats and which are taken. Seat 1 and 2 are the front row. */
@Serializable
data class Departure(
    val id: String = "",
    /** "6:30 AM" */
    val time: String = "",
    val leavesAt: Long? = null,
    val seats: Int = 18,
    val taken: List<Int> = emptyList(),
    /** Naira per seat. */
    val price: Long = 0,
    /** Extra for the front row (seats 1–2). */
    val frontRowExtra: Long = 0,
) {
    val seatsLeft: Int get() = seats - taken.size
}

/** Park detail (08) for a route and day. */
@Serializable
data class ParkTrip(
    val park: TravelPark = TravelPark(),
    val from: String = "",
    val to: String = "",
    /** "Wed 2 Dec" */
    val day: String = "",
    val duration: String? = null,
    val distanceKm: Int? = null,
    val departures: List<Departure> = emptyList(),
)

/** A reservation (09, 10). Paid at the park; the app never takes money. */
@Serializable
data class TravelBooking(
    val id: String = "",
    /** "TR-48K2P9": shown at the park gate. */
    val code: String = "",
    val park: TravelPark = TravelPark(),
    val from: String = "",
    val to: String = "",
    /** "Thu 3 Dec · 8:00 AM" */
    val departs: String = "",
    val leavesAt: Long? = null,
    val seats: List<Int> = emptyList(),
    val total: Long = 0,
    /** CONFIRMED, LIVE (on the road), COMPLETED, CANCELLED */
    val status: String = "CONFIRMED",
    /** "Coaster 22-seater" */
    val vehicle: String? = null,
    val live: LiveProgress? = null,
)

@Serializable
data class LiveProgress(
    /** 0..1 along the route. */
    val progress: Float = 0f,
    val arrivesInMin: Int? = null,
    val coveredKm: Int? = null,
    /** Link the passenger can send to family. */
    val shareUrl: String? = null,
)

@Serializable
data class BookSeatsRequest(
    val parkId: String,
    val departureId: String,
    val seats: List<Int>,
    val name: String,
    val phone: String,
)

package com.tinride.shared.data.local.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable

// Motor-park screens (designs 12 Park dashboard, 16 Park account). API contract: docs/api/park.md.

@Serializable
data class ParkInfo(
    val name: String = "",
    val address: String? = null,
    /** Year the park joined, "since 2014". */
    val since: Int? = null,
    /** "Gold verified" etc.; null when not verified yet. */
    val badge: String? = null,
)

@Serializable
data class ParkDashboard(
    val park: ParkInfo = ParkInfo(),
    val acceptingBookings: Boolean = true,
    val unreadNotifications: Int = 0,
    val bookingsToday: Int? = null,
    val bookingsThisHour: Int? = null,
    val seatsFilledPercent: Int? = null,
    val seatsTotal: Int? = null,
    /** Naira to collect at the park today (cash & transfer). */
    val toCollect: Long? = null,
    val boarded: Int? = null,
    val boardingTotal: Int? = null,
    val departuresLeft: Int? = null,
    val nextDeparture: NextDeparture? = null,
    val demand: DemandHint? = null,
    val liveBookings: List<LiveBooking> = emptyList(),
    val alert: ParkAlert? = null,
)

@Serializable
data class NextDeparture(
    /** "Jos → Abuja" */
    val route: String = "",
    /** "8:00 AM" */
    val time: String = "",
    /** "Luxury 18-seater" */
    val vehicle: String? = null,
    /** "Bay 2" */
    val bay: String? = null,
    val plate: String? = null,
    /** Epoch ms; the card counts down to it. */
    val leavesAt: Long? = null,
    val seatsBooked: Int = 0,
    val seats: Int = 0,
    val waitlist: Int = 0,
)

/** Demand Radar teaser: "47 people searched Jos → Abuja for Friday. You only have 6 seats left…". */
@Serializable
data class DemandHint(
    val searches: Int = 0,
    val route: String = "",
    val day: String = "",
    val seatsLeft: Int = 0,
    /** Naira the park could earn by adding a bus. */
    val potential: Long = 0,
)

@Serializable
data class LiveBooking(
    val passengerName: String = "",
    val seats: Int = 1,
    /** "Jos → Abuja · Thu 3 Dec 8:00 AM" */
    val trip: String = "",
    /** Epoch ms of the booking; shown as "just now", "2 min ago". */
    val bookedAt: Long? = null,
)

@Serializable
data class ParkAlert(val title: String = "", val detail: String? = null)

@Serializable
data class ParkAccount(
    val park: ParkInfo = ParkInfo(),
    val verification: ParkVerification? = null,
    val plaque: ParkPlaque? = null,
    val ledger: ParkLedger? = null,
    val team: List<ParkStaff> = emptyList(),
    val plan: ParkPlan? = null,
)

@Serializable
data class ParkVerification(
    /** "Gold verified" */
    val title: String = "",
    /** "Top placement in passenger search" */
    val detail: String? = null,
    val level: Int? = null,
    val levels: Int? = null,
    /** "On-site visit", "50+ trips", "4.5★ rating" */
    val checks: List<String> = emptyList(),
)

@Serializable
data class ParkPlaque(
    /** "12 Oct 2026" */
    val installedOn: String? = null,
    /** Text encoded in the gate QR. */
    val qr: String? = null,
)

@Serializable
data class ParkLedger(
    val ticketsSold: Int? = null,
    val collected: Long? = null,
    val cash: Long? = null,
    val transfer: Long? = null,
)

@Serializable
data class ParkStaff(val name: String = "", val role: String = "", val active: Boolean = true)

@Serializable
data class ParkPlan(val name: String = "", val detail: String? = null, val active: Boolean = true)

// Park tabs (designs 13 Departures, 14 Demand radar, 15 Routes & fares) and registration (11).

/** A departure on the board (13). */
@Serializable
data class ParkDeparture(
    val id: String = "",
    /** "6:30" */
    val time: String = "",
    /** "AM" / "PM" */
    val period: String = "",
    /** "Jos → Abuja" */
    val route: String = "",
    val plate: String? = null,
    val driver: String? = null,
    /** DEPARTED, BOARDING or SCHEDULED */
    val status: String = "SCHEDULED",
    val seatsBooked: Int = 0,
    val seats: Int = 0,
    /** Naira expected from the seats booked. */
    val expected: Long = 0,
    val boarded: Int = 0,
)

@Serializable
data class NewDeparture(val routeId: String, val date: String, val time: String, val plate: String, val driver: String, val seats: Int)

/** Demand radar (14). */
@Serializable
data class ParkDemand(
    /** "Jos → Abuja" */
    val route: String = "",
    val growthPercent: Int? = null,
    val days: List<DaySearches> = emptyList(),
    val missing: List<MissedDemand> = emptyList(),
    val pricing: SmartPrice? = null,
    val compare: FareCompare? = null,
    val alert: PeakAlert? = null,
)

@Serializable
data class DaySearches(val label: String = "", val searches: Int = 0)

@Serializable
data class MissedDemand(
    val id: String = "",
    /** "Jos → Abuja · Fri" */
    val title: String = "",
    /** "47 searches · 6 seats left" */
    val detail: String = "",
    val potential: Long = 0,
    /** ADD_BUS, ADD_TRIP or NEW_ROUTE */
    val action: String = "ADD_BUS",
    /** "Add a bus", "Add 6:00 AM trip", "Open a new route" */
    val actionLabel: String = "",
)

@Serializable
data class SmartPrice(
    /** "Friday" */
    val day: String = "",
    val route: String = "",
    val suggested: Long = 0,
    val min: Long = 0,
    val max: Long = 0,
    val expectedFullPercent: Int? = null,
    val revenue: Long? = null,
    /** "2 buses" */
    val revenueNote: String? = null,
    val why: String? = null,
)

@Serializable
data class FareCompare(
    val cheapest: Long = 0,
    val average: Long = 0,
    val yours: Long = 0,
    val highest: Long = 0,
    /** Bold first: "#1 rated" */
    val rankTitle: String? = null,
    /** "2nd cheapest of 5 parks · 62% of searches open your page" */
    val rankDetail: String? = null,
)

@Serializable
data class PeakAlert(val title: String = "", val detail: String = "", val action: String = "")

@Serializable
data class DemandAction(val id: String, val action: String)

@Serializable
data class ApplyFare(val route: String, val day: String, val fare: Long)

/** A route the park runs (15). */
@Serializable
data class ParkRoute(
    val id: String = "",
    /** "Jos → Abuja" */
    val name: String = "",
    val distanceKm: Int? = null,
    val duration: String? = null,
    val active: Boolean = true,
    val fare: Long = 0,
    /** "6:30 AM" */
    val times: List<String> = emptyList(),
)

/** Park sign up (11): details first; documents and the on-site visit follow with Tin Ride. */
@Serializable
data class ParkSignup(
    val parkName: String,
    val ownerName: String,
    val phoneNumber: String,
    val city: String,
    val address: String,
    val vehicles: Int,
    val routes: List<String>,
    // Always sent: the app's Json leaves out default values, and the server needs the role to know it's a park
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault val channel: String = "WHATSAPP",
    @OptIn(ExperimentalSerializationApi::class) @EncodeDefault val role: String = "park",
)

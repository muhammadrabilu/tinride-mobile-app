package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.DriverCheck
import com.tinride.shared.data.local.model.Place
import com.tinride.shared.data.local.model.Ride
import com.tinride.shared.data.local.model.RideEstimate
import com.tinride.shared.data.local.model.ScheduledRide
import com.tinride.shared.data.local.model.Vehicle
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.Serializable
import org.koin.core.annotation.Single

/**
 * The route being put together on Places and Book. [vehicle] is the one tapped on Home, if any; [goAndCome] when
 * the passenger started from the Go & Come chip.
 */
data class RouteDraft(
    val pickup: Place? = null,
    val dropoff: Place? = null,
    val vehicle: Vehicle? = null,
    val goAndCome: Boolean = false,
    /** Started from Schedule: Places goes on to Schedule (22) instead of Book. */
    val forSchedule: Boolean = false,
    /** Started from an errand's "Deliver to": Places goes back to the errand once the address is chosen. */
    val forErrand: Boolean = false,
) {
    val complete: Boolean get() = pickup != null && dropoff != null
}

/**
 * Booking and following a city ride (spec 20 Book, 26 Live Trip, 27 Scan). The server prices every ride (fare
 * rules: docs/design/design-spec.md) and tracks its status; the app quotes, books, polls and cancels.
 *
 * API (docs/api/rides.md): POST /rides/estimate, POST /rides, GET /rides/active, GET /rides/{id},
 * POST /rides/{id}/cancel, POST /rides/{id}/verify-driver.
 */
@Single
class RideRepository(@HttpClientAuth private val httpClient: HttpClient) {

    private val _draft = MutableStateFlow(RouteDraft())
    val draft: StateFlow<RouteDraft> = _draft.asStateFlow()

    private val _estimate = MutableStateFlow<UIResponse<RideEstimate>>(UIResponse.Loading(false))
    val estimate: StateFlow<UIResponse<RideEstimate>> = _estimate.asStateFlow()

    private val _booking = MutableStateFlow<UIResponse<Ride>>(UIResponse.Loading(false))
    val booking: StateFlow<UIResponse<Ride>> = _booking.asStateFlow()

    private val _ride = MutableStateFlow<UIResponse<Ride>>(UIResponse.Loading(false))
    val ride: StateFlow<UIResponse<Ride>> = _ride.asStateFlow()

    /** The passenger's ride that hasn't finished, for Home's "ride in progress" banner. */
    private val _active = MutableStateFlow<Ride?>(null)
    val active: StateFlow<Ride?> = _active.asStateFlow()

    private val _cancel = MutableStateFlow<UIResponse<Unit>>(UIResponse.Loading(false))
    val cancel: StateFlow<UIResponse<Unit>> = _cancel.asStateFlow()

    private val _driverCheck = MutableStateFlow<UIResponse<DriverCheck>>(UIResponse.Loading(false))
    val driverCheck: StateFlow<UIResponse<DriverCheck>> = _driverCheck.asStateFlow()

    // Route draft

    fun setPickup(place: Place) = _draft.update { it.copy(pickup = place) }
    fun setDropoff(place: Place) = _draft.update { it.copy(dropoff = place) }
    fun swapRoute() = _draft.update { it.copy(pickup = it.dropoff, dropoff = it.pickup) }

    /** Starting from Home: a fresh destination, keeping the last pickup; [vehicle] and [goAndCome] are preselected on Book. */
    fun startDraft(vehicle: Vehicle?, goAndCome: Boolean = false, forSchedule: Boolean = false, forErrand: Boolean = false) =
        _draft.update { RouteDraft(pickup = it.pickup, vehicle = vehicle, goAndCome = goAndCome, forSchedule = forSchedule, forErrand = forErrand) }

    // Quote and book

    suspend fun estimate(goAndCome: Boolean) {
        val route = _draft.value
        val pickup = route.pickup ?: return
        val dropoff = route.dropoff ?: return
        _estimate.value = UIResponse.Loading(true)
        _estimate.value = try {
            val response = httpClient.post("/rides/estimate") { setBody(EstimateRequest(pickup, dropoff, goAndCome)) }
            if (response.status.isSuccess()) {
                val estimate = response.netWorkResponse<RideEstimate>().data
                if (estimate != null && estimate.options.isNotEmpty()) UIResponse.Success(estimate)
                else UIResponse.Error("No rides are available on this route right now.")
            } else {
                UIResponse.Error(response.errorMessageOr("Couldn't get a price for this route."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "get a price"))
        }
    }

    suspend fun book(vehicle: Vehicle, goAndCome: Boolean, quotedFare: Long) {
        val route = _draft.value
        val pickup = route.pickup ?: return
        val dropoff = route.dropoff ?: return
        _booking.value = UIResponse.Loading(true)
        _booking.value = try {
            val response = httpClient.post("/rides") {
                setBody(BookRequest(pickup, dropoff, vehicle.name, goAndCome, quotedFare))
            }
            val ride = if (response.status.isSuccess()) response.netWorkResponse<Ride>().data else null
            if (ride != null && ride.id.isNotEmpty()) {
                _active.value = ride
                _ride.value = UIResponse.Success(ride)
                UIResponse.Success(ride)
            } else {
                UIResponse.Error(response.errorMessageOr("Couldn't book the ride. Please try again."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "book the ride"))
        }
    }

    // Try again after "no drivers" (Live Trip): the same trip, at today's price. Separate from Book's estimate and
    // booking, so Book (still in the back stack) doesn't react to them.

    /** The fare now for the same trip and vehicle as [ride]. */
    suspend fun quoteFor(ride: Ride): UIResponse<Long> {
        val pickup = ride.pickup ?: return UIResponse.Error("Choose your trip again from Home.")
        val dropoff = ride.dropoff ?: return UIResponse.Error("Choose your trip again from Home.")
        return try {
            val response = httpClient.post("/rides/estimate") { setBody(EstimateRequest(pickup, dropoff, ride.goAndCome)) }
            val option = if (response.status.isSuccess()) {
                response.netWorkResponse<RideEstimate>().data?.options?.firstOrNull { it.vehicle.equals(ride.vehicle, ignoreCase = true) }
            } else null
            when {
                option != null -> UIResponse.Success(option.fare)
                response.status.isSuccess() -> UIResponse.Error("This vehicle isn't available on this route right now.")
                else -> UIResponse.Error(response.errorMessageOr("Couldn't get a price for this trip."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "get a price"))
        }
    }

    /** Books [ride]'s trip again at [fare] (from [quoteFor]); the new ride, searching for a driver. */
    suspend fun rebook(ride: Ride, fare: Long): UIResponse<Ride> {
        val pickup = ride.pickup ?: return UIResponse.Error("Choose your trip again from Home.")
        val dropoff = ride.dropoff ?: return UIResponse.Error("Choose your trip again from Home.")
        return try {
            val response = httpClient.post("/rides") {
                setBody(BookRequest(pickup, dropoff, ride.vehicle ?: "CAR", ride.goAndCome, fare))
            }
            val booked = if (response.status.isSuccess()) response.netWorkResponse<Ride>().data else null
            if (booked != null && booked.id.isNotEmpty()) {
                _active.value = booked
                _ride.value = UIResponse.Success(booked)
                UIResponse.Success(booked)
            } else {
                UIResponse.Error(response.errorMessageOr("Couldn't book the ride. Please try again."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "book the ride"))
        }
    }

    /** Clears a finished booking so coming back to Book doesn't jump to the trip again. */
    private val _schedule = MutableStateFlow<UIResponse<ScheduledRide>>(UIResponse.Loading(false))
    val schedule: StateFlow<UIResponse<ScheduledRide>> = _schedule.asStateFlow()

    /** Books the drafted route for later (design 22): POST /rides/scheduled. */
    suspend fun schedule(vehicle: Vehicle, at: Long, weekdays: Boolean, goAndCome: Boolean) {
        val route = _draft.value
        val pickup = route.pickup ?: return
        val dropoff = route.dropoff ?: return
        _schedule.value = UIResponse.Loading(true)
        _schedule.value = try {
            val response = httpClient.post("/rides/scheduled") {
                setBody(ScheduledRide(pickup = pickup, dropoff = dropoff, vehicle = vehicle.name, at = at,
                    repeat = if (weekdays) "WEEKDAYS" else "ONCE", goAndCome = goAndCome))
            }
            val saved = if (response.status.isSuccess()) response.netWorkResponse<ScheduledRide>().data else null
            if (saved != null) UIResponse.Success(saved)
            else UIResponse.Error(response.errorMessageOr("Couldn't schedule the ride. Please try again."))
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "schedule the ride"))
        }
    }

    fun resetSchedule() {
        _schedule.value = UIResponse.Loading(false)
    }

    fun resetBooking() {
        _booking.value = UIResponse.Loading(false)
    }

    // Follow the ride

    /** Home calls this to offer the ride that's still going. A failure keeps whatever was known. */
    suspend fun loadActive() {
        try {
            val response = httpClient.get("/rides/active")
            when {
                response.status == HttpStatusCode.NoContent -> _active.value = null
                response.status.isSuccess() -> _active.value = response.netWorkResponse<Ride>().data?.takeIf { it.rideStatus.isActive }
            }
        } catch (e: Exception) {
            println("RideRepository: active ride check failed: ${e.message}")
        }
    }

    /**
     * Fetches the ride. Polled every few seconds by the trip screen until realtime updates exist, so a failed
     * poll keeps the last good ride on screen and only shows an error when there's nothing to show.
     */
    suspend fun refresh(rideId: String) {
        val current = (_ride.value as? UIResponse.Success)?.data?.takeIf { it.id == rideId }
        if (current == null) _ride.value = UIResponse.Loading(true)
        try {
            val response = httpClient.get("/rides/$rideId")
            val ride = if (response.status.isSuccess()) response.netWorkResponse<Ride>().data else null
            if (ride != null) {
                _ride.value = UIResponse.Success(ride)
                _active.value = ride.takeIf { it.rideStatus.isActive }
            } else if (current == null) {
                _ride.value = UIResponse.Error(response.errorMessageOr("Couldn't load your ride."))
            }
        } catch (e: Exception) {
            if (current == null) _ride.value = UIResponse.Error(networkErrorMessage(e, action = "load your ride"))
        }
    }

    suspend fun cancel(rideId: String) {
        _cancel.value = UIResponse.Loading(true)
        _cancel.value = try {
            val response = httpClient.post("/rides/$rideId/cancel")
            if (response.status.isSuccess()) {
                response.netWorkResponse<Ride>().data?.let { _ride.value = UIResponse.Success(it) }
                _active.value = null
                UIResponse.Success(Unit)
            } else {
                UIResponse.Error(response.errorMessageOr("Couldn't cancel the ride. Please try again."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "cancel the ride"))
        }
    }

    fun resetCancel() {
        _cancel.value = UIResponse.Loading(false)
    }

    /** Checks a scanned driver ID card against this ride's driver. */
    suspend fun verifyDriver(rideId: String, code: String) {
        _driverCheck.value = UIResponse.Loading(true)
        _driverCheck.value = try {
            val response = httpClient.post("/rides/$rideId/verify-driver") { setBody(mapOf("code" to code)) }
            val check = if (response.status.isSuccess()) response.netWorkResponse<DriverCheck>().data else null
            if (check != null) {
                if (check.valid) refresh(rideId)
                UIResponse.Success(check)
            } else {
                UIResponse.Error(response.errorMessageOr("Couldn't check the ID card. Please try again."))
            }
        } catch (e: Exception) {
            UIResponse.Error(networkErrorMessage(e, action = "check the ID card"))
        }
    }

    fun resetDriverCheck() {
        _driverCheck.value = UIResponse.Loading(false)
    }

    @Serializable
    private data class EstimateRequest(val pickup: Place, val dropoff: Place, val goAndCome: Boolean)

    @Serializable
    private data class BookRequest(
        val pickup: Place,
        val dropoff: Place,
        val vehicle: String,
        val goAndCome: Boolean,
        /** The fare the passenger saw; the server refuses (409) if the price has changed since. */
        val quotedFare: Long,
    )
}

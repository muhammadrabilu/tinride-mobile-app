package com.tinride.shared

import com.tinride.shared.data.local.model.Ride
import com.tinride.shared.data.local.model.RideStatus
import com.tinride.shared.data.local.model.Vehicle
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RideModelTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun statusAndVehicleIgnoreCaseAndTolerateNewValues() {
        assertEquals(RideStatus.ARRIVED, RideStatus.from("arrived"))
        assertEquals(RideStatus.UNKNOWN, RideStatus.from("DRIVER_LOST"))
        assertEquals(Vehicle.KEKE, Vehicle.from("Keke"))
        assertNull(Vehicle.from("BUS"))
    }

    @Test
    fun onlyUnfinishedRidesCanBeCancelled() {
        assertTrue(RideStatus.ACCEPTED.canCancel)
        assertFalse(RideStatus.IN_PROGRESS.canCancel)
        assertTrue(RideStatus.IN_PROGRESS.isActive)
        assertFalse(RideStatus.COMPLETED.isActive)
    }

    @Test
    fun rideWithUnknownFieldsAndStatusStillDecodes() {
        val ride = json.decodeFromString<Ride>("""{"id":"r1","status":"TELEPORTING","fare":1432,"extra":true,"vehicle":"car"}""")
        assertEquals(RideStatus.UNKNOWN, ride.rideStatus)
        assertEquals(Vehicle.CAR, ride.vehicleType)
        assertEquals(25, ride.waitingFeePerMin)
    }
}

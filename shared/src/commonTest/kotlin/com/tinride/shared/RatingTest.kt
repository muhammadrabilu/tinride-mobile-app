package com.tinride.shared

import com.tinride.shared.data.local.model.DriverTrip
import com.tinride.shared.data.local.model.RateBody
import com.tinride.shared.data.local.model.Ride
import com.tinride.shared.data.local.model.TripDetails
import com.tinride.shared.data.local.model.ratingText
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RatingTest {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    @Test
    fun ratingShowsOneDecimalOrADash() {
        assertEquals("4.9", ratingText(4.94))
        assertEquals("5.0", ratingText(4.96))
        assertEquals("4.0", ratingText(4.0))
        assertEquals("—", ratingText(null))
    }

    @Test
    fun theBodyCarriesStarsTagsAndNote() {
        assertEquals("""{"stars":3,"tags":["Late","Other"],"note":"Ten minutes late"}""",
            json.encodeToString(RateBody(3, listOf("Late", "Other"), "Ten minutes late")))
    }

    @Test
    fun repliesReadWhatWasGivenAndWhetherItCanBeRated() {
        val ride = json.decodeFromString<Ride>("""{"id":"r1","status":"COMPLETED","myRating":{"stars":4,"tags":["Late"]},"canRate":false}""")
        assertEquals(4, ride.myRating?.stars)
        assertEquals(listOf("Late"), ride.myRating?.tags)
        assertFalse(ride.canRate)

        val trip = json.decodeFromString<DriverTrip>("""{"id":"r1","status":"COMPLETED","canRate":true}""")
        assertNull(trip.myRating)
        assertTrue(trip.canRate)

        val older = json.decodeFromString<TripDetails>("""{"id":"r1","status":"COMPLETED"}""")
        assertFalse(older.canRate, "a server without ratings offers none")
    }
}

package com.tinride

import com.tinride.core.location.GeoPoint
import com.tinride.core.location.decodePolyline
import kotlin.test.Test
import kotlin.test.assertEquals

class PolylineTest {
    /** Google's own example: https://developers.google.com/maps/documentation/utilities/polylinealgorithm */
    @Test
    fun decodesGooglesExample() {
        val points = decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@")
        assertEquals(listOf(GeoPoint(38.5, -120.2), GeoPoint(40.7, -120.95), GeoPoint(43.252, -126.453)), points)
    }

    @Test
    fun emptyIsNoRoute() {
        assertEquals(emptyList(), decodePolyline(null))
        assertEquals(emptyList(), decodePolyline(""))
    }
}

package com.tinride.core.location

/** A position on the map. */
data class GeoPoint(val lat: Double, val lng: Double)

/** Jos, where Tin Ride runs: the map's starting point before a real position is known. */
val JOS = GeoPoint(9.8965, 8.8583)

/**
 * The phone's position (Android: fused location; iOS: Core Location). Never asks for permission itself: screens ask
 * with moko-permissions when the person does something that needs it (opening Home, going online).
 */
interface LocationSource {
    /** True once the person has allowed location. */
    fun allowed(): Boolean

    /** A recent position, or null when location is off, not allowed, or takes too long. */
    suspend fun current(): GeoPoint?
}

/**
 * Google's encoded polyline (the route the backend sends) to points.
 * https://developers.google.com/maps/documentation/utilities/polylinealgorithm
 */
fun decodePolyline(encoded: String?): List<GeoPoint> {
    if (encoded.isNullOrEmpty()) return emptyList()
    val points = ArrayList<GeoPoint>()
    var index = 0
    var lat = 0
    var lng = 0
    fun next(): Int {
        var result = 0
        var shift = 0
        while (index < encoded.length) {
            val b = encoded[index++].code - 63
            result = result or ((b and 0x1f) shl shift)
            shift += 5
            if (b < 0x20) break
        }
        return if (result and 1 != 0) (result shr 1).inv() else result shr 1
    }
    while (index < encoded.length) {
        lat += next()
        if (index >= encoded.length) break
        lng += next()
        points += GeoPoint(lat / 1e5, lng / 1e5)
    }
    return points
}

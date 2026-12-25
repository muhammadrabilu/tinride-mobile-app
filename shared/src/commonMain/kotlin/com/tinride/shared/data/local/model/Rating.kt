package com.tinride.shared.data.local.model

import kotlinx.serialization.Serializable

/** A rating you gave a trip (docs/api/rides.md): 1–5 stars and the tags picked. Can't be changed. */
@Serializable
data class MyRating(val stars: Int = 0, val tags: List<String> = emptyList())

/** POST /rides/{id}/rating and /driver/trips/{id}/rating. */
@Serializable
data class RateBody(val stars: Int, val tags: List<String> = emptyList(), val note: String? = null)

/** What went wrong, offered below 5 stars; the server accepts only these (RatingSide). */
object RatingTags {
    val forDriver = listOf("Driving", "Late", "Car condition", "Rude", "Wrong route", "Other")
    val forPassenger = listOf("Late at pickup", "Rude", "Didn't pay", "Messy", "Other")
    const val OTHER = "Other"
}

/** 4.94 → "4.9"; null (fewer than 3 ratings) → "—". */
fun ratingText(rating: Double?): String {
    if (rating == null) return "—"
    val tenths = kotlin.math.round(rating * 10).toInt()
    return "${tenths / 10}.${tenths % 10}"
}

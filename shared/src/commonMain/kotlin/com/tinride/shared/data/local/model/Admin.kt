package com.tinride.shared.data.local.model

import kotlinx.serialization.Serializable

// Admin on the phone (design 41 Aika dispatch). API: docs/api/admin.md.

@Serializable
data class DispatchSummary(val waiting: Int = 0, val onJobs: Int = 0, val aikasFree: Int = 0)

/** An errand as dispatch sees it: who asked, what, and the Aika they chose. */
@Serializable
data class AdminErrand(
    val id: String = "",
    val code: String = "",
    /** Epoch ms the request came in. */
    val at: Long = 0,
    /** REQUESTED (waiting for approval), CONFIRMED, ON_THE_WAY, ARRIVED, IN_PROGRESS, COMPLETED, DECLINED */
    val status: String = "REQUESTED",
    val passengerName: String = "",
    val passengerPhone: String? = null,
    /** "Cash on completion" */
    val payment: String? = null,
    /** "House cleaning" */
    val title: String? = null,
    val request: ErrandRequest = ErrandRequest(),
    val distanceKm: Double? = null,
    val total: Long = 0,
    val aika: Aika = Aika(),
)

@Serializable
data class ReassignRequest(val aikaId: String)

@Serializable
data class AikaAvailability(val available: Boolean)

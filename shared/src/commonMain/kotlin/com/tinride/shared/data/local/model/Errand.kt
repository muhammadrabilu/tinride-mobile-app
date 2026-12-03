package com.tinride.shared.data.local.model

import kotlinx.serialization.Serializable

// Aika errands (designs 23 Errand, 24 Choose your Aika, 25 Aika tracking). API: docs/api/errands.md.

/** What the passenger needs done. */
@Serializable
enum class ErrandNeed(val label: String, val detail: String) {
    BUY_FOR_ME("Buy for me", "Aika shops and brings it"),
    HOME_SERVICE("Home service", "Help at your house"),
    INSPECTION("Inspection", "Aika checks it for you"),
    DELIVERY("Delivery", "Pick up and drop off"),
}

/** How big the errand is; sets the base fare. */
@Serializable
enum class ErrandSize(val label: String, val examples: String) {
    SMALL("Small", "Envelope, phone, medicine"),
    MEDIUM("Medium", "Market bag, box, gas cylinder"),
    LARGE("Large", "Bags of rice, bulk items"),
}

@Serializable
data class ErrandItem(val name: String, val qty: String? = null)

/** The errand as the passenger fills it in on 23; sent for an estimate and then with the chosen Aika. */
@Serializable
data class ErrandRequest(
    val need: ErrandNeed = ErrandNeed.BUY_FOR_ME,
    /** "Market shopping", "Groceries", "Pharmacy", "Food pick-up" (Buy for me only) */
    val shopping: String? = "Market shopping",
    val items: List<ErrandItem> = emptyList(),
    /** null: the Aika picks the best shop; otherwise the shop or market the passenger named. */
    val shop: String? = null,
    val deliverTo: Place? = null,
    val budget: Long? = null,
    val size: ErrandSize = ErrandSize.MEDIUM,
    val weightKg: Int = 8,
    val urgent: Boolean = false,
    val photoProof: Boolean = true,
    /** Notes for the Aika: "Buy rice, tomatoes and eggs at Terminus Market." */
    val note: String? = null,
    val aikaId: String? = null,
)

/** The fare estimate: lines as the server words them, and the cash total. */
@Serializable
data class ErrandEstimate(
    val lines: List<FareLine> = emptyList(),
    val total: Long = 0,
    val distanceKm: Double? = null,
    /** Weight included in the size's fare, and the most an Aika carries. */
    val includedKg: Int = 15,
    val maxKg: Int = 30,
)

@Serializable
data class FareLine(val label: String = "", val amount: Long = 0)

/** An Aika: Tin Ride staff who run errands. */
@Serializable
data class Aika(
    val id: String = "",
    val name: String = "",
    val age: Int? = null,
    val photo: String? = null,
    val rating: Double? = null,
    val jobs: Int? = null,
    val years: Int? = null,
    /** "TR-AK-207" */
    val aikaId: String? = null,
    val skills: List<ErrandNeed> = emptyList(),
    val languages: List<String> = emptyList(),
    val available: Boolean = true,
    /** Minutes away when available. */
    val etaMin: Int? = null,
    /** Minutes until free again when not. */
    val backInMin: Int? = null,
)

/** A requested errand and where it is. */
@Serializable
data class Errand(
    val id: String = "",
    /** "#AK-2041" */
    val code: String = "",
    /** REQUESTED, ON_THE_WAY, ARRIVED, IN_PROGRESS, COMPLETED, CANCELLED */
    val status: String = "REQUESTED",
    val aika: Aika = Aika(),
    val request: ErrandRequest = ErrandRequest(),
    val distanceKm: Double? = null,
    val total: Long = 0,
    /** Stars the passenger gave, once rated. */
    val rating: Int? = null,
    /** 0..1 along the route, for the map. */
    val progress: Float? = null,
)

@Serializable
data class RateRequest(val stars: Int)

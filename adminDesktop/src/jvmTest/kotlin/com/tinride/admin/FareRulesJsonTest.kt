package com.tinride.admin

import com.tinride.admin.api.FareRules
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.test.Test
import kotlin.test.assertEquals

/** Saving fares sends every setting, also those still at the spec's values (the server refused partial bodies). */
class FareRulesJsonTest {
    // The admin app's settings (AdminApi)
    private val json = Json { ignoreUnknownKeys = true; explicitNulls = false; isLenient = true; encodeDefaults = true }

    @Test
    fun everySettingIsSent() {
        val sent = json.parseToJsonElement(json.encodeToString(FareRules(perKm = 120))).jsonObject
        assertEquals(13, sent.size)
        assertEquals("120", sent["perKm"].toString())
        assertEquals("0.7", sent["kekeFactor"].toString())
    }
}

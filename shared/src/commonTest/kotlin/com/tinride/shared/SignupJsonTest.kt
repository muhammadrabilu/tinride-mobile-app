package com.tinride.shared

import com.tinride.shared.data.local.model.DriverSignup
import com.tinride.shared.data.local.model.ParkSignup
import com.tinride.shared.data.local.model.PassengerSignup
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The sign-up bodies carry their role even though it's a default value: the app's Json (like this one) leaves defaults
 * out, and without the role the server took driver and park sign-ups for passengers ("Enter your full name.").
 */
class SignupJsonTest {
    // The app's settings (AppModule's lenientJson): no encodeDefaults
    private val json = Json { ignoreUnknownKeys = true; isLenient = true; explicitNulls = false }

    private fun fields(body: String) = json.parseToJsonElement(body).jsonObject

    @Test
    fun driverSignUpSendsItsRole() {
        val body = fields(json.encodeToString(DriverSignup("Ibrahim", "Yakubu", "1990-05-14", "MALE", "08031234567", "SMS")))
        assertEquals("driver", body["role"]?.jsonPrimitive?.content)
        assertEquals("SMS", body["channel"]?.jsonPrimitive?.content)
    }

    @Test
    fun parkSignUpSendsItsRoleAndChannel() {
        val body = fields(json.encodeToString(ParkSignup("Terminus", "Musa", "08031234567", "Jos", "Terminus", 4, listOf("Jos – Abuja"))))
        assertEquals("park", body["role"]?.jsonPrimitive?.content)
        assertEquals("WHATSAPP", body["channel"]?.jsonPrimitive?.content)
    }

    @Test
    fun passengerSignUpSendsItsRole() {
        val body = fields(json.encodeToString(PassengerSignup("Amina", "08031234567", "Plateau", "Jos North")))
        assertEquals("passenger", body["role"]?.jsonPrimitive?.content)
    }
}

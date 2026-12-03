package com.tinride.shared

import com.tinride.shared.core.util.readableWait
import com.tinride.shared.core.util.waitFromMessage
import kotlin.test.Test
import kotlin.test.assertEquals

class OtpCooldownTest {
    @Test
    fun readsTheWaitFromTheServerMessage() {
        assertEquals(42 * 60_000L, waitFromMessage("Too many codes requested. Try again in 42 minutes."))
        assertEquals(60_000L, waitFromMessage("<html>Too many requests</html>"))
    }

    @Test
    fun roundsTheWaitUp() {
        assertEquals("a minute", readableWait(30_000))
        assertEquals("2 hours", readableWait(61 * 60_000L))
    }
}

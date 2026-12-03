package com.tinride

import com.tinride.core.util.NetworkFailure
import com.tinride.core.util.NoConnectionException
import com.tinride.core.util.networkFailure
import kotlin.test.Test
import kotlin.test.assertEquals

class NetworkFailureTest {
    @Test
    fun noConnectionIsOffline() {
        assertEquals(NetworkFailure.OFFLINE, NoConnectionException().networkFailure())
        assertEquals(NetworkFailure.OFFLINE, RuntimeException("wrapped", NoConnectionException()).networkFailure())
    }
}

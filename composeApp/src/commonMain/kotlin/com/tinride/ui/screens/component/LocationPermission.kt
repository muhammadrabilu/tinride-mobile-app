package com.tinride.ui.screens.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import dev.icerock.moko.permissions.DeniedAlwaysException
import dev.icerock.moko.permissions.DeniedException
import dev.icerock.moko.permissions.Permission
import dev.icerock.moko.permissions.RequestCanceledException
import dev.icerock.moko.permissions.compose.BindEffect
import dev.icerock.moko.permissions.compose.rememberPermissionsControllerFactory
import dev.icerock.moko.permissions.location.LOCATION

/** Asks for location permission (once the system has an answer it doesn't ask again). True when allowed. */
fun interface LocationPermission {
    suspend fun request(): Boolean
}

@Composable
fun rememberLocationPermission(): LocationPermission {
    val factory = rememberPermissionsControllerFactory()
    val controller = remember(factory) { factory.createPermissionsController() }
    BindEffect(controller)
    return remember(controller) {
        LocationPermission {
            try {
                controller.providePermission(Permission.LOCATION)
                true
            } catch (e: DeniedAlwaysException) {
                false
            } catch (e: DeniedException) {
                false
            } catch (e: RequestCanceledException) {
                false
            }
        }
    }
}

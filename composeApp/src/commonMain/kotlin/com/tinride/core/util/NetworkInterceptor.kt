package com.tinride.core.util

import com.tinride.core.util.Constance.BASE_URL
import io.ktor.client.plugins.api.ClientPlugin
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.http.Url

class NetworkInterceptor(networkMonitor: NetworkMonitor) {
    private val apiHost = Url(BASE_URL).host

    val customHeaderPlugin: ClientPlugin<Unit> = createClientPlugin("CustomHeaderPlugin") {
        onRequest { request, _ ->
            if (!networkMonitor.hasConnection()) {
                throw NoConnectionException()
            }
            // Lets the server refuse builds below minBuild; only for our API (REST and /ws), not storage links
            if (request.url.host == apiHost) {
                request.headers["X-Platform"] = appPlatform
                request.headers["X-App-Build"] = appBuildNumber.toString()
            }
        }
        onResponse { response ->
            if (response.status.value == 426) ForceUpdate.upgradeRequired(response)
            // Logged in on another device: every request (refresh and socket handshake included)
            // with this device's old token gets this. Checked here so no caller can miss it.
            if (response.status.value == 401 && response.call.request.url.host == apiHost &&
                response.headers[SESSION_REPLACED_HEADER] == "1"
            ) SessionEnd.signalReplaced()
        }
    }

}

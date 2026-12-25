package com.tinride.data.repositories

import com.tinride.core.di.HttpClientAuth
import com.tinride.core.util.networkErrorMessage
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.core.util.errorMessageOr
import com.tinride.shared.core.util.netWorkResponse
import com.tinride.shared.data.local.model.MyRating
import com.tinride.shared.data.local.model.RateBody
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import org.koin.core.annotation.Single

/** Rating a finished trip (docs/api/rides.md, driver.md): the passenger rates the driver, the driver the passenger. */
@Single
class RatingRepository(@HttpClientAuth private val httpClient: HttpClient) {

    suspend fun rate(rideId: String, driverSide: Boolean, body: RateBody): UIResponse<MyRating> = try {
        val path = if (driverSide) "/driver/trips/$rideId/rating" else "/rides/$rideId/rating"
        val response = httpClient.post(path) {
            contentType(ContentType.Application.Json)
            setBody(body)
        }
        val data = if (response.status.isSuccess()) response.netWorkResponse<MyRating>().data else null
        if (data != null) UIResponse.Success(data) else UIResponse.Error(response.errorMessageOr("Couldn't send your rating. Try again."))
    } catch (e: Exception) {
        UIResponse.Error(networkErrorMessage(e, action = "send your rating"))
    }
}

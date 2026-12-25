package com.tinride.ui.screens.trip

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import com.tinride.data.repositories.RatingRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.MyRating
import com.tinride.shared.data.local.model.RateBody
import com.tinride.shared.data.local.model.RatingTags
import com.tinride.shared.ui.component.RateTrip
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel

@KoinViewModel
class RatingViewModel(private val ratings: RatingRepository) : ViewModel() {
    suspend fun rate(rideId: String, driverSide: Boolean, body: RateBody) = ratings.rate(rideId, driverSide, body)
}

/**
 * Rating a finished trip: stars and tags until sent, then what was given. Shows nothing once the trip can't be rated
 * and wasn't ([canRate] false, [given] null). [driverSide]: the driver rating the passenger.
 */
@Composable
fun RateTripCard(
    rideId: String,
    driverSide: Boolean,
    otherName: String?,
    given: MyRating?,
    canRate: Boolean,
    modifier: Modifier = Modifier,
    onSkip: (() -> Unit)? = null,
    viewModel: RatingViewModel = koinViewModel(),
) {
    var sent by remember(rideId) { mutableStateOf<MyRating?>(null) }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val shown = sent ?: given
    if (shown == null && !canRate) return

    val first = otherName?.trim()?.substringBefore(' ')?.takeIf { it.isNotEmpty() }
    RateTrip(
        question = if (driverSide) "Rate ${first ?: "your passenger"}" else "How was your trip with ${first ?: "your driver"}?",
        tags = if (driverSide) RatingTags.forPassenger else RatingTags.forDriver,
        given = shown,
        sending = sending,
        error = error,
        modifier = modifier,
        onSkip = onSkip.takeIf { shown == null },
        onSend = { body ->
            sending = true
            error = null
            scope.launch {
                when (val r = viewModel.rate(rideId, driverSide, body)) {
                    is UIResponse.Success -> sent = r.data
                    is UIResponse.Error -> error = r.error
                    else -> Unit
                }
                sending = false
            }
        },
    )
}

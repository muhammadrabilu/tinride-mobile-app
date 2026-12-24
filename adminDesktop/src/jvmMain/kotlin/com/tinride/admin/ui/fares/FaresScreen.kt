package com.tinride.admin.ui.fares

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tinride.admin.api.ApiResult
import com.tinride.admin.api.FareRules
import com.tinride.admin.api.Fares
import com.tinride.admin.ui.ConfirmDialog
import com.tinride.admin.ui.DialogState
import com.tinride.admin.ui.ErrorText
import com.tinride.admin.ui.Loading
import com.tinride.admin.ui.ScreenContext
import com.tinride.admin.ui.ScreenTitle
import com.tinride.admin.ui.formatNaira
import com.tinride.admin.ui.humanize
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Success
import kotlinx.coroutines.launch

/** One setting: its label, a hint, and how it's read from and put back into [FareRules]. */
private class Setting(
    val key: String,
    val label: String,
    val hint: String,
    val get: (FareRules) -> String,
    val set: (FareRules, String) -> FareRules?,
)

private fun naira(key: String, label: String, hint: String, get: (FareRules) -> Long, set: FareRules.(Long) -> FareRules) =
    Setting(key, label, hint, { get(it).toString() }, { r, v -> v.trim().toLongOrNull()?.let { r.set(it) } })

private fun number(key: String, label: String, hint: String, get: (FareRules) -> Double, set: FareRules.(Double) -> FareRules) =
    Setting(key, label, hint, { get(it).toString().removeSuffix(".0") }, { r, v -> v.trim().replace(',', '.').toDoubleOrNull()?.let { r.set(it) } })

private val GROUPS: List<Pair<String, List<Setting>>> = listOf(
    "Trip price" to listOf(
        naira("base", "Base fare (₦)", "Every trip starts here", { it.baseFare }) { copy(baseFare = it) },
        naira("km", "Price per km (₦)", "Road distance, from Google", { it.perKm }) { copy(perKm = it) },
        naira("min", "Price per minute (₦)", "Travel time with traffic", { it.perMinute }) { copy(perMinute = it) },
        naira("minimum", "Minimum fare (₦)", "No trip costs less (before the vehicle factor)", { it.minimumFare }) { copy(minimumFare = it) },
    ),
    "Multipliers (×)" to listOf(
        number("demand", "High demand", "When rides waiting outnumber free drivers", { it.highDemandMultiplier }) { copy(highDemandMultiplier = it) },
        number("car", "Car", "1 = the price above", { it.carFactor }) { copy(carFactor = it) },
        number("keke", "Keke", "e.g. 0.7 = 30% cheaper than a car", { it.kekeFactor }) { copy(kekeFactor = it) },
        number("moto", "Motorcycle", "", { it.motorcycleFactor }) { copy(motorcycleFactor = it) },
        number("goandcome", "Go & Come", "The driver brings the passenger back", { it.goAndComeMultiplier }) { copy(goAndComeMultiplier = it) },
    ),
    "Fees" to listOf(
        number("booking", "Booking fee (%)", "Added to every fare", { it.bookingFeePercent }) { copy(bookingFeePercent = it) },
        naira("waiting", "Waiting fee per minute (₦)", "After the driver arrives, until the trip starts", { it.waitingFeePerMinute }) { copy(waitingFeePerMinute = it) },
    ),
    "Commission" to listOf(
        number("commission", "Commission (%)", "Tin Ride's share of each fare", { it.commissionPercent }) { copy(commissionPercent = it) },
        naira("limit", "Commission limit (₦)", "Unpaid commission at which a driver is flagged", { it.commissionLimit }) { copy(commissionLimit = it) },
    ),
)

/**
 * The fare rules, each one editable: price per km, per minute, base and minimum fares, the multipliers, fees and
 * commission. New quotes use them as soon as they're saved; rides already booked keep their price.
 */
@Composable
fun FaresScreen(ctx: ScreenContext) {
    var reload by remember { mutableIntStateOf(0) }
    var loaded by remember { mutableStateOf<ApiResult<Fares>?>(null) }
    val values = remember { mutableStateMapOf<String, String>() }
    var notice by remember { mutableStateOf<String?>(null) }
    val confirm = remember { DialogState<FareRules>() }
    val scope = rememberCoroutineScope()

    fun fill(fares: Fares) {
        GROUPS.flatMap { it.second }.forEach { values[it.key] = it.get(fares.rules) }
    }
    LaunchedEffect(reload) {
        loaded = null
        loaded = ctx.api.fares().also { (it as? ApiResult.Ok)?.data?.let(::fill) }
    }

    /** The form as FareRules, or the first setting that isn't a number. */
    fun read(base: FareRules): Pair<FareRules?, String?> {
        var rules = base
        for (s in GROUPS.flatMap { it.second }) {
            rules = s.set(rules, values[s.key].orEmpty()) ?: return null to "${s.label}: enter a number."
        }
        return rules to null
    }

    Column(Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState())) {
        ScreenTitle("Fares", "What passengers pay and drivers keep. New quotes use changes at once.")
        when (val current = loaded) {
            null -> Loading(Modifier.padding(top = 40.dp))
            is ApiResult.Failed -> {
                ErrorText(current.message)
                Button(onClick = { reload++ }) { Text("Try again") }
            }
            is ApiResult.Ok -> {
                val fares = current.data
                Examples(fares)
                notice?.let { Text(it, color = Success, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(vertical = 8.dp)) }
                GROUPS.forEach { (title, settings) ->
                    Text(title.uppercase(), style = MaterialTheme.typography.labelMedium, color = Muted, modifier = Modifier.padding(top = 20.dp, bottom = 6.dp))
                    settings.forEach { s ->
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                            OutlinedTextField(
                                value = values[s.key].orEmpty(),
                                onValueChange = { values[s.key] = it; notice = null },
                                label = { Text(s.label) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier.width(280.dp),
                            )
                            if (s.hint.isNotEmpty()) Text(s.hint, style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(top = 18.dp))
                        }
                    }
                }
                var formError by remember { mutableStateOf<String?>(null) }
                ErrorText(formError)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 20.dp)) {
                    Button(onClick = {
                        val (rules, error) = read(fares.rules)
                        formError = error
                        if (rules != null) confirm.show(rules)
                    }) { Text("Save fares") }
                    OutlinedButton(onClick = { fill(fares); formError = null }) { Text("Undo changes") }
                }
                fares.updatedAt?.let {
                    Text("Last changed ${it.take(16).replace('T', ' ')}${fares.updatedBy?.let { by -> " by $by" } ?: ""}",
                        style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(top = 12.dp))
                } ?: Text("These are the spec's starting prices; nobody has changed them yet.",
                    style = MaterialTheme.typography.bodySmall, color = Muted, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }

    confirm.open?.let { rules ->
        ConfirmDialog(
            title = "Save the new fares?",
            text = "Every new price passengers see uses them from now on. Rides already booked keep their price.",
            confirmText = "Save",
            busy = confirm.busy,
            error = confirm.error,
            onConfirm = {
                confirm.busy = true
                scope.launch {
                    when (val r = ctx.api.saveFares(rules)) {
                        is ApiResult.Ok -> {
                            confirm.close()
                            fill(r.data)
                            loaded = r
                            notice = "Fares saved. New quotes use them now."
                            ctx.onChanged()
                        }
                        is ApiResult.Failed -> {
                            confirm.busy = false
                            confirm.error = r.message
                        }
                    }
                }
            },
            onDismiss = { confirm.close() },
        )
    }
}

/** What the saved settings charge for a typical trip, per vehicle. */
@Composable
private fun Examples(fares: Fares) {
    OutlinedCard(Modifier.padding(bottom = 4.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text("A ${fares.exampleKm.toString().removeSuffix(".0")} km, ${fares.exampleMinutes}-minute trip today (normal demand)",
                style = MaterialTheme.typography.bodySmall, color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp), modifier = Modifier.padding(top = 6.dp)) {
                fares.exampleFares.forEach { (vehicle, fare) ->
                    Column {
                        Text(humanize(vehicle), style = MaterialTheme.typography.bodySmall, color = Muted)
                        Text(formatNaira(fare.toDouble()), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

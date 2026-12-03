package com.tinride.ui.screens.travel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.PageHeader
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.InkDivider
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.shared.ui.theme.YellowTint
import com.tinride.shared.ui.theme.YellowTintEdge
import com.tinride.ui.TopLevelDestination
import com.tinride.ui.navigateToTab
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object TicketScreenDestination

/**
 * Design 09 Confirm your details: the ticket (park, route, day, time, seats), name and phone for the park, the
 * total to pay at the park, Confirm reservation (POST /travel/bookings) → My bookings.
 */
@Composable
fun TicketScreen(navController: NavController, viewModel: TravelViewModel = koinViewModel()) {
    val search by viewModel.search.collectAsStateWithLifecycle()
    val tripState by viewModel.trip.collectAsStateWithLifecycle()
    val book by viewModel.book.collectAsStateWithLifecycle()
    val user by koinInject<CurrentUser>().user.collectAsState()
    var name by rememberSaveable { mutableStateOf(user.name.orEmpty()) }
    var phone by rememberSaveable { mutableStateOf(localPhone(user.phoneNumber)) }
    val trip = (tripState as? UIResponse.Success)?.data
    val departure = trip?.departures?.firstOrNull { it.id == search.departureId }

    LaunchedEffect(book) {
        when (val s = book) {
            is UIResponse.Success -> {
                AppToast.showMessage("Seats reserved. Show your code ${s.data?.code.orEmpty()} at the park.")
                viewModel.resetBook()
                // Back to the Travel tab's root, which now shows My bookings. Opening the tab instead would restore
                // its saved stack, which ends on this screen.
                if (!navController.popBackStack<TravelScreenDestination>(inclusive = false)) navController.navigateToTab(TopLevelDestination.Travel.route)
            }
            is UIResponse.Error -> AppToast.showMessage(s.error, isError = true).also { viewModel.resetBook() }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        PageHeader("Confirm your details", onBack = { navController.popBackStack() })
        if (trip == null || departure == null) return@Column
        Column(Modifier.padding(horizontal = 20.dp)) {
            // Ticket (design: ink 350 × 167, r20)
            Box(Modifier.fillMaxWidth().height(167.dp).clip(RoundedCornerShape(20.dp)).background(Ink).padding(horizontal = 16.dp)) {
                Box(Modifier.at(y = 16.dp)) { Tile(Yellow) { Text(trip.park.initials, style = ds(14f, 800), color = Ink) } }
                Text(trip.park.name, style = ds(14f, 800), color = White, modifier = Modifier.baselineAt(x = 50.dp, baseline = 34.5.dp))
                trip.park.address?.let { Text(it, style = ds(11f, 400), color = White.copy(alpha = 0.7f), modifier = Modifier.baselineAt(x = 50.dp, baseline = 48.5.dp)) }
                Text("From", style = ds(11f, 400), color = White.copy(alpha = 0.6f), modifier = Modifier.baselineAt(baseline = 81.dp))
                Text(trip.from, style = ds(18f, 800), color = White, modifier = Modifier.baselineAt(baseline = 102.dp))
                Icon(TinIcons.Bus, null, tint = Yellow, modifier = Modifier.align(Alignment.TopCenter).padding(top = 78.dp).size(22.dp))
                Column(Modifier.align(Alignment.TopEnd), horizontalAlignment = Alignment.End) {
                    Text("To", style = ds(11f, 400), color = White.copy(alpha = 0.6f), modifier = Modifier.paddingFromBaseline(top = 81.dp))
                    Text(trip.to, style = ds(18f, 800), color = White, modifier = Modifier.paddingFromBaseline(top = 21.dp))
                }
                Box(Modifier.at(y = 120.dp).fillMaxWidth().height(1.dp).background(InkDivider))
                Row(Modifier.at(y = 137.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(TinIcons.Calendar, null, tint = Yellow, modifier = Modifier.size(12.dp))
                    Text(trip.day, style = ds(11f, 400), color = White, modifier = Modifier.padding(start = 4.dp))
                }
                Row(Modifier.at(140.dp, 137.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(TinIcons.Clock, null, tint = Yellow, modifier = Modifier.size(12.dp))
                    Text(departure.time, style = ds(11f, 400), color = White, modifier = Modifier.padding(start = 4.dp))
                }
                Text("Seats ${search.chosenSeats.joinToString(", ")}", style = ds(11f, 400), color = White,
                    modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 147.dp))
            }
            FieldLabel("Full name", top = 23.dp)
            Field(name, { name = it }, "Your name", KeyboardOptions(capitalization = KeyboardCapitalization.Words))
            FieldLabel("Phone number (the park may call you)", top = 23.dp)
            Field(phone, { phone = it.filter { c -> c.isDigit() || c == ' ' }.take(13) }, "0803 123 4567", KeyboardOptions(keyboardType = KeyboardType.Phone))

            // Total (design: 350 × 59, r18, pale yellow with a yellow edge)
            val shape = RoundedCornerShape(18.dp)
            Box(Modifier.padding(top = 12.dp).fillMaxWidth().height(59.dp).clip(shape).background(YellowTint).border(1.dp, YellowTintEdge, shape).padding(horizontal = 15.dp)) {
                Icon(TinIcons.Cash, null, tint = Ink, modifier = Modifier.align(Alignment.CenterStart).size(22.dp))
                Text("Total to pay at the park", style = ds(12f, 800), modifier = Modifier.baselineAt(x = 32.dp, baseline = 27.dp))
                Text("Nothing is charged in the app", style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(x = 32.dp, baseline = 41.dp))
                Text(naira(total(departure, search.chosenSeats)), style = ds(20f, 800), modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = 37.dp))
            }
            val valid = name.isNotBlank() && phone.count(Char::isDigit) >= 10
            AppButton(
                "Confirm reservation",
                enabled = valid,
                loading = (book as? UIResponse.Loading)?.isLoading == true,
                textStyle = ds(15f, 800),
                modifier = Modifier.padding(top = 16.dp, bottom = designBottom(24.dp)).fillMaxWidth(),
            ) { viewModel.reserve(name, phone.filter(Char::isDigit)) }
        }
    }
}

@Composable
private fun FieldLabel(text: String, top: androidx.compose.ui.unit.Dp) {
    Text(text.uppercase(), style = ds(11f, 800, 0.3f), color = Muted, modifier = Modifier.paddingFromBaseline(top = top, bottom = 9.dp))
}

/** A field (design: 350 × 50, r14, card fill with a line; 15 px Bold). */
@Composable
private fun Field(value: String, onChange: (String) -> Unit, placeholder: String, keyboard: KeyboardOptions) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value, onChange, singleLine = true, textStyle = ds(15f, 700), cursorBrush = SolidColor(Ink), keyboardOptions = keyboard,
        modifier = Modifier.fillMaxWidth().height(50.dp).clip(shape).background(CardFill).border(1.dp, Line, shape),
        decorationBox = { field ->
            Box(Modifier.padding(horizontal = 15.dp).width(320.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = ds(15f, 700), color = Placeholder)
                field()
            }
        },
    )
}

/** "+2348031234567" → "0803 123 4567", the way people write it here. */
private fun localPhone(phone: String?): String {
    val digits = phone?.filter(Char::isDigit).orEmpty()
    val local = when {
        digits.startsWith("234") && digits.length == 13 -> "0" + digits.drop(3)
        digits.length == 10 -> "0$digits"
        else -> digits
    }
    return if (local.length == 11) "${local.take(4)} ${local.substring(4, 7)} ${local.drop(7)}" else local
}

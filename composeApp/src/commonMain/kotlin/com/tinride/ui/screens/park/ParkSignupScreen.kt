package com.tinride.ui.screens.park

import com.tinride.shared.ui.component.limitPhoneInput
import com.tinride.shared.ui.component.nigerianMobileError
import com.tinride.shared.ui.component.nigerianPhoneNumber
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.data.repositories.AuthRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.ParkSignup
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.auth.OtpScreenDestination
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object ParkSignupScreenDestination

@KoinViewModel
class ParkSignupViewModel(private val auth: AuthRepository) : ViewModel() {
    val register = auth.sendCode
    fun register(signup: ParkSignup) { viewModelScope.launch { auth.registerPark(signup) } }
    fun reset() = auth.resetSendCode()
}

private val ROUTES = listOf("Abuja", "Kaduna", "Kano", "Bauchi", "Gombe", "Makurdi", "Enugu", "Maiduguri", "Port Harcourt", "Lagos")

/**
 * Design 11 Park registration, step 1 (Details): park, owner, phone, city, address, vehicles and routes. Continue
 * registers the park and sends the code; documents, the on-site visit and approval follow with Tin Ride.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParkSignupScreen(navController: NavController, viewModel: ParkSignupViewModel = koinViewModel()) {
    var park by rememberSaveable { mutableStateOf("") }
    var owner by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("Jos, Plateau") }
    var address by rememberSaveable { mutableStateOf("") }
    var vehicles by rememberSaveable { mutableStateOf("") }
    var routes by rememberSaveable { mutableStateOf(listOf<String>()) }
    val state by viewModel.register.collectAsStateWithLifecycle()
    // The same number Login sends, however it was typed or pasted
    val fullNumber = nigerianPhoneNumber(phone)
    LaunchedEffect(state) {
        when (val s = state) {
            is UIResponse.Success -> { navController.navigate(OtpScreenDestination(fullNumber, sentBy = s.data?.sentBy ?: "WHATSAPP")); viewModel.reset() }
            is UIResponse.Error -> { AppToast.showMessage(s.error, isError = true); viewModel.reset() }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        Box(Modifier.fillMaxWidth().height(80.dp)) {
            BackButton({ navController.popBackStack() }, modifier = Modifier.at(y = 22.dp))
            Box(Modifier.align(Alignment.TopEnd).padding(top = 33.5.dp).height(19.dp).clip(CircleShape).background(Ink).padding(horizontal = 9.dp),
                contentAlignment = Alignment.Center) { Text("PARK REGISTRATION", style = ds(10.5f, 800), color = Yellow) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Details", "Documents", "On-site visit", "Status").forEachIndexed { i, step ->
                Column(Modifier.weight(1f)) {
                    Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(if (i == 0) Yellow else Line))
                    Text(step, style = ds(11f, 800), color = if (i == 0) Ink else DisabledText, maxLines = 1, modifier = Modifier.paddingFromBaseline(top = 16.dp))
                }
            }
        }
        Text("Put your park on Tin Ride", style = ds(26f, 800, -0.7f), modifier = Modifier.paddingFromBaseline(top = 45.dp))
        Text("Passengers across Nigeria will see your routes, fares and seats — and book with you directly.", style = ds(12f, 400, lineHeight = 15f),
            color = Muted, modifier = Modifier.padding(end = 20.dp).paddingFromBaseline(top = 18.dp))
        Row(
            Modifier.padding(top = 13.dp).fillMaxWidth().height(70.dp).clip(RoundedCornerShape(18.dp)).background(Ink).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(TinIcons.Bolt, null, tint = Yellow, modifier = Modifier.size(20.dp))
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("Why parks join:") }
                    append(" live bookings, seat maps, a demand radar, digital manifests and verified-park badges — free during launch.")
                },
                style = ds(11f, 400, lineHeight = 14f), color = White, modifier = Modifier.padding(start = 14.dp, end = 22.dp),
            )
        }
        Label("Park name", 23.dp)
        Field(park, { park = it.take(60) }, "e.g. Plateau Express Park", caps = KeyboardCapitalization.Words)
        Label("Owner / manager name", 23.dp)
        Field(owner, { owner = it.take(60) }, "Full name", caps = KeyboardCapitalization.Words)
        Label("Phone number", 23.dp)
        Field(phone, { phone = limitPhoneInput(it) }, "0803 000 0000", type = KeyboardType.Phone)
        Label("City / state", 23.dp)
        Field(city, { city = it.take(40) }, "City, state", caps = KeyboardCapitalization.Words)
        Label("Park address", 23.dp)
        Field(address, { address = it.take(120) }, "Street, area, landmark", caps = KeyboardCapitalization.Words)
        Label("Number of vehicles", 23.dp)
        Field(vehicles, { vehicles = it.filter(Char::isDigit).take(3) }, "e.g. 8", type = KeyboardType.Number)
        Label("Routes you run", 23.dp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ROUTES.forEach { r ->
                val on = r in routes
                Box(
                    Modifier.height(33.dp).clip(CircleShape).background(if (on) Yellow else White).border(1.dp, if (on) Yellow else Line, CircleShape)
                        .clickable { routes = if (on) routes - r else routes + r }.padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(r, style = ds(12f, 800)) }
            }
        }
        AppButton(
            "Continue", textStyle = ds(15f, 800), loading = (state as? UIResponse.Loading)?.isLoading == true,
            modifier = Modifier.padding(top = 22.dp, bottom = designBottom(24.dp)).fillMaxWidth(),
        ) {
            val problem = when {
                park.isBlank() -> "Enter your park's name."
                owner.isBlank() -> "Enter the owner or manager's name."
                nigerianMobileError(phone) != null -> nigerianMobileError(phone)
                address.isBlank() -> "Enter the park's address."
                (vehicles.toIntOrNull() ?: 0) < 1 -> "Enter how many vehicles you have."
                routes.isEmpty() -> "Choose the routes you run."
                else -> null
            }
            if (problem != null) AppToast.showMessage(problem)
            else viewModel.register(ParkSignup(park.trim(), owner.trim(), "0" + fullNumber.removePrefix("+234"), city.trim(), address.trim(), vehicles.toInt(), routes))
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun Label(text: String, top: Dp) {
    Text(text.uppercase(), style = ds(11f, 800, 0.3f), color = Muted, modifier = Modifier.paddingFromBaseline(top = top, bottom = 9.dp))
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, placeholder: String, caps: KeyboardCapitalization = KeyboardCapitalization.None, type: KeyboardType = KeyboardType.Text) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value, onChange, singleLine = true, textStyle = ds(15f, 700), cursorBrush = SolidColor(Ink),
        keyboardOptions = KeyboardOptions(capitalization = caps, keyboardType = type),
        modifier = Modifier.fillMaxWidth().height(50.dp).clip(shape).background(CardFill),
        decorationBox = { field ->
            Box(Modifier.padding(horizontal = 15.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = ds(15f, 700), color = Placeholder)
                field()
            }
        },
    )
}

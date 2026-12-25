package com.tinride.ui.screens.auth

import com.tinride.shared.ui.component.limitPhoneInput
import com.tinride.shared.ui.component.nigerianMobileError
import com.tinride.shared.ui.component.nigerianPhoneNumber
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.data.repositories.AuthRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.PassengerSignup
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.TinLogo
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.shared.ui.theme.YellowTint
import com.tinride.shared.ui.theme.YellowDashEdge
import com.tinride.ui.screens.driver.DriverSignupScreenDestination
import com.tinride.ui.screens.park.ParkSignupScreenDestination
import com.tinride.ui.screens.passenger.LanguageScreenDestination
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object SignUpScreenDestination

@KoinViewModel
class SignUpViewModel(private val auth: AuthRepository) : ViewModel() {
    val register = auth.sendCode
    fun register(signup: PassengerSignup) { viewModelScope.launch { auth.registerPassenger(signup) } }
    fun reset() = auth.resetSendCode()
}

private val STATES = listOf(
    "Abia", "Adamawa", "Akwa Ibom", "Anambra", "Bauchi", "Bayelsa", "Benue", "Borno", "Cross River", "Delta", "Ebonyi", "Edo", "Ekiti",
    "Enugu", "FCT Abuja", "Gombe", "Imo", "Jigawa", "Kaduna", "Kano", "Katsina", "Kebbi", "Kogi", "Kwara", "Lagos", "Nasarawa", "Niger",
    "Ogun", "Ondo", "Osun", "Oyo", "Plateau", "Rivers", "Sokoto", "Taraba", "Yobe", "Zamfara",
)

/** Plateau's local governments; elsewhere the passenger types theirs. */
private val PLATEAU_LGAS = listOf(
    "Barkin Ladi", "Bassa", "Bokkos", "Jos East", "Jos North", "Jos South", "Kanam", "Kanke", "Langtang North", "Langtang South",
    "Mangu", "Mikang", "Pankshin", "Qua'an Pan", "Riyom", "Shendam", "Wase",
)

/**
 * Design 02 Sign up: Passenger or Driver (Driver opens 03), name, phone, state and local government; Continue
 * creates the account and sends the code. The design's Password field is left out: Tin Ride signs in by code.
 * Also "Log in" and "Own a motor park? Register your park" (11).
 */
@Composable
fun SignUpScreen(navController: NavController, viewModel: SignUpViewModel = koinViewModel()) {
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var state by rememberSaveable { mutableStateOf("Plateau") }
    var lga by rememberSaveable { mutableStateOf("Jos North") }
    val register by viewModel.register.collectAsStateWithLifecycle()
    // The same number Login sends, however it was typed or pasted
    val fullNumber = nigerianPhoneNumber(phone)
    LaunchedEffect(register) {
        when (val s = register) {
            is UIResponse.Success -> { navController.navigate(OtpScreenDestination(fullNumber, sentBy = s.data?.sentBy ?: "WHATSAPP")); viewModel.reset() }
            is UIResponse.Error -> { AppToast.showMessage(s.error, isError = true); viewModel.reset() }
            else -> Unit
        }
    }

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Box(Modifier.fillMaxWidth().height(80.dp)) {
                TinLogo(markOnly = true, modifier = Modifier.at(y = 28.dp).size(40.dp, 48.dp))
                Text("Tin Ride", style = ds(20f, 800, -0.5f), modifier = Modifier.baselineAt(x = 48.dp, baseline = 57.5.dp))
                Row(Modifier.align(Alignment.TopEnd).padding(top = 28.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).border(1.dp, Line, RoundedCornerShape(14.dp))
                            .clickable { navController.navigate(LanguageScreenDestination) }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(TinIcons.GlobeHome, contentDescription = null, tint = Ink, modifier = Modifier.size(18.dp))
                        Text("EN", style = ds(12f, 800))
                    }
                    Box(
                        Modifier.size(44.dp, 46.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).border(1.dp, Line, RoundedCornerShape(14.dp))
                            .clickable { AppToast.showMessage("Dark mode is coming soon.") },
                        contentAlignment = Alignment.Center,
                    ) { Icon(TinIcons.MoonHome, contentDescription = "Dark mode", tint = Ink, modifier = Modifier.size(20.dp)) }
                }
            }
            Text("Let's get you moving", style = ds(30f, 800, -1f), modifier = Modifier.paddingFromBaseline(top = 44.dp))
            Text("Pick how you'll use the app. You can switch later.", style = ds(14f, 400), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 19.dp))
            // Passenger / Driver (design: 60 tall, r18; the pill 48, r14)
            Row(Modifier.padding(top = 17.dp).fillMaxWidth().height(60.dp).clip(RoundedCornerShape(18.dp)).background(CardFill)
                .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(6.dp)) {
                RoleTab("Passenger", selected = true) {}
                RoleTab("Driver", selected = false) { navController.navigate(DriverSignupScreenDestination) }
            }
            Label("Full name", 30.dp)
            Field(name, { name = it.take(60) }, "Your full name", KeyboardCapitalization.Words)
            Label("Phone number", 24.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.width(70.dp).height(52.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).border(1.dp, Line, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.CenterStart) { Text("+234", style = ds(15f, 700), modifier = Modifier.padding(start = 15.dp)) }
                Box(Modifier.weight(1f)) { Field(phone, { phone = limitPhoneInput(it) }, "803 123 4567", type = KeyboardType.Phone) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) {
                    Label("State", 24.dp)
                    Picker(state, STATES) { state = it; lga = if (it == "Plateau") "Jos North" else "" }
                }
                Column(Modifier.weight(1f)) {
                    Label("Local Government", 24.dp)
                    if (state == "Plateau") Picker(lga, PLATEAU_LGAS) { lga = it }
                    else Field(lga, { lga = it.take(40) }, "Your LGA", KeyboardCapitalization.Words, height = 50.dp)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        Column(Modifier.padding(horizontal = 24.dp)) {
            AppButton("Continue", height = 56.dp, radius = 18.dp, textStyle = ds(16f, 800), loading = (register as? UIResponse.Loading)?.isLoading == true) {
                val problem = when {
                    name.isBlank() -> "Enter your full name."
                    nigerianMobileError(phone) != null -> nigerianMobileError(phone)
                    lga.isBlank() -> "Enter your local government."
                    else -> null
                }
                if (problem != null) AppToast.showMessage(problem)
                else viewModel.register(PassengerSignup(name.trim(), "0" + fullNumber.removePrefix("+234"), state, lga.trim()))
            }
            Row(Modifier.fillMaxWidth().paddingFromBaseline(top = 31.dp), horizontalArrangement = Arrangement.Center) {
                Text("Already have an account?  ", style = ds(13f, 600), color = MutedStrong)
                Text("Log in", style = ds(13f, 800).copy(textDecoration = TextDecoration.Underline),
                    modifier = Modifier.clickable { if (!navController.popBackStack()) navController.navigate(LoginScreenDestination) })
            }
            // Own a motor park? (design: pale yellow, dashed yellow edge, r14)
            Box(
                Modifier.padding(top = 15.dp, bottom = designBottom(28.dp)).fillMaxWidth().height(46.dp).clip(RoundedCornerShape(14.dp)).background(YellowTint)
                    .clickable { navController.navigate(ParkSignupScreenDestination) },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRoundRect(YellowDashEdge, topLeft = Offset(0.5.dp.toPx(), 0.5.dp.toPx()), size = Size(size.width - 1.dp.toPx(), size.height - 1.dp.toPx()),
                        cornerRadius = CornerRadius(13.5.dp.toPx()), style = Stroke(1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
                }
                Text("🚌 Own a motor park? Register your park", style = ds(13f, 800), textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun RowScope.RoleTab(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.weight(1f).height(48.dp).clip(RoundedCornerShape(14.dp)).background(if (selected) Yellow else Color.Transparent).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ds(15f, if (selected) 800 else 700), color = if (selected) Ink else MutedStrong) }
}

@Composable
private fun Label(text: String, top: Dp) {
    Text(text, style = ds(12f, 700), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = top, bottom = 9.dp))
}

@Composable
private fun Field(
    value: String, onChange: (String) -> Unit, placeholder: String,
    caps: KeyboardCapitalization = KeyboardCapitalization.None, type: KeyboardType = KeyboardType.Text, height: Dp = 52.dp,
) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value, onChange, singleLine = true, textStyle = ds(15f, 600), cursorBrush = SolidColor(Ink),
        keyboardOptions = KeyboardOptions(capitalization = caps, keyboardType = type),
        modifier = Modifier.fillMaxWidth().height(height).clip(shape).background(CardFill).border(1.dp, Line, shape),
        decorationBox = { field ->
            Box(Modifier.padding(horizontal = 15.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = ds(15f, 600), color = Placeholder)
                field()
            }
        },
    )
}

/** A dropdown field (design: 50 tall, r14, 14 px Bold, ˅ on the right). */
@Composable
private fun Picker(value: String, options: List<String>, onPick: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).border(1.dp, Line, RoundedCornerShape(14.dp))
                .clickable { open = true }.padding(start = 11.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(value, style = ds(14f, 700), modifier = Modifier.weight(1f))
            Icon(TinIcons.ChevronRight, null, tint = Ink, modifier = Modifier.size(14.dp).rotate(90f))
        }
        DropdownMenu(open, { open = false }, containerColor = White) {
            options.forEach { o -> DropdownMenuItem(text = { Text(o, style = ds(13f, 700)) }, onClick = { onPick(o); open = false }) }
        }
    }
}

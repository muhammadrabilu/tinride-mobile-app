package com.tinride.ui.screens.driver

import com.tinride.shared.ui.component.limitPhoneInput
import com.tinride.shared.ui.component.nigerianMobileError
import com.tinride.shared.ui.component.nigerianPhoneNumber
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.LightStatusBarIcons
import com.tinride.data.repositories.AuthRepository
import com.tinride.data.repositories.DriverWorkRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.DriverKyc
import com.tinride.shared.data.local.model.DriverOnboarding
import com.tinride.shared.data.local.model.DriverSignup
import com.tinride.shared.data.local.model.Vehicle
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.BackButtonOn
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.HeroHeader
import com.tinride.shared.ui.component.VehicleImage
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.InkStepOff
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.screens.auth.OtpScreenDestination
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

@KoinViewModel
class DriverOnboardingViewModel(private val work: DriverWorkRepository, private val auth: AuthRepository) : ViewModel() {
    val onboarding = work.onboarding
    val busy = work.busy
    val register = auth.sendCode
    fun load() { viewModelScope.launch { work.loadOnboarding() } }
    suspend fun submitKyc(kyc: DriverKyc) = work.submitKyc(kyc)
    fun register(signup: DriverSignup) { viewModelScope.launch { auth.register(signup) } }
    fun resetRegister() = auth.resetSendCode()
}

// ── 03 Driver sign up ────────────────────────────────────────────────────────────────────────────────────────────

@Serializable
object DriverSignupScreenDestination

/** Design 03 Driver sign up: names, date of birth, gender, phone, SMS or WhatsApp code; Register → the code screen. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalTime::class)
@Composable
fun DriverSignupScreen(navController: NavController, viewModel: DriverOnboardingViewModel = koinViewModel()) {
    var first by rememberSaveable { mutableStateOf("") }
    var last by rememberSaveable { mutableStateOf("") }
    var dob by rememberSaveable { mutableStateOf<String?>(null) }
    var gender by rememberSaveable { mutableStateOf<String?>(null) }
    var phone by rememberSaveable { mutableStateOf("") }
    var channel by rememberSaveable { mutableStateOf("SMS") }
    var pickDate by remember { mutableStateOf(false) }
    val state by viewModel.register.collectAsStateWithLifecycle()
    // The same number Login sends, however it was typed or pasted
    val fullNumber = nigerianPhoneNumber(phone)
    LaunchedEffect(state) {
        when (val s = state) {
            is UIResponse.Success -> {
                navController.navigate(OtpScreenDestination(fullNumber, "DRIVER", sentBy = channel))
                // The code screen counts down from the time it was sent
                viewModel.resetRegister()
            }
            is UIResponse.Error -> { AppToast.showMessage(s.error, isError = true); viewModel.resetRegister() }
            else -> Unit
        }
    }
    val missing = when {
        first.isBlank() || last.isBlank() -> "Enter your first and last name"
        dob == null -> "Choose your date of birth"
        gender == null -> "Choose your gender"
        // The other lines here have no full stop; the Register toast adds one
        nigerianMobileError(phone) != null -> nigerianMobileError(phone)!!.removeSuffix(".")
        else -> null
    }

    Column(Modifier.fillMaxSize().background(White).imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            // Header (design: yellow, 162 tall below the status bar, r30; the title on two lines)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp)).background(Yellow)) {
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Box(Modifier.fillMaxWidth().height(162.dp).padding(horizontal = 20.dp)) {
                    BackButton({ navController.popBackStack() }, on = BackButtonOn.Yellow, modifier = Modifier.at(y = 22.dp))
                    Text("DRIVER SIGN UP", style = ds(12f, 800, 0.5f), modifier = Modifier.baselineAt(x = 52.dp, baseline = 47.5.dp))
                    Text("Make money with Tin Ride", style = ds(30f, 800, -1f, lineHeight = 33f), modifier = Modifier.padding(end = 60.dp).baselineAt(baseline = 104.dp))
                }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Label("First name", 29.dp)
                        Field(first, { first = it.take(40) }, "First name", caps = KeyboardCapitalization.Words)
                    }
                    Column(Modifier.weight(1f)) {
                        Label("Last name", 29.dp)
                        Field(last, { last = it.take(40) }, "Last name", caps = KeyboardCapitalization.Words)
                    }
                }
                Label("Date of birth", 23.dp)
                Box(Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).clickable { pickDate = true }.padding(horizontal = 15.dp)) {
                    Text(dob?.let(::usDate) ?: "mm/dd/yyyy", style = ds(15f, 700), modifier = Modifier.align(Alignment.CenterStart))
                    Icon(TinIcons.Calendar, null, tint = Ink, modifier = Modifier.align(Alignment.CenterEnd).size(14.dp))
                }
                Label("Gender", 23.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("MALE" to "Male", "FEMALE" to "Female", "OTHER" to "Other").forEach { (code, label) -> Pill(label, gender == code) { gender = code } }
                }
                Label("Phone number", 23.dp)
                Field(phone, { phone = limitPhoneInput(it) }, "803 123 4567", type = KeyboardType.Phone)
                Label("After you register, verify with", 23.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("SMS code", channel == "SMS") { channel = "SMS" }
                    Pill("WhatsApp code", channel == "WHATSAPP") { channel = "WHATSAPP" }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
        AppButton(
            "Register", style = ButtonStyle.Dark, textStyle = ds(15f, 800),
            loading = (state as? UIResponse.Loading)?.isLoading == true,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = designBottom(22.dp)).fillMaxWidth(),
        ) {
            if (missing != null) AppToast.showMessage("$missing.")
            else viewModel.register(DriverSignup(first.trim(), last.trim(), dob!!, gender!!, "0" + fullNumber.removePrefix("+234"), channel))
        }
    }

    if (pickDate) {
        val picker = rememberDatePickerState(
            initialSelectedDateMillis = dob?.let { LocalDate.parse(it).toEpochDays() * 86_400_000L },
            yearRange = 1940..(com.tinride.core.util.now().year - 18),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    picker.selectedDateMillis?.let { dob = Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC).date.toString() }
                    pickDate = false
                }) { Text("OK", style = ds(13f, 800), color = Ink) }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancel", style = ds(13f, 800), color = Ink) } },
        ) { DatePicker(state = picker) }
    }
}

@Composable
private fun Label(text: String, top: Dp) {
    Text(text.uppercase(), style = ds(11f, 800), color = Muted, modifier = Modifier.paddingFromBaseline(top = top, bottom = 9.dp))
}

/** A 41-tall pill (design: r20.5; selected yellow, others white with a line). */
@Composable
private fun RowScope.Pill(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.weight(1f).height(41.dp).clip(CircleShape).background(if (selected) Yellow else White).border(1.dp, if (selected) Yellow else Line, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ds(12f, 800)) }
}

/** A card-fill field (design: 50 tall, r14; 15 px Bold). */
@Composable
private fun Field(
    value: String, onChange: (String) -> Unit, placeholder: String,
    height: Dp = 50.dp, style: TextStyle = ds(15f, 700), border: Boolean = false, startPad: Dp = 15.dp,
    caps: KeyboardCapitalization = KeyboardCapitalization.None, type: KeyboardType = KeyboardType.Text, modifier: Modifier = Modifier.fillMaxWidth(),
) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value, onChange, singleLine = true, textStyle = style, cursorBrush = SolidColor(Ink),
        keyboardOptions = KeyboardOptions(capitalization = caps, keyboardType = type),
        modifier = modifier.height(height).clip(shape).background(CardFill).then(if (border) Modifier.border(2.dp, Yellow, shape) else Modifier),
        decorationBox = { field ->
            Box(Modifier.padding(horizontal = startPad), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = style, color = Placeholder)
                field()
            }
        },
    )
}

private fun usDate(iso: String): String = LocalDate.parse(iso).let { "${(it.month.ordinal + 1).toString().padStart(2, '0')}/${it.day.toString().padStart(2, '0')}/${it.year}" }

// ── 32 Verify your identity ─────────────────────────────────────────────────────────────────────────────────────

@Serializable
object DriverKycScreenDestination

private val RELATIONSHIPS = listOf("Spouse", "Parent", "Brother", "Sister", "Child", "Friend", "Other")

/** Design 32 Verify your identity: NIN, next of kin (name, relationship, phone), home address, vehicle; Save & continue. */
@Composable
fun DriverKycScreen(navController: NavController, viewModel: DriverOnboardingViewModel = koinViewModel()) {
    var nin by rememberSaveable { mutableStateOf("") }
    var kin by rememberSaveable { mutableStateOf("") }
    var relationship by rememberSaveable { mutableStateOf("Spouse") }
    var kinPhone by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var vehicle by rememberSaveable { mutableStateOf(Vehicle.KEKE) }
    var relMenu by remember { mutableStateOf(false) }
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val ninDigits = nin.filter(Char::isDigit)

    Column(Modifier.fillMaxSize().background(White).imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            HeroHeader(
                eyebrow = "Driver verification", title = "Verify your identity", subtitle = "Step 2 of 4 · NIN and next of kin",
                onBack = { navController.popBackStack() }, titleBaseline = 115.dp, subtitleBaseline = 139.8.dp,
            ) {
                Row(Modifier.at(y = 156.8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..4).forEach { Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (it <= 2) Ink else Ink.copy(alpha = 0.18f))) }
                }
            }
            Column(Modifier.padding(horizontal = 24.dp)) {
                SmallLabel("National Identification Number (NIN)", 40.dp)
                Field(
                    groupNin(ninDigits), { nin = it.filter(Char::isDigit).take(11) }, "11 digits", height = 56.dp,
                    style = ds(18f, 800, 2f), border = true, type = KeyboardType.Number, startPad = 16.dp,
                )
                Text("NEXT OF KIN", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 30.dp))
                SmallLabel("Full name", 27.dp)
                Field(kin, { kin = it.take(60) }, "Their full name", height = 52.dp, style = ds(15f, 600), caps = KeyboardCapitalization.Words)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        SmallLabel("Relationship", 24.dp)
                        Box {
                            Row(
                                Modifier.fillMaxWidth().height(50.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).clickable { relMenu = true }
                                    .padding(start = 11.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(relationship, style = ds(14f, 700), modifier = Modifier.weight(1f))
                                Icon(TinIcons.ChevronRight, null, tint = Ink, modifier = Modifier.size(14.dp).rotate(90f))
                            }
                            DropdownMenu(relMenu, { relMenu = false }, containerColor = White) {
                                RELATIONSHIPS.forEach { r -> DropdownMenuItem(text = { Text(r, style = ds(13f, 700)) }, onClick = { relationship = r; relMenu = false }) }
                            }
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        SmallLabel("Phone", 24.dp)
                        Field(kinPhone, { kinPhone = it.filter { c -> c.isDigit() || c == ' ' }.take(13) }, "803 123 4567", height = 52.dp,
                            style = ds(14f, 600), type = KeyboardType.Phone, startPad = 13.dp)
                    }
                }
                SmallLabel("Home address", 24.dp)
                Field(address, { address = it.take(120) }, "House number, street, area", height = 52.dp, style = ds(15f, 600), caps = KeyboardCapitalization.Words)
                Text("I DRIVE A (CHOOSE ONE)", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 30.dp, bottom = 11.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(Vehicle.CAR to "Car", Vehicle.KEKE to "Keke Napep", Vehicle.MOTORCYCLE to "Motorcycle").forEach { (v, label) ->
                        val on = v == vehicle
                        val shape = RoundedCornerShape(16.dp)
                        Box(
                            Modifier.weight(1f).height(78.dp).clip(shape).background(if (on) Yellow else CardFill).then(if (on) Modifier.border(2.dp, Ink, shape) else Modifier)
                                .clickable { vehicle = v },
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            VehicleImage(v, Modifier.padding(top = 14.dp).size(54.dp, 32.dp), dark = false)
                            Text(label, style = ds(12f, 800), modifier = Modifier.paddingFromBaseline(top = 62.dp))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
        Text("Your NIN is checked once and stored securely.", style = ds(12f, 600), color = MutedStrong, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 8.dp))
        AppButton(
            "Save & continue", style = ButtonStyle.Dark, outline = Yellow, height = 60.dp, radius = 18.dp, textStyle = ds(16f, 800), loading = busy,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 9.dp, bottom = designBottom(28.dp)).fillMaxWidth(),
        ) {
            val problem = when {
                ninDigits.length != 11 -> "Your NIN has 11 digits."
                kin.isBlank() -> "Add your next of kin's name."
                kinPhone.count(Char::isDigit) < 10 -> "Add your next of kin's phone number."
                address.isBlank() -> "Add your home address."
                else -> null
            }
            if (problem != null) AppToast.showMessage(problem)
            else scope.launch {
                viewModel.submitKyc(DriverKyc(ninDigits, kin.trim(), relationship, kinPhone.filter(Char::isDigit), address.trim(), vehicle.name))
                    ?.let { AppToast.showMessage(it, isError = true) }
                    ?: run { AppToast.showMessage("Saved. Next, visit the Tin Ride office."); navController.popBackStack() }
            }
        }
    }
}

@Composable
private fun SmallLabel(text: String, top: Dp) {
    Text(text, style = ds(12f, 700), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = top, bottom = 9.dp))
}

/** "12345678901" → "1234 5678 901" */
private fun groupNin(d: String) = listOf(d.take(4), d.drop(4).take(4), d.drop(8)).filter { it.isNotEmpty() }.joinToString(" ")

// ── 34 Registration progress ────────────────────────────────────────────────────────────────────────────────────

@Serializable
object DriverProgressScreenDestination

private val STEPS = listOf(
    "Apply in the app" to "Done",
    "NIN and next of kin" to "Add your NIN, next of kin and vehicle",
    "Register at the Tin Ride office" to "",
    "Document check" to "All documents valid and not expired",
    "Training" to "FRSC road safety · First aid and emergency response",
    "Approved. Go online" to "Driver ID card issued",
)

/**
 * Design 34 Driver registration: how many of the six steps are done, each step (the current one with the office
 * visit), what to bring, Get directions; until approved the driver can look around the app.
 */
@Composable
fun DriverProgressScreen(navController: NavController, viewModel: DriverOnboardingViewModel = koinViewModel()) {
    LightStatusBarIcons()
    val state by viewModel.onboarding.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.load() }
    val o = (state as? UIResponse.Success)?.data
    val uri = LocalUriHandler.current
    val current = o?.step ?: 2

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(Ink)) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Box(Modifier.fillMaxWidth().height(186.8.dp).padding(horizontal = 24.dp)) {
                BackButton({ navController.popBackStack() }, on = BackButtonOn.Dark, size = 44.dp, modifier = Modifier.at(y = 28.dp))
                Text("DRIVER REGISTRATION", style = ds(13f, 800, 0.4f), color = Yellow, modifier = Modifier.baselineAt(x = 56.dp, baseline = 55.dp))
                Text(if (o?.approved == true) "All 6 steps done" else "${current - 1} of 6 steps done", style = ds(28f, 800, -1f), color = White,
                    modifier = Modifier.baselineAt(baseline = 109.dp))
                Row(Modifier.at(y = 126.8.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    (1..6).forEach { Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(if (it <= current || o?.approved == true) Yellow else InkStepOff)) }
                }
                Text(nextLine(current, o), style = ds(13f, 700), color = DisabledText, modifier = Modifier.baselineAt(baseline = 157.8.dp))
            }
        }
        (state as? UIResponse.Error)?.let { Text(it.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(24.dp)) }
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 18.dp)) {
            STEPS.forEachIndexed { i, (title, sub) ->
                val n = i + 1
                StepRow(n, title, sub, done = n < current || o?.approved == true, now = n == current && o?.approved != true, last = n == 6, o = o) {
                    if (n == 2) navController.navigate(DriverKycScreenDestination)
                }
            }
            o?.documents?.takeIf { it.isNotEmpty() }?.let { docs ->
                Text("BRING THESE TO THE OFFICE", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 16.dp, bottom = 11.dp))
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Ink).padding(start = 15.dp, end = 15.dp, top = 9.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Icon(TinIcons.Warning, null, tint = Yellow, modifier = Modifier.size(18.dp))
                    Text("Every document must be up to date. Expired documents are rejected.", style = ds(12f, 700, lineHeight = 16.8f), color = White,
                        modifier = Modifier.padding(start = 12.dp))
                }
                val shape = RoundedCornerShape(18.dp)
                Column(Modifier.padding(top = 8.dp).fillMaxWidth().clip(shape).background(CardFill).border(1.dp, Line, shape)) {
                    docs.forEachIndexed { i, d ->
                        if (i > 0) Box(Modifier.padding(horizontal = 1.dp).fillMaxWidth().height(1.dp).background(Line))
                        Box(Modifier.fillMaxWidth().height(if (i == 0) 47.dp else 46.dp).padding(horizontal = 15.dp)) {
                            Text(d.name, style = ds(13f, 700), modifier = Modifier.baselineAt(baseline = if (i == 0) 29.dp else 28.dp))
                            d.note?.let { Text(it, style = ds(11f, 700), color = MutedStrong, modifier = Modifier.align(Alignment.TopEnd).paddingFromBaseline(top = if (i == 0) 28.dp else 27.dp)) }
                        }
                    }
                }
                Text("Final document list to be confirmed by Tin Ride.", style = ds(11f, 600), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 19.dp))
            }
            Row(Modifier.padding(top = 40.dp, bottom = designBottom(24.dp)), horizontalArrangement = Arrangement.spacedBy(11.dp), verticalAlignment = Alignment.CenterVertically) {
                if (current == 2 && o?.approved != true) {
                    AppButton("Verify identity", height = 54.dp, textStyle = ds(14f, 800), modifier = Modifier.weight(1f)) { navController.navigate(DriverKycScreenDestination) }
                } else {
                    AppButton("Get directions", style = ButtonStyle.Outline, height = 56.dp, radius = 15.dp, textStyle = ds(14f, 800), modifier = Modifier.weight(1f),
                        enabled = o?.appointment != null) {
                        o?.appointment?.let { uri.openUri("https://www.google.com/maps/search/?api=1&query=" + it.address.replace(" ", "+")) }
                    }
                }
                AppButton("Preview driver app", height = 54.dp, textStyle = ds(14f, 800), modifier = Modifier.weight(1f)) { navController.popBackStack() }
            }
        }
    }
}

private fun nextLine(current: Int, o: DriverOnboarding?) = when {
    o?.approved == true -> "You're approved. Go online on Home."
    current == 2 -> "Next: add your NIN and next of kin."
    current == 3 -> "Next: visit the Tin Ride office in person."
    current == 4 -> "Next: Tin Ride checks your documents."
    current == 5 -> "Next: road safety and first-aid training."
    else -> "Next: your driver ID card."
}

/** A step: circle (done yellow ✓, now ink with a yellow ring, later outlined) and the line down to the next. */
@Composable
private fun StepRow(n: Int, title: String, sub: String, done: Boolean, now: Boolean, last: Boolean, o: DriverOnboarding?, onClick: () -> Unit) {
    // The line down to the next step is drawn behind the row: intrinsic heights overestimate baseline paddings
    val lineColor = if (done) Yellow else Line
    Row(
        Modifier.fillMaxWidth().clickable(enabled = now && n == 2, onClick = onClick).drawBehind {
            if (!last) drawRect(lineColor, topLeft = Offset(14.dp.toPx(), 30.dp.toPx()), size = Size(2.dp.toPx(), size.height - 30.dp.toPx()))
        },
    ) {
        Column(Modifier.width(30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(if (done) Yellow else if (now) Ink else CardFill)
                    .then(if (now) Modifier.border(3.dp, Yellow, CircleShape) else if (!done) Modifier.border(2.dp, Line, CircleShape) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                if (done) Icon(TinIcons.Check, null, tint = Ink, modifier = Modifier.size(14.dp))
                else Text("$n", style = ds(12f, 800), color = if (now) Yellow else MutedStrong)
            }
        }
        // Baselines are placed from the row's top (title 14, note 29) so the texts' descents don't add up
        Box(Modifier.padding(start = 14.dp).weight(1f).heightIn(min = if (last) 0.dp else 52.dp)) {
            Text(title, style = ds(14f, 800), color = if (done || now) Ink else MutedStrong, modifier = Modifier.baselineAt(baseline = 14.dp))
            val note = when {
                done -> "Done"
                now && n == 3 -> null
                else -> sub
            }
            note?.let { Text(it, style = ds(12f, 600, lineHeight = 16.8f), color = MutedStrong, modifier = Modifier.baselineAt(baseline = 29.dp).padding(bottom = 14.6.dp)) }
            if (now && n == 3) {
                val shape = RoundedCornerShape(18.dp)
                Column(
                    Modifier.padding(top = 25.dp, bottom = 14.dp).fillMaxWidth().clip(shape).background(Yellow.copy(alpha = 0.16f)).border(2.dp, Yellow, shape)
                        .padding(horizontal = 16.dp),
                ) {
                    // Design baselines 30, 48.2 (two lines), 73.4, 95.4; bottom 19. Each top below is measured from the
                    // text above's bottom, so it leaves out that text's descent (about 4).
                    Text("You must come in person. Online registration alone is not enough.", style = ds(13f, 700, lineHeight = 18.2f),
                        modifier = Modifier.paddingFromBaseline(top = 30.dp, bottom = if (o?.appointment == null) 19.dp else 4.dp))
                    o?.appointment?.let {
                        Text(it.at, style = ds(15f, 800), modifier = Modifier.paddingFromBaseline(top = 21.2.dp, bottom = 4.dp))
                        Text(it.address, style = ds(12f, 700), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 18.dp, bottom = 19.dp))
                    }
                }
            }
        }
    }
}

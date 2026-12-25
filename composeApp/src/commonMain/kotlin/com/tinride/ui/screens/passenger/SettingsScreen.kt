package com.tinride.ui.screens.passenger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.data.local.model.AppPreferences
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.ui.component.AppToggle
import com.tinride.shared.ui.component.PageHeader
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
object SettingsScreenDestination

/**
 * Design 21 Settings: calendar, language, privacy, sign-in & security. Switches are saved on the phone
 * (AppPreferences). Delete my account opens DeleteAccountScreen. Not yet: calendar sync itself, data download, passwords (sign-in is by code),
 * the device list. Those rows say so.
 */
@Composable
fun SettingsScreen(navController: NavController) {
    val prefs = koinInject<AppPreferences>()
    val user by koinInject<CurrentUser>().user.collectAsState()
    val language by prefs.language.value.collectAsState()
    val calendarApp by prefs.calendarApp.value.collectAsState()
    val soon: (String) -> Unit = { AppToast.showMessage("$it is coming soon.") }

    Column(Modifier.fillMaxSize().background(White).verticalScroll(rememberScrollState())) {
        PageHeader("Settings", onBack = { navController.popBackStack() })
        Column(Modifier.padding(horizontal = 20.dp)) {
            Label("Calendar · scheduled drives", top = 16.dp)
            ToggleRow("Add scheduled drives to calendar", "Every Schedule booking becomes an event", prefs.calendarSync)
            ToggleRow("Remind me 30 min before", "Push notification before pickup", prefs.remindBefore)
            Row(Modifier.padding(top = 11.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("google" to "Google Calendar", "phone" to "Phone calendar", "outlook" to "Outlook").forEach { (code, name) ->
                    CalendarChip(name, selected = calendarApp == code) { prefs.calendarApp.set(code) }
                }
            }
            Label("Language", top = 34.dp)
            LinkRow("App language", value = LANGUAGE_NAMES[language] ?: "English") { navController.navigate(LanguageScreenDestination) }
            Label("Privacy", top = 33.dp)
            ToggleRow("Share live location in trips only", "Off when no ride is active", prefs.shareLocationTripsOnly)
            ToggleRow("Hide my phone number", "Calls with drivers are masked", prefs.hidePhone)
            ToggleRow("Personalised offers", "Use my trips to suggest deals", prefs.personalisedOffers)
            LinkRow("Download my data") { soon("Downloading your data") }
            LinkRow("Delete my account") { navController.navigate(com.tinride.ui.screens.profile.DeleteAccountScreenDestination) }
            Label("Sign-in & security", top = 33.dp)
            LinkRow("Change password") { AppToast.showMessage("You sign in with a code, so there's no password to change yet.") }
            ToggleRow("2-step verification", "Code by SMS or WhatsApp at sign-in", prefs.twoStep)
            ToggleRow("Fingerprint or face unlock", "Open the app without a password", prefs.biometric)
            LinkRow("Signed-in devices", value = listOfNotNull("This phone", user.localGovernment?.substringBefore(' ')).joinToString(" · ")) {
                soon("The device list")
            }
            Box(Modifier.height(24.dp))
        }
    }
}

private val LANGUAGE_NAMES = mapOf("en" to "English", "ha" to "Hausa", "ig" to "Igbo", "yo" to "Yorùbá")

/** A section label (12 px ExtraBold caps); [top] from the previous divider to its baseline, 10 below to the next row. */
@Composable
private fun Label(text: String, top: Dp) {
    Text(text.uppercase(), style = ds(12f, 800, 0.6f), color = Muted, modifier = Modifier.paddingFromBaseline(top = top, bottom = 10.dp))
}

/** A switch row (design: 54 tall to its divider; title baseline 26, subtitle 40, toggle at 13.5). */
@Composable
private fun ToggleRow(title: String, subtitle: String, flag: AppPreferences.Flag) {
    val on by flag.value.collectAsState()
    Box(Modifier.fillMaxWidth().height(54.dp).clickable { flag.set(!on) }) {
        Text(title, style = ds(14f, 800), modifier = Modifier.baselineAt(baseline = 26.dp))
        Text(subtitle, style = ds(11f, 400), color = Muted, modifier = Modifier.baselineAt(baseline = 40.dp))
        AppToggle(on, flag::set, modifier = Modifier.align(Alignment.TopEnd).padding(top = 13.5.dp))
        Divider()
    }
}

/** A row that opens something (design: 50 tall to its divider; title baseline 31; value and › on the right). */
@Composable
private fun LinkRow(title: String, value: String? = null, onClick: () -> Unit) {
    Box(Modifier.fillMaxWidth().height(50.dp).clickable(onClick = onClick)) {
        Text(title, style = ds(14f, 800), modifier = Modifier.baselineAt(baseline = 31.dp))
        Row(Modifier.align(Alignment.TopEnd).padding(top = 17.dp), verticalAlignment = Alignment.CenterVertically) {
            value?.let { Text(it, style = ds(11f, 800), color = Muted, modifier = Modifier.padding(end = 8.dp)) }
            Icon(TinIcons.ChevronRight, contentDescription = null, tint = Muted, modifier = Modifier.size(16.dp))
        }
        Divider()
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxScope.Divider() {
    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(Line))
}

/** A calendar choice (design: 33 tall pill; selected yellow, others white with a line). */
@Composable
private fun CalendarChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.height(33.dp).clip(CircleShape).background(if (selected) Yellow else White)
            .border(1.dp, if (selected) Yellow else Line, CircleShape).clickable(onClick = onClick).padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = ds(12f, 800), color = Ink) }
}

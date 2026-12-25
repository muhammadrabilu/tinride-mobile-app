package com.tinride.ui.screens.support

import androidx.compose.ui.platform.LocalUriHandler

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.naira
import com.tinride.data.local.model.CurrentUser
import com.tinride.data.repositories.ActivityRepository
import com.tinride.data.repositories.SupportRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.ActivityItem
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.HeroHeader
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
import io.github.vinceglb.filekit.name
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** Write a complaint; [topic] and [rideId] preselect them (e.g. "Safety" from the driver-ID check). */
@Serializable
data class ComplaintScreenDestination(val topic: String? = null, val rideId: String? = null)

@KoinViewModel
class ComplaintViewModel(private val activity: ActivityRepository) : ViewModel() {
    val items = activity.items
    fun loadTrips() { viewModelScope.launch { activity.load("trips") } }
}

private val TOPICS = listOf("Driver behaviour", "Wrong fare", "Safety", "Lost item", "App problem", "Other")

/**
 * Design 30 Write a complaint: yellow header, what it's about, the related trip, what happened. For now it's sent on
 * WhatsApp ([SupportWhatsApp]): the design's photo and file buttons and the call-back line are replaced by a note to
 * add photos in WhatsApp, and HQ sees the sender's WhatsApp number.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComplaintScreen(navController: NavController, topic: String?, rideId: String?, viewModel: ComplaintViewModel = koinViewModel()) {
    val user by koinInject<CurrentUser>().user.collectAsState()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val trips = (items["trips"] as? UIResponse.Success)?.data.orEmpty().take(10)
    var chosenTopic by rememberSaveable { mutableStateOf(topic?.takeIf { it in TOPICS } ?: TOPICS.first()) }
    var trip by rememberSaveable { mutableStateOf(rideId) }
    var text by rememberSaveable { mutableStateOf("") }
    var tripMenu by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.loadTrips() }
    // As on the design, the latest trip is chosen until the passenger picks another or "No trip"
    var tripTouched by rememberSaveable { mutableStateOf(rideId != null) }
    LaunchedEffect(trips.firstOrNull()?.id) { if (!tripTouched) trip = trips.firstOrNull()?.id }
    val uri = LocalUriHandler.current

    Column(Modifier.fillMaxSize().background(White).imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            HeroHeader(
                eyebrow = "Tin Ride HQ", title = "Write a complaint",
                subtitle = "Goes to our head office on WhatsApp. We reply within 24 hours.",
                onBack = { navController.popBackStack() },
            )
            Column(Modifier.padding(horizontal = 24.dp)) {
                Text("WHAT IS IT ABOUT?", style = ds(12f, 800, 0.5f), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 28.dp, bottom = 15.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TOPICS.forEach { option ->
                        val on = option == chosenTopic
                        val shape = RoundedCornerShape(12.dp)
                        Box(
                            Modifier.height(40.dp).clip(shape).background(if (on) Yellow else CardFill).border(if (on) 2.dp else 1.dp, if (on) Ink else Line, shape)
                                .clickable { chosenTopic = option }.padding(horizontal = 18.dp),
                            contentAlignment = Alignment.Center,
                        ) { Text(option, style = ds(13f, 800)) }
                    }
                }
                FieldLabel("Related trip (optional)", top = 24.dp)
                Box {
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        Modifier.fillMaxWidth().height(50.dp).clip(shape).background(CardFill).border(1.dp, Line, shape).clickable { tripMenu = true }
                            .padding(start = 13.dp, end = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(trips.firstOrNull { it.id == trip }?.let(::tripLabel) ?: "No trip", style = ds(14f, 700), maxLines = 1,
                            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Icon(TinIcons.ChevronRight, contentDescription = null, tint = Ink, modifier = Modifier.size(14.dp).rotate(90f))
                    }
                    DropdownMenu(tripMenu, onDismissRequest = { tripMenu = false }, containerColor = White) {
                        DropdownMenuItem(text = { Text("No trip", style = ds(13f, 700)) }, onClick = { trip = null; tripTouched = true; tripMenu = false })
                        trips.forEach { item ->
                            DropdownMenuItem(text = { Text(tripLabel(item), style = ds(13f, 700)) }, onClick = { trip = item.id; tripTouched = true; tripMenu = false })
                        }
                    }
                }
                FieldLabel("Tell us what happened", top = 24.dp)
                val shape = RoundedCornerShape(14.dp)
                BasicTextField(
                    text, { text = it.take(2000) }, textStyle = ds(14f, 600, lineHeight = 18.8f), cursorBrush = SolidColor(Ink),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth().height(113.dp).clip(shape).background(CardFill).border(2.dp, Yellow, shape),
                    decorationBox = { field ->
                        Box(Modifier.padding(start = 16.dp, end = 16.dp, top = 15.dp, bottom = 12.dp)) {
                            if (text.isEmpty()) Text("Write your complaint here. Add names, time and place.", style = ds(14f, 600, lineHeight = 18.8f), color = Placeholder)
                            field()
                        }
                    },
                )
                Text("WhatsApp opens with this written for you. Add photos there before you send.", style = ds(12f, 600, lineHeight = 17f),
                    color = MutedStrong, modifier = Modifier.padding(top = 13.dp))
                Text("No WhatsApp? Call Tin HQ on ${SupportWhatsApp.displayNumber}", style = ds(12f, 700), color = Ink,
                    modifier = Modifier.padding(top = 10.dp, bottom = 16.dp)
                        .clickable { runCatching { uri.openUri("tel:" + SupportWhatsApp.displayNumber.replace(" ", "")) } })
            }
        }
        AppButton(
            "Send on WhatsApp",
            style = ButtonStyle.Dark,
            outline = Yellow,
            height = 56.dp,
            radius = 18.dp,
            textStyle = ds(16f, 800),
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = designBottom(28.dp)).fillMaxWidth(),
        ) {
            if (text.isBlank()) AppToast.showMessage("Tell us what happened first.")
            else {
                val message = SupportWhatsApp.complaint(chosenTopic, text, trips.firstOrNull { it.id == trip }, user.name, user.role, user.phoneNumber)
                runCatching { uri.openUri(SupportWhatsApp.link(message)) }
                    .onFailure { AppToast.showMessage("Couldn't open WhatsApp. Call Tin HQ on ${SupportWhatsApp.displayNumber}.", isError = true) }
            }
        }
    }
}

@Composable
private fun FieldLabel(text: String, top: androidx.compose.ui.unit.Dp) {
    Text(text, style = ds(12f, 700), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = top, bottom = 9.dp))
}

/** "Today · Bauchi Rd to Main Market · ₦1,432" */
@OptIn(ExperimentalTime::class)
private fun tripLabel(item: ActivityItem): String {
    val date = Instant.fromEpochMilliseconds(item.at).toLocalDateTime(TimeZone.currentSystemDefault()).date
    val day = if (date == com.tinride.core.util.now().date) "Today" else "${date.day} ${date.month.name.take(1)}${date.month.name.substring(1, 3).lowercase()}"
    return listOfNotNull(day, item.title.replace(" → ", " to "), item.amount?.let(::naira)).joinToString(" · ")
}

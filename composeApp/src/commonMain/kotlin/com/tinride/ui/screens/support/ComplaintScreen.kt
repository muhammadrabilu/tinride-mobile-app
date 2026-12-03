package com.tinride.ui.screens.support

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
import com.tinride.data.repositories.Attachment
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
import io.github.vinceglb.filekit.dialogs.FileKitType
import io.github.vinceglb.filekit.dialogs.compose.rememberFilePickerLauncher
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.readBytes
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
class ComplaintViewModel(private val support: SupportRepository, private val activity: ActivityRepository) : ViewModel() {
    val complaint = support.complaint
    val items = activity.items
    fun loadTrips() { viewModelScope.launch { activity.load("trips") } }
    fun send(topic: String, rideId: String?, text: String, phone: String?, files: List<Attachment>) {
        viewModelScope.launch { support.sendComplaint(topic, rideId, text, phone, files) }
    }
    fun reset() = support.resetComplaint()
}

private val TOPICS = listOf("Driver behaviour", "Wrong fare", "Safety", "Lost item", "App problem", "Other")
private const val MAX_FILES = 3

/**
 * Design 30 Write a complaint: yellow header, what it's about, the related trip, what happened, a photo and a file,
 * the call-back number, Send to Tin HQ (POST /support/complaints, multipart).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ComplaintScreen(navController: NavController, topic: String?, rideId: String?, viewModel: ComplaintViewModel = koinViewModel()) {
    val user by koinInject<CurrentUser>().user.collectAsState()
    val state by viewModel.complaint.collectAsStateWithLifecycle()
    val items by viewModel.items.collectAsStateWithLifecycle()
    val trips = (items["trips"] as? UIResponse.Success)?.data.orEmpty().take(10)
    var chosenTopic by rememberSaveable { mutableStateOf(topic?.takeIf { it in TOPICS } ?: TOPICS.first()) }
    var trip by rememberSaveable { mutableStateOf(rideId) }
    var text by rememberSaveable { mutableStateOf("") }
    var tripMenu by remember { mutableStateOf(false) }
    val files = remember { mutableStateListOf<Attachment>() }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { viewModel.loadTrips() }
    // As on the design, the latest trip is chosen until the passenger picks another or "No trip"
    var tripTouched by rememberSaveable { mutableStateOf(rideId != null) }
    LaunchedEffect(trips.firstOrNull()?.id) { if (!tripTouched) trip = trips.firstOrNull()?.id }
    LaunchedEffect(state) {
        when (val s = state) {
            is UIResponse.Success -> {
                AppToast.showMessage("Sent to Tin HQ (${s.data?.reference.orEmpty()}). We reply within 24 hours.")
                viewModel.reset()
                navController.popBackStack()
            }
            is UIResponse.Error -> { AppToast.showMessage(s.error, isError = true); viewModel.reset() }
            else -> Unit
        }
    }
    fun attach(name: String, bytes: ByteArray, image: Boolean) {
        when {
            files.size >= MAX_FILES -> AppToast.showMessage("You can add up to $MAX_FILES photos or files.")
            bytes.size > 10 * 1024 * 1024 -> AppToast.showMessage("That file is over 10 MB. Choose a smaller one.")
            else -> files += Attachment(name, bytes, image)
        }
    }
    val photoPicker = rememberFilePickerLauncher(type = FileKitType.Image) { file ->
        file?.let { scope.launch { attach(it.name, it.readBytes(), image = true) } }
    }
    val filePicker = rememberFilePickerLauncher(type = FileKitType.File()) { file ->
        file?.let { scope.launch { attach(it.name, it.readBytes(), image = false) } }
    }
    val phone = user.phoneNumber?.filter(Char::isDigit)?.let { if (it.startsWith("234")) it.drop(3) else it.removePrefix("0") }
        ?.let { if (it.length == 10) "${it.take(3)} ${it.substring(3, 6)} ${it.drop(6)}" else it }

    Column(Modifier.fillMaxSize().background(White).imePadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            HeroHeader(
                eyebrow = "Tin Ride HQ", title = "Write a complaint",
                subtitle = "Goes straight to our head office. We reply within 24 hours.",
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
                Row(Modifier.padding(top = 13.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DashedButton("Add photo", TinIcons.Camera, Modifier.weight(1f)) { photoPicker.launch() }
                    DashedButton("Attach file", TinIcons.Clip, Modifier.weight(1f)) { filePicker.launch() }
                }
                files.forEachIndexed { i, file ->
                    Row(
                        Modifier.padding(top = 8.dp).fillMaxWidth().height(36.dp).clip(RoundedCornerShape(12.dp)).background(CardFill).padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(if (file.isImage) TinIcons.Camera else TinIcons.File, null, tint = Ink, modifier = Modifier.size(14.dp))
                        Text(file.name, style = ds(12f, 700), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 8.dp).weight(1f))
                        Box(Modifier.size(36.dp).clickable { files.removeAt(i) }, contentAlignment = Alignment.Center) {
                            Icon(TinIcons.Close, contentDescription = "Remove ${file.name}", tint = MutedStrong, modifier = Modifier.size(12.dp))
                        }
                    }
                }
                phone?.let {
                    Text("Please call me back on $it", style = ds(12f, 600), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = 25.dp, bottom = 16.dp))
                }
            }
        }
        AppButton(
            "Send to Tin HQ",
            style = ButtonStyle.Dark,
            outline = Yellow,
            height = 56.dp,
            radius = 18.dp,
            textStyle = ds(16f, 800),
            loading = (state as? UIResponse.Loading)?.isLoading == true,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = designBottom(28.dp)).fillMaxWidth(),
        ) {
            if (text.isBlank()) AppToast.showMessage("Tell us what happened first.")
            else viewModel.send(chosenTopic, trip, text, phone?.let { "0" + it.replace(" ", "") }, files.toList())
        }
    }
}

@Composable
private fun FieldLabel(text: String, top: androidx.compose.ui.unit.Dp) {
    Text(text, style = ds(12f, 700), color = MutedStrong, modifier = Modifier.paddingFromBaseline(top = top, bottom = 9.dp))
}

/** Add photo / Attach file (design: 164 × 54, r13, 2 px dashed muted edge). */
@Composable
private fun DashedButton(text: String, icon: ImageVector, modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.height(54.dp).clip(RoundedCornerShape(13.dp)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val w = 2.dp.toPx()
            drawRoundRect(
                MutedStrong, topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w), cornerRadius = CornerRadius(13.dp.toPx()),
                style = Stroke(w, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()))),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, null, tint = Ink, modifier = Modifier.size(16.dp))
            Text(text, style = ds(13f, 800))
        }
    }
}

/** "Today · Bauchi Rd to Main Market · ₦1,432" */
@OptIn(ExperimentalTime::class)
private fun tripLabel(item: ActivityItem): String {
    val date = Instant.fromEpochMilliseconds(item.at).toLocalDateTime(TimeZone.currentSystemDefault()).date
    val day = if (date == com.tinride.core.util.now().date) "Today" else "${date.day} ${date.month.name.take(1)}${date.month.name.substring(1, 3).lowercase()}"
    return listOfNotNull(day, item.title.replace(" → ", " to "), item.amount?.let(::naira)).joinToString(" · ")
}

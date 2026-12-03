package com.tinride.ui.screens.support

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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.paddingFromBaseline
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.LightStatusBarIcons
import com.tinride.data.repositories.SupportRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.ChatMessage
import com.tinride.shared.data.local.model.SendMessageRequest
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.BackButtonOn
import com.tinride.shared.ui.component.at
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.ExperimentalTime
import kotlin.time.Instant

/** The chat for a ride, from Live Trip (passenger) or the driver's trip. */
@Serializable
data class RideChatScreenDestination(val rideId: String, val driverSide: Boolean = false)

@KoinViewModel
class ChatViewModel(private val support: SupportRepository) : ViewModel() {
    val chat = support.chat
    fun load(rideId: String) { viewModelScope.launch { support.loadChat(rideId) } }
    fun send(rideId: String, body: SendMessageRequest, onError: (String) -> Unit) {
        viewModelScope.launch { support.send(rideId, body)?.let(onError) }
    }
}

private val PASSENGER_REPLIES = listOf("I'm outside", "Where are you?", "Please wait 2 min")
private val DRIVER_REPLIES = listOf("I'm here", "On my way", "Running 2 min late")

/**
 * Design 28 Chat: ink header (back, initials, name and vehicle, call), the private-chat note, the messages, quick
 * replies, and the bar to share your location or type. Refreshes every 5 seconds; read-only after the trip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RideChatScreen(navController: NavController, rideId: String, driverSide: Boolean, viewModel: ChatViewModel = koinViewModel()) {
    LightStatusBarIcons()
    val state by viewModel.chat.collectAsStateWithLifecycle()
    val thread = (state as? UIResponse.Success)?.data
    val uri = LocalUriHandler.current
    var draft by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val send = { body: SendMessageRequest -> viewModel.send(rideId, body) { AppToast.showMessage(it, isError = true) } }
    LaunchedEffect(rideId) { while (true) { viewModel.load(rideId); delay(5_000) } }
    val messages = thread?.messages.orEmpty()
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) list.animateScrollToItem(messages.size) }
    val open = thread?.open != false

    Column(Modifier.fillMaxSize().background(White).imePadding()) {
        // Header (design: ink, 94 tall below the status bar)
        Column(Modifier.fillMaxWidth().background(Ink)) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Box(Modifier.fillMaxWidth().height(94.dp).padding(horizontal = 20.dp)) {
                BackButton({ navController.popBackStack() }, on = BackButtonOn.Dark, modifier = Modifier.at(y = 31.dp).width(42.6.dp).height(44.dp))
                Box(Modifier.at(54.6.dp, 31.dp).width(42.6.dp).height(44.dp).clip(RoundedCornerShape(15.dp)).background(Yellow), contentAlignment = Alignment.Center) {
                    Text(initials(thread?.with?.name), style = ds(16f, 800), color = Ink)
                }
                Text(thread?.with?.name.orEmpty(), style = ds(16f, 800), color = White, maxLines = 1,
                    modifier = Modifier.padding(end = 62.dp).baselineAt(x = 109.2.dp, baseline = 44.dp))
                Text(
                    listOfNotNull(thread?.with?.role ?: if (driverSide) "Your passenger" else "Your driver", thread?.with?.detail).joinToString(" · "),
                    style = ds(12f, 700, lineHeight = 15f), color = Yellow, maxLines = 2,
                    modifier = Modifier.padding(end = 62.dp).baselineAt(x = 109.2.dp, baseline = 60.dp),
                )
                Box(
                    Modifier.align(Alignment.TopEnd).padding(top = 30.dp, end = 1.4.dp).width(44.6.dp).height(46.dp).clip(RoundedCornerShape(13.dp))
                        .border(2.dp, Yellow, RoundedCornerShape(13.dp))
                        .clickable(enabled = thread?.with?.phone != null) { thread?.with?.phone?.let { uri.openUri("tel:${it.filter(Char::isDigit)}") } },
                    contentAlignment = Alignment.Center,
                ) { Icon(TinIcons.PhoneBold, contentDescription = "Call", tint = Yellow, modifier = Modifier.size(20.dp)) }
            }
        }
        // Private-chat note (design: yellow at 16 %, yellow line under it)
        Box(Modifier.fillMaxWidth().height(47.dp).background(Yellow.copy(alpha = 0.16f)), contentAlignment = Alignment.TopCenter) {
            Text(
                if (driverSide) "Private chat between you and your passenger. Trip ends this chat."
                else "Private chat between you and your driver. Trip ends this chat.",
                style = ds(12f, 700, lineHeight = 15f), textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 24.dp).paddingFromBaseline(top = 20.dp),
            )
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).background(Yellow))
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list) {
            item {
                val first = messages.firstOrNull()
                Text(
                    first?.let { dayTime(it.at) } ?: if (state is UIResponse.Error) "" else "Say hello",
                    style = ds(11f, 800), color = MutedStrong, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().paddingFromBaseline(top = 27.dp, bottom = 13.dp),
                )
                (state as? UIResponse.Error)?.let { Text(it.error, style = ds(12f, 600), color = Danger, modifier = Modifier.padding(horizontal = 20.dp)) }
            }
            items(messages, key = { it.id }) { message -> Bubble(message) }
        }
        if (open) {
            FlowRow(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 17.5.dp),
                horizontalArrangement = Arrangement.spacedBy(9.dp), verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                (if (driverSide) DRIVER_REPLIES else PASSENGER_REPLIES).forEach { reply ->
                    Box(
                        Modifier.height(34.dp).clip(RoundedCornerShape(14.dp)).border(1.dp, Yellow, RoundedCornerShape(14.dp))
                            .clickable { send(SendMessageRequest("TEXT", reply)) }.padding(horizontal = 12.5.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text(reply, style = ds(12f, 800)) }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
            Row(
                Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = designBottom(26.dp)),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.width(46.4.dp).height(50.dp).clip(RoundedCornerShape(16.dp)).background(CardFill).border(1.dp, Line, RoundedCornerShape(16.dp))
                        .clickable { send(SendMessageRequest("LOCATION", minutes = 30)) },
                    contentAlignment = Alignment.Center,
                ) { Icon(TinIcons.Pin, contentDescription = "Share my location", tint = Ink, modifier = Modifier.size(20.dp)) }
                val submit = { if (draft.isNotBlank()) { send(SendMessageRequest("TEXT", draft.trim())); draft = "" } }
                BasicTextField(
                    draft, { draft = it.take(500) }, singleLine = true, textStyle = ds(14f, 600), cursorBrush = SolidColor(Ink),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { submit() }),
                    modifier = Modifier.padding(horizontal = 10.dp).weight(1f).height(50.dp).clip(RoundedCornerShape(16.dp)).background(CardFill)
                        .border(1.dp, Line, RoundedCornerShape(16.dp)),
                    decorationBox = { field ->
                        Box(Modifier.padding(horizontal = 15.dp), contentAlignment = Alignment.CenterStart) {
                            if (draft.isEmpty()) Text(if (driverSide) "Message your passenger" else "Message your driver", style = ds(14f, 600), color = Placeholder)
                            field()
                        }
                    },
                )
                SendButton(Modifier.width(44.4.dp).height(48.dp), submit)
            }
        } else {
            Text("This trip has ended, so the chat is closed.", style = ds(12f, 600), color = Muted, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = designBottom(26.dp)))
        }
    }
}

/** A message: theirs card fill with a line on the left, yours yellow on the right; r18 with a 6 px corner by the sender. */
@Composable
private fun Bubble(message: ChatMessage) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 10.dp), contentAlignment = if (message.mine) Alignment.CenterEnd else Alignment.CenterStart) {
        if (message.kind == "LOCATION") {
            Row(
                Modifier.height(38.dp).clip(RoundedCornerShape(14.dp)).background(CardFill).border(1.dp, Line, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Icon(TinIcons.Pin, null, tint = Ink, modifier = Modifier.size(14.dp))
                Text("Live location shared · ${message.minutes ?: 30} min", style = ds(12f, 800))
            }
        } else {
            ChatBubble(message.text, message.mine)
        }
    }
}

/** A chat bubble (designs 28 and 31). */
@Composable
internal fun ChatBubble(text: String, mine: Boolean) {
    val shape = if (mine) RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp) else RoundedCornerShape(18.dp, 18.dp, 18.dp, 6.dp)
    Text(
        text, style = ds(14f, if (mine) 700 else 600, lineHeight = 19.6f),
        modifier = Modifier.widthIn(max = 303.dp).clip(shape).background(if (mine) Yellow else CardFill)
            .then(if (mine) Modifier else Modifier.border(1.dp, Line, shape))
            .padding(start = if (mine) 14.dp else 15.dp, end = 15.dp).paddingFromBaseline(top = if (mine) 27.dp else 28.dp, bottom = if (mine) 16.6.dp else 17.6.dp),
    )
}

@Composable
internal fun SendButton(modifier: Modifier, onClick: () -> Unit) {
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(Yellow).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(TinIcons.Send, contentDescription = "Send", tint = Ink, modifier = Modifier.size(20.dp))
    }
}

private fun initials(name: String?) = name.orEmpty().split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }

/** "Today · 7:42 AM" */
@OptIn(ExperimentalTime::class)
private fun dayTime(at: Long): String {
    val t = Instant.fromEpochMilliseconds(at).toLocalDateTime(TimeZone.currentSystemDefault())
    val today = com.tinride.core.util.now().date
    val day = if (t.date == today) "Today" else "${t.day} ${t.month.name.take(1)}${t.month.name.substring(1, 3).lowercase()}"
    val h = if (t.hour % 12 == 0) 12 else t.hour % 12
    return "$day · $h:${t.minute.toString().padStart(2, '0')} ${if (t.hour < 12) "AM" else "PM"}"
}

package com.tinride.ui.screens.support

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavController
import com.tinride.data.local.model.CurrentUser
import com.tinride.data.repositories.SupportRepository
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.data.local.model.Faq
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
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import com.tinride.ui.TopLevelDestination
import com.tinride.ui.navigateToTab
import kotlinx.coroutines.launch
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@KoinViewModel
class HelpViewModel(private val support: SupportRepository) : ViewModel() {
    val faq = support.faq
    fun loadFaq() { viewModelScope.launch { support.loadFaq() } }
    suspend fun ask(message: String) = support.ask(message)
}

/** One line of the help conversation; [error] lines show in red. */
private data class HelpLine(val text: String, val mine: Boolean, val error: Boolean = false)

/**
 * Design 31 Tin Ride Help (the Help tab): the assistant's greeting, the conversation, frequent questions (tapping
 * one asks it and shows the answer), and the box to ask the assistant. The ? button writes to Tin HQ (30).
 */
@Composable
fun HelpScreen(navController: NavController, viewModel: HelpViewModel = koinViewModel()) {
    val user by koinInject<CurrentUser>().user.collectAsState()
    val faq by viewModel.faq.collectAsStateWithLifecycle()
    val lines = remember { mutableStateListOf<HelpLine>() }
    var draft by rememberSaveable { mutableStateOf("") }
    var thinking by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val scroll = rememberScrollState()
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    LaunchedEffect(Unit) { viewModel.loadFaq() }
    LaunchedEffect(lines.size, thinking) { scroll.animateScrollTo(scroll.maxValue) }

    fun ask(question: String) {
        if (question.isBlank() || thinking) return
        lines += HelpLine(question.trim(), mine = true)
        thinking = true
        scope.launch {
            when (val reply = viewModel.ask(question.trim())) {
                is UIResponse.Success -> lines += HelpLine(reply.data?.reply.orEmpty(), mine = false)
                // No assistant yet (no support service): point to HQ on WhatsApp
                is UIResponse.Error -> lines += HelpLine("I can't answer that yet. Tap \"Chat with us on WhatsApp\" below and Tin HQ will help.", mine = false)
                else -> Unit
            }
            thinking = false
        }
    }

    Column(Modifier.fillMaxSize().background(White).imePadding()) {
        // Header (design: yellow, 90 tall below the status bar, r28)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(Yellow)) {
            Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
            Box(Modifier.fillMaxWidth().height(90.dp).padding(horizontal = 24.dp)) {
                BackButton({ navController.navigateToTab(TopLevelDestination.Home.route) }, on = BackButtonOn.Yellow, size = 44.dp, modifier = Modifier.at(y = 28.dp))
                Text("Tin Ride Help", style = ds(17f, 800), modifier = Modifier.baselineAt(x = 56.dp, baseline = 49.dp))
                Text("Chatbot and FAQ", style = ds(12f, 700), modifier = Modifier.baselineAt(x = 56.dp, baseline = 65.dp))
                Box(
                    Modifier.align(Alignment.TopEnd).padding(top = 28.dp).size(44.dp).clip(RoundedCornerShape(14.dp)).background(Ink)
                        .clickable { navController.navigate(ComplaintScreenDestination()) },
                    contentAlignment = Alignment.Center,
                ) { Icon(TinIcons.Help, contentDescription = "Write to Tin HQ", tint = Yellow, modifier = Modifier.size(20.dp)) }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(scroll).padding(top = 16.dp)) {
            HelpBubble("Hi ${user.firstName ?: "there"}, I'm the Tin Ride assistant.\nWhat do you need help with?", mine = false)
            lines.forEach { HelpBubble(it.text, it.mine, it.error) }
            if (thinking) HelpBubble("…", mine = false)
            Text("FREQUENT QUESTIONS", style = ds(12f, 800, 0.5f), color = MutedStrong,
                modifier = Modifier.padding(horizontal = 20.dp).paddingFromBaseline(top = 18.dp, bottom = 13.dp))
            when (val state = faq) {
                is UIResponse.Success -> FaqCard(state.data.orEmpty()) { item ->
                    lines += HelpLine(item.question, mine = true)
                    lines += HelpLine(item.answer, mine = false)
                }
                else -> Unit
            }
            WhatsAppCard(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp)) { runCatching { uri.openUri(SupportWhatsApp.link()) } }
            Spacer(Modifier.height(20.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Line))
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = designBottom(26.dp)), verticalAlignment = Alignment.CenterVertically) {
            BasicTextField(
                draft, { draft = it.take(500) }, singleLine = true, textStyle = ds(14f, 600), cursorBrush = SolidColor(Ink),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { ask(draft); draft = "" }),
                modifier = Modifier.padding(end = 10.dp).weight(1f).height(50.dp).clip(RoundedCornerShape(16.dp)).background(CardFill)
                    .border(1.dp, Line, RoundedCornerShape(16.dp)),
                decorationBox = { field ->
                    Box(Modifier.padding(horizontal = 15.dp), contentAlignment = Alignment.CenterStart) {
                        if (draft.isEmpty()) Text("Ask the assistant", style = ds(14f, 600), color = Placeholder)
                        field()
                    }
                },
            )
            SendButton(Modifier.size(48.dp)) { ask(draft); draft = "" }
        }
    }
}

@Composable
private fun HelpBubble(text: String, mine: Boolean, error: Boolean = false) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 10.dp), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        if (error) Text(text, style = ds(13f, 600), color = Danger) else ChatBubble(text, mine)
    }
}

/** Frequent questions (design: card fill, r18, rows 51 tall with lines between, 13 px Bold and ›). */
@Composable
private fun FaqCard(items: List<Faq>, onAsk: (Faq) -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(shape).background(CardFill).border(1.dp, Line, shape)) {
        items.forEachIndexed { i, item ->
            if (i > 0) Box(Modifier.padding(horizontal = 1.dp).fillMaxWidth().height(1.dp).background(Line))
            Box(Modifier.fillMaxWidth().height(if (i == 0) 51.dp else 50.dp).clickable { onAsk(item) }.padding(horizontal = 15.dp)) {
                Text(item.question, style = ds(13f, 700), maxLines = 1, modifier = Modifier.padding(end = 20.dp).paddingFromBaseline(top = if (i == 0) 31.dp else 30.dp))
                Text("›", style = ds(13f, 700), color = MutedStrong, modifier = Modifier.align(Alignment.TopEnd).padding(end = 2.dp).paddingFromBaseline(top = if (i == 0) 31.dp else 30.dp))
            }
        }
    }
}

/** Questions go to Tin HQ on WhatsApp until there's a support service (not in the design). */
@Composable
private fun WhatsAppCard(modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(CardFill).border(1.dp, Line, shape).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Questions? Chat with us on WhatsApp", style = ds(13f, 800))
            Text("Tin HQ · ${SupportWhatsApp.displayNumber}", style = ds(12f, 600), color = MutedStrong, modifier = Modifier.padding(top = 2.dp))
        }
        Icon(TinIcons.ChevronRight, contentDescription = null, tint = Ink, modifier = Modifier.size(14.dp))
    }
}

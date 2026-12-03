package com.tinride.ui.screens.auth

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppTextField
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.HeroHeader
import com.tinride.shared.ui.component.LineDivider
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.icon.TinIcons
import com.tinride.shared.ui.theme.CheckBoxEdge
import com.tinride.shared.ui.theme.CheckPanel
import com.tinride.shared.ui.theme.CheckPanelEdge
import com.tinride.shared.ui.theme.CheckText
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.GoogleBlue
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.Success
import com.tinride.shared.ui.theme.WhatsAppGreen
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.YellowTint
import com.tinride.ui.screens.home.HomeScreenDestination
import kotlinx.coroutines.delay
import kotlinx.serialization.Serializable
import org.koin.compose.viewmodel.koinViewModel

/** [role] is the account type picked on Login (UserRole name). */
@Serializable
data class OtpScreenDestination(
    val phoneNumber: String,
    val role: String,
    /** From driver sign up (03): the code has already gone by this channel ("SMS" / "WHATSAPP"). */
    val sentBy: String? = null,
)

private enum class Channel(val label: String, val detail: String) {
    SMS("SMS", "Text message"),
    WHATSAPP("WhatsApp", "Chat message"),
}

/**
 * Design 04 Verify, as drawn: "STEP 2 · VERIFY / Confirm it is you", SMS or WhatsApp, "Send code by SMS", the
 * security check, and "Verify and continue". After sending, the code field appears under the button (a later step
 * the design doesn't draw).
 *
 * The "I am not a robot" box is the design's UI only: ticking it is required to continue, but it checks nothing
 * until a check service is chosen. The server's per-number rate limit is the real protection (docs/api/auth.md).
 */
@Composable
fun OtpScreen(
    navController: NavController,
    phoneNumber: String,
    role: String,
    sentBy: String? = null,
    viewModel: AuthViewModel = koinViewModel(),
) {
    var channel by rememberSaveable { mutableStateOf(Channel.entries.firstOrNull { it.name == sentBy } ?: Channel.SMS) }
    var code by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf(sentBy != null) }
    var human by rememberSaveable { mutableStateOf(false) }
    val verify by viewModel.verify.collectAsStateWithLifecycle()
    val sendState by viewModel.sendCode.collectAsStateWithLifecycle()
    var waitMs by remember { mutableLongStateOf(if (sentBy != null) 60_000L else 0L) }
    val codeFocus = remember { FocusRequester() }

    LaunchedEffect(waitMs > 0) {
        while (waitMs > 0) {
            delay(1_000)
            waitMs = (waitMs - 1_000).coerceAtLeast(0)
        }
    }
    LaunchedEffect(sendState) {
        val ok = sendState as? UIResponse.Success ?: return@LaunchedEffect
        waitMs = ok.data ?: 60_000L
        sent = true
        viewModel.resetSendCode()
    }
    LaunchedEffect(sent) { if (sent) codeFocus.requestFocus() }
    LaunchedEffect(verify) {
        if (verify !is UIResponse.Success) return@LaunchedEffect
        navController.navigate(HomeScreenDestination) { popUpTo(navController.graph.id) { inclusive = true } }
    }

    val sending = (sendState as? UIResponse.Loading)?.isLoading == true
    Column(Modifier.fillMaxSize().background(White).imePadding()) {
        HeroHeader(
            eyebrow = "Step 2 · Verify",
            title = "Confirm it is you",
            onBack = { navController.popBackStack() },
            height = 126.8.dp,
            bottomRadius = 30.dp,
            sidePadding = 20.dp,
            backTop = 22.dp,
            backSize = 42.dp,
            eyebrowGap = 10.dp,
            eyebrowSize = 12.sp,
            eyebrowBaseline = 47.5.dp,
            titleBaseline = 101.dp,
        )
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 15.9.dp)) {
            SectionTitle("How should we send your code?")
            Row(Modifier.padding(top = 3.4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Channel.entries.forEach { option ->
                    ChannelCard(option, selected = option == channel, modifier = Modifier.weight(1f)) { channel = option }
                }
            }
            AppButton(
                text = when {
                    waitMs > 0 -> "Send again in ${waitMs / 1000} s"
                    sent -> "Send again by ${channel.label}"
                    else -> "Send code by ${channel.label}"
                },
                style = ButtonStyle.Dark,
                enabled = waitMs <= 0,
                loading = sending,
                height = 46.dp,
                modifier = Modifier.fillMaxWidth().padding(top = 12.4.dp),
            ) { viewModel.sendCode(phoneNumber, channel.name, role.lowercase()) }
            (sendState as? UIResponse.Error)?.let {
                Text(it.error, style = MaterialTheme.typography.bodySmall, color = Danger, modifier = Modifier.padding(top = 8.dp))
            }
            if (sent) {
                SectionTitle("Enter the code", Modifier.padding(top = 18.dp))
                AppTextField(
                    value = code,
                    onValueChange = { value -> code = value.filter { it.isDigit() }.take(6) },
                    placeholder = "• • • • • •",
                    placeholderColor = Placeholder,
                    textAlign = TextAlign.Center,
                    height = 54.dp,
                    borderWidth = 1.dp,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(letterSpacing = 8.sp),
                    isError = verify is UIResponse.Error,
                    supportingText = (verify as? UIResponse.Error)?.error ?: "Sent by ${channel.label} to $phoneNumber.",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    fieldModifier = Modifier.focusRequester(codeFocus),
                )
            }
            SectionTitle("Security check", Modifier.padding(top = 15.1.dp))
            RobotCheck(human) { human = true }
        }
        LineDivider()
        AppButton(
            text = "Verify and continue",
            style = ButtonStyle.Dark,
            enabled = sent && human && code.length >= 4,
            loading = (verify as? UIResponse.Loading)?.isLoading == true,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = designBottom(22.dp)).fillMaxWidth(),
        ) { viewModel.verifyCode(phoneNumber, code) }
    }
}

@Composable
private fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
        color = Muted,
        modifier = modifier.padding(bottom = 5.2.dp),
    )
}

/** A channel card (design: 99 tall, r18, 2 px edge; selected light yellow with an ink edge; 30 px icon). */
@Composable
private fun ChannelCard(channel: Channel, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .height(99.dp)
            .clip(shape)
            .background(if (selected) YellowTint else White)
            .border(2.dp, if (selected) Ink else Line, shape)
            .clickable(onClick = onClick)
            .padding(start = 16.dp, top = 16.dp, end = 12.dp),
    ) {
        if (channel == Channel.SMS) {
            Icon(TinIcons.Sms, contentDescription = null, tint = Ink, modifier = Modifier.size(30.dp))
        } else {
            Image(WhatsAppMark, contentDescription = null, modifier = Modifier.size(30.dp))
        }
        Text(channel.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 9.dp))
        Text(channel.detail, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, fontWeight = FontWeight.Normal), color = Muted)
    }
}

/**
 * The design's security check panel: a checkbox, "I am not a robot", and the Tin Check mark. Ticking shows a short
 * spinner, then a green tick. Visual only until a check service exists (see the screen's note).
 */
@Composable
private fun RobotCheck(checked: Boolean, onCheck: () -> Unit) {
    var checking by remember { mutableStateOf(false) }
    LaunchedEffect(checking) {
        if (checking) {
            delay(700)
            checking = false
            onCheck()
        }
    }
    Row(
        Modifier
            .fillMaxWidth()
            .height(76.dp)
            .shadow(3.dp, RoundedCornerShape(6.dp))
            .clip(RoundedCornerShape(6.dp))
            .background(CheckPanel)
            .border(1.dp, CheckPanelEdge, RoundedCornerShape(6.dp))
            .clickable(enabled = !checked && !checking) { checking = true }
            .padding(start = 15.dp, end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(28.dp).clip(RoundedCornerShape(3.dp)).background(White)
                .border(2.dp, if (checked) Success else CheckBoxEdge, RoundedCornerShape(3.dp)),
            contentAlignment = Alignment.Center,
        ) {
            when {
                checking -> CircularProgressIndicator(color = GoogleBlue, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                checked -> Icon(TinIcons.Check, contentDescription = null, tint = Success, modifier = Modifier.size(20.dp))
            }
        }
        Text(
            "I am not a robot",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1f).padding(start = 14.dp),
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(TinIcons.Refresh, contentDescription = null, tint = GoogleBlue, modifier = Modifier.size(34.dp))
            Text("Tin Check", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold), color = CheckText)
            Text("Privacy · Terms", style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Normal), color = CheckText)
        }
    }
}

/** WhatsApp's mark from the design: a green bubble with a white phone (two colours, so drawn as an Image). */
private val WhatsAppMark: ImageVector by lazy {
    ImageVector.Builder("WhatsApp", 24.dp, 24.dp, 24f, 24f)
        .addPath(addPathNodes("M12 2a10 10 0 00-8.6 15L2 22l5.2-1.4A10 10 0 1012 2z"), fill = SolidColor(WhatsAppGreen))
        .addPath(
            addPathNodes("M8.6 7.6c.3 2.7 3.8 6.2 6.6 6.7l1.3-1.5-2.1-1-.9.8c-1-.4-2.1-1.5-2.5-2.5l.8-.9-1-2.1z"),
            fill = SolidColor(White),
        )
        .build()
}

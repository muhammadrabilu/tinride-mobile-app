package com.tinride.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.data.local.model.CurrentUser
import com.tinride.data.repositories.AuthRepository
import com.tinride.data.repositories.CodeSent
import com.tinride.shared.core.util.UIResponse
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.AppTextField
import com.tinride.shared.ui.component.ButtonStyle
import com.tinride.shared.ui.component.PageHeader
import com.tinride.shared.ui.component.SegmentedTabs
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.White
import com.tinride.ui.screens.auth.WelcomeScreenDestination
import com.tinride.ui.screens.driver.CommissionScreenDestination
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import org.koin.android.annotation.KoinViewModel
import org.koin.compose.koinInject
import org.koin.compose.viewmodel.koinViewModel

@Serializable
object DeleteAccountScreenDestination

@KoinViewModel
class DeleteAccountViewModel(private val auth: AuthRepository) : ViewModel() {
    suspend fun sendCode(channel: String): UIResponse<CodeSent> = auth.sendDeleteCode(channel)
    suspend fun delete(code: String): UIResponse<Unit> = auth.deleteAccount(code)
}

private val CHANNELS = listOf("WHATSAPP" to "WhatsApp", "SMS" to "SMS")

/**
 * Delete my account (not in the designs; the stores require it): what happens, a code to confirm, then the red
 * button. Deletion is at once. The server refuses with the reason (a ride in progress, commission owed), shown here.
 */
@Composable
fun DeleteAccountScreen(navController: NavController, viewModel: DeleteAccountViewModel = koinViewModel()) {
    val user by koinInject<CurrentUser>().user.collectAsState()
    var channel by rememberSaveable { mutableStateOf("WHATSAPP") }
    var code by rememberSaveable { mutableStateOf("") }
    var sent by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var waitMs by remember { mutableLongStateOf(0L) }
    val scope = rememberCoroutineScope()
    val driver = user.role.equals("driver", ignoreCase = true)

    LaunchedEffect(waitMs > 0) {
        while (waitMs > 0) {
            delay(1_000)
            waitMs = (waitMs - 1_000).coerceAtLeast(0)
        }
    }

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().imePadding()) {
        PageHeader("Delete my account", modifier = Modifier.padding(horizontal = 20.dp), onBack = { navController.popBackStack() })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            AppCard(Modifier.fillMaxWidth()) {
                Text("What happens", style = ds(14f, 800))
                listOf(
                    "Your name, phone number, email and photo are erased at once. You can sign up again later with the same number.",
                    "You're logged out on this phone and any other.",
                    "Your trips and payments are kept without your name, for safety and tax records.",
                    "This can't be undone.",
                ).forEach { Text("• $it", style = ds(13f, 600, lineHeight = 18f), color = Muted, modifier = Modifier.padding(top = 6.dp)) }
            }
            if (driver) {
                Text("Drivers must pay any commission they owe first.", style = ds(12f, 600, lineHeight = 17f), color = Muted,
                    modifier = Modifier.padding(top = 12.dp))
            }

            Text("SEND A CODE TO CONFIRM", style = ds(12f, 800, 0.5f), color = Muted, modifier = Modifier.padding(top = 22.dp, bottom = 10.dp))
            SegmentedTabs(CHANNELS.map { it.first }, channel, { channel = it }, label = { c -> CHANNELS.first { it.first == c }.second })
            AppButton(
                when {
                    waitMs > 0 -> "Send again in ${waitMs / 1000} s"
                    sent -> "Send the code again"
                    else -> "Send code"
                },
                style = ButtonStyle.Dark, enabled = waitMs <= 0 && !busy, height = 46.dp,
                modifier = Modifier.padding(top = 12.dp).fillMaxWidth(),
            ) {
                busy = true
                scope.launch {
                    when (val r = viewModel.sendCode(channel)) {
                        is UIResponse.Success -> {
                            sent = true
                            error = null
                            waitMs = r.data?.resentCount ?: 60_000L
                            r.data?.message?.let { AppToast.showMessage(it) }
                            r.data?.sentBy?.let { channel = it }
                        }
                        is UIResponse.Error -> error = r.error
                        else -> Unit
                    }
                    busy = false
                }
            }
            if (sent) {
                AppTextField(
                    code, { v -> code = v.filter(Char::isDigit).take(6) },
                    modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
                    label = "The code we sent you",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                )
            }
            error?.let { message ->
                Text(message, style = ds(13f, 600, lineHeight = 18f), color = Danger, modifier = Modifier.padding(top = 14.dp))
                if (driver && message.contains("commission", ignoreCase = true)) {
                    AppButton("Open Commission", style = ButtonStyle.Outline, height = 46.dp, modifier = Modifier.padding(top = 10.dp).fillMaxWidth()) {
                        navController.navigate(CommissionScreenDestination)
                    }
                }
            }
        }
        AppButton(
            "Delete my account",
            style = ButtonStyle.Danger,
            enabled = sent && code.length == 6 && !busy,
            loading = busy && sent,
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = designBottom(24.dp)).fillMaxWidth(),
        ) {
            busy = true
            scope.launch {
                when (val r = viewModel.delete(code)) {
                    is UIResponse.Success -> {
                        AppToast.showMessage("Your account was deleted.")
                        navController.navigate(WelcomeScreenDestination) { popUpTo(navController.graph.id) { inclusive = true } }
                    }
                    is UIResponse.Error -> error = r.error
                    else -> Unit
                }
                busy = false
            }
        }
    }
}

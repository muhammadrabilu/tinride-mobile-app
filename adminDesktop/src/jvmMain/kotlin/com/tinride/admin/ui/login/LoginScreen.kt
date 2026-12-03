package com.tinride.admin.ui.login

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.tinride.admin.AdminConfig
import com.tinride.admin.api.AdminApi
import com.tinride.admin.api.ApiResult
import com.tinride.admin.api.Session
import com.tinride.admin.ui.ErrorText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Muted
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Phone number, then the SMS code, then a check that the account really is an admin (any admin call answers 403
 * otherwise). Use a dedicated admin number: an account has one session at a time, so this logs its phone out.
 */
class LoginModel(private val api: AdminApi, private val session: Session, private val scope: CoroutineScope) {
    var phoneNumber by mutableStateOf(AdminConfig.lastPhoneNumber)
    var code by mutableStateOf("")
    var codeSent by mutableStateOf(false)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)

    // When another code may be requested (epoch ms)
    var resendAt by mutableLongStateOf(0L)

    private val normalised get() = phoneNumber.filter { it.isDigit() || it == '+' }

    val phoneValid get() = normalised.startsWith("+") && normalised.length >= 8

    fun sendCode() = scope.launch {
        busy = true
        error = null
        when (val result = api.requestCode(normalised)) {
            is ApiResult.Ok -> {
                codeSent = true
                resendAt = System.currentTimeMillis() + (result.data.resentCount ?: 60_000L).coerceAtLeast(0)
                AdminConfig.lastPhoneNumber = normalised
            }
            is ApiResult.Failed -> error = result.message
        }
        busy = false
    }

    fun verify() = scope.launch {
        busy = true
        error = null
        when (val result = api.validateCode(normalised, code.trim())) {
            is ApiResult.Ok -> {
                val token = result.data.token
                if (token == null) {
                    error = "The server didn't send a session. Try again."
                } else {
                    session.start(token, normalised)
                    checkAdmin()
                }
            }
            is ApiResult.Failed -> error = result.message
        }
        busy = false
    }

    private suspend fun checkAdmin() {
        val check = api.overview()
        if (check is ApiResult.Failed && check.status == 403) {
            api.logout()
            session.end("${AdminApi.NO_ADMIN_ACCESS} Use the admin phone number.")
        }
    }

    fun changeNumber() {
        codeSent = false
        code = ""
        error = null
    }
}

@Composable
fun LoginScreen(api: AdminApi, session: Session) {
    val scope = rememberCoroutineScope()
    val model = remember { LoginModel(api, session, scope) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(model.codeSent) {
        while (model.codeSent) {
            now = System.currentTimeMillis()
            delay(1_000)
        }
    }

    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        OutlinedCard(Modifier.width(420.dp), colors = CardDefaults.outlinedCardColors(containerColor = Color.White)) {
            Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tin Ride Admin", style = MaterialTheme.typography.headlineLarge, color = Ink)
                Text(
                    "Log in with an admin phone number.",
                    style = MaterialTheme.typography.bodyMedium, color = Muted,
                )
                ErrorText(session.endedBecause?.takeIf { !model.codeSent && model.error == null })

                if (!model.codeSent) {
                    OutlinedTextField(
                        value = model.phoneNumber,
                        onValueChange = { model.phoneNumber = it },
                        label = { Text("Phone number") },
                        placeholder = { Text("+2348012345678") },
                        supportingText = { Text("International format, starting with +") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        enabled = !model.busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ErrorText(model.error)
                    Button(onClick = { model.sendCode() }, enabled = model.phoneValid && !model.busy, modifier = Modifier.fillMaxWidth()) {
                        Text(if (model.busy) "Sending…" else "Send code")
                    }
                } else {
                    Text("Enter the code sent to ${model.phoneNumber}.", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = model.code,
                        onValueChange = { value -> model.code = value.filter { it.isDigit() }.take(6) },
                        label = { Text("Code") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        enabled = !model.busy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    ErrorText(model.error)
                    Button(onClick = { model.verify() }, enabled = model.code.length >= 4 && !model.busy, modifier = Modifier.fillMaxWidth()) {
                        Text(if (model.busy) "Checking…" else "Log in")
                    }
                    val wait = model.resendAt - now
                    TextButton(onClick = { model.sendCode() }, enabled = wait <= 0 && !model.busy) {
                        Text(if (wait > 0) "Resend code in ${wait / 1000 + 1} s" else "Resend code")
                    }
                    TextButton(onClick = { model.changeNumber() }, enabled = !model.busy) { Text("Use another number") }
                }
                Text(
                    "API: ${AdminConfig.baseUrl}",
                    style = MaterialTheme.typography.labelSmall, color = Muted,
                )
            }
        }
    }
}

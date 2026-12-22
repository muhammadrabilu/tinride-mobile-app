package com.tinride.ui.screens.auth

import com.tinride.ui.screens.park.ParkSignupScreenDestination
import com.tinride.ui.screens.driver.DriverSignupScreenDestination
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.SessionEnd
import com.tinride.shared.data.local.model.UserRole
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.AppCard
import com.tinride.shared.ui.component.AppTextField
import com.tinride.shared.ui.component.BackButton
import com.tinride.shared.ui.component.SegmentedTabs
import com.tinride.shared.ui.component.TinLogo
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.limitPhoneInput
import com.tinride.shared.ui.component.nigerianMobileError
import com.tinride.shared.ui.component.nigerianPhoneNumber
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.DangerBadgeFill
import com.tinride.shared.ui.theme.DangerBadgeText
import com.tinride.shared.ui.theme.GoogleBlue
import com.tinride.shared.ui.theme.GoogleGreen
import com.tinride.shared.ui.theme.GoogleRed
import com.tinride.shared.ui.theme.GoogleYellow
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Placeholder
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.White
import kotlinx.serialization.Serializable

@Serializable
object LoginScreenDestination

/** Who is logging in (design 05): sent with the code request so the server can catch the wrong account type. */
private val LOGIN_ROLES = listOf(UserRole.PASSENGER, UserRole.DRIVER, UserRole.PARK)

/**
 * Design 05 Login: back, logo, "Welcome back", Passenger / Driver / Park, Continue with Google, the phone number and
 * Send code. Send code opens 04 Verify, where the code is sent by SMS or WhatsApp.
 *
 * Not yet: Google sign-in (needs the Google client set up). Sign up: passengers on 02, drivers on 03, parks on 11.
 */
@Composable
fun LoginScreen(navController: NavController) {
    var phoneNumber by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(UserRole.PASSENGER) }
    // Why the last session ended (logged in elsewhere, signed out), once
    val endedBecause: String? = remember { SessionEnd.takeReason()?.message }

    // Shown after Send code is tapped with a number that isn't a Nigerian mobile; cleared when the number is edited
    var phoneError by rememberSaveable { mutableStateOf<String?>(null) }
    val back = {
        if (!navController.popBackStack()) navController.navigate(WelcomeScreenDestination) { popUpTo(0) }
    }

    Column(Modifier.fillMaxSize().background(White).statusBarsPadding().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp),
        ) {
            Row(Modifier.fillMaxWidth().padding(top = 26.dp), verticalAlignment = Alignment.CenterVertically) {
                BackButton(back, size = 44.dp)
                Spacer(Modifier.weight(1f))
                TinLogo(markOnly = true)
            }
            Text(
                "Welcome back",
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp, letterSpacing = (-0.8).sp),
                modifier = Modifier.padding(top = 21.5.dp),
            )
            Text(
                "Log in to book rides, run errands or start earning.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, fontWeight = FontWeight.Normal),
                color = Muted,
                modifier = Modifier.padding(top = 4.dp),
            )
            endedBecause?.let {
                AppCard(Modifier.fillMaxWidth().padding(top = 14.dp), fill = DangerBadgeFill, border = null) {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = DangerBadgeText)
                }
            }
            SegmentedTabs(
                options = LOGIN_ROLES,
                selected = role,
                onSelect = { role = it },
                label = { it.name.lowercase().replaceFirstChar(Char::uppercase) },
                height = 49.dp,
                radius = 14.dp,
                modifier = Modifier.fillMaxWidth().padding(top = 20.6.dp),
            )
            GoogleButton(Modifier.padding(top = 18.dp)) { AppToast.showMessage("Google sign-in is coming soon. Use your phone number for now.") }

            Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(Line))
                Text(
                    "or use your phone number",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 12.dp),
                )
                Box(Modifier.weight(1f).height(1.dp).background(Line))
            }

            Text(
                "Phone number",
                style = MaterialTheme.typography.labelMedium,
                color = Muted,
                modifier = Modifier.padding(top = 17.4.dp, bottom = 7.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    Modifier.width(97.dp).height(54.dp).clip(RoundedCornerShape(14.dp)).background(CardFill)
                        .border(1.dp, Line, RoundedCornerShape(14.dp)).padding(start = 15.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text("🇳🇬 +234", style = MaterialTheme.typography.titleLarge)
                }
                AppTextField(
                    value = phoneNumber,
                    onValueChange = { input ->
                        phoneNumber = limitPhoneInput(input)
                        phoneError = null
                    },
                    placeholder = "803 123 4567",
                    isError = phoneError != null,
                    height = 54.dp,
                    borderWidth = 1.dp,
                    placeholderColor = Placeholder,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, letterSpacing = 0.5.sp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.weight(1f),
                )
            }
            phoneError?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = Danger, modifier = Modifier.padding(top = 6.dp))
            }
            AppButton(
                text = "Send code",
                enabled = phoneNumber.any { it.isDigit() },
                height = 56.dp,
                textStyle = MaterialTheme.typography.titleLarge,
                modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            ) {
                phoneError = nigerianMobileError(phoneNumber)
                if (phoneError == null) navController.navigate(OtpScreenDestination(nigerianPhoneNumber(phoneNumber), role.name))
            }
            Text(
                "By continuing you agree to Tin Ride’s Terms & Privacy Policy.",
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                color = Muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
            )
        }
        // Design: the baseline sits 23 from the bottom of the screen
        Row(
            Modifier.fillMaxWidth().padding(top = 18.dp, bottom = designBottom(19.6.dp)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("New to Tin Ride?  ", style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Normal), color = Muted)
            Text(
                "Sign up",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold, textDecoration = TextDecoration.Underline),
                color = Ink,
                modifier = Modifier.clickable {
                    when (role) {
                        UserRole.DRIVER -> navController.navigate(DriverSignupScreenDestination)
                        UserRole.PARK -> navController.navigate(ParkSignupScreenDestination)
                        else -> navController.navigate(SignUpScreenDestination)
                    }
                },
            )
        }
    }
}

/** "Continue with Google" (design: 54 tall, r16, white with a line). */
@Composable
private fun GoogleButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().height(54.dp).clip(shape).background(White).border(1.dp, Line, shape).clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GoogleMark(Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text("Continue with Google", style = MaterialTheme.typography.bodyLarge)
    }
}

/** Google's "G" in its four colours, drawn so no image or SDK is needed. */
@Composable
private fun GoogleMark(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width * 0.2f
        val inset = w / 2
        val arc = Size(size.width - w, size.height - w)
        val tl = Offset(inset, inset)
        fun seg(color: Color, start: Float, sweep: Float) = drawArc(color, start, sweep, false, tl, arc, style = Stroke(w))
        seg(GoogleRed, 200f, 110f)
        seg(GoogleYellow, 150f, 50f)
        seg(GoogleGreen, 45f, 105f)
        seg(GoogleBlue, -15f, 60f)
        drawRect(GoogleBlue, Offset(size.width / 2, size.height / 2 - w / 2), Size(size.width / 2 - inset + w / 2, w))
    }
}

package com.tinride.shared.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.DisabledText
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow

/**
 * The spec's text input: label above, height 50, radius 14, border 1.5, 15 px Bold. Card fill at rest; white with
 * a yellow border while focused (as on Driver KYC). [label] in capitals uses the small eyebrow style
 * ("PHONE NUMBER"); otherwise the plain 12 px label ("Full name").
 */
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    label: String? = null,
    placeholder: String? = null,
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    textAlign: TextAlign = TextAlign.Start,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** Goes on the text field itself (focus requesters, focus listeners); [modifier] is the whole block. */
    fieldModifier: Modifier = Modifier,
    fill: androidx.compose.ui.graphics.Color = CardFill,
    // 50 / 1.5 per the spec's stylesheet; some designs differ (Places: 46 / 1)
    height: androidx.compose.ui.unit.Dp = 50.dp,
    borderWidth: androidx.compose.ui.unit.Dp = 1.5.dp,
    placeholderColor: androidx.compose.ui.graphics.Color = DisabledText,
    /** Defaults to 15 px Bold; Login's phone number is 17 px Bold with 0.5 tracking. */
    textStyle: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge,
    shapeRadius: androidx.compose.ui.unit.Dp = 14.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(shapeRadius)
    val border = when {
        isError -> Danger
        focused -> Yellow
        else -> Line
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        label?.let { FieldLabel(it) }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            enabled = enabled,
            singleLine = singleLine,
            keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
            interactionSource = interaction,
            cursorBrush = SolidColor(Ink),
            textStyle = textStyle.copy(color = if (enabled) Ink else DisabledText, textAlign = textAlign),
            modifier = fieldModifier.fillMaxWidth(),
            decorationBox = { inner ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(height)
                        .clip(shape)
                        .background(if (focused) White else fill)
                        // Zero means no border (a 0 dp border would still draw a hairline)
                        .then(if (borderWidth > 0.dp || isError || focused) Modifier.border(maxOf(borderWidth, 1.dp), border, shape) else Modifier)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    leading?.invoke()
                    // The inner field is only as wide as its text, so centred text needs a centred box
                    Box(Modifier.weight(1f), contentAlignment = if (textAlign == TextAlign.Center) Alignment.Center else Alignment.CenterStart) {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                placeholder,
                                style = textStyle,
                                color = placeholderColor,
                                textAlign = textAlign,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        inner()
                    }
                    trailing?.invoke()
                }
            },
        )
        supportingText?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = if (isError) Danger else Muted)
        }
    }
}

/**
 * Phone number with the fixed +234 box in front (Login, Sign up). [value] is the local part only; use
 * [nigerianPhoneNumber] to get the full number for the API.
 */
@Composable
fun PhoneField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    label: String? = "Phone number",
    supportingText: String? = null,
    isError: Boolean = false,
    enabled: Boolean = true,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        label?.let { FieldLabel(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier
                    .width(76.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(CardFill)
                    .border(1.5.dp, Line, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text("🇳🇬 +234", style = MaterialTheme.typography.bodyMedium, color = Ink)
            }
            AppTextField(
                value = value,
                onValueChange = { input -> onValueChange(input.filter { it.isDigit() || it == ' ' }.take(13)) },
                placeholder = "803 123 4567",
                isError = isError,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone),
                modifier = Modifier.weight(1f),
            )
        }
        supportingText?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = if (isError) Danger else Muted)
        }
    }
}

/** "0803 123 4567", "803 123 4567" or a pasted "+234 803 123 4567" → "+2348031234567". */
fun nigerianPhoneNumber(local: String): String = "+234" + nationalDigits(local)

// The 10 digits after +234, whether typed with the leading 0, without it, or pasted with the country code
private fun nationalDigits(input: String): String {
    val digits = input.filter { it.isDigit() }
    return when {
        digits.length == 13 && digits.startsWith("234") -> digits.drop(3)
        else -> digits.removePrefix("0")
    }
}

/** The most digits the phone field takes; spaces don't count. */
const val PHONE_MAX_DIGITS = 12

/**
 * What the phone field keeps of [input]: digits and spaces, at most [PHONE_MAX_DIGITS] digits. A number pasted with
 * the country code (+234 803 123 4567, 13 digits) becomes 0803 123 4567 rather than being cut short.
 */
fun limitPhoneInput(input: String): String {
    var text = input.filter { it.isDigit() || it == ' ' }.trimStart()
    if (text.count { it.isDigit() } > PHONE_MAX_DIGITS && text.startsWith("234")) text = "0" + text.drop(3).trimStart()
    var digits = 0
    val kept = text.takeWhile { if (it.isDigit()) ++digits <= PHONE_MAX_DIGITS else true }
    // Cut at the limit: a space before the dropped digits would just sit at the end
    return if (kept.length < text.length) kept.trimEnd() else kept
}

/**
 * A Nigerian mobile number: 10 digits after +234 starting 70, 71, 80, 81, 90 or 91 (MTN, Airtel, Glo, 9mobile and
 * the newer 07x/09x ranges). Landlines and other countries' numbers can't receive the login code by SMS or WhatsApp.
 */
fun isNigerianMobile(input: String): Boolean = NIGERIAN_MOBILE.matches(nationalDigits(input))

/** What's wrong with [input] as a Nigerian mobile number, for the field's error line; null when it's fine. */
fun nigerianMobileError(input: String): String? {
    val digits = nationalDigits(input)
    return when {
        digits.isEmpty() -> "Enter your phone number."
        digits.length < 10 -> "This number is too short. Enter all 11 digits, like 0803 123 4567."
        digits.length > 10 -> "This number is too long. Enter 11 digits, like 0803 123 4567."
        !NIGERIAN_MOBILE.matches(digits) -> "Enter a Nigerian mobile number. It starts with 070, 080, 081, 090 or 091."
        else -> null
    }
}

private val NIGERIAN_MOBILE = Regex("[789][01]\\d{8}")

/** A field label. All-caps labels get the eyebrow style used across the spec ("NATIONAL ID", "PHONE NUMBER"). */
@Composable
fun FieldLabel(text: String) {
    if (text == text.uppercase()) {
        Eyebrow(text)
    } else {
        Text(text, style = MaterialTheme.typography.bodySmall.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = Ink)
    }
}

/**
 * The segmented control (Passenger / Driver / Park, Today / This week / November): card fill track, the selected
 * option a yellow pill.
 */
@Composable
fun <T> SegmentedTabs(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    dark: Boolean = false,
    // 46 / r14 by default; Book's design is 50 / r16 with r12 pills
    height: androidx.compose.ui.unit.Dp = 46.dp,
    radius: androidx.compose.ui.unit.Dp = 14.dp,
    unselectedColor: androidx.compose.ui.graphics.Color = if (dark) DisabledText else Muted,
) {
    val track = if (dark) Ink.copy(alpha = 0.6f) else CardFill
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(track)
            .then(if (dark) Modifier else Modifier.border(1.dp, Line, RoundedCornerShape(radius)))
            .padding(5.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(radius - 4.dp))
                    .background(if (isSelected) Yellow else track)
                    .clickable { onSelect(option) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label(option),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) Ink else unselectedColor,
                )
            }
        }
    }
}

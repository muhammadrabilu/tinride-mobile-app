package com.tinride.ui.screens.passenger

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.tinride.core.util.AppToast
import com.tinride.core.util.now
import com.tinride.data.local.model.AppPreferences
import com.tinride.data.local.model.CurrentUser
import com.tinride.shared.ui.component.AppButton
import com.tinride.shared.ui.component.HeroHeader
import com.tinride.shared.ui.component.baselineAt
import com.tinride.shared.ui.component.designBottom
import com.tinride.shared.ui.component.ds
import com.tinride.shared.ui.theme.CardFill
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Line
import com.tinride.shared.ui.theme.MutedStrong
import com.tinride.shared.ui.theme.White
import com.tinride.shared.ui.theme.Yellow
import kotlinx.serialization.Serializable
import org.koin.compose.koinInject

@Serializable
object LanguageScreenDestination

/**
 * A language (design 06): its code, its own name, its English name, and the preview greeting in that language.
 * The Hausa, Igbo and Yorùbá greetings need a native speaker's check before release.
 */
private class Language(val code: String, val name: String, val english: String, val greet: (hour: Int) -> String, val whereTo: String)

private val LANGUAGES = listOf(
    Language("en", "English", "English", { h -> if (h < 12) "Good morning" else if (h < 17) "Good afternoon" else "Good evening" }, "Where to?"),
    Language("ha", "Hausa", "Hausa", { h -> if (h < 12) "Barka da safiya" else if (h < 17) "Barka da rana" else "Barka da yamma" }, "Ina za ka?"),
    Language("ig", "Igbo", "Igbo", { h -> if (h < 12) "Ụtụtụ ọma" else if (h < 17) "Ehihie ọma" else "Mgbede ọma" }, "Ebee ka ị na-aga?"),
    Language("yo", "Yorùbá", "Yoruba", { h -> if (h < 12) "Ẹ káàárọ̀" else if (h < 17) "Ẹ káàsán" else "Ẹ kúùrọ̀lẹ́" }, "Ibo lẹ ń lọ?"),
)

/**
 * Design 06 Language: ink header, the four languages, a preview, Continue. The choice is saved on the phone; the
 * app's own text is English until translations are added (Continue says so).
 */
@Composable
fun LanguageScreen(navController: NavController) {
    val prefs = koinInject<AppPreferences>()
    val user by koinInject<CurrentUser>().user.collectAsState()
    val saved by prefs.language.value.collectAsState()
    var chosen by rememberSaveable { mutableStateOf(saved) }
    val hour = remember { now().hour }
    val language = LANGUAGES.first { it.code == chosen }

    Column(Modifier.fillMaxSize().background(White)) {
        HeroHeader(eyebrow = "Language", title = "Choose your language", dark = true, onBack = { navController.popBackStack() }, height = 140.8.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(20.dp))
            LANGUAGES.forEach { option ->
                LanguageRow(option, selected = option.code == chosen) { chosen = option.code }
                Spacer(Modifier.height(10.dp))
            }
            // Preview (design: 104 tall at 18 below the last row)
            Box(
                Modifier.padding(top = 8.dp).fillMaxWidth().height(104.dp).clip(RoundedCornerShape(18.dp)).background(CardFill)
                    .border(1.dp, Line, RoundedCornerShape(18.dp)).padding(horizontal = 15.dp),
            ) {
                Text("PREVIEW", style = ds(11f, 800, 0.5f), color = MutedStrong, modifier = Modifier.baselineAt(baseline = 26.dp))
                Text("${language.greet(hour)}${user.firstName?.let { ", $it" } ?: ""}", style = ds(20f, 800),
                    modifier = Modifier.baselineAt(baseline = 57.dp))
                Text(language.whereTo, style = ds(15f, 700), color = MutedStrong, modifier = Modifier.baselineAt(baseline = 85.dp))
            }
        }
        AppButton(
            "Continue",
            height = 56.dp,
            radius = 18.dp,
            textStyle = ds(16f, 800),
            modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = designBottom(28.dp)).fillMaxWidth(),
        ) {
            prefs.language.set(chosen)
            if (chosen != "en") AppToast.showMessage("Saved. ${language.name} text is coming soon; the app stays in English until then.")
            navController.popBackStack()
        }
    }
}

/** A language row (design: 70 tall, r18; selected yellow with a 2 px ink edge and a filled ink dot). */
@Composable
private fun LanguageRow(language: Language, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier.fillMaxWidth().height(70.dp).clip(shape).background(if (selected) Yellow else CardFill)
            .border(if (selected) 2.dp else 1.dp, if (selected) Ink else Line, shape).clickable(onClick = onClick).padding(horizontal = 16.dp),
    ) {
        Text(language.name, style = ds(18f, 800), modifier = Modifier.baselineAt(x = 2.dp, baseline = 33.5.dp))
        Text(language.english, style = ds(12f, 700), modifier = Modifier.baselineAt(x = 4.dp, baseline = 51.5.dp))
        Box(
            Modifier.align(Alignment.CenterEnd).padding(end = if (selected) 0.dp else 1.dp).size(if (selected) 22.dp else 20.dp).clip(CircleShape)
                .then(if (selected) Modifier.background(Ink) else Modifier.border(2.dp, Line, CircleShape)),
        )
    }
}

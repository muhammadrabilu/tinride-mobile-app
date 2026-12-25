package com.tinride.shared.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tinride.shared.data.local.model.MyRating
import com.tinride.shared.data.local.model.RateBody
import com.tinride.shared.data.local.model.RatingTags
import com.tinride.shared.ui.theme.Danger
import com.tinride.shared.ui.theme.Ink
import com.tinride.shared.ui.theme.Muted
import com.tinride.shared.ui.theme.Yellow

/**
 * Five stars to rate a trip (the look of 25 Aika track's "Rate your Aika"). Below 5 stars, [tags] to say what went
 * wrong, and a note for "Other". Once [given], it shows what was given and can't be changed. [onSkip] adds "Skip".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RateTrip(
    question: String,
    tags: List<String>,
    given: MyRating?,
    sending: Boolean,
    error: String?,
    onSend: (RateBody) -> Unit,
    modifier: Modifier = Modifier,
    onSkip: (() -> Unit)? = null,
) {
    var stars by remember { mutableStateOf(0) }
    var picked by remember { mutableStateOf(setOf<String>()) }
    var note by remember { mutableStateOf("") }
    val shown = given?.stars ?: stars

    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (given == null) question else "Thanks for rating", style = ds(13f, 800), textAlign = TextAlign.Center)
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            (1..5).forEach { n ->
                val filled = shown >= n
                Box(
                    Modifier.size(40.dp).clickable(enabled = given == null && !sending) { stars = n },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (filled) "★" else "☆", style = ds(34f, 400), color = if (filled) Yellow else Ink, modifier = Modifier.offset(y = (-2).dp))
                }
            }
        }
        if (given != null) {
            if (given.tags.isNotEmpty()) {
                Text(given.tags.joinToString(" · "), style = ds(11f, 600), color = Muted, modifier = Modifier.padding(top = 4.dp))
            }
            return@Column
        }
        if (stars in 1..4) {
            Text("What could be better?", style = ds(11f, 600), color = Muted, modifier = Modifier.padding(top = 8.dp))
            FlowRow(
                Modifier.padding(top = 8.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tags.forEach { tag ->
                    AppChip(tag, selected = tag in picked, onClick = { picked = if (tag in picked) picked - tag else picked + tag })
                }
            }
            if (RatingTags.OTHER in picked) {
                AppTextField(note, { note = it.take(300) }, modifier = Modifier.padding(top = 10.dp).fillMaxWidth(),
                    placeholder = "Tell us what happened", singleLine = false, height = 80.dp)
            }
        }
        error?.let { Text(it, style = ds(12f, 600), color = Danger, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp)) }
        if (stars > 0) {
            AppButton("Send rating", modifier = Modifier.padding(top = 12.dp).fillMaxWidth(), loading = sending) {
                val chosen = if (stars == 5) emptyList() else tags.filter { it in picked }
                onSend(RateBody(stars, chosen, note.trim().takeIf { it.isNotEmpty() && RatingTags.OTHER in chosen }))
            }
        }
        if (onSkip != null) {
            Text("Skip", style = ds(12f, 800), color = Muted, modifier = Modifier.padding(top = 10.dp).clickable(onClick = onSkip).padding(6.dp))
        }
    }
}

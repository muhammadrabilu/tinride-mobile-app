package com.tinride.admin.ui.overview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tinride.admin.api.ApiResult
import com.tinride.admin.ui.ErrorText
import com.tinride.admin.ui.Loading
import com.tinride.admin.ui.ScreenContext
import com.tinride.admin.ui.ScreenTitle
import com.tinride.admin.ui.humanize
import com.tinride.shared.ui.theme.Muted
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** Where the key alone doesn't say it (driversLowRating: under 4.0 over 10 or more ratings). */
private val LABELS = mapOf("driversLowRating" to "Drivers below 4.0")

/** GET admin/overview's numbers as cards. The pattern for every screen: load in LaunchedEffect, show ApiResult. */
@Composable
fun OverviewScreen(ctx: ScreenContext) {
    var result by remember { mutableStateOf<ApiResult<JsonObject>?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) {
        result = null
        result = ctx.api.overview()
    }

    Column(Modifier.fillMaxSize().padding(24.dp)) {
        ScreenTitle("Overview", "The numbers that matter today")
        when (val current = result) {
            null -> Loading()
            is ApiResult.Failed -> {
                ErrorText(current.message)
                Button(onClick = { reload++ }) { Text("Try again") }
            }
            is ApiResult.Ok -> LazyVerticalGrid(
                columns = GridCells.Adaptive(220.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(current.data.entries.toList()) { (key, value) ->
                    OutlinedCard(Modifier.width(220.dp)) {
                        Column(Modifier.padding(16.dp)) {
                            Text(LABELS[key] ?: humanize(key.replace(Regex("([a-z])([A-Z])"), "$1_$2")), color = Muted, style = MaterialTheme.typography.bodySmall)
                            Text((value as? JsonPrimitive)?.content ?: value.toString(), style = MaterialTheme.typography.headlineMedium)
                        }
                    }
                }
            }
        }
    }
}
